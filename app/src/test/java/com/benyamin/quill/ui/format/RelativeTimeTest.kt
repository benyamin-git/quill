package com.benyamin.quill.ui.format

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeTimeTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val now = ZonedDateTime.of(2026, 12, 2, 20, 30, 0, 0, zone)
        .toInstant().toEpochMilli()

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)
            .toInstant().toEpochMilli()

    @Test
    fun `relativeTime shows the clock for today`() {
        assertEquals("19:04", relativeTime(now, at(2026, 12, 2, 19, 4), zone))
    }

    @Test
    fun `relativeTime labels yesterday and the week`() {
        assertEquals("Yesterday", relativeTime(now, at(2026, 12, 1, 9, 0), zone))
        assertEquals("Sun", relativeTime(now, at(2026, 11, 29, 9, 0), zone))
    }

    @Test
    fun `relativeTime shows a date beyond a week`() {
        assertEquals("12 Nov", relativeTime(now, at(2026, 11, 12, 9, 0), zone))
    }

    @Test
    fun `codeAge scales from just now to days`() {
        assertEquals("just now", codeAge(now, now - 30_000))
        assertEquals("5 min ago", codeAge(now, now - 5 * 60_000))
        assertEquals("3 h ago", codeAge(now, now - 3 * 60 * 60_000))
        assertEquals("2 d ago", codeAge(now, now - 2 * 24 * 60 * 60_000))
    }

    @Test
    fun `updatedLabel uses the clock today and a date otherwise`() {
        assertEquals("Updated 20:30", updatedLabel(now, at(2026, 12, 2, 20, 30), zone))
        assertEquals("Updated 12 Nov", updatedLabel(now, at(2026, 11, 12, 9, 0), zone))
    }
}
