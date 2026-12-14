package com.benyamin.quill.permissions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionStatusTest {
    private fun status(
        defaultSms: Boolean = true,
        sms: Boolean = true,
        notifications: Boolean = true,
        contacts: Boolean = true,
        battery: Boolean = true,
    ) = PermissionStatus(defaultSms, sms, notifications, contacts, battery)

    @Test
    fun readyNeedsEveryStatus() {
        assertTrue(status().ready)
        assertFalse(status(defaultSms = false).ready)
        assertFalse(status(sms = false).ready)
        assertFalse(status(notifications = false).ready)
        assertFalse(status(contacts = false).ready)
        assertFalse(status(battery = false).ready)
    }

    @Test
    fun grantedCountCountsAllFive() {
        assertEquals(5, status().grantedCount)
        assertEquals(4, status(battery = false).grantedCount)
        assertEquals(0, status(false, false, false, false, false).grantedCount)
    }

    @Test
    fun readOnlyTracksTheMissingRole() {
        assertTrue(status(defaultSms = false).readOnly)
        assertFalse(status().readOnly)
    }
}
