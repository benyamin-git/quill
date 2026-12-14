package com.benyamin.quill.ui.settings

import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.benyamin.quill.data.QuillRepository
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.data.prefs.SettingsStore
import com.benyamin.quill.permissions.PermissionMonitor
import com.benyamin.quill.permissions.PermissionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val senders: List<Sender> = emptyList(),
    val status: PermissionStatus = PermissionStatus(
        defaultSms = false,
        sms = false,
        notifications = false,
        contacts = false,
        battery = false,
    ),
    val codeNotifications: Boolean = true,
    val balanceNotifications: Boolean = true,
    val messageNotifications: Boolean = true,
    val notifyUnknown: Boolean = false,
    val unknownCount: Int = 0,
    val blockedCount: Int = 0,
)

class SettingsViewModel(
    private val repository: QuillRepository,
    private val settings: SettingsStore,
    private val permissions: PermissionMonitor,
    private val messaging: MessagingStore,
) : ViewModel() {
    private val _state = MutableStateFlow(
        SettingsUiState(status = permissions.status()),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repository.revision.collect { load() } }
        viewModelScope.launch {
            settings.codeNotifications.collect { enabled ->
                _state.update { it.copy(codeNotifications = enabled) }
            }
        }
        viewModelScope.launch {
            settings.balanceNotifications.collect { enabled ->
                _state.update { it.copy(balanceNotifications = enabled) }
            }
        }
        viewModelScope.launch {
            settings.messageNotifications.collect { enabled ->
                _state.update { it.copy(messageNotifications = enabled) }
            }
        }
        viewModelScope.launch {
            settings.notifyUnknown.collect { enabled ->
                _state.update { it.copy(notifyUnknown = enabled) }
            }
        }
    }

    fun refreshStatus() {
        _state.update { it.copy(status = permissions.status()) }
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    suspend fun addSender(label: String, address: String): Boolean = try {
        repository.addSender(label, address)
        true
    } catch (_: SQLiteConstraintException) {
        false
    }

    fun removeSender(id: Long) {
        viewModelScope.launch { repository.removeSender(id) }
    }

    fun setCodeNotifications(enabled: Boolean) {
        viewModelScope.launch { settings.setCodeNotifications(enabled) }
    }

    fun setBalanceNotifications(enabled: Boolean) {
        viewModelScope.launch { settings.setBalanceNotifications(enabled) }
    }

    fun setMessageNotifications(enabled: Boolean) {
        viewModelScope.launch { settings.setMessageNotifications(enabled) }
    }

    fun setUnknownNotifications(enabled: Boolean) {
        viewModelScope.launch { settings.setNotifyUnknown(enabled) }
    }

    private suspend fun load() = withContext(Dispatchers.IO) {
        val senders = repository.senders()
        val unknownCount = messaging.threads(ThreadFilter.UNKNOWN, null).size
        val blockedCount = repository.blockedCount()
        _state.update {
            it.copy(
                senders = senders,
                unknownCount = unknownCount,
                blockedCount = blockedCount,
            )
        }
    }

    class Factory(
        private val repository: QuillRepository,
        private val settings: SettingsStore,
        private val permissions: PermissionMonitor,
        private val messaging: MessagingStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(repository, settings, permissions, messaging) as T
    }
}
