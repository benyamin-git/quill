package com.benyamin.quill.sms

enum class SmsEncoding { GSM7, UCS2 }

data class SmsCounter(
    val used: Int,
    val limit: Int,
    val parts: Int,
    val show: Boolean,
)

/** GSM-7 vs UCS-2 arithmetic for the composer counter. */
object SmsText {
    private const val GSM7_BASIC =
        "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞ\u001BÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡" +
            "ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà"
    private const val GSM7_EXTENSION = "\u000C^{}\\[~]|€"

    fun encoding(text: String): SmsEncoding =
        if (text.all { it in GSM7_BASIC || it in GSM7_EXTENSION }) {
            SmsEncoding.GSM7
        } else {
            SmsEncoding.UCS2
        }

    fun parts(text: String): Int = when (encoding(text)) {
        SmsEncoding.GSM7 -> partsFor(septets(text), single = 160, multipart = 153)
        SmsEncoding.UCS2 -> partsFor(text.length, single = 70, multipart = 67)
    }

    fun counter(text: String): SmsCounter {
        val encoding = encoding(text)
        val used = if (encoding == SmsEncoding.GSM7) septets(text) else text.length
        val parts = parts(text)
        val limit = when (encoding) {
            SmsEncoding.GSM7 -> if (parts > 1) 153 else 160
            SmsEncoding.UCS2 -> if (parts > 1) 67 else 70
        }
        return SmsCounter(used = used, limit = limit, parts = parts, show = parts > 1)
    }

    private fun septets(text: String): Int =
        text.sumOf { if (it in GSM7_EXTENSION) 2 else 1 }

    private fun partsFor(units: Int, single: Int, multipart: Int): Int =
        if (units <= single) 1 else (units + multipart - 1) / multipart
}
