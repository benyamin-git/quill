package com.benyamin.quill.sms

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.benyamin.quill.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoleEligibilityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val pm = context.packageManager

    private fun activityFor(action: String, uri: String? = null): String? {
        val intent = if (uri == null) {
            Intent(action)
        } else {
            Intent(action, Uri.parse(uri))
        }.setPackage(context.packageName)
        return pm.resolveActivity(intent, 0)?.activityInfo?.name
    }

    private fun receivers(intent: Intent): List<String> =
        pm.queryBroadcastReceivers(intent.setPackage(context.packageName), 0)
            .mapNotNull { it.activityInfo?.name }

    private fun services(intent: Intent): List<String> =
        pm.queryIntentServices(intent.setPackage(context.packageName), 0)
            .mapNotNull { it.serviceInfo?.name }

    @Test
    fun theSystemSmsRoleIsAvailable() {
        val roles = context.getSystemService(RoleManager::class.java)

        assertNotNull(roles)
        assertTrue(roles!!.isRoleAvailable(RoleManager.ROLE_SMS))
    }

    @Test
    fun mainActivityAcceptsEverySmsScheme() {
        listOf("sms", "smsto", "mms", "mmsto").forEach { scheme ->
            assertEquals(
                "$scheme links must open Quill",
                MainActivity::class.java.name,
                activityFor(Intent.ACTION_SENDTO, "$scheme:09121234567"),
            )
        }
    }

    @Test
    fun smsDeliverReachesTheDeliverReceiver() {
        val names = receivers(Intent(Telephony.Sms.Intents.SMS_DELIVER_ACTION))

        assertTrue(SmsDeliverReceiver::class.java.name in names)
    }

    @Test
    fun wapPushReachesTheMmsReceiver() {
        val intent = Intent(Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION)
            .setType("application/vnd.wap.mms-message")

        assertTrue(MmsReceiver::class.java.name in receivers(intent))
    }

    @Test
    fun respondViaMessageReachesTheServiceForEveryScheme() {
        listOf("sms", "smsto", "mms", "mmsto").forEach { scheme ->
            val names = services(
                Intent(TelephonyManager.ACTION_RESPOND_VIA_MESSAGE, Uri.parse("$scheme:0912")),
            )

            assertTrue(
                "$scheme replies must reach the service",
                RespondViaMessageService::class.java.name in names,
            )
        }
    }

    @Test
    fun quillNeverAsksForInternet() {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty().toList()

        assertFalse(requested.contains(android.Manifest.permission.INTERNET))
        assertTrue(requested.contains(android.Manifest.permission.SEND_SMS))
    }
}
