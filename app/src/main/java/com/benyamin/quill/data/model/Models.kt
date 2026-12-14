package com.benyamin.quill.data.model

enum class SenderSource { DISCOVERED, MANUAL }

data class Sender(
    val id: Long,
    val address: String,
    val label: String,
    val bankId: String,
    val bankLabel: String,
    val source: SenderSource,
)

data class NewSender(
    val address: String,
    val label: String,
    val bankId: String,
    val bankLabel: String,
    val source: SenderSource,
)

enum class BalanceKind { PURCHASE, ONLINE, WITHDRAWAL, ATM, TRANSFER_OUT, DEPOSIT, INCREASE, UNKNOWN }

data class BalanceEvent(
    val id: Long,
    val bankId: String,
    val bankLabel: String,
    val kind: BalanceKind,
    val deltaRial: Long,
    val balanceRial: Long,
    val merchant: String?,
    val account: String?,
    val occurredAt: Long,
)

data class NewBalance(
    val bankId: String,
    val bankLabel: String,
    val kind: BalanceKind,
    val deltaRial: Long,
    val balanceRial: Long,
    val merchant: String?,
    val account: String?,
    val occurredAt: Long,
    val sender: String,
    val rawHash: String,
)

data class BankBalance(
    val bankId: String,
    val bankLabel: String,
    val balanceRial: Long,
    val occurredAt: Long,
)

data class ContactMessage(
    val id: Long,
    val address: String,
    val name: String,
    val body: String,
    val occurredAt: Long,
)

data class BlockedSender(
    val address: String,
    val label: String?,
    val createdAt: Long,
)

data class NewMessage(
    val address: String,
    val name: String,
    val body: String,
    val occurredAt: Long,
    val rawHash: String,
)

data class LatestCode(
    val bankId: String,
    val bankLabel: String,
    val code: String,
    val merchant: String?,
    val amountRial: Long?,
    val occurredAt: Long,
)

data class NewCode(
    val bankId: String,
    val bankLabel: String,
    val code: String,
    val merchant: String?,
    val amountRial: Long?,
    val occurredAt: Long,
    val rawHash: String,
)

data class Charge(
    val id: Long,
    val bankId: String,
    val amountRial: Long,
    val merchant: String?,
    val occurredAt: Long,
)

data class NewCharge(
    val bankId: String,
    val amountRial: Long,
    val merchant: String?,
    val occurredAt: Long,
    val rawHash: String,
)

data class CodeParse(val code: String, val merchant: String?, val amountRial: Long?)

data class BalanceParse(
    val kind: BalanceKind,
    val deltaRial: Long?,
    val balanceRial: Long,
    val account: String?,
)
