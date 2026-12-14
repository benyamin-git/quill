package com.benyamin.quill.ui.messages

import com.benyamin.quill.data.contacts.ContactSuggestion

/** Name or number containment; digits compare without spaces or punctuation. */
fun filterContacts(
    all: List<ContactSuggestion>,
    query: String,
): List<ContactSuggestion> {
    val needle = query.trim()
    if (needle.isEmpty()) return all
    val digits = needle.filter { it in '0'..'9' }
    return all.filter { suggestion ->
        suggestion.name.contains(needle, ignoreCase = true) ||
            (digits.isNotEmpty() &&
                suggestion.number.filter { it in '0'..'9' }.contains(digits))
    }
}
