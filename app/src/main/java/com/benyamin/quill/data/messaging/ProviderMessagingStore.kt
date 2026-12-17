package com.benyamin.quill.data.messaging

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.Telephony
import com.benyamin.quill.data.contacts.ContactLookup
import com.benyamin.quill.data.contacts.PhoneNumbers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads and writes the system Telephony provider: the single source of truth
 * for threads, messages, timestamps and unread.
 */
class ProviderMessagingStore(
    private val context: Context,
    private val contacts: ContactLookup,
    private val blocked: BlockedLookup = BlockedLookup { false },
) : MessagingStore {
    private val resolver: ContentResolver = context.contentResolver

    override suspend fun threads(
        filter: ThreadFilter,
        query: String?,
    ): List<ThreadSummary> = withContext(Dispatchers.IO) {
        try {
            val needle = query.orEmpty().trim()
            val snippetIds = if (needle.isEmpty()) emptySet() else snippetMatchedIds(needle)
            readThreads().mapNotNull { row ->
                val address = row.address
                if (address.isBlank()) return@mapNotNull null
                val name = contacts.nameFor(address)
                ThreadSummary(
                    threadId = row.id,
                    address = address,
                    displayName = name,
                    snippet = row.snippet,
                    date = row.date,
                    unread = row.read == 0,
                    blocked = blocked.isBlocked(address),
                    kind = ThreadClassifier.kindOf(
                        address = address,
                        contactName = name,
                        isService = address.any { it.isLetter() },
                    ),
                )
            }.filter { summary ->
                filter.accepts(summary) &&
                    (needle.isEmpty() ||
                        summary.threadId in snippetIds ||
                        summary.matches(needle))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun messages(
        threadId: Long,
        page: Int,
        pageSize: Int,
    ): List<MessageRow> = withContext(Dispatchers.IO) {
        try {
            val limit = page.coerceAtLeast(1) * pageSize
            val args = Bundle().apply {
                putString(
                    ContentResolver.QUERY_ARG_SQL_SELECTION,
                    "${Telephony.Sms.THREAD_ID} = ?",
                )
                putStringArray(
                    ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                    arrayOf(threadId.toString()),
                )
                putString(
                    ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                    "${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC",
                )
                putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            }
            resolver.query(Telephony.Sms.CONTENT_URI, SMS_COLUMNS, args, null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext() && size < limit) {
                        add(
                            MessageRow(
                                id = cursor.getLong(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms._ID),
                                ),
                                threadId = cursor.getLong(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID),
                                ),
                                address = cursor.getString(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS),
                                ).orEmpty(),
                                body = cursor.getString(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.BODY),
                                ).orEmpty(),
                                date = cursor.getLong(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.DATE),
                                ),
                                type = cursor.getInt(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE),
                                ),
                                read = cursor.getInt(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.READ),
                                ) != 0,
                                status = cursor.getInt(
                                    cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS),
                                ),
                            ),
                        )
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    override suspend fun markRead(threadId: Long) = withContext(Dispatchers.IO) {
        try {
            resolver.update(
                Telephony.Sms.CONTENT_URI,
                ContentValues().apply { put(Telephony.Sms.READ, 1) },
                "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                arrayOf(threadId.toString()),
            )
            resolver.update(
                ContentUris.withAppendedId(Telephony.Threads.CONTENT_URI, threadId),
                ContentValues().apply { put(Telephony.Threads.READ, 1) },
                null,
                null,
            )
        } catch (_: SecurityException) {
            Unit
        }
        Unit
    }

    override suspend fun markAllRead() = withContext(Dispatchers.IO) {
        try {
            val read = ContentValues().apply { put(Telephony.Sms.READ, 1) }
            resolver.update(
                Telephony.Sms.CONTENT_URI,
                read,
                "${Telephony.Sms.READ} = 0",
                null,
            )
            resolver.update(
                Telephony.Mms.CONTENT_URI,
                read,
                "${Telephony.Mms.READ} = 0",
                null,
            )
        } catch (_: SecurityException) {
            Unit
        }
        Unit
    }

    override suspend fun markUnread(threadId: Long) = withContext(Dispatchers.IO) {
        try {
            val args = Bundle().apply {
                putString(
                    ContentResolver.QUERY_ARG_SQL_SELECTION,
                    "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.TYPE} = ?",
                )
                putStringArray(
                    ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                    arrayOf(
                        threadId.toString(),
                        Telephony.Sms.MESSAGE_TYPE_INBOX.toString(),
                    ),
                )
                putString(
                    ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                    "${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC",
                )
                putInt(ContentResolver.QUERY_ARG_LIMIT, 1)
            }
            val newestId = resolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms._ID),
                args,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            } ?: return@withContext
            // The provider's SMS read trigger flips the thread row to unread.
            // Updating Telephony.Threads.CONTENT_URI would target the
            // conversation-messages URI and clear READ on every row in the thread.
            resolver.update(
                ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, newestId),
                ContentValues().apply { put(Telephony.Sms.READ, 0) },
                null,
                null,
            )
        } catch (_: SecurityException) {
            Unit
        }
        Unit
    }

    override suspend fun unreadCount(): Int = withContext(Dispatchers.IO) {
        try {
            resolver.query(
                SIMPLE_THREADS,
                arrayOf(Telephony.Threads._ID),
                "${Telephony.Threads.MESSAGE_COUNT} > 0 AND ${Telephony.Threads.READ} = 0",
                null,
                null,
            )?.use { it.count } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    override suspend fun deleteThread(threadId: Long) = withContext(Dispatchers.IO) {
        try {
            resolver.delete(
                ContentUris.withAppendedId(Telephony.Threads.CONTENT_URI, threadId),
                null,
                null,
            )
        } catch (_: SecurityException) {
            Unit
        }
        Unit
    }

    override suspend fun deleteMessage(messageId: Long) = withContext(Dispatchers.IO) {
        try {
            resolver.delete(
                ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId),
                null,
                null,
            )
        } catch (_: SecurityException) {
            Unit
        }
        Unit
    }

    override suspend fun threadIdFor(address: String): Long? = withContext(Dispatchers.IO) {
        try {
            val key = PhoneNumbers.normalize(address)
            val canonicalId = canonicalAddresses().entries
                .firstOrNull { (_, value) -> PhoneNumbers.normalize(value) == key }
                ?.key ?: return@withContext null
            resolver.query(
                SIMPLE_THREADS,
                arrayOf(Telephony.Threads._ID),
                "${Telephony.Threads.RECIPIENT_IDS} = ?",
                arrayOf(canonicalId.toString()),
                "${Telephony.Threads.DATE} DESC",
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        } catch (_: SecurityException) {
            null
        }
    }

    override suspend fun ensureThread(address: String): Long = withContext(Dispatchers.IO) {
        Telephony.Threads.getOrCreateThreadId(context, address)
    }

    override suspend fun contactMessages(limit: Int): List<ContactMessageRow> =
        withContext(Dispatchers.IO) {
            try {
                val threadIds = threads(ThreadFilter.CONTACTS, null)
                    .filter { it.kind == ThreadKind.CONTACT }
                    .map { it.threadId }
                if (threadIds.isEmpty()) return@withContext emptyList()
                val capped = limit.coerceIn(1, 100)
                val args = Bundle().apply {
                    putString(
                        ContentResolver.QUERY_ARG_SQL_SELECTION,
                        "${Telephony.Sms.THREAD_ID} IN (" +
                            threadIds.joinToString(",") { "?" } + ") AND " +
                            "${Telephony.Sms.TYPE} = ?",
                    )
                    putStringArray(
                        ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                        (threadIds.map { it.toString() } +
                            Telephony.Sms.MESSAGE_TYPE_INBOX.toString()).toTypedArray(),
                    )
                    putString(
                        ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                        "${Telephony.Sms.DATE} DESC, ${Telephony.Sms._ID} DESC",
                    )
                    putInt(ContentResolver.QUERY_ARG_LIMIT, capped)
                }
                resolver.query(
                    Telephony.Sms.CONTENT_URI,
                    CONTACT_MESSAGE_COLUMNS,
                    args,
                    null,
                )?.use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            val address = cursor.getString(
                                cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS),
                            ).orEmpty()
                            if (address.isBlank() || blocked.isBlocked(address)) continue
                            val name = contacts.nameFor(address)?.takeIf { it.isNotBlank() }
                                ?: continue
                            add(
                                ContactMessageRow(
                                    id = cursor.getLong(
                                        cursor.getColumnIndexOrThrow(Telephony.Sms._ID),
                                    ),
                                    address = address,
                                    name = name,
                                    body = cursor.getString(
                                        cursor.getColumnIndexOrThrow(Telephony.Sms.BODY),
                                    ).orEmpty(),
                                    date = cursor.getLong(
                                        cursor.getColumnIndexOrThrow(Telephony.Sms.DATE),
                                    ),
                                ),
                            )
                        }
                    }
                }.orEmpty()
            } catch (_: SecurityException) {
                emptyList()
            }
        }

    private fun readThreads(): List<RawThread> {
        val addresses = canonicalAddresses()
        return resolver.query(
            SIMPLE_THREADS,
            THREAD_COLUMNS,
            "${Telephony.Threads.MESSAGE_COUNT} > 0",
            null,
            "${Telephony.Threads.DATE} DESC",
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val recipientIds = cursor.getString(
                        cursor.getColumnIndexOrThrow(Telephony.Threads.RECIPIENT_IDS),
                    ).orEmpty()
                    val address = recipientIds
                        .split(' ')
                        .mapNotNull { addresses[it.toLongOrNull()] }
                        .joinToString(", ")
                    add(
                        RawThread(
                            id = cursor.getLong(
                                cursor.getColumnIndexOrThrow(Telephony.Threads._ID),
                            ),
                            address = address,
                            snippet = cursor.getString(
                                cursor.getColumnIndexOrThrow(Telephony.Threads.SNIPPET),
                            ).orEmpty(),
                            date = cursor.getLong(
                                cursor.getColumnIndexOrThrow(Telephony.Threads.DATE),
                            ),
                            read = cursor.getInt(
                                cursor.getColumnIndexOrThrow(Telephony.Threads.READ),
                            ),
                        ),
                    )
                }
            }
        }.orEmpty()
    }

    private fun snippetMatchedIds(needle: String): Set<Long> {
        val escaped = needle
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return resolver.query(
            SIMPLE_THREADS,
            arrayOf(Telephony.Threads._ID),
            "${Telephony.Threads.MESSAGE_COUNT} > 0 AND " +
                "${Telephony.Threads.SNIPPET} LIKE ? ESCAPE '\\'",
            arrayOf("%$escaped%"),
            null,
        )?.use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(cursor.getLong(0))
            }
        }.orEmpty()
    }

    private fun canonicalAddresses(): Map<Long, String> =
        resolver.query(
            CANONICAL_ADDRESSES,
            arrayOf("_id", "address"),
            null,
            null,
            null,
        )?.use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    val address = cursor.getString(1)
                    if (!address.isNullOrBlank()) put(cursor.getLong(0), address)
                }
            }
        }.orEmpty()

    private fun ThreadFilter.accepts(summary: ThreadSummary): Boolean = when (this) {
        ThreadFilter.ALL -> !summary.blocked
        ThreadFilter.CONTACTS -> !summary.blocked && summary.kind != ThreadKind.UNKNOWN
        ThreadFilter.UNKNOWN -> !summary.blocked && summary.kind == ThreadKind.UNKNOWN
        ThreadFilter.BLOCKED -> summary.blocked
    }

    private fun ThreadSummary.matches(needle: String): Boolean =
        snippet.contains(needle, ignoreCase = true) ||
            displayName?.contains(needle, ignoreCase = true) == true ||
            address.contains(needle, ignoreCase = true)

    private data class RawThread(
        val id: Long,
        val address: String,
        val snippet: String,
        val date: Long,
        val read: Int,
    )

    private companion object {
        val CANONICAL_ADDRESSES: Uri = Uri.parse("content://mms-sms/canonical-addresses")

        /**
         * The default conversations view unions SMS and MMS and cannot project
         * thread-only columns such as recipient_ids, snippet or message_count.
         * `simple=true` reads the threads table directly.
         */
        val SIMPLE_THREADS: Uri = Telephony.Threads.CONTENT_URI.buildUpon()
            .appendQueryParameter("simple", "true")
            .build()

        val THREAD_COLUMNS = arrayOf(
            Telephony.Threads._ID,
            Telephony.Threads.RECIPIENT_IDS,
            Telephony.Threads.SNIPPET,
            Telephony.Threads.DATE,
            Telephony.Threads.READ,
        )

        val SMS_COLUMNS = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
            Telephony.Sms.STATUS,
        )

        val CONTACT_MESSAGE_COLUMNS = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
    }
}
