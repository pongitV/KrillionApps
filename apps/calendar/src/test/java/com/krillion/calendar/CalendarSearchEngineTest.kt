package com.krillion.calendar

import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.CalendarSearchEngine
import com.krillion.calendar.model.EventRecurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarSearchEngineTest {
    @Test
    fun expandsWeeklyRecurrenceAndCapsResults() {
        val start = LocalDate.of(2026, 12, 21).toEpochDay()
        val weekly = CalendarEvent(
            id = "e1",
            title = "Team Sync",
            location = "Room A",
            dateEpochDay = start,
            recurrence = EventRecurrence.WEEKLY,
        )
        val other = CalendarEvent(
            id = "e2",
            title = "Dentist",
            dateEpochDay = start + 2L,
            recurrence = EventRecurrence.NONE,
        )
        val hits = CalendarSearchEngine.searchAcrossRecurrences(
            events = listOf(weekly, other),
            query = "sync",
            startEpochDay = start,
            windowDays = 28,
        )
        assertEquals(5, hits.size)
        assertEquals(start, hits[0].occurrenceEpochDay)
        assertEquals(start + 7L, hits[1].occurrenceEpochDay)
        assertEquals(start + 28L, hits[4].occurrenceEpochDay)

        val capped = CalendarSearchEngine.searchAcrossRecurrences(
            events = listOf(weekly.copy(recurrence = EventRecurrence.DAILY)),
            query = "team",
            startEpochDay = start,
            windowDays = 100,
            maxResults = 10,
        )
        assertEquals(10, capped.size)
        assertTrue(capped.all { it.event.id == "e1" })
    }
}
