package com.benyamin.quill.sms

import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.store.BlockedSenderStore
import com.benyamin.quill.data.store.ThreadSimStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class SendFailure(message: String) : Exception(message) {
    data object Blank : SendFailure("Message is empty")
    data object NoAddress : SendFailure("No recipient")
    data object Blocked : SendFailure("Recipient is blocked")
    data object NoRole : SendFailure("Quill is not the default SMS app")
    data class Dispatch(val reason: Throwable?) : SendFailure("Could not send the message")
}

class SmsSender(
    private val context: Context,
    private val messaging: MessagingStore,
    private val blocked: BlockedSenderStore,
    private val sims: ThreadSimStore,
    private val role: SmsRole,
) {
    /**
     * Writes the OUTBOX row first, then hands every part to the radio. Result
     * callbacks flip the same row to SENT or FAILED.
     */
    suspend fun send(address: String, body: String, threadId: Long? = null): Result<Long> {
        val target = address.trim()
        val text = body.trim()
        if (text.isEmpty()) return Result.failure(SendFailure.Blank)
        if (target.isEmpty()) return Result.failure(SendFailure.NoAddress)
        if (blocked.isBlocked(target)) return Result.failure(SendFailure.Blocked)
        if (!role.isHeld()) return Result.failure(SendFailure.NoRole)
        return try {
            val thread = threadId ?: messaging.ensureThread(target)
            val subId = resolveSubId(thread)
            val messageId = SmsRows.insertOutbox(context, target, text, thread, subId)
            dispatch(messageId, target, text, subId)
            Result.success(messageId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(SendFailure.Dispatch(failure))
        }
    }

    /** Flips the failed row back to OUTBOX and resends the full text. */
    suspend fun retry(
        messageId: Long,
        address: String,
        body: String,
        threadId: Long,
    ): Result<Unit> {
        val target = address.trim()
        val text = body.trim()
        if (text.isEmpty()) return Result.failure(SendFailure.Blank)
        if (target.isEmpty()) return Result.failure(SendFailure.NoAddress)
        if (blocked.isBlocked(target)) return Result.failure(SendFailure.Blocked)
        if (!role.isHeld()) return Result.failure(SendFailure.NoRole)
        return try {
            SmsRows.markOutbox(context, messageId)
            val subId = resolveSubId(threadId)
            dispatch(messageId, target, text, subId)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            SmsRows.markResult(
                context,
                messageId,
                sent = false,
                errorCode = SmsManager.RESULT_ERROR_GENERIC_FAILURE,
            )
            Result.failure(SendFailure.Dispatch(failure))
        }
    }

    suspend fun delete(messageId: Long) {
        messaging.deleteMessage(messageId)
    }

    private suspend fun dispatch(
        messageId: Long,
        address: String,
        body: String,
        subId: Int?,
    ) {
        val manager = smsManager(subId)
        val parts = manager.divideMessage(body)
        if (parts.isEmpty()) throw IllegalArgumentException("Nothing to send")
        SendStatusTracker.start(messageId, parts.size)
        val sentIntents = ArrayList<PendingIntent>(parts.size)
        for (index in parts.indices) {
            val intent = Intent(context, SendStatusReceiver::class.java).apply {
                action = SendStatusReceiver.ACTION_SENT
                putExtra(SendStatusReceiver.EXTRA_MESSAGE_ID, messageId)
                putExtra(SendStatusReceiver.EXTRA_PART, index)
                putExtra(SendStatusReceiver.EXTRA_PARTS, parts.size)
            }
            sentIntents += PendingIntent.getBroadcast(
                context,
                requestCode(messageId, index),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        try {
            manager.sendMultipartTextMessage(address, null, parts, sentIntents, null)
        } catch (failure: Exception) {
            SendStatusTracker.abandon(messageId)
            SmsRows.markResult(
                context,
                messageId,
                sent = false,
                errorCode = SmsManager.RESULT_ERROR_GENERIC_FAILURE,
            )
            throw failure
        }
    }

    private suspend fun resolveSubId(threadId: Long): Int? {
        val subId = sims.subId(threadId) ?: defaultSmsSubId()
        if (subId != null) sims.remember(threadId, subId)
        return subId
    }

    private fun defaultSmsSubId(): Int? = try {
        SubscriptionManager.getDefaultSmsSubscriptionId().takeIf {
            it != SubscriptionManager.INVALID_SUBSCRIPTION_ID && it > 0
        }
    } catch (_: SecurityException) {
        null
    }

    private fun smsManager(subId: Int?): SmsManager {
        val base = context.getSystemService(SmsManager::class.java)
            ?: throw IllegalStateException("SMS is not available on this device")
        return if (subId != null) base.createForSubscriptionId(subId) else base
    }

    private fun requestCode(messageId: Long, part: Int): Int =
        ((messageId % 100_000) * 10 + part).toInt()
}

/** Provider writes shared by the sender and its status receiver. */
internal object SmsRows {
    suspend fun insertOutbox(
        context: Context,
        address: String,
        body: String,
        threadId: Long,
        subId: Int?,
    ): Long = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
            put(Telephony.Sms.THREAD_ID, threadId)
            put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_PENDING)
            put(Telephony.Sms.CREATOR, context.packageName)
            if (subId != null) put(Telephony.Sms.SUBSCRIPTION_ID, subId)
        }
        val uri = context.contentResolver.insert(Telephony.Sms.CONTENT_URI, values)
            ?: error("The SMS provider rejected the outbox row")
        ContentUris.parseId(uri)
    }

    suspend fun markOutbox(context: Context, messageId: Long) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
                put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_PENDING)
                put(Telephony.Sms.ERROR_CODE, 0)
            }
            context.contentResolver.update(
                ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId),
                values,
                null,
                null,
            )
        }
    }

    suspend fun markResult(context: Context, messageId: Long, sent: Boolean, errorCode: Int) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(
                    Telephony.Sms.TYPE,
                    if (sent) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED,
                )
                put(
                    Telephony.Sms.STATUS,
                    if (sent) Telephony.Sms.STATUS_COMPLETE else Telephony.Sms.STATUS_FAILED,
                )
                if (sent) {
                    put(Telephony.Sms.DATE_SENT, System.currentTimeMillis())
                } else {
                    put(Telephony.Sms.ERROR_CODE, errorCode)
                }
            }
            context.contentResolver.update(
                ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId),
                values,
                null,
                null,
            )
        }
    }
}
