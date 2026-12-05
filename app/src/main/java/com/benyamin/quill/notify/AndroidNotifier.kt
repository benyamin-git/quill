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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.benyamin.quill.MainActivity
import com.benyamin.quill.R
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.prefs.SettingsStore
import com.benyamin.quill.ui.format.formatSignedT
import com.benyamin.quill.ui.format.formatT
import kotlinx.coroutines.flow.first

class AndroidNotifier(
    private val context: Context,
    private val settings: SettingsStore,
) : Notifier {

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
        manager.createNotificationChannels(listOf(codes, balance))
        // Retire the default-importance channel from older installs.
        manager.deleteNotificationChannel("balance")
    }

    override suspend fun code(code: LatestCode) {
        if (!settings.codeNotifications.first() || !canNotify()) return
        val merchantLine = listOfNotNull(
            code.merchant ?: if (code.amountRial == null) null else code.bankLabel,
            code.amountRial?.let { formatT(it) },
        ).joinToString(" · ")
        val text = if (merchantLine.isEmpty()) "Tap to copy" else "$merchantLine · Tap to copy"
        val copy = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, CopyReceiver::class.java).putExtra(EXTRA_CODE, code.code),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_CODES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Code ${code.code}")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(copy)
            .build()
        post(CODES, notification)
    }

    override suspend fun balance(event: BalanceEvent) {
        if (!settings.balanceNotifications.first() || !canNotify()) return
        val title = "${formatSignedT(event.deltaRial)} · ${event.merchant ?: event.bankLabel}"
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_BALANCE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("Balance ${formatT(event.balanceRial)}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .build()
        post(BALANCE, notification)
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
