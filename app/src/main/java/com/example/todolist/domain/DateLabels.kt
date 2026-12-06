package com.example.todolist.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateLabels {
    fun groupTitle(date: LocalDate, today: LocalDate): String = when {
        date == today -> "今天 · ${fullDate(date, today)}"
        date == today.plusDays(1) -> "明天 · ${fullDate(date, today)}"
        date.isAfter(today) && date.isBefore(today.plusDays(8)) ->
            "${weekday(date)} · ${fullDate(date, today)}"
        else -> "${fullDate(date, today)} ${weekday(date)}"
    }

    fun chipLabel(date: LocalDate, today: LocalDate): String = when {
        date == today -> "今天"
        date == today.plusDays(1) -> "明天"
        date.isAfter(today) && date.isBefore(today.plusDays(8)) -> weekday(date)
        else -> fullDate(date, today)
    }

    fun fullDate(date: LocalDate, today: LocalDate): String =
        if (date.year == today.year) {
            monthDay(date)
        } else {
            "${date.year}年${monthDay(date)}"
        }

    fun completedAtLabel(completedAtMillis: Long, zoneId: ZoneId, today: LocalDate): String {
        val dateTime = Instant.ofEpochMilli(completedAtMillis).atZone(zoneId)
        val pattern = if (dateTime.year == today.year) {
            "M月d日 HH:mm"
        } else {
            "yyyy年M月d日 HH:mm"
        }
        return dateTime.format(DateTimeFormatter.ofPattern(pattern, Locale.CHINA))
    }

    private fun monthDay(date: LocalDate): String =
        "${date.monthValue}月${date.dayOfMonth}日"

    private fun weekday(date: LocalDate): String = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }
}

fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
