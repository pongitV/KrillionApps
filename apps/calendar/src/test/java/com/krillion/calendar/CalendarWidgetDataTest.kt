package com.krillion.calendar

import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.EventRecurrence
import com.krillion.calendar.widget.CalendarWidgetDataLoader
import com.krillion.calendar.widget.CalendarWidgetEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class CalendarWidgetDataTest {
    @Test
    fun expandsRecurringEventsAndDeduplicates() {
        val start = LocalDate.of(2026, 12, 29)
        val end = start.plusDays(4)
        val local = listOf(
            CalendarEvent(
                id = "rec_1",
                title = "Standup",
                dateEpochDay = start.toEpochDay(),
                startMinute = 9 * 60,
                endMinute = 9 * 60 + 30,
                recurrence = EventRecurrence.DAILY,
            ),
        )
        val sysDup = listOf(
            CalendarWidgetEvent(
                id = "sys_1",
                title = "standup",
                date = start,
                startMinute = 9 * 60,
                endMinute = 9 * 60 + 30,
                allDay = false,
            ),
        )
        val merged = CalendarWidgetDataLoader.expandAndMergeEvents(local, sysDup, start, end)
        assertEquals(5, merged.size)
        assertEquals(start, merged.first().date)
        assertEquals(end, merged.last().date)
    }

    @Test
    fun findsNextUpcomingAndFormatsCountdown() {
        val now = LocalDateTime.of(2026, 12, 29, 10, 0)
        val events = listOf(
            CalendarWidgetEvent("past", "Past", now.toLocalDate(), 8 * 60, 9 * 60, false),
            CalendarWidgetEvent("next", "Lunch", now.toLocalDate(), 12 * 60 + 15, 13 * 60, false),
            CalendarWidgetEvent("later", "Dinner", now.toLocalDate().plusDays(1), 20 * 60, 21 * 60, false),
        )
        val next = CalendarWidgetDataLoader.findNextUpcoming(events, now)
        assertNotNull(next)
        assertEquals("next", next?.id)
        assertEquals("In 2h 15m", CalendarWidgetDataLoader.formatCountdown(next!!, now))
        assertEquals("Tomorrow", CalendarWidgetDataLoader.formatCountdown(events.last(), now))
    }

    @Test
    fun endDateForModeHandlesAllRanges() {
        val d = LocalDate.of(2026, 12, 10)
        assertEquals(d, CalendarWidgetDataLoader.endDateForMode(d, "today"))
        assertEquals(d.plusDays(6), CalendarWidgetDataLoader.endDateForMode(d, "week"))
        assertEquals(d.plusDays(13), CalendarWidgetDataLoader.endDateForMode(d, "next_14_days"))
        assertEquals(d.plusDays(29), CalendarWidgetDataLoader.endDateForMode(d, "upcoming"))
        assertEquals(LocalDate.of(2026, 12, 31), CalendarWidgetDataLoader.endDateForMode(d, "month"))
        assertTrue(CalendarWidgetDataLoader.formatTimeRange(
            CalendarWidgetEvent("a", "Trip", d, 0, 0, true),
            "All day",
        ) == "All day")
    }
}
