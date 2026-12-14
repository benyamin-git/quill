package com.benyamin.quill.sms

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BankBalance
import com.benyamin.quill.data.model.Charge
import com.benyamin.quill.data.model.ContactMessage
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewBalance
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.model.NewMessage
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.data.store.BalanceStore
import com.benyamin.quill.data.store.ChargeStore
import com.benyamin.quill.data.store.CodeStore
import com.benyamin.quill.data.store.MessageStore
import com.benyamin.quill.data.store.SenderStore

class FakeSenderStore : SenderStore {
    val items = mutableListOf<Sender>()
    private var nextId = 1L

    override suspend fun all(): List<Sender> = items.toList()

    override suspend fun find(address: String): Sender? =
        items.firstOrNull { it.address.equals(address.trim(), ignoreCase = true) }

    override suspend fun insert(sender: NewSender): Long {
        if (find(sender.address) != null) return -1
        val id = nextId++
        items += Sender(id, sender.address, sender.label, sender.bankId, sender.bankLabel, sender.source)
        return id
    }

    override suspend fun delete(id: Long) {
        items.removeAll { it.id == id }
    }
}

class FakeBalanceStore : BalanceStore {
    val items = mutableListOf<BalanceEvent>()
    private val hashes = mutableSetOf<String>()
    private var nextId = 1L

    override suspend fun insert(event: NewBalance): Long {
        if (!hashes.add(event.rawHash)) return -1
        val id = nextId++
        items += BalanceEvent(
            id, event.bankId, event.bankLabel, event.kind, event.deltaRial,
            event.balanceRial, event.merchant, event.account, event.occurredAt,
        )
        return id
    }

    override suspend fun latestPerBank(): List<BankBalance> = items
        .groupBy { it.bankId }
        .map { (bankId, events) ->
            val newest = events.maxBy { it.occurredAt }
            BankBalance(bankId, newest.bankLabel, newest.balanceRial, newest.occurredAt)
        }
        .sortedByDescending { it.occurredAt }

    override suspend fun previousBalance(bankId: String, before: Long): Long? =
        items.filter { it.bankId == bankId && it.occurredAt < before }
            .maxByOrNull { it.occurredAt }?.balanceRial

    override suspend fun history(bankId: String): List<BalanceEvent> =
        items.filter { it.bankId == bankId }.sortedByDescending { it.occurredAt }

    override suspend fun count(): Int = items.size

    override suspend fun prune(maxRows: Int) {
        val keep = items.sortedByDescending { it.occurredAt }.take(maxRows).map { it.id }.toSet()
        items.removeAll { it.id !in keep }
    }
}

class FakeMessageStore : MessageStore {
    val items = mutableListOf<ContactMessage>()
    private val hashes = mutableSetOf<String>()
    private var nextId = 1L

    override suspend fun insert(message: NewMessage): Long {
        if (!hashes.add(message.rawHash)) return -1
        val id = nextId++
        items += ContactMessage(id, message.address, message.name, message.body, message.occurredAt)
        return id
    }

    override suspend fun newest(limit: Int): List<ContactMessage> =
        items.sortedByDescending { it.occurredAt }.take(limit)

    override suspend fun count(): Int = items.size

    override suspend fun prune(maxRows: Int) = Unit
}

class FakeCodeStore : CodeStore {
    var latestCode: LatestCode? = null
        private set

    override suspend fun replace(code: NewCode) {
        val current = latestCode
        if (current != null && code.occurredAt < current.occurredAt) return
        latestCode = LatestCode(
            code.bankId, code.bankLabel, code.code, code.merchant, code.amountRial, code.occurredAt,
        )
    }

    override suspend fun latest(): LatestCode? = latestCode
}

class FakeChargeStore : ChargeStore {
    data class Stored(val charge: Charge, var matched: Boolean = false)

    val items = mutableListOf<Stored>()
    private val hashes = mutableSetOf<String>()
    private var nextId = 1L

    val charges: List<Charge> get() = items.map { it.charge }

    override suspend fun insert(charge: NewCharge): Long {
        if (!hashes.add(charge.rawHash)) return -1
        val id = nextId++
        items += Stored(
            Charge(id, charge.bankId, charge.amountRial, charge.merchant, charge.occurredAt),
        )
        return id
    }

    override suspend fun candidates(bankId: String, notBefore: Long, notAfter: Long): List<Charge> =
        items.filter {
            !it.matched &&
                it.charge.bankId == bankId &&
                it.charge.occurredAt in notBefore..notAfter
        }.map { it.charge }.sortedByDescending { it.occurredAt }

    override suspend fun markMatched(chargeId: Long, balanceId: Long) {
        items.firstOrNull { it.charge.id == chargeId }?.matched = true
    }

    override suspend fun prune(maxRows: Int) {
        val keep = items.sortedByDescending { it.charge.occurredAt }.take(maxRows)
            .map { it.charge.id }.toSet()
        items.removeAll { it.charge.id !in keep }
    }
}

class FakeContacts(private val names: Map<String, String> = emptyMap()) :
    com.benyamin.quill.data.contacts.ContactLookup {
    override fun nameFor(address: String): String? = names[address]
}

class FakeNotifier : com.benyamin.quill.notify.Notifier {
    val codes = mutableListOf<LatestCode>()
    val balances = mutableListOf<BalanceEvent>()
    val messages = mutableListOf<Pair<String?, String?>>()

    override suspend fun code(code: LatestCode) {
        codes += code
    }

    override suspend fun balance(event: BalanceEvent) {
        balances += event
    }

    override suspend fun message(
        address: String,
        name: String?,
        body: String,
        occurredAt: Long,
        threadId: Long?,
    ) {
        messages += name to body
    }

    override suspend fun cancelMessage(address: String) = Unit
    override suspend fun mmsUnsupported(): Boolean = false
}
