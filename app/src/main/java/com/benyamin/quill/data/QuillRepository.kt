package com.benyamin.quill.data

import android.database.sqlite.SQLiteConstraintException
import com.benyamin.quill.data.db.QuillDatabase
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BankBalance
import com.benyamin.quill.data.model.BlockedSender
import com.benyamin.quill.data.model.ContactMessage
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.data.model.SenderSource
import com.benyamin.quill.data.store.BalanceStore
import com.benyamin.quill.data.store.BlockedSenderStore
import com.benyamin.quill.data.store.CodeStore
import com.benyamin.quill.data.store.MessageStore
import com.benyamin.quill.data.store.SenderStore
import com.benyamin.quill.data.store.ThreadSimStore
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class QuillRepository(
    private val senders: SenderStore,
    private val balances: BalanceStore,
    private val messages: MessageStore,
    private val codes: CodeStore,
    private val blocked: BlockedSenderStore,
    private val sims: ThreadSimStore,
    private val db: QuillDatabase,
) {
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun bump() {
        _revision.update { it + 1 }
    }

    suspend fun balances(): List<BankBalance> = balances.latestPerBank()
    suspend fun balanceCount(): Int = balances.count()
    suspend fun messages(): List<ContactMessage> = messages.newest()
    suspend fun messageCount(): Int = messages.count()
    suspend fun latestCode(): LatestCode? = codes.latest()
    suspend fun senders(): List<Sender> = senders.all()
    suspend fun history(bankId: String): List<BalanceEvent> = balances.history(bankId)

    suspend fun addSender(label: String, address: String) {
        val trimmedLabel = label.trim()
        val trimmedAddress = address.trim()
        val id = senders.insert(
            NewSender(
                address = trimmedAddress,
                label = trimmedLabel,
                bankId = "manual:" + trimmedLabel.lowercase(Locale.ROOT),
                bankLabel = trimmedLabel,
                source = SenderSource.MANUAL,
            ),
        )
        if (id == -1L) throw SQLiteConstraintException("Sender already added")
        bump()
    }

    suspend fun removeSender(id: Long) {
        senders.delete(id)
        bump()
    }

    suspend fun clearHistory() {
        db.clearHistory()
        bump()
    }

    suspend fun blockedSenders(): List<BlockedSender> = blocked.list()
    suspend fun blockedCount(): Int = blocked.count()

    suspend fun block(address: String, label: String?) {
        blocked.block(address, label)
        bump()
    }

    suspend fun unblock(address: String) {
        blocked.unblock(address)
        bump()
    }

    suspend fun subIdFor(threadId: Long): Int? = sims.subId(threadId)

    suspend fun rememberSim(threadId: Long, subId: Int) {
        sims.remember(threadId, subId)
    }

    suspend fun forgetSim(threadId: Long) {
        sims.forget(threadId)
    }
}
