package com.benyamin.quill.sms

import com.benyamin.quill.data.model.BalanceKind
import com.benyamin.quill.data.model.BalanceParse

object BalanceParser {
    private val accountRegex = Regex("""حساب\s*:?\s*([0-9][0-9\-]*)""")
    private val negativeKinds = setOf(
        BalanceKind.PURCHASE,
        BalanceKind.WITHDRAWAL,
        BalanceKind.ATM,
        BalanceKind.TRANSFER_OUT,
    )

    fun parse(body: String): BalanceParse? {
        val lines = body.lines().map { Normalizer.match(it) }
        val balance = lines.firstNotNullOfOrNull { Amounts.after(it, "مانده")?.rial }
            ?: lines.firstNotNullOfOrNull { Amounts.after(it, "موجودی")?.rial }
            ?: return null
        val kind = kindOf(lines)
        val delta = lines
            .firstNotNullOfOrNull { Amounts.after(it, "مبلغ") }
            ?.let { amount ->
                when {
                    amount.sign != null && amount.sign < 0 -> -amount.rial
                    amount.sign != null -> amount.rial
                    kind in negativeKinds -> -amount.rial
                    else -> amount.rial
                }
            }
        val account = lines.firstNotNullOfOrNull { accountRegex.find(it)?.groupValues?.get(1) }
        return BalanceParse(kind, delta, balance, account)
    }

    private fun kindOf(lines: List<String>): BalanceKind = when {
        lines.any { it.contains("خرید") } -> BalanceKind.PURCHASE
        lines.any { it.contains("خودپرداز") } -> BalanceKind.ATM
        lines.any { it.contains("برداشت") } -> BalanceKind.WITHDRAWAL
        lines.any { it.contains("انتقال") } -> BalanceKind.TRANSFER_OUT
        lines.any { it.contains("واریز") } -> BalanceKind.DEPOSIT
        lines.any { it.contains("افزایش") } -> BalanceKind.INCREASE
        else -> BalanceKind.UNKNOWN
    }
}
