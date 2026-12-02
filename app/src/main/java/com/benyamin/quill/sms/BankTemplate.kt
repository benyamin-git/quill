package com.benyamin.quill.sms

object BankTemplate {
    const val BANK_ID = "bank-melli"
    const val LABEL = "Bank Melli"

    fun matches(body: String): Boolean =
        Normalizer.match(body).startsWith("بانک ملی ایران") &&
            (CodeParser.parse(body) != null || BalanceParser.parse(body) != null)
}
