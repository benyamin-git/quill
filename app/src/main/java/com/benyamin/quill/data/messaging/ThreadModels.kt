package com.benyamin.quill.data.messaging

enum class ThreadFilter { ALL, CONTACTS, UNKNOWN, BLOCKED }

enum class ThreadKind { CONTACT, SERVICE, UNKNOWN }

data class ThreadSummary(
    val threadId: Long,
    val address: String,
    val displayName: String?,
    val snippet: String,
    val date: Long,
    val unread: Boolean,
    val blocked: Boolean,
    val kind: ThreadKind,
)

data class MessageRow(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
    val read: Boolean,
    val status: Int,
)

/** One saved-contact inbox row for the Home feed, newest first. */
data class ContactMessageRow(
    val id: Long,
    val address: String,
    val name: String,
    val body: String,
    val date: Long,
)
