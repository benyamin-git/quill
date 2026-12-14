package com.benyamin.quill.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.benyamin.quill.MainActivity
import com.benyamin.quill.R
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.prefs.SettingsStore
import com.benyamin.quill.ui.format.formatSignedT
import com.benyamin.quill.ui.format.formatT
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first

class AndroidNotifier(
    private val context: Context,
    private val settings: SettingsStore,
) : Notifier {

    private val clock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        val codes = NotificationChannel(
            CHANNEL_CODES,
            "Codes",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Bank verification codes" }
        val balance = NotificationChannel(
            CHANNEL_BALANCE,
            "Balance",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Balance changes" }
        val messages = NotificationChannel(
            CHANNEL_MESSAGES,
            "Messages",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Texts from saved contacts" }
        manager.createNotificationChannels(listOf(codes, balance, messages))
        // Retire the default-importance channel from older installs.
        manager.deleteNotificationChannel("balance")
    }

    override suspend fun code(code: LatestCode) {
        if (!settings.codeNotifications.first() || !canNotify()) return
        val displayDetails = codeDisplayDetails(code)
        val notification = NotificationCompat.Builder(context, CHANNEL_CODES)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(primary())
            .setContentTitle("Code ${code.code}")
            .setContentText(
                listOf(displayDetails, context.getString(R.string.notification_tap_to_copy))
                    .filter { it.isNotEmpty() }
                    .joinToString(" · "),
            )
            .setSubText(context.getString(R.string.notification_latest_code) + " · " + code.bankLabel)
            .setWhen(code.occurredAt)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(copyCodeIntent(code.code))
            .setGroup(GROUP_QUILL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(codeCompact(code))
            .setCustomBigContentView(codeExpanded(code))
            .setCustomHeadsUpContentView(codeCompact(code))
            .build()
        post(CODES, notification)
    }

    override suspend fun balance(event: BalanceEvent) {
        if (!settings.balanceNotifications.first() || !canNotify()) return
        val merchant = event.merchant ?: event.bankLabel
        val notification = NotificationCompat.Builder(context, CHANNEL_BALANCE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(primary())
            .setContentTitle("${formatSignedT(event.deltaRial)} · $merchant")
            .setContentText("Balance ${formatT(event.balanceRial)}")
            .setSubText(context.getString(R.string.notification_balance) + " · " + event.bankLabel)
            .setWhen(event.occurredAt)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp())
            .setGroup(GROUP_QUILL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(balanceCompact(event))
            .setCustomBigContentView(balanceExpanded(event))
            .setCustomHeadsUpContentView(balanceCompact(event))
            .build()
        post(BALANCE, notification)
    }

    override suspend fun message(
        address: String,
        name: String?,
        body: String,
        occurredAt: Long,
        threadId: Long?,
    ) {
        if (!settings.messageNotifications.first() || !canNotify()) return
        if (!MessageNotificationPolicy.shouldPost(name, address, settings.notifyUnknown.first())) {
            return
        }
        val displayName = name?.takeIf { it.isNotBlank() } ?: address
        val time = clock.format(Instant.ofEpochMilli(occurredAt).atZone(ZoneId.systemDefault()))
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(primary())
            .setContentTitle(displayName)
            .setContentText(body)
            .setWhen(occurredAt)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openThread(threadId))
            .addAction(replyAction(address))
            .setGroup(GROUP_QUILL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(messageCompact(displayName, body, time))
            .setCustomBigContentView(messageExpanded(displayName, body, time))
            .setCustomHeadsUpContentView(messageCompact(displayName, body, time))
            .build()
        post(messageNotificationId(address), notification)
    }

    override suspend fun cancelMessage(address: String) {
        NotificationManagerCompat.from(context).cancel(messageNotificationId(address))
    }

    override suspend fun mmsUnsupported(): Boolean {
        if (!settings.messageNotifications.first() || !canNotify()) return false
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(primary())
            .setContentTitle("MMS isn't supported")
            .setContentText("Quill can't download or show picture messages. SMS still works.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .build()
        post(MMS_NOTICE, notification)
        return true
    }

    private fun codeCompact(code: LatestCode): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_code_compact).apply {
            setTextViewText(R.id.notification_code_value, code.code)
            setTextViewText(
                R.id.notification_code_meta,
                codeDisplayDetails(code).ifEmpty { code.bankLabel },
            )
        }

    private fun codeExpanded(code: LatestCode): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_code_expanded).apply {
            setTextViewText(R.id.notification_code_bank, code.bankLabel)
            setTextViewText(R.id.notification_code_value, code.code)
            setTextViewText(
                R.id.notification_code_meta,
                listOf(
                    codeDisplayDetails(code),
                    context.getString(R.string.notification_tap_anywhere_copy),
                ).filter { it.isNotEmpty() }.joinToString(" · "),
            )
        }

    private fun balanceCompact(event: BalanceEvent): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_balance_compact).apply {
            setDelta(event.deltaRial)
            setTextViewText(
                R.id.notification_balance_merchant,
                event.merchant ?: event.bankLabel,
            )
            setTextViewText(R.id.notification_balance_foot, formatT(event.balanceRial))
        }

    private fun balanceExpanded(event: BalanceEvent): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_balance_expanded).apply {
            setTextViewText(R.id.notification_balance_bank, event.bankLabel)
            setDelta(event.deltaRial)
            setTextViewText(
                R.id.notification_balance_merchant,
                event.merchant ?: event.bankLabel,
            )
            setTextViewText(R.id.notification_balance_foot, formatT(event.balanceRial))
        }

    private fun messageCompact(name: String, body: String, time: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_message_compact).apply {
            bindMessage(name, body, time)
        }

    private fun messageExpanded(name: String, body: String, time: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_message_expanded).apply {
            bindMessage(name, body, time)
        }

    private fun RemoteViews.bindMessage(name: String, body: String, time: String) {
        val avatar = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        setTextViewText(R.id.notification_message_avatar, avatar)
        setTextViewText(R.id.notification_message_name, name)
        setTextViewText(R.id.notification_message_time, time)
        setTextViewText(R.id.notification_message_body, body)
    }

    /**
     * The card mixes a Persian merchant with Latin numbers in one TextView.
     * Isolating the merchant keeps the amount and hint in LTR order.
     */
    private fun codeDisplayDetails(code: LatestCode): String = listOfNotNull(
        (code.merchant?.takeIf { it.isNotBlank() }
            ?: code.bankLabel.takeIf { code.amountRial != null })
            ?.let { "\u2066$it\u2069" },
        code.amountRial?.let { formatT(it) },
    ).joinToString(" · ")

    private fun RemoteViews.setDelta(deltaRial: Long) {
        setTextViewText(R.id.notification_balance_delta, formatSignedT(deltaRial))
        setTextColor(
            R.id.notification_balance_delta,
            when {
                deltaRial < 0 -> ContextCompat.getColor(context, R.color.quill_loss)
                deltaRial > 0 -> ContextCompat.getColor(context, R.color.quill_profit)
                else -> ContextCompat.getColor(context, R.color.quill_text)
            },
        )
    }

    private fun primary(): Int = ContextCompat.getColor(context, R.color.quill_primary)

    private fun copyCodeIntent(code: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, CopyReceiver::class.java).putExtra(EXTRA_CODE, code),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun openThread(threadId: Long?): PendingIntent {
        if (threadId == null || threadId <= 0L) return openApp()
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_THREAD_ID, threadId)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            (threadId xor (threadId ushr 32)).toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun replyAction(address: String): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel("Reply")
            .build()
        val intent = Intent(context, MessageReplyReceiver::class.java)
            .putExtra(EXTRA_REPLY_ADDRESS, address)
        val pending = PendingIntent.getBroadcast(
            context,
            address.hashCode(),
            intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action.Builder(R.drawable.ic_message, "Reply", pending)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()
    }

    @SuppressLint("MissingPermission")
    private fun post(id: Int, notification: Notification) {
        // The callers return early unless canNotify() confirms POST_NOTIFICATIONS.
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun canNotify(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
}
