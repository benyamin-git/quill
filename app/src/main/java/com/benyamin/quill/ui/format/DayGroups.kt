package com.benyamin.quill.ui.format

import com.benyamin.quill.data.model.BalanceEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class DayGroup(val label: String, val deltaRial: Long, val events: List<BalanceEvent>)

private val dayLabelFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

fun groupByDay(events: List<BalanceEvent>, now: Long, zone: ZoneId): List<DayGroup> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return events
        .sortedByDescending { it.occurredAt }
        .groupBy { Instant.ofEpochMilli(it.occurredAt).atZone(zone).toLocalDate() }
        .entries
        .sortedByDescending { it.key }
        .map { (date, dayEvents) ->
            DayGroup(
                label = dayLabel(date, today),
                deltaRial = dayEvents.sumOf { it.deltaRial },
                events = dayEvents,
            )
        }
}

private fun dayLabel(date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(date, today)) {
    0L -> "TODAY"
    1L -> "YESTERDAY"
    else -> date.format(dayLabelFormat).uppercase(Locale.ENGLISH)
}
