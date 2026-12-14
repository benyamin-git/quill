package com.benyamin.quill.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.benyamin.quill.sms.SmsRole

data class PermissionStatus(
    val defaultSms: Boolean,
    val sms: Boolean,
    val notifications: Boolean,
    val contacts: Boolean,
    val battery: Boolean,
) {
    val grantedCount: Int
        get() = listOf(defaultSms, sms, notifications, contacts, battery).count { it }

    val ready: Boolean
        get() = defaultSms && sms && notifications && contacts && battery

    /** No role means the messenger can browse but not send. */
    val readOnly: Boolean
        get() = !defaultSms
}

class PermissionMonitor(
    private val context: Context,
    private val role: SmsRole = SmsRole(context),
) {
    fun status(): PermissionStatus = PermissionStatus(
        defaultSms = role.isHeld(),
        sms = granted(Manifest.permission.RECEIVE_SMS) &&
            granted(Manifest.permission.READ_SMS) &&
            granted(Manifest.permission.SEND_SMS),
        notifications = granted(Manifest.permission.POST_NOTIFICATIONS) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled(),
        contacts = granted(Manifest.permission.READ_CONTACTS),
        battery = context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true,
    )

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
}
