package com.benyamin.quill.data.contacts

import org.junit.Assert.assertEquals
import org.junit.Test

class AddressKeyTest {
    @Test
    fun `international national and bare forms collapse to one key`() {
        assertEquals("9121234567", AddressKey.of("+98 912 123 4567"))
        assertEquals("9121234567", AddressKey.of("09121234567"))
        assertEquals("9121234567", AddressKey.of("00989121234567"))
    }

    @Test
    fun `short codes keep their digits`() {
        assertEquals("2000", AddressKey.of("2000"))
    }

    @Test
    fun `service ids are trimmed and lowercased`() {
        assertEquals("digikala", AddressKey.of("  DIGIKALA "))
    }
}
