package com.benyamin.quill.ui.main

data class BalanceUi(
    val bankId: String,
    val bankLabel: String,
    val balanceRial: Long,
    val occurredAt: Long,
)

data class MessageUi(
    val id: Long,
    val name: String,
    val initial: String,
    val body: String,
    val occurredAt: Long,
)

data class CodeUi(
    val code: String,
    val bankLabel: String,
    val merchant: String?,
    val amountRial: Long?,
    val occurredAt: Long,
)

data class MainUiState(
    val balances: List<BalanceUi> = emptyList(),
    val messages: List<MessageUi> = emptyList(),
    val messageCount: Int = 0,
    val code: CodeUi? = null,
    val loading: Boolean = true,
)
