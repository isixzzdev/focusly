package com.focusly.app.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateTimeUtils {
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun greetingForNow(): String = when (LocalTime.now().hour) {
        in 4..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..21 -> "Good Evening"
        else -> "Late Night Focus"
    }

    fun startOfDayMillis(date: LocalDate = LocalDate.now()): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun endOfDayMillis(date: LocalDate = LocalDate.now()): Long =
        date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1L

    fun toLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun formatDate(millis: Long): String =
        toLocalDate(millis).format(dateFormatter)

    fun formatShortDay(date: LocalDate): String = date.format(shortDayFormatter)

    fun formatTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(timeFormatter)

    fun daysUntil(epochMillis: Long, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, toLocalDate(epochMillis))

    fun formatCountdown(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return "%02d:%02d".format(mins, secs)
    }

    fun formatDurationMinutes(minutes: Int): String {
        if (minutes < 60) return "${minutes}m"
        val h = minutes / 60
        val m = minutes % 60
        return if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
