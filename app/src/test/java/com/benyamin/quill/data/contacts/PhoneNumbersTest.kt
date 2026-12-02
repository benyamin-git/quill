package com.benyamin.quill.data.contacts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumbersTest {
    @Test
    fun `keeps the last ten digits across prefixes`() {
        assertEquals("9121234567", PhoneNumbers.last10("+98 912 123 4567"))
        assertEquals("9121234567", PhoneNumbers.last10("09121234567"))
        assertEquals("9121234567", PhoneNumbers.last10("+98-912-123-4567"))
    }

    @Test
    fun `returns null for short or empty input`() {
        assertNull(PhoneNumbers.last10("9830"))
        assertNull(PhoneNumbers.last10(""))
        assertNull(PhoneNumbers.last10("no digits"))
    }
}
