package com.benyamin.quill.notify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageNotificationPolicyTest {

    @Test
    fun savedContactsAlwaysPost() {
        assertTrue(MessageNotificationPolicy.shouldPost("Sara", "+15550001111", false))
        assertTrue(MessageNotificationPolicy.shouldPost("Sara", "+15550001111", true))
    }

    @Test
    fun alphanumericServiceIdsPost() {
        assertTrue(MessageNotificationPolicy.shouldPost(null, "DIGIKALA", false))
        assertTrue(MessageNotificationPolicy.isService("DIGIKALA"))
    }

    @Test
    fun numericUnknownSendersFollowTheSwitch() {
        assertFalse(MessageNotificationPolicy.shouldPost(null, "+15550001111", false))
        assertTrue(MessageNotificationPolicy.shouldPost(null, "+15550001111", true))
        assertFalse(MessageNotificationPolicy.isService("+15550001111"))
        assertFalse(MessageNotificationPolicy.isService("2000"))
    }

    @Test
    fun blankNamesCountAsUnknown() {
        assertFalse(MessageNotificationPolicy.shouldPost("  ", "2000", false))
    }
}
