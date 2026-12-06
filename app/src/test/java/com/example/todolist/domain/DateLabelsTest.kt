package com.example.todolist.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DateLabelsTest {
    private val today = LocalDate.of(2026, 11, 29)

    @Test
    fun todayGroupTitle() {
        assertEquals("今天 · 11月29日", DateLabels.groupTitle(today, today))
    }

    @Test
    fun tomorrowGroupTitle() {
        assertEquals("明天 · 11月30日", DateLabels.groupTitle(today.plusDays(1), today))
    }

    @Test
    fun withinSevenDaysUsesWeekday() {
        assertEquals("周四 · 12月3日", DateLabels.groupTitle(LocalDate.of(2026, 12, 3), today))
    }

    @Test
    fun fartherDateUsesFullDate() {
        assertEquals("12月8日 周二", DateLabels.groupTitle(LocalDate.of(2026, 12, 8), today))
    }

    @Test
    fun crossYearIncludesYear() {
        assertEquals("2027年1月5日 周二", DateLabels.groupTitle(LocalDate.of(2027, 1, 5), today))
    }

    @Test
    fun nearCrossYearDateIncludesYear() {
        val dec29 = LocalDate.of(2026, 12, 29)
        assertEquals("周六 · 2027年1月2日", DateLabels.groupTitle(LocalDate.of(2027, 1, 2), dec29))
        assertEquals("明天 · 2027年1月1日", DateLabels.groupTitle(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun chipLabels() {
        assertEquals("今天", DateLabels.chipLabel(today, today))
        assertEquals("明天", DateLabels.chipLabel(today.plusDays(1), today))
        assertEquals("周四", DateLabels.chipLabel(LocalDate.of(2026, 12, 3), today))
        assertEquals("12月8日", DateLabels.chipLabel(LocalDate.of(2026, 12, 8), today))
    }

    @Test
    fun completedAtUsesLocalTimeZone() {
        val zone = ZoneId.of("Asia/Shanghai")
        val completed = LocalDateTime.of(2026, 11, 29, 15, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        assertEquals("11月29日 15:30", DateLabels.completedAtLabel(completed, zone, today))
    }

    @Test
    fun utcConversionRoundTrips() {
        val date = LocalDate.of(2026, 11, 29)
        assertEquals(date, date.toUtcMillis().toLocalDateUtc())
    }
}
