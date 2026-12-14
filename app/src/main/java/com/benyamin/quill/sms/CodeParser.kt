package com.benyamin.quill.sms

import com.benyamin.quill.data.model.CodeParse

object CodeParser {
    private val codeRegex = Regex("""(?<![0-9,\-/])[0-9]{4,8}(?![0-9,\-/])""")
    private val codeKeywords = listOf(
        "رمز", "کد", "پین", "کد تایید", "کد ورود",
        "code", "otp", "pin", "passcode", "verification code", "security code",
    ).map { keyword ->
        Regex("""(?<!\p{L})${Regex.escape(keyword)}(?!\p{L})""", RegexOption.IGNORE_CASE)
    }
    private val merchantLabel = Regex("""(?:^|\s)(?:پذیرنده|فروشگاه|خرید از|شرح)\s*:?\s*(.+)$""")
    private val trailingTimestamp = Regex("""[\d۰-۹٠-٩]{4}-[\d۰-۹٠-٩]{2}:[\d۰-۹٠-٩]{2}\s*$""")
    private val numericOnly = Regex("""[+\-\u2212]?[0-9۰-۹٠-٩,]+(?:\s*(?:ریال|تومان))?""")
    private val timestampOnly = Regex("""[\d۰-۹٠-٩]{4}-[\d۰-۹٠-٩]{2}:[\d۰-۹٠-٩]{2}""")
    private val skipKeywords =
        listOf("مبلغ", "مانده", "موجودی", "حساب", "رمز", "کد", "پین", "خرید", "تاریخ", "ساعت")

    fun parse(body: String): CodeParse? {
        val rawLines = body.lines()
        val normalizedLines = rawLines.map { Normalizer.match(it) }
        val code = normalizedLines.firstNotNullOfOrNull { findCode(it) } ?: return null
        val amount = normalizedLines
            .firstNotNullOfOrNull { line -> Amounts.after(line, "مبلغ")?.rial }
        val merchant = findMerchant(rawLines)
        return CodeParse(code, merchant, amount)
    }

    private fun findCode(line: String): String? {
        for (match in codeRegex.findAll(line)) {
            val start = match.range.first
            val end = match.range.last + 1
            val before = line.substring((start - 40).coerceAtLeast(0), start)
            val after = line.substring(end, (end + 40).coerceAtMost(line.length))
            if (hasKeyword(before) || hasKeyword(after)) return match.value
        }
        return null
    }

    private fun hasKeyword(text: String): Boolean =
        codeKeywords.any { it.containsMatchIn(text) }

    private fun findMerchant(rawLines: List<String>): String? {
        for (raw in rawLines) {
            val shown = Normalizer.display(raw)
            val labeled = merchantLabel.find(shown)
            if (labeled != null) {
                cleanMerchant(labeled.groupValues[1])?.let { return it }
            }
        }

        val purchaseLine = rawLines.indexOfFirst { Normalizer.match(it).trim().startsWith("خرید") }
        if (purchaseLine < 0) return null
        for (i in purchaseLine + 1 until rawLines.size) {
            cleanMerchant(rawLines[i])?.let { return it }
        }
        return null
    }

    private fun cleanMerchant(raw: String): String? {
        val trimmed = Normalizer.display(raw)
            .replace(trailingTimestamp, "")
            .trim()
            .trim(':', '-', '\u2212', '،', ',', ' ')
        if (trimmed.isEmpty()) return null
        val normalized = Normalizer.match(trimmed)
        if (normalized.isEmpty()) return null
        if (normalized in skipKeywords) return null
        if (skipKeywords.any { normalized.startsWith("$it ") }) return null
        if (numericOnly.matches(normalized) || timestampOnly.matches(normalized)) return null
        return trimmed
    }
}
