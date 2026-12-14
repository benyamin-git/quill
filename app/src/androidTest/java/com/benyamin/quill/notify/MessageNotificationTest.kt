package com.benyamin.quill.notify

import android.Manifest
import android.app.Notification
import android.content.Context
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.benyamin.quill.QuillApplication
import com.benyamin.quill.data.prefs.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MessageNotificationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = SettingsStore(context)
    private val notifier = AndroidNotifier(context, settings)
    private val manager = NotificationManagerCompat.from(context)
    private val container = (context as QuillApplication).container
    private val address = "+15550007777"
    private val unknown = "+15550008888"
    private val service = "DIGIKALA"
    private val now = System.currentTimeMillis()

    @Before
    fun setUp() = runBlocking {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        settings.setMessageNotifications(true)
        settings.setNotifyUnknown(false)
        notifier.createChannels()
        manager.cancelAll()
    }

    @After
    fun tearDown() = runBlocking {
        container.blockedSenders.unblock(unknown)
        manager.cancelAll()
    }

    private fun activeFor(target: String): Notification? =
        manager.activeNotifications
            .firstOrNull { it.id == messageNotificationId(target) }
            ?.notification

    /** NotificationManager applies posts asynchronously; poll before asserting. */
    private fun awaitCard(target: String, body: String? = null): Notification? {
        val deadline = SystemClock.uptimeMillis() + 3_000
        while (SystemClock.uptimeMillis() < deadline) {
            val notification = activeFor(target)
            if (
                notification != null &&
                (body == null ||
                    notification.extras.getCharSequence(Notification.EXTRA_TEXT) == body)
            ) {
                return notification
            }
            SystemClock.sleep(50)
        }
        return activeFor(target)
    }

    private fun awaitId(id: Int): Notification? {
        val deadline = SystemClock.uptimeMillis() + 3_000
        while (SystemClock.uptimeMillis() < deadline) {
            manager.activeNotifications.firstOrNull { it.id == id }
                ?.let { return it.notification }
            SystemClock.sleep(50)
        }
        return manager.activeNotifications.firstOrNull { it.id == id }?.notification
    }

    @Test
    fun knownSenderPostsOneCardWithReplyAndThread() {
        runBlocking { notifier.message(address, "Sara", "First", now, threadId = 42L) }

        val notification = awaitCard(address)!!
        assertEquals("Sara", notification.extras.getCharSequence(Notification.EXTRA_TITLE))
        assertEquals("First", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(1, notification.actions.size)
        assertEquals(KEY_REPLY_TEXT, notification.actions.single().remoteInputs!!.single().resultKey)
    }

    @Test
    fun secondMessageReplacesTheSameCard() {
        runBlocking {
            notifier.message(address, "Sara", "First", now, threadId = 42L)
            notifier.message(address, "Sara", "Second", now + 1_000, threadId = 42L)
        }

        val card = awaitCard(address, "Second")
        val cards = manager.activeNotifications.filter { it.id == messageNotificationId(address) }
        assertEquals(1, cards.size)
        assertEquals("Second", card?.extras?.getCharSequence(Notification.EXTRA_TEXT))
    }

    @Test
    fun unknownNumericSenderIsSilentByDefault() {
        runBlocking { notifier.message(unknown, null, "spam", now, threadId = 7L) }

        assertEquals(null, activeFor(unknown))
    }

    @Test
    fun unknownNumericSenderPostsWhenTheSwitchIsOn() {
        runBlocking {
            settings.setNotifyUnknown(true)
            notifier.message(unknown, null, "hello", now, threadId = 7L)
            settings.setNotifyUnknown(false)
        }

        val notification = awaitCard(unknown)!!
        assertEquals(unknown, notification.extras.getCharSequence(Notification.EXTRA_TITLE))
    }

    @Test
    fun serviceSenderPostsWithoutAContact() {
        runBlocking { notifier.message(service, null, "Your code is 4455", now) }

        val notification = awaitCard(service)!!
        assertEquals(service, notification.extras.getCharSequence(Notification.EXTRA_TITLE))
    }

    @Test
    fun blockedSenderPostsNothing() = runBlocking {
        container.blockedSenders.block(unknown, null)

        container.notifyIncoming(unknown, "hidden", now, threadId = 7L)

        assertEquals(null, activeFor(unknown))
    }

    @Test
    fun mmsNoticePostsOncePerFlag() = runBlocking {
        assertTrue(notifier.mmsUnsupported())
        settings.markMmsNoticeShown()
        assertTrue(settings.mmsNoticeShown())
        assertTrue(awaitId(MMS_NOTICE) != null)
    }

    @Test
    fun replySendsAndRemovesTheCard() = runBlocking {
        var sent: Pair<String, String>? = null
        var canceled: String? = null

        deliverReply(
            address = address,
            body = "On my way",
            send = { target, body ->
                sent = target to body
                Result.success(1L)
            },
            cancel = { canceled = it },
        )

        assertEquals(address to "On my way", sent)
        assertEquals(address, canceled)
    }

    @Test
    fun blankReplyOnlyRemovesTheCard() = runBlocking {
        var sent = false
        var canceled: String? = null

        deliverReply(
            address = address,
            body = "   ",
            send = { _, _ ->
                sent = true
                Result.success(1L)
            },
            cancel = { canceled = it },
        )

        assertFalse(sent)
        assertEquals(address, canceled)
    }
}
