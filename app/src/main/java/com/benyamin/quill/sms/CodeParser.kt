package com.benyamin.quill.sms

import com.benyamin.quill.data.model.CodeParse

object CodeParser {
    private val codeRegex = Regex("""(?<![0-9,\-/])[0-9]{4,8}(?![0-9,\-/])""")
    private val codeKeywords = listOf("رمز", "کد", "پین")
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
        for (keyword in codeKeywords) {
            val at = line.indexOf(keyword)
            if (at < 0) continue
            val window = line.substring(at + keyword.length).take(40)
            val code = codeRegex.find(window)?.value
            if (code != null) return code
        }
        return null
    }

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
