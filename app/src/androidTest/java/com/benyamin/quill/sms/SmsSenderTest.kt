package com.benyamin.quill.sms

import android.content.ContentUris
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.SystemClock
import android.provider.Telephony
import android.telephony.SmsManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.data.messaging.ContactMessageRow
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.data.model.BlockedSender
import com.benyamin.quill.data.store.BlockedSenderStore
import com.benyamin.quill.data.store.ThreadSimStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmsSenderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val role = SmsRole(context)
    private val address = "09121234567"

    private class FakeBlocked(private val blocked: Set<String>) : BlockedSenderStore {
        override suspend fun isBlocked(address: String): Boolean = address in blocked
        override suspend fun block(address: String, label: String?) = Unit
        override suspend fun unblock(address: String) = Unit
        override suspend fun list(): List<BlockedSender> = emptyList()
        override suspend fun count(): Int = blocked.size
    }

    private class FakeSims : ThreadSimStore {
        private val ids = mutableMapOf<Long, Int>()
        override suspend fun subId(threadId: Long): Int? = ids[threadId]
        override suspend fun remember(threadId: Long, subId: Int) {
            ids[threadId] = subId
        }

        override suspend fun forget(threadId: Long) {
            ids.remove(threadId)
        }
    }

    private class FakeMessaging : MessagingStore {
        override suspend fun threads(
            filter: ThreadFilter,
            query: String?,
        ): List<ThreadSummary> = emptyList()

        override suspend fun messages(
            threadId: Long,
            page: Int,
            pageSize: Int,
        ): List<MessageRow> = emptyList()

        override suspend fun markRead(threadId: Long) = Unit
        override suspend fun markAllRead() = Unit
        override suspend fun markUnread(threadId: Long) = Unit
        override suspend fun unreadCount(): Int = 0
        override suspend fun deleteThread(threadId: Long) = Unit
        override suspend fun deleteMessage(messageId: Long) = Unit
        override suspend fun threadIdFor(address: String): Long? = null
        override suspend fun ensureThread(address: String): Long = 1L
        override suspend fun contactMessages(limit: Int): List<ContactMessageRow> = emptyList()
    }

    private fun sender(blocked: Set<String> = emptySet()) = SmsSender(
        context,
        FakeMessaging(),
        FakeBlocked(blocked),
        FakeSims(),
        role,
    )

    private fun withRow(messageId: Long, block: (android.database.Cursor) -> Unit) {
        val uri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId)
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            assertTrue(cursor.moveToFirst())
            block(cursor)
        }
    }

    private fun typeOf(cursor: android.database.Cursor): Int =
        cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE))

    private fun statusOf(cursor: android.database.Cursor): Int =
        cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS))

    private fun deleteRow(messageId: Long) {
        context.contentResolver.delete(
            ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId),
            null,
            null,
        )
    }

    @Test
    fun inboxRowIsWrittenForTheProvider() = runBlocking {
        assumeTrue("Needs the default SMS role", role.isHeld())
        val id = ProviderWriter(context.contentResolver).insertInbox(
            address = address,
            body = "Hello from the test",
            date = 1_700_000_000_000,
            subId = null,
            read = false,
        )
        try {
            withRow(id) { cursor ->
                assertEquals(
                    address,
                    cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)),
                )
                assertEquals(
                    "Hello from the test",
                    cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)),
                )
                assertEquals(Telephony.Sms.MESSAGE_TYPE_INBOX, typeOf(cursor))
                assertEquals(
                    0,
                    cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.READ)),
                )
            }
        } finally {
            deleteRow(id)
        }
    }

    @Test
    fun outboxRowFlipsToSent() = runBlocking {
        assumeTrue("Needs the default SMS role", role.isHeld())
        val thread = Telephony.Threads.getOrCreateThreadId(context, address)
        val id = SmsRows.insertOutbox(context, address, "Hello", thread, null)
        try {
            withRow(id) { cursor ->
                assertEquals(Telephony.Sms.MESSAGE_TYPE_OUTBOX, typeOf(cursor))
                assertEquals(Telephony.Sms.STATUS_PENDING, statusOf(cursor))
            }

            SmsRows.markResult(context, id, sent = true, errorCode = 0)

            withRow(id) { cursor ->
                assertEquals(Telephony.Sms.MESSAGE_TYPE_SENT, typeOf(cursor))
                assertEquals(Telephony.Sms.STATUS_COMPLETE, statusOf(cursor))
                assertTrue(
                    cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)) > 0,
                )
            }
        } finally {
            deleteRow(id)
        }
    }

    @Test
    fun failedRowFlipsBackToOutboxForRetry() = runBlocking {
        assumeTrue("Needs the default SMS role", role.isHeld())
        val thread = Telephony.Threads.getOrCreateThreadId(context, address)
        val id = SmsRows.insertOutbox(context, address, "Hello", thread, null)
        try {
            SmsRows.markResult(
                context,
                id,
                sent = false,
                errorCode = SmsManager.RESULT_ERROR_GENERIC_FAILURE,
            )

            withRow(id) { cursor ->
                assertEquals(Telephony.Sms.MESSAGE_TYPE_FAILED, typeOf(cursor))
                assertEquals(Telephony.Sms.STATUS_FAILED, statusOf(cursor))
                assertEquals(
                    SmsManager.RESULT_ERROR_GENERIC_FAILURE,
                    cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.ERROR_CODE)),
                )
            }

            SmsRows.markOutbox(context, id)

            withRow(id) { cursor ->
                assertEquals(Telephony.Sms.MESSAGE_TYPE_OUTBOX, typeOf(cursor))
                assertEquals(Telephony.Sms.STATUS_PENDING, statusOf(cursor))
            }
        } finally {
            deleteRow(id)
        }
    }

    @Test
    fun multipartOutboxRowKeepsTheWholeBody() = runBlocking {
        assumeTrue("Needs the default SMS role", role.isHeld())
        val body = "a".repeat(200)
        assertEquals(2, SmsText.parts(body))
        val thread = Telephony.Threads.getOrCreateThreadId(context, address)
        val id = SmsRows.insertOutbox(context, address, body, thread, null)
        try {
            withRow(id) { cursor ->
                assertEquals(
                    body,
                    cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)),
                )
                assertEquals(Telephony.Sms.MESSAGE_TYPE_OUTBOX, typeOf(cursor))
            }
        } finally {
            deleteRow(id)
        }
    }

    @Test
    fun selfSendFlipsTheOutboxRowToSent() = runBlocking {
        assumeTrue("Emulator self-send only", Build.HARDWARE == "ranchu")
        assumeTrue("Needs the default SMS role", role.isHeld())
        val thread = Telephony.Threads.getOrCreateThreadId(context, address)
        val result = sender().send(address, "Quill self send", threadId = thread)
        val id = result.getOrElse { failure ->
            throw AssertionError("Send failed: $failure")
        }

        try {
            var type = -1
            val deadline = SystemClock.uptimeMillis() + 20_000
            while (
                SystemClock.uptimeMillis() < deadline &&
                type != Telephony.Sms.MESSAGE_TYPE_SENT &&
                type != Telephony.Sms.MESSAGE_TYPE_FAILED
            ) {
                withRow(id) { cursor -> type = typeOf(cursor) }
                if (
                    type != Telephony.Sms.MESSAGE_TYPE_SENT &&
                    type != Telephony.Sms.MESSAGE_TYPE_FAILED
                ) {
                    SystemClock.sleep(200)
                }
            }
            assertEquals(Telephony.Sms.MESSAGE_TYPE_SENT, type)
        } finally {
            deleteRow(id)
        }
    }

    @Test
    fun sendRejectsBlankText() = runBlocking {
        val result = sender().send(address, "   ")

        assertTrue(result.exceptionOrNull() is SendFailure.Blank)
    }

    @Test
    fun sendRejectsABlockedSender() = runBlocking {
        val result = sender(blocked = setOf(address)).send(address, "Hello")

        assertTrue(result.exceptionOrNull() is SendFailure.Blocked)
    }

    private class NoRoleContext(base: Context) : ContextWrapper(base) {
        override fun getSystemService(name: String): Any? =
            if (name == Context.ROLE_SERVICE) null else super.getSystemService(name)
    }

    @Test
    fun sendRejectsAMissingRoleBeforeTouchingTheProvider() = runBlocking {
        val noRole = SmsRole(NoRoleContext(context))
        val result = SmsSender(
            context,
            FakeMessaging(),
            FakeBlocked(emptySet()),
            FakeSims(),
            noRole,
        ).send(address, "Hello")

        assertTrue(result.exceptionOrNull() is SendFailure.NoRole)
    }
}
