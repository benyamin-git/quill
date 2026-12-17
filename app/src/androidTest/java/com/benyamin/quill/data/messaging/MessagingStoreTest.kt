package com.benyamin.quill.data.messaging

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.benyamin.quill.data.contacts.ContactLookup
import com.benyamin.quill.data.contacts.PhoneNumbers
import com.benyamin.quill.sms.SmsRole
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real Telephony provider. The emulator must hold the
 * default-SMS role for Quill before this class runs; otherwise every test
 * skips instead of writing rows the app is not allowed to touch.
 */
@RunWith(AndroidJUnit4::class)
class MessagingStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = context.contentResolver
    private val role = SmsRole(context)
    private val suffix = System.nanoTime().toString().takeLast(7)
    private val contactAddress = "+1555$suffix"
    private val unknownAddress = "+1666$suffix"
    private val serviceAddress = "QUILLTEST$suffix"
    private val marker = "quill-$suffix"
    private val threadIds = mutableListOf<Long>()

    private val contacts = object : ContactLookup {
        override fun nameFor(address: String): String? =
            if (PhoneNumbers.normalize(address) == PhoneNumbers.normalize(contactAddress)) {
                "Ada Lovelace"
            } else {
                null
            }
    }

    private val store = ProviderMessagingStore(context, contacts) { false }

    @Before
    fun requireRoleAndSmsAccess() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.READ_SMS,
        )
        assumeTrue("Needs the default SMS role", role.isHeld())
    }

    @After
    fun cleanUp() = runBlocking {
        threadIds.forEach { store.deleteThread(it) }
        threadIds.clear()
    }

    private suspend fun insert(
        address: String,
        body: String,
        date: Long,
        type: Int = Telephony.Sms.MESSAGE_TYPE_INBOX,
        threadId: Long? = null,
    ): Long {
        val thread = threadId ?: store.ensureThread(address).also { threadIds += it }
        if (thread !in threadIds) threadIds += thread
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, date)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, type)
            put(Telephony.Sms.STATUS, 0)
            put(Telephony.Sms.THREAD_ID, thread)
        }
        val uri = resolver.insert(Telephony.Sms.CONTENT_URI, values)
        assertNotNull("The provider rejected the test row", uri)
        return ContentUris.parseId(uri!!)
    }

    @Test
    fun insertsReadsAndPagesNewestFirst() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        insert(contactAddress, "$marker one", 1_000, threadId = thread)
        insert(contactAddress, "$marker two", 2_000, threadId = thread)
        insert(contactAddress, "$marker three", 3_000, threadId = thread)

        val firstPage = store.messages(thread, page = 1, pageSize = 2)
        assertEquals(2, firstPage.size)
        assertEquals("$marker three", firstPage[0].body)
        assertEquals("$marker two", firstPage[1].body)

        val secondPage = store.messages(thread, page = 2, pageSize = 2)
        assertEquals(3, secondPage.size)
        assertEquals("$marker one", secondPage.last().body)
    }

    @Test
    fun markingReadClearsTheThreadAndRows() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        val id = insert(contactAddress, "$marker unread", 1_000, threadId = thread)

        assertTrue(store.threads(ThreadFilter.ALL, null).any { it.threadId == thread && it.unread })

        store.markRead(thread)

        val row = store.messages(thread, page = 1).single()
        assertEquals(id, row.id)
        assertTrue(row.read)
        assertTrue(store.threads(ThreadFilter.ALL, null).none { it.threadId == thread && it.unread })
    }

    @Test
    fun markAllReadClearsEveryUnreadThread() = runBlocking {
        val first = store.ensureThread(contactAddress).also { threadIds += it }
        val second = store.ensureThread(unknownAddress).also { threadIds += it }
        insert(contactAddress, "$marker first", 1_000, threadId = first)
        insert(unknownAddress, "$marker second", 2_000, threadId = second)

        store.markAllRead()

        val threads = store.threads(ThreadFilter.ALL, null).associateBy { it.threadId }
        assertFalse(threads.getValue(first).unread)
        assertFalse(threads.getValue(second).unread)
        assertTrue(store.messages(first, page = 1).all { it.read })
        assertTrue(store.messages(second, page = 1).all { it.read })
    }

    @Test
    fun markingUnreadMarksOnlyTheNewestInboundRowAndTheThread() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        val older = insert(contactAddress, "$marker older", 1_000, threadId = thread)
        val newer = insert(contactAddress, "$marker newer", 2_000, threadId = thread)
        val sent = insert(
            contactAddress,
            "$marker sent later",
            3_000,
            type = Telephony.Sms.MESSAGE_TYPE_SENT,
            threadId = thread,
        )
        store.markRead(thread)

        store.markUnread(thread)

        val byId = store.messages(thread, page = 1).associateBy { it.id }
        assertFalse(byId.getValue(newer).read)
        assertTrue(byId.getValue(older).read)
        assertTrue(byId.getValue(sent).read)
        assertTrue(
            store.threads(ThreadFilter.ALL, null).any { it.threadId == thread && it.unread },
        )
    }

    @Test
    fun markingUnreadWithoutInboundRowsWritesNothing() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        val sent = insert(
            contactAddress,
            "$marker only sent",
            1_000,
            type = Telephony.Sms.MESSAGE_TYPE_SENT,
            threadId = thread,
        )
        store.markRead(thread)

        store.markUnread(thread)

        val row = store.messages(thread, page = 1).single()
        assertEquals(sent, row.id)
        assertTrue(row.read)
        assertTrue(
            store.threads(ThreadFilter.ALL, null).none { it.threadId == thread && it.unread },
        )
    }

    @Test
    fun searchMatchesTheBodyAndTheNumber() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        insert(contactAddress, "$marker searchable body", 1_000, threadId = thread)

        assertTrue(store.threads(ThreadFilter.ALL, "searchable").any { it.threadId == thread })
        assertTrue(
            store.threads(ThreadFilter.ALL, contactAddress.takeLast(10))
                .any { it.threadId == thread },
        )
        assertTrue(store.threads(ThreadFilter.ALL, "nothing-matches-$marker").isEmpty())
    }

    @Test
    fun filtersSeparateContactsServicesUnknownAndBlocked() = runBlocking {
        val contactThread = store.ensureThread(contactAddress).also { threadIds += it }
        val unknownThread = store.ensureThread(unknownAddress).also { threadIds += it }
        val serviceThread = store.ensureThread(serviceAddress).also { threadIds += it }
        insert(contactAddress, "$marker contact", 3_000, threadId = contactThread)
        insert(unknownAddress, "$marker stranger", 2_000, threadId = unknownThread)
        insert(serviceAddress, "$marker service", 1_000, threadId = serviceThread)

        val all = store.threads(ThreadFilter.ALL, marker)
        assertEquals(
            setOf(contactThread, unknownThread, serviceThread),
            all.map { it.threadId }.toSet(),
        )

        val contactThreads = store.threads(ThreadFilter.CONTACTS, marker)
        assertEquals(
            setOf(contactThread, serviceThread),
            contactThreads.map { it.threadId }.toSet(),
        )

        val unknown = store.threads(ThreadFilter.UNKNOWN, marker)
        assertEquals(listOf(unknownThread), unknown.map { it.threadId })

        val blockedStore = ProviderMessagingStore(context, contacts) { address ->
            PhoneNumbers.normalize(address) == PhoneNumbers.normalize(contactAddress)
        }
        val blocked = blockedStore.threads(ThreadFilter.BLOCKED, marker)
        assertEquals(listOf(contactThread), blocked.map { it.threadId })
        assertTrue(blockedStore.threads(ThreadFilter.ALL, marker).none { it.threadId == contactThread })
    }

    @Test
    fun contactMessagesKeepOnlyInboundRowsFromSavedContacts() = runBlocking {
        val contactThread = store.ensureThread(contactAddress).also { threadIds += it }
        val unknownThread = store.ensureThread(unknownAddress).also { threadIds += it }
        insert(contactAddress, "$marker inbound", 3_000, threadId = contactThread)
        insert(
            contactAddress,
            "$marker outbound",
            2_000,
            type = Telephony.Sms.MESSAGE_TYPE_SENT,
            threadId = contactThread,
        )
        insert(unknownAddress, "$marker stranger inbound", 1_000, threadId = unknownThread)

        val feed = store.contactMessages(100)

        assertTrue(feed.any { it.id > 0 && it.body == "$marker inbound" })
        assertTrue(feed.none { it.body == "$marker outbound" })
        assertTrue(feed.none { it.body == "$marker stranger inbound" })
    }

    @Test
    fun deletesOneMessageAndThenTheThread() = runBlocking {
        val thread = store.ensureThread(contactAddress).also { threadIds += it }
        assertEquals(thread, store.threadIdFor(contactAddress))
        val first = insert(contactAddress, "$marker first", 1_000, threadId = thread)
        insert(contactAddress, "$marker second", 2_000, threadId = thread)

        store.deleteMessage(first)
        assertEquals(
            listOf("$marker second"),
            store.messages(thread, page = 1).map { it.body },
        )

        store.deleteThread(thread)
        threadIds.remove(thread)
        assertNull(store.threadIdFor(contactAddress))
    }
}
