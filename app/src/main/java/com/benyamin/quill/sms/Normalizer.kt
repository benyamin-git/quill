package com.benyamin.quill.sms

private val whitespace = Regex("[\\s\\u00A0]+")

object Normalizer {
    /** Normalized for matching: letters, ASCII digits, commas, no ZWNJ, single spaces. */
    fun match(raw: String): String = normalizeLetters(digitsToAscii(raw))
        .replace("\u200C", "")
        .replace(whitespace, " ")
        .trim()

    /** Display copy: letters normalized, original spacing and ZWNJ kept. */
    fun display(raw: String): String = normalizeLetters(raw)

    fun digitsToAscii(raw: String): String = buildString(raw.length) {
        for (c in raw) {
            append(
                when (c) {
                    in '۰'..'۹' -> '0' + (c - '۰')
                    in '٠'..'٩' -> '0' + (c - '٠')
                    '\u066C', '\u060C' -> ','
                    else -> c
                },
            )
        }
    }

    private fun normalizeLetters(raw: String): String = raw
        .replace('ي', 'ی')
        .replace('ك', 'ک')
}
