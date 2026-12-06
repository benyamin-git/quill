package com.benyamin.quill.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationIdsTest {

    @Test
    fun messageIdsMatchAcrossPrefixes() {
        assertEquals(
            messageNotificationId("+98 912 123 4567"),
            messageNotificationId("09121234567"),
        )
    }

    @Test
    fun messageIdsArePerContactAndClearOfFixedIds() {
        val ada = messageNotificationId("09121234567")
        val dad = messageNotificationId("09127654321")
        assertNotEquals(ada, dad)
        listOf(ada, dad).forEach { id ->
            assertTrue(id >= 2000)
            assertNotEquals(CODES, id)
            assertNotEquals(BALANCE, id)
        }
    }
}
