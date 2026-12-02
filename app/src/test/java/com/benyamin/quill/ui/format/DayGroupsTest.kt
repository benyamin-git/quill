package com.benyamin.quill.ui.format

import com.benyamin.quill.data.model.BalanceEvent
import com.benyamin.quill.data.model.BalanceKind
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DayGroupsTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val now = ZonedDateTime.of(2026, 12, 2, 20, 30, 0, 0, zone)
        .toInstant().toEpochMilli()

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)
            .toInstant().toEpochMilli()

    private fun event(id: Long, occurredAt: Long, delta: Long) = BalanceEvent(
        id = id,
        bankId = "bank-melli",
        bankLabel = "Bank Melli",
        kind = BalanceKind.PURCHASE,
        deltaRial = delta,
        balanceRial = 13_264_896,
        merchant = null,
        account = null,
        occurredAt = occurredAt,
    )

    @Test
    fun `groups days newest first and sums each day`() {
        val groups = groupByDay(
            listOf(
                event(1, at(2026, 11, 12, 10, 0), -1_000),
                event(2, at(2026, 12, 2, 9, 0), -2_000),
                event(3, at(2026, 12, 2, 18, 0), -3_000),
                event(4, at(2026, 12, 1, 12, 0), -4_000),
            ),
            now,
            zone,
        )

        assertEquals(listOf("TODAY", "YESTERDAY", "12 NOV"), groups.map { it.label })
        assertEquals(-5_000, groups[0].deltaRial)
        assertEquals(listOf(3L, 2L), groups[0].events.map { it.id })
        assertEquals(-4_000, groups[1].deltaRial)
        assertEquals(-1_000, groups[2].deltaRial)
    }
}
