package com.benyamin.quill.data.contacts

object PhoneNumbers {
    /** Last ten digits, so +98/0 prefixes still match; null when too short. */
    fun last10(raw: String): String? {
        val digits = raw.filter { it in '0'..'9' }
        return if (digits.length >= 10) digits.takeLast(10) else null
    }

    /**
     * Contact lookup key: last ten digits, else digits-only for short codes;
     * null when the address has no digits.
     */
    fun lookupKey(raw: String): String? =
        last10(raw) ?: raw.filter { it in '0'..'9' }.ifEmpty { null }

    /** Blocklist and lookup key: last ten digits, else lowercased trimmed text. */
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        return last10(trimmed) ?: trimmed.lowercase()
    }
}
