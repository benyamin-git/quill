package com.benyamin.quill.ui.messages

import com.benyamin.quill.data.contacts.ContactSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactFilterTest {
    private val contacts = listOf(
        ContactSuggestion("Sara Nolan", "+1 555 000 1111"),
        ContactSuggestion("Dad", "+1 555 000 2222"),
        ContactSuggestion("مریم احمدی", "+98 912 111 2233"),
    )

    @Test
    fun emptyQueryKeepsEveryoneInOrder() {
        assertEquals(contacts, filterContacts(contacts, ""))
        assertEquals(contacts, filterContacts(contacts, "   "))
    }

    @Test
    fun namesMatchIgnoringCase() {
        assertEquals(listOf(contacts[0]), filterContacts(contacts, "sara"))
        assertEquals(listOf(contacts[1]), filterContacts(contacts, "DAD"))
    }

    @Test
    fun digitsMatchAcrossSpacesAndPrefixes() {
        assertEquals(listOf(contacts[0]), filterContacts(contacts, "5550001111"))
        assertEquals(contacts.take(2), filterContacts(contacts, "+1 555 000"))
    }

    @Test
    fun persianNamesMatch() {
        assertEquals(listOf(contacts[2]), filterContacts(contacts, "مریم"))
    }

    @Test
    fun unknownQueryMatchesNothing() {
        assertTrue(filterContacts(contacts, "zzz").isEmpty())
    }
}
