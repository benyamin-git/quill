package com.benyamin.quill.sms

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** The system default-SMS role: eligibility, request, and the default-apps screen. */
class SmsRole(private val context: Context) {
    private val roles: RoleManager?
        get() = context.getSystemService(RoleManager::class.java)

    fun isHeld(): Boolean = roles?.isRoleHeld(RoleManager.ROLE_SMS) == true

    fun requestIntent(): Intent? = roles?.createRequestRoleIntent(RoleManager.ROLE_SMS)

    fun openDefaultApps(): Intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
}
