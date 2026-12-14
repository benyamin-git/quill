package com.benyamin.quill.ui.messages

import android.content.Context
import android.provider.Telephony
import android.telephony.SubscriptionManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.benyamin.quill.data.QuillRepository
import com.benyamin.quill.data.contacts.ContactLookup
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.data.messaging.MessagingStore
import com.benyamin.quill.data.store.BlockedSenderStore
import com.benyamin.quill.data.store.ThreadSimStore
import com.benyamin.quill.notify.Notifier
import com.benyamin.quill.sms.SendFailure
import com.benyamin.quill.sms.SmsRole
import com.benyamin.quill.sms.SmsSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SimChoice(val subId: Int, val label: String)

data class ConversationUiState(
    val threadId: Long = 0,
    val address: String = "",
    val title: String = "",
    val messages: List<MessageRow> = emptyList(),
    val page: Int = 1,
    val canLoadEarlier: Boolean = false,
    val draft: String = "",
    val readOnly: Boolean = false,
    val blocked: Boolean = false,
    val isContact: Boolean = false,
    val subs: List<SimChoice> = emptyList(),
    val selectedSubId: Int? = null,
    val loading: Boolean = true,
    val sending: Boolean = false,
)

class ConversationViewModel(
    private val threadId: Long,
    initialAddress: String,
    initialDraft: String,
    private val context: Context,
    private val messaging: MessagingStore,
    private val contacts: ContactLookup,
    private val blockedSenders: BlockedSenderStore,
    private val threadSims: ThreadSimStore,
    private val repository: QuillRepository,
    private val sender: SmsSender,
    private val role: SmsRole,
    private val notifier: Notifier,
    private val appScope: CoroutineScope,
) : ViewModel() {
    private val _state = MutableStateFlow(
        ConversationUiState(
            threadId = threadId,
            address = initialAddress,
            title = initialAddress,
            draft = initialDraft,
        ),
    )
    val state: StateFlow<ConversationUiState> = _state.asStateFlow()

    private var loadingEarlier = false

    init {
        viewModelScope.launch {
            repository.revision.drop(1).collect { load() }
        }
        viewModelScope.launch { load() }
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun loadEarlier() {
        val snapshot = _state.value
        if (loadingEarlier || !snapshot.canLoadEarlier) return
        loadingEarlier = true
        viewModelScope.launch {
            try {
                val next = snapshot.page + 1
                val rows = withContext(Dispatchers.IO) { messaging.messages(threadId, next) }
                _state.update {
                    it.copy(
                        messages = rows,
                        page = next,
                        canLoadEarlier = rows.size >= next * PAGE_SIZE,
                    )
                }
            } finally {
                loadingEarlier = false
            }
        }
    }

    fun setDraft(value: String) {
        _state.update { it.copy(draft = value) }
    }

    fun send() {
        val snapshot = _state.value
        if (snapshot.sending || snapshot.draft.isBlank() || snapshot.readOnly ||
            snapshot.blocked || snapshot.address.isBlank()
        ) {
            return
        }
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val result = sender.send(snapshot.address, snapshot.draft, threadId)
            val failure = result.exceptionOrNull()
            _state.update {
                it.copy(
                    draft = if (result.isSuccess) "" else it.draft,
                    sending = false,
                    readOnly = it.readOnly || failure is SendFailure.NoRole,
                    blocked = it.blocked || failure is SendFailure.Blocked,
                )
            }
            if (result.isSuccess) load()
        }
    }

    fun retry(message: MessageRow) {
        val snapshot = _state.value
        if (snapshot.sending || snapshot.readOnly || snapshot.blocked) return
        _state.update { it.copy(sending = true) }
        viewModelScope.launch {
            val result = sender.retry(message.id, message.address, message.body, threadId)
            val failure = result.exceptionOrNull()
            _state.update {
                it.copy(
                    sending = false,
                    readOnly = it.readOnly || failure is SendFailure.NoRole,
                    blocked = it.blocked || failure is SendFailure.Blocked,
                )
            }
            if (result.isSuccess) load()
        }
    }

    fun selectSub(subId: Int) {
        viewModelScope.launch {
            threadSims.remember(threadId, subId)
            _state.update { it.copy(selectedSubId = subId) }
        }
    }

    fun deleteMessage(message: MessageRow) {
        viewModelScope.launch {
            sender.delete(message.id)
            repository.bump()
        }
    }

    fun block() {
        val snapshot = _state.value
        if (snapshot.address.isBlank()) return
        _state.update { it.copy(blocked = true) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                blockedSenders.block(
                    snapshot.address,
                    snapshot.title.takeIf { it != snapshot.address },
                )
                notifier.cancelMessage(snapshot.address)
            }
            repository.bump()
        }
    }

    fun unblock() {
        val address = _state.value.address
        if (address.isBlank()) return
        _state.update { it.copy(blocked = false) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { blockedSenders.unblock(address) }
            repository.bump()
        }
    }

    /** Runs on the app scope so leaving the screen cannot cancel the delete. */
    fun deleteConversation() {
        val address = _state.value.address
        appScope.launch {
            messaging.deleteThread(threadId)
            threadSims.forget(threadId)
            notifier.cancelMessage(address)
            repository.bump()
        }
    }

    private suspend fun load() {
        val snapshot = _state.value
        val rows = withContext(Dispatchers.IO) { messaging.messages(threadId, snapshot.page) }
        val address = rows.firstOrNull()?.address ?: snapshot.address
        val subs = withContext(Dispatchers.IO) { activeSubs() }
        val remembered = withContext(Dispatchers.IO) { threadSims.subId(threadId) }
        val fallback = defaultSmsSubId()
        val selectedSubId = listOf(remembered, snapshot.selectedSubId, fallback)
            .firstOrNull { id -> id != null && subs.any { it.subId == id } }
            ?: subs.firstOrNull()?.subId
        val contactName = withContext(Dispatchers.IO) {
            contacts.nameFor(address)?.takeIf { it.isNotBlank() }
        }
        val title = contactName ?: address.ifBlank { "Messages" }
        val blocked = withContext(Dispatchers.IO) { blockedSenders.isBlocked(address) }
        val readOnly = withContext(Dispatchers.IO) { !role.isHeld() }

        _state.update {
            it.copy(
                address = address,
                title = title,
                messages = rows,
                canLoadEarlier = rows.size >= snapshot.page * PAGE_SIZE,
                readOnly = readOnly,
                blocked = blocked,
                isContact = contactName != null,
                subs = subs,
                selectedSubId = selectedSubId,
                loading = false,
            )
        }

        if (rows.any { !it.read && it.type == Telephony.Sms.MESSAGE_TYPE_INBOX }) {
            withContext(Dispatchers.IO) { messaging.markRead(threadId) }
            repository.bump()
        }
    }

    private fun activeSubs(): List<SimChoice> {
        val manager = context.getSystemService(SubscriptionManager::class.java) ?: return emptyList()
        val infos = try {
            manager.activeSubscriptionInfoList
        } catch (_: SecurityException) {
            null
        } ?: return emptyList()
        return infos
            .filter { it.subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID }
            .sortedBy { it.simSlotIndex }
            .map { info ->
                val name = info.displayName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: info.carrierName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "SIM ${info.simSlotIndex + 1}"
                SimChoice(info.subscriptionId, name)
            }
    }

    private fun defaultSmsSubId(): Int? = try {
        SubscriptionManager.getDefaultSmsSubscriptionId().takeIf {
            it != SubscriptionManager.INVALID_SUBSCRIPTION_ID
        }
    } catch (_: SecurityException) {
        null
    }

    companion object {
        const val PAGE_SIZE = 200
    }

    class Factory(
        private val threadId: Long,
        private val initialAddress: String,
        private val initialDraft: String,
        private val context: Context,
        private val messaging: MessagingStore,
        private val contacts: ContactLookup,
        private val blockedSenders: BlockedSenderStore,
        private val threadSims: ThreadSimStore,
        private val repository: QuillRepository,
        private val sender: SmsSender,
        private val role: SmsRole,
        private val notifier: Notifier,
        private val appScope: CoroutineScope,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ConversationViewModel(
                threadId,
                initialAddress,
                initialDraft,
                context,
                messaging,
                contacts,
                blockedSenders,
                threadSims,
                repository,
                sender,
                role,
                notifier,
                appScope,
            ) as T
    }
}
