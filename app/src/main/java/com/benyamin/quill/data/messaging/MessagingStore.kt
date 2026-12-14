package com.benyamin.quill.data.messaging

interface MessagingStore {
    suspend fun threads(filter: ThreadFilter, query: String?): List<ThreadSummary>
    suspend fun messages(threadId: Long, page: Int, pageSize: Int = 200): List<MessageRow>
    suspend fun markRead(threadId: Long)
    suspend fun unreadCount(): Int
    suspend fun deleteThread(threadId: Long)
    suspend fun deleteMessage(messageId: Long)
    suspend fun threadIdFor(address: String): Long?
    suspend fun ensureThread(address: String): Long
}

fun interface BlockedLookup {
    suspend fun isBlocked(address: String): Boolean
}
