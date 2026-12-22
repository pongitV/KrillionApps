package com.krillion.calendar

import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.EventRecurrence
import com.krillion.calendar.model.TimelineGridEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TimelineGridEngineTest {
    @Test
    fun buildsThreeDayBlocksWithDailyRecurrence() {
        val start = LocalDate.of(2026, 6, 1).toEpochDay()
        val daily = CalendarEvent(
            id = "d1",
            title = "Standup",
            dateEpochDay = start,
            startMinute = 9 * 60,
            endMinute = 9 * 60 + 30,
            recurrence = EventRecurrence.DAILY,
        )
        val allDay = CalendarEvent(
            id = "a1",
            title = "Holiday",
            dateEpochDay = start,
            allDay = true,
        )

        val blocks = TimelineGridEngine.buildThreeDayBlocks(listOf(daily, allDay), start)
        assertEquals(3, blocks.size)
        assertEquals(listOf(0, 1, 2), blocks.map { it.dayOffset })
    }

    @Test
    fun formatsTimeWithValidZoneAndFallsBackOnInvalidZone() {
        val day = LocalDate.of(2026, 6, 1).toEpochDay()
        val formatted = TimelineGridEngine.formatTimeInZone(day, 14 * 60 + 30, "America/Sao_Paulo")
        assertTrue(formatted.contains("14:30"))
        assertTrue(formatted.contains("Sao Paulo"))

        assertEquals("14:30", TimelineGridEngine.formatTimeInZone(day, 14 * 60 + 30, ""))
        assertEquals("14:30", TimelineGridEngine.formatTimeInZone(day, 14 * 60 + 30, "Invalid/Zone"))
    }
}
