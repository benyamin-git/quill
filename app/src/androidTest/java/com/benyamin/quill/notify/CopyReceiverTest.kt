package com.benyamin.quill.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.benyamin.quill.MainActivity
import com.benyamin.quill.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CopyReceiverTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Before
    fun grantNotifications() {
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    @Test
    fun copiesTheCodeAndDismissesTheNotification() {
        val manager = NotificationManagerCompat.from(context)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_CODES, "Codes", NotificationManager.IMPORTANCE_HIGH),
        )
        manager.notify(
            CODES,
            NotificationCompat.Builder(context, CHANNEL_CODES)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Code 0162622")
                .build(),
        )
        val postDeadline = SystemClock.uptimeMillis() + 3_000
        while (
            SystemClock.uptimeMillis() < postDeadline &&
            manager.activeNotifications.none { it.id == CODES }
        ) {
            SystemClock.sleep(50)
        }
        assertTrue(manager.activeNotifications.any { it.id == CODES })

        val clipboard = context.getSystemService(ClipboardManager::class.java)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            // Clipboard access is focus-gated; wait for the window before tapping.
            var focused = false
            val focusDeadline = SystemClock.uptimeMillis() + 3_000
            while (SystemClock.uptimeMillis() < focusDeadline && !focused) {
                scenario.onActivity { focused = it.hasWindowFocus() }
                if (!focused) SystemClock.sleep(50)
            }
            assertTrue("MainActivity needs window focus for the clipboard", focused)

            CopyReceiver().onReceive(
                context,
                Intent(context, CopyReceiver::class.java).putExtra(EXTRA_CODE, "0162622"),
            )

            val deadline = SystemClock.uptimeMillis() + 3_000
            var copied: String? = null
            while (SystemClock.uptimeMillis() < deadline && copied != "0162622") {
                copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (copied != "0162622") SystemClock.sleep(50)
            }
            assertEquals("0162622", copied)
        }
        assertTrue(manager.activeNotifications.none { it.id == CODES })
    }
}
