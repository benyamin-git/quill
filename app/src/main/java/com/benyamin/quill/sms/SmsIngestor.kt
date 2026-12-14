package com.benyamin.quill.sms

import com.benyamin.quill.data.contacts.ContactLookup
import com.benyamin.quill.data.contacts.PhoneNumbers
import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.CodeParse
import com.benyamin.quill.data.model.IngestResult
import com.benyamin.quill.data.model.LatestCode
import com.benyamin.quill.data.model.NewBalance
import com.benyamin.quill.data.model.NewCharge
import com.benyamin.quill.data.model.NewCode
import com.benyamin.quill.data.model.NewMessage
import com.benyamin.quill.data.model.NewSender
import com.benyamin.quill.data.model.SenderSource
import com.benyamin.quill.data.store.BalanceStore
import com.benyamin.quill.data.store.ChargeStore
import com.benyamin.quill.data.store.CodeStore
import com.benyamin.quill.data.store.MessageStore
import com.benyamin.quill.data.store.SenderStore
import com.benyamin.quill.notify.Notifier

class SmsIngestor(
    private val senders: SenderStore,
    private val balances: BalanceStore,
    private val messages: MessageStore,
    private val codes: CodeStore,
    private val charges: ChargeStore,
    private val contacts: ContactLookup,
    private val notifier: Notifier,
    private val revision: () -> Unit,
) {
    suspend fun ingest(
        address: String,
        body: String,
        occurredAt: Long,
        notify: Boolean,
    ): IngestResult {
        val hash = rawHash(address, body, occurredAt)
        val known = senders.find(address)
        if (known != null) {
            return ingestBank(known.bankId, known.bankLabel, address, body, occurredAt, hash, notify)
        }

        val name = contacts.nameFor(address)
        val parsed = CodeParser.parse(body)
        if (name != null && parsed != null) {
            storeUniversalCode(address, name, parsed, occurredAt, hash, notify)
        }
        if (name != null) {
            val id = messages.insert(NewMessage(address, name, body, occurredAt, hash))
            if (id != -1L) {
                messages.prune(100)
                // Delivery receivers post the card; this path owns bank data.
                revision()
            }
            return if (parsed != null) IngestResult.CODE else IngestResult.CONTACT
        }

        if (BankTemplate.matches(body)) {
            senders.insert(
                NewSender(
                    address = address,
                    label = BankTemplate.LABEL,
                    bankId = BankTemplate.BANK_ID,
                    bankLabel = BankTemplate.LABEL,
                    source = SenderSource.DISCOVERED,
                ),
            )
            return ingestBank(
                BankTemplate.BANK_ID, BankTemplate.LABEL, address, body, occurredAt, hash, notify,
            )
        }

        if (parsed != null) {
            storeUniversalCode(address, address, parsed, occurredAt, hash, notify)
            return IngestResult.CODE
        }
        return IngestResult.IGNORED
    }

    /** A code from any sender; the label is the contact name, sender ID or number. */
    private suspend fun storeUniversalCode(
        address: String,
        label: String,
        parsed: CodeParse,
        occurredAt: Long,
        hash: String,
        notify: Boolean,
    ) {
        val bankId = "otp:" + PhoneNumbers.normalize(address)
        codes.replace(
            NewCode(
                bankId, label, parsed.code, parsed.merchant, parsed.amountRial, occurredAt, hash,
            ),
        )
        if (notify) {
            notifier.code(
                LatestCode(
                    bankId, label, parsed.code, parsed.merchant, parsed.amountRial, occurredAt,
                ),
            )
        }
        revision()
    }

    private suspend fun ingestBank(
        bankId: String,
        bankLabel: String,
        address: String,
        body: String,
        occurredAt: Long,
        hash: String,
        notify: Boolean,
    ): IngestResult {
        val code = CodeParser.parse(body)
        if (code != null) {
            val chargeId = charges.insert(
                NewCharge(bankId, code.amountRial ?: 0L, code.merchant, occurredAt, hash),
            )
            // A re-scanned inbox can hit a charge that was deduplicated; the
            // card must still hear about the code. CodeDao keeps the newest.
            codes.replace(
                NewCode(
                    bankId, bankLabel, code.code, code.merchant, code.amountRial,
                    occurredAt, hash,
                ),
            )
            if (notify && chargeId != -1L) {
                notifier.code(
                    LatestCode(
                        bankId, bankLabel, code.code, code.merchant, code.amountRial, occurredAt,
                    ),
                )
            }
            charges.prune(20)
            if (chargeId != -1L) revision()
            return IngestResult.CODE
        }

        val balance = BalanceParser.parse(body) ?: return IngestResult.IGNORED
        val previous = balances.previousBalance(bankId, occurredAt)
        val delta = balance.deltaRial
            ?: if (previous != null) balance.balanceRial - previous else 0L
        val charge = MerchantPairer.pick(
            charges.candidates(bankId, occurredAt - MerchantPairer.WINDOW_MS, occurredAt),
            bankId,
            delta,
            occurredAt,
        )
        val merchant = charge?.merchant ?: bankLabel
        val id = balances.insert(
            NewBalance(
                bankId = bankId,
                bankLabel = bankLabel,
                kind = balance.kind,
                deltaRial = delta,
                balanceRial = balance.balanceRial,
                merchant = merchant,
                account = balance.account,
                occurredAt = occurredAt,
                sender = address,
                rawHash = hash,
            ),
        )
        if (id == -1L) return IngestResult.BALANCE
        charge?.let { charges.markMatched(it.id, id) }
        if (notify) {
            notifier.balance(
                BalanceEvent(
                    id, bankId, bankLabel, balance.kind, delta, balance.balanceRial,
                    merchant, balance.account, occurredAt,
                ),
            )
        }
        balances.prune(200)
        revision()
        return IngestResult.BALANCE
    }
}
