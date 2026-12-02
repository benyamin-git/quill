package com.benyamin.quill.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionStatus(
    val sms: Boolean,
    val notifications: Boolean,
    val contacts: Boolean,
    val battery: Boolean,
) {
    val grantedCount: Int
        get() = listOf(sms, notifications, contacts, battery).count { it }

    val allGranted: Boolean
        get() = sms && notifications && contacts && battery
}

class PermissionMonitor(private val context: Context) {
    fun status(): PermissionStatus = PermissionStatus(
        sms = granted(Manifest.permission.RECEIVE_SMS) &&
            granted(Manifest.permission.READ_SMS),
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
