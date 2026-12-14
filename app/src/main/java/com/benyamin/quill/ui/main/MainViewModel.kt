package com.benyamin.quill.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.benyamin.quill.data.QuillRepository
import com.benyamin.quill.data.model.BalanceEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(private val repository: QuillRepository) : ViewModel() {
    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private val _tick = MutableStateFlow(System.currentTimeMillis())
    val tick: StateFlow<Long> = _tick.asStateFlow()

    private val _history = MutableStateFlow<List<BalanceEvent>>(emptyList())
    val history: StateFlow<List<BalanceEvent>> = _history.asStateFlow()

    init {
        viewModelScope.launch { repository.revision.collect { load() } }
        viewModelScope.launch {
            while (isActive) {
                delay(60_000)
                _tick.value = System.currentTimeMillis()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun openHistory(bankId: String) {
        viewModelScope.launch {
            _history.value = withContext(Dispatchers.IO) { repository.history(bankId) }
        }
    }

    private suspend fun load() {
        withContext(Dispatchers.IO) {
            val balances = repository.balances().map {
                BalanceUi(it.bankId, it.bankLabel, it.balanceRial, it.occurredAt)
            }
            val messages = repository.messages().map {
                MessageUi(
                    id = it.id,
                    name = it.name,
                    initial = it.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    body = it.body,
                    occurredAt = it.occurredAt,
                )
            }
            val code = repository.latestCode()?.let {
                CodeUi(it.code, it.bankLabel, it.merchant, it.amountRial, it.occurredAt)
            }
            _state.value = MainUiState(
                balances = balances,
                messages = messages,
                messageCount = repository.messageCount(),
                code = code,
                loading = false,
            )
        }
    }

    class Factory(private val repository: QuillRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(repository) as T
    }
}
