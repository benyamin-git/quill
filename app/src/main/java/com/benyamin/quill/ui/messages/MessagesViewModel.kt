package com.benyamin.quill.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.benyamin.quill.data.QuillRepository
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.messaging.ThreadKind
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.data.store.BlockedSenderStore
import com.benyamin.quill.data.store.ThreadSimStore
import com.benyamin.quill.notify.Notifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(FlowPreview::class)
class MessagesViewModel(
    private val store: MessagingStore,
    private val blockedSenders: BlockedSenderStore,
    private val threadSims: ThreadSimStore,
    private val notifier: Notifier,
    private val repository: QuillRepository,
    initialFilter: ThreadFilter = ThreadFilter.ALL,
) : ViewModel() {
    private val _state = MutableStateFlow(MessagesUiState(filter = initialFilter))
    val state: StateFlow<MessagesUiState> = _state.asStateFlow()

    private val filter = MutableStateFlow(initialFilter)
    private val query = MutableStateFlow("")
    private val refreshKey = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(
                filter,
                query.debounce(SEARCH_DEBOUNCE_MS).onStart { emit("") },
                refreshKey,
            ) { filter, query, refresh -> Triple(filter, query, refresh) }
                .distinctUntilChanged()
                .collectLatest { (activeFilter, activeQuery, _) ->
                    load(activeFilter, activeQuery.trim())
                }
        }
    }

    fun setFilter(value: ThreadFilter) {
        if (filter.value == value) return
        filter.value = value
        _state.update { it.copy(filter = value) }
    }

    fun startSearch() {
        _state.update { it.copy(searching = true) }
    }

    fun setQuery(value: String) {
        if (query.value == value) return
        query.value = value
        _state.update { it.copy(query = value) }
    }

    fun closeSearch() {
        query.value = ""
        _state.update { it.copy(query = "", searching = false) }
        refreshKey.update { it + 1 }
    }

    fun refresh() {
        refreshKey.update { it + 1 }
    }

    fun block(thread: ThreadSummary) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                blockedSenders.block(thread.address, thread.displayName)
                notifier.cancelMessage(thread.address)
            }
            repository.bump()
            refresh()
        }
    }

    fun unblock(thread: ThreadSummary) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { blockedSenders.unblock(thread.address) }
            repository.bump()
            refresh()
        }
    }

    fun deleteThread(thread: ThreadSummary) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                store.deleteThread(thread.threadId)
                threadSims.forget(thread.threadId)
                notifier.cancelMessage(thread.address)
            }
            repository.bump()
            refresh()
        }
    }

    fun enterSelection(threadId: Long? = null) {
        _state.update {
            it.copy(
                selecting = true,
                selected = if (threadId == null) emptySet() else setOf(threadId),
            )
        }
    }

    fun toggleSelection(threadId: Long) {
        _state.update { current ->
            val next = if (threadId in current.selected) {
                current.selected - threadId
            } else {
                current.selected + threadId
            }
            current.copy(selected = next)
        }
    }

    fun selectAllVisible() {
        _state.update { current ->
            val visible = current.threads.map { it.threadId }.toSet()
            val allSelected = visible.isNotEmpty() && current.selected.containsAll(visible)
            current.copy(selected = if (allSelected) emptySet() else visible)
        }
    }

    fun exitSelection() {
        _state.update { it.copy(selecting = false, selected = emptySet()) }
    }

    fun markSelectedRead() {
        val ids = _state.value.selected
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ids.forEach { store.markRead(it) }
            }
            repository.bump()
            exitSelection()
            refresh()
        }
    }

    fun markSelectedUnread() {
        val ids = _state.value.selected
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ids.forEach { store.markUnread(it) }
            }
            repository.bump()
            exitSelection()
            refresh()
        }
    }

    fun blockSelected() {
        val selected = _state.value.selected
        val targets = _state.value.threads.filter {
            it.threadId in selected && it.kind == ThreadKind.UNKNOWN && !it.blocked
        }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                targets.forEach { thread ->
                    blockedSenders.block(thread.address, thread.displayName)
                    notifier.cancelMessage(thread.address)
                }
            }
            repository.bump()
            exitSelection()
            refresh()
        }
    }

    fun deleteSelected() {
        val selected = _state.value.selected
        if (selected.isEmpty()) return
        val targets = _state.value.threads.filter { it.threadId in selected }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                targets.forEach { thread ->
                    store.deleteThread(thread.threadId)
                    threadSims.forget(thread.threadId)
                    notifier.cancelMessage(thread.address)
                }
            }
            repository.bump()
            exitSelection()
            refresh()
        }
    }

    fun markAllRead() {
        val ids = _state.value.threads.map { it.threadId }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ids.forEach { store.markRead(it) }
            }
            repository.bump()
            exitSelection()
            refresh()
        }
    }

    private suspend fun load(filter: ThreadFilter, query: String) {
        val (threads, counts) = withContext(Dispatchers.IO) {
            val all = store.threads(ThreadFilter.ALL, null)
            val blocked = store.threads(ThreadFilter.BLOCKED, null)
            val visible = when {
                query.isEmpty() && filter == ThreadFilter.ALL -> all
                query.isEmpty() && filter == ThreadFilter.BLOCKED -> blocked
                else -> store.threads(filter, query.ifEmpty { null })
            }
            val counts = mapOf(
                ThreadFilter.ALL to all.size,
                ThreadFilter.CONTACTS to all.count { it.kind != ThreadKind.UNKNOWN },
                ThreadFilter.UNKNOWN to all.count { it.kind == ThreadKind.UNKNOWN },
                ThreadFilter.BLOCKED to blocked.size,
            )
            visible to counts
        }
        _state.update {
            val visibleIds = threads.mapTo(HashSet()) { thread -> thread.threadId }
            it.copy(
                threads = threads,
                counts = counts,
                loading = false,
                selected = it.selected.filterTo(HashSet()) { id -> id in visibleIds },
            )
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
    }

    class Factory(
        private val store: MessagingStore,
        private val blockedSenders: BlockedSenderStore,
        private val threadSims: ThreadSimStore,
        private val notifier: Notifier,
        private val repository: QuillRepository,
        private val initialFilter: ThreadFilter = ThreadFilter.ALL,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MessagesViewModel(
                store,
                blockedSenders,
                threadSims,
                notifier,
                repository,
                initialFilter,
            ) as T
    }
}
