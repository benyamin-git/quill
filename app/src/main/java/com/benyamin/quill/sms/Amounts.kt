package com.benyamin.quill.sms

internal data class ParsedAmount(val rial: Long, val sign: Int?)

/** Reads the first money amount in a line; toman is scaled to rials. */
internal object Amounts {
    private val amountRegex =
        Regex("""([+\-\u2212]?)\s*([0-9][0-9,]*)\s*(ریال|تومان)?\s*([+\-\u2212])?""")

    fun after(line: String, keyword: String): ParsedAmount? {
        val start = line.indexOf(keyword)
        if (start < 0) return null
        return first(line.substring(start + keyword.length))
    }

    fun first(text: String): ParsedAmount? {
        val match = amountRegex.find(text) ?: return null
        val (lead, digits, unit, tail) = match.destructured
        val value = digits.replace(",", "").toLongOrNull() ?: return null
        val rial = if (unit == "تومان") {
            runCatching { Math.multiplyExact(value, 10L) }.getOrNull() ?: return null
        } else {
            value
        }
        val sign = when {
            lead in NEGATIVE_SIGNS || tail in NEGATIVE_SIGNS -> -1
            lead == "+" || tail == "+" -> 1
            else -> null
        }
        return ParsedAmount(rial, sign)
    }

    private val NEGATIVE_SIGNS = setOf("-", "\u2212")
}
