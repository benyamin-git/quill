package com.benyamin.quill.data.messaging

import org.junit.Assert.assertEquals
import org.junit.Test

class ThreadClassifierTest {
    @Test
    fun `international prefix with a contact is a contact`() {
        assertEquals(
            ThreadKind.CONTACT,
            ThreadClassifier.kindOf("+989121234567", "Sara", false),
        )
    }

    @Test
    fun `national prefix with a contact is a contact`() {
        assertEquals(
            ThreadKind.CONTACT,
            ThreadClassifier.kindOf("09121234567", "Sara", false),
        )
    }

    @Test
    fun `numeric sender without a contact is unknown`() {
        assertEquals(
            ThreadKind.UNKNOWN,
            ThreadClassifier.kindOf("09121234567", null, false),
        )
    }

    @Test
    fun `formatted number without a contact is unknown`() {
        assertEquals(
            ThreadKind.UNKNOWN,
            ThreadClassifier.kindOf("+98 912 123 4567", null, false),
        )
    }

    @Test
    fun `short code without a contact is unknown`() {
        assertEquals(
            ThreadKind.UNKNOWN,
            ThreadClassifier.kindOf("2000", null, false),
        )
    }

    @Test
    fun `alphanumeric sender id is a service`() {
        assertEquals(
            ThreadKind.SERVICE,
            ThreadClassifier.kindOf("DIGIKALA", null, false),
        )
    }

    @Test
    fun `service flag wins over a contact name`() {
        assertEquals(
            ThreadKind.SERVICE,
            ThreadClassifier.kindOf("+989121234567", "Sara", true),
        )
    }
}
