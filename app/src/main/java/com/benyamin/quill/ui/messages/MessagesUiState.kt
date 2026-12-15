package com.benyamin.quill.ui.messages

import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.messaging.ThreadSummary

data class MessagesUiState(
    val filter: ThreadFilter = ThreadFilter.ALL,
    val query: String = "",
    val threads: List<ThreadSummary> = emptyList(),
    val counts: Map<ThreadFilter, Int> = emptyMap(),
    val searching: Boolean = false,
    val loading: Boolean = true,
    val selecting: Boolean = false,
    val selected: Set<Long> = emptySet(),
)

sealed interface MessagesEvent {
    data object RequestRole : MessagesEvent
    data class OpenThread(val threadId: Long) : MessagesEvent
    data object NewMessage : MessagesEvent
    data object ClearSearch : MessagesEvent
}
