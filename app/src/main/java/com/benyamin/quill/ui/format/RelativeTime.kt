package com.benyamin.quill.ui.format

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val weekdayFormat = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val dateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

fun relativeTime(now: Long, at: Long, zone: ZoneId): String {
    val atTime = Instant.ofEpochMilli(at).atZone(zone)
    val days = ChronoUnit.DAYS.between(atTime.toLocalDate(), Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
    return when {
        days <= 0 -> atTime.format(clockFormat)
        days == 1L -> "Yesterday"
        days <= 7L -> atTime.format(weekdayFormat)
        else -> atTime.format(dateFormat)
    }
}

fun clockTime(at: Long, zone: ZoneId): String =
    Instant.ofEpochMilli(at).atZone(zone).format(clockFormat)

fun codeAge(now: Long, at: Long): String {
    val elapsed = (now - at).coerceAtLeast(0)
    val minutes = elapsed / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        elapsed < 60_000 -> "just now"
        minutes < 60 -> "$minutes min ago"
        hours < 24 -> "$hours h ago"
        else -> "$days d ago"
    }
}

fun updatedLabel(now: Long, at: Long, zone: ZoneId): String {
    val nowDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val atTime = Instant.ofEpochMilli(at).atZone(zone)
    val stamp = if (atTime.toLocalDate() == nowDate) atTime.format(clockFormat) else atTime.format(dateFormat)
    return "Updated $stamp"
}
