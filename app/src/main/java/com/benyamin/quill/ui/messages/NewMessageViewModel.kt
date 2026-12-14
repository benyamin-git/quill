package com.benyamin.quill.ui.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.benyamin.quill.data.contacts.ContactDirectory
import com.benyamin.quill.data.contacts.ContactSuggestion
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.sms.SendFailure
import com.benyamin.quill.sms.SmsRole
import com.benyamin.quill.sms.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NewMessageUiState(
    val to: String = "",
    val selected: ContactSuggestion? = null,
    val body: String = "",
    val suggestions: List<ContactSuggestion> = emptyList(),
    val contactsAvailable: Boolean = true,
    val readOnly: Boolean = true,
    val sending: Boolean = false,
    val error: String? = null,
    val loading: Boolean = true,
)

class NewMessageViewModel(
    initialAddress: String,
    initialBody: String,
    private val contacts: ContactDirectory,
    private val messaging: MessagingStore,
    private val sender: SmsSender,
    private val role: SmsRole,
) : ViewModel() {
    private val _state = MutableStateFlow(
        NewMessageUiState(
            to = initialAddress,
            body = initialBody,
            readOnly = !role.isHeld(),
        ),
    )
    val state: StateFlow<NewMessageUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val available = contacts.hasAccess()
            val suggestions = withContext(Dispatchers.IO) {
                if (available) contacts.suggestions() else emptyList()
            }
            _state.update {
                it.copy(
                    suggestions = suggestions,
                    contactsAvailable = available,
                    readOnly = !role.isHeld(),
                    loading = false,
                )
            }
        }
    }

    fun setTo(value: String) {
        _state.update { it.copy(to = value, selected = null, error = null) }
    }

    fun pick(suggestion: ContactSuggestion) {
        _state.update {
            it.copy(
                to = suggestion.number,
                selected = suggestion,
                body = it.body,
                error = null,
            )
        }
    }

    fun clearRecipient() {
        _state.update { it.copy(to = "", selected = null, error = null) }
    }

    fun setBody(value: String) {
        _state.update { it.copy(body = value, error = null) }
    }

    fun send(onSent: (Long) -> Unit, onNeedsRole: () -> Unit) {
        val snapshot = _state.value
        if (snapshot.sending || snapshot.to.isBlank() || snapshot.body.isBlank()) return
        if (snapshot.readOnly || !role.isHeld()) {
            onNeedsRole()
            return
        }
        val address = snapshot.to.trim()
        val body = snapshot.body.trim()
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            try {
                val threadId = withContext(Dispatchers.IO) {
                    messaging.threadIdFor(address) ?: messaging.ensureThread(address)
                }
                val result = sender.send(address, body, threadId)
                val failure = result.exceptionOrNull()
                if (result.isSuccess) {
                    _state.update { it.copy(sending = false, body = "") }
                    onSent(threadId)
                } else {
                    _state.update {
                        it.copy(
                            sending = false,
                            readOnly = it.readOnly || failure is SendFailure.NoRole,
                            error = messageFor(failure),
                        )
                    }
                    if (failure is SendFailure.NoRole) onNeedsRole()
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(sending = false, error = "Could not send the message.")
                }
            }
        }
    }

    private fun messageFor(failure: Throwable?): String = when (failure) {
        SendFailure.Blocked -> "This sender is blocked. Unblock them from the thread."
        SendFailure.NoRole -> "Make Quill your default messaging app to send messages."
        SendFailure.NoAddress -> "Add a recipient."
        SendFailure.Blank -> "Write a message."
        else -> "Could not send the message."
    }

    class Factory(
        private val initialAddress: String,
        private val initialBody: String,
        private val contacts: ContactDirectory,
        private val messaging: MessagingStore,
        private val sender: SmsSender,
        private val role: SmsRole,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NewMessageViewModel(
                initialAddress,
                initialBody,
                contacts,
                messaging,
                sender,
                role,
            ) as T
    }
}
