package com.krillion.calendar

import com.krillion.calendar.model.CalendarDatabase
import com.krillion.calendar.model.CalendarEngine
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.CalendarJsonCodec
import com.krillion.calendar.model.EventRecurrence
import com.krillion.calendar.model.IcsCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarEngineTest {
    @Test
    fun buildsFortyTwoCellMonthGridCorrectly() {
        val grid = CalendarEngine.buildMonthGrid(YearMonth.of(2026, 12))
        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2026, 11, 29), grid.first()) // Domingo anterior a 1/12/2026 (Terça)
        assertTrue(grid.contains(LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun expandsRecurringEventsAndOrdersDaySchedule() {
        val start = LocalDate.of(2026, 1, 31)
        val monthly = CalendarEvent(
            id = "e1",
            title = "Pay Bills",
            dateEpochDay = start.toEpochDay(),
            startMinute = 14 * 60,
            endMinute = 15 * 60,
            recurrence = EventRecurrence.MONTHLY,
        )
        val allDay = CalendarEvent(
            id = "e2",
            title = "Holiday",
            dateEpochDay = LocalDate.of(2026, 2, 28).toEpochDay(),
            allDay = true,
        )

        val feb28Events = CalendarEngine.eventsForDate(listOf(monthly, allDay), LocalDate.of(2026, 2, 28))
        assertEquals(listOf("e2", "e1"), feb28Events.map { it.id })
        assertFalse(CalendarEngine.occursOnDate(monthly, LocalDate.of(2026, 2, 27)))
    }

    @Test
    fun filtersUpcomingAgendaAndExportsMarkdown() {
        val base = LocalDate.of(2026, 12, 3)
        val event = CalendarEvent(
            id = "e1",
            title = "Team Sync",
            location = "Room B",
            description = "Roadmap review",
            dateEpochDay = base.toEpochDay(),
            startMinute = 10 * 60,
            endMinute = 11 * 60,
            recurrence = EventRecurrence.WEEKLY,
        )
        val agenda = CalendarEngine.upcomingAgenda(listOf(event), fromDate = base, daysAhead = 14, query = "room")
        assertEquals(3, agenda.size) // dia 0, dia +7, dia +14

        val md = CalendarEngine.toMarkdown(event)
        assertTrue(md.contains("# Team Sync"))
        assertTrue(md.contains("10:00 - 11:00"))
        assertTrue(md.contains("Room B"))
    }

    @Test
    fun roundTripsIcsAndJsonCodecs() {
        val baseDay = LocalDate.of(2026, 12, 10).toEpochDay()
        val events = listOf(
            CalendarEvent(
                id = "ics-1",
                title = "Kernel Meetup",
                description = "Linux talk, offline",
                location = "Lab 2",
                dateEpochDay = baseDay,
                startMinute = 18 * 60 + 30,
                endMinute = 20 * 60,
                recurrence = EventRecurrence.WEEKLY,
            ),
            CalendarEvent(
                id = "ics-2",
                title = "Vacation Day",
                dateEpochDay = baseDay + 1,
                allDay = true,
            ),
        )

        val ics = IcsCodec.exportToIcs(events)
        val parsedIcs = IcsCodec.importFromIcs(ics)
        assertEquals(2, parsedIcs.size)
        assertEquals("Kernel Meetup", parsedIcs[0].title)
        assertEquals("Linux talk, offline", parsedIcs[0].description)
        assertEquals(EventRecurrence.WEEKLY, parsedIcs[0].recurrence)
        assertTrue(parsedIcs[1].allDay)

        val json = CalendarJsonCodec.encode(CalendarDatabase(events = events))
        val parsedJson = CalendarJsonCodec.decode(json)
        assertEquals(2, parsedJson.events.size)
        assertEquals(18 * 60 + 30, parsedJson.events[0].startMinute)
        assertTrue(parsedJson.filters.isNotEmpty())

        val slots = CalendarEngine.findFreeSlots(
            eventsOnDay = listOf(events[0].copy(dateEpochDay = baseDay, startMinute = 9 * 60, endMinute = 11 * 60)),
            dayStartMinute = 8 * 60,
            dayEndMinute = 14 * 60,
        )
        assertEquals(listOf(8 * 60 to 9 * 60, 11 * 60 to 14 * 60), slots)
        assertEquals(7, CalendarEngine.buildWeekDays(LocalDate.of(2026, 12, 10)).size)
        assertEquals(3L, CalendarEngine.daysUntil(baseDay + 3, baseDay))
    }

    @Test
    fun supportsCustomDaysRecurrenceAndDeviceSyncFields() {
        val baseDay = LocalDate.of(2026, 12, 1).toEpochDay()
        val ev = CalendarEvent(
            id = "sync-1",
            title = "Every 3 Days",
            dateEpochDay = baseDay,
            recurrence = EventRecurrence.CUSTOM_DAYS,
            customRecurrenceDays = 3,
            deviceEventId = 4201L,
            deviceCalendarId = 7L,
            sourceAccountKey = "com.google|user@example.com",
        )
        assertTrue(CalendarEngine.occursOnDate(ev, LocalDate.of(2026, 12, 1)))
        assertFalse(CalendarEngine.occursOnDate(ev, LocalDate.of(2026, 12, 2)))
        assertFalse(CalendarEngine.occursOnDate(ev, LocalDate.of(2026, 12, 3)))
        assertTrue(CalendarEngine.occursOnDate(ev, LocalDate.of(2026, 12, 4)))

        val decoded = CalendarJsonCodec.decode(CalendarJsonCodec.encode(CalendarDatabase(events = listOf(ev))))
        val roundTripped = decoded.events.first()
        assertEquals(EventRecurrence.CUSTOM_DAYS, roundTripped.recurrence)
        assertEquals(3, roundTripped.customRecurrenceDays)
        assertEquals(4201L, roundTripped.deviceEventId)
        assertEquals(7L, roundTripped.deviceCalendarId)
        assertEquals("com.google|user@example.com", roundTripped.sourceAccountKey)

        val ics = IcsCodec.exportToIcs(listOf(ev))
        assertTrue(ics.contains("RRULE:FREQ=DAILY;INTERVAL=3"))
    }

    @Test
    fun filtersDisabledAccountsAndSubCalendars() {
        val disabledAccounts = setOf("com.google|blocked@example.com")
        val disabledCalendarIds = setOf(10L, 25L)

        assertTrue(
            com.krillion.calendar.data.DeviceCalendarReader.shouldIncludeCalendar(
                accountKey = "com.google|main@example.com",
                calendarId = 1L,
                disabledAccountKeys = disabledAccounts,
                disabledCalendarIds = disabledCalendarIds,
            ),
        )
        assertFalse(
            com.krillion.calendar.data.DeviceCalendarReader.shouldIncludeCalendar(
                accountKey = "com.google|blocked@example.com",
                calendarId = 1L,
                disabledAccountKeys = disabledAccounts,
                disabledCalendarIds = disabledCalendarIds,
            ),
        )
        assertFalse(
            com.krillion.calendar.data.DeviceCalendarReader.shouldIncludeCalendar(
                accountKey = "com.google|main@example.com",
                calendarId = 10L,
                disabledAccountKeys = disabledAccounts,
                disabledCalendarIds = disabledCalendarIds,
            ),
        )
        assertTrue(
            com.krillion.calendar.data.DeviceCalendarReader.shouldIncludeCalendar(
                accountKey = "com.google|main@example.com",
                calendarId = null,
                disabledAccountKeys = disabledAccounts,
                disabledCalendarIds = disabledCalendarIds,
            ),
        )
        assertFalse(
            com.krillion.calendar.data.DeviceCalendarReader.shouldIncludeCalendar(
                accountKey = "com.google|blocked@example.com",
                calendarId = null,
                disabledAccountKeys = disabledAccounts,
                disabledCalendarIds = disabledCalendarIds,
            ),
        )
    }

    @Test
    fun formatsCalendarTargetsAndResolvesDefaultTarget() {
        assertEquals(
            "Personal (user@gmail.com)",
            com.krillion.calendar.data.DeviceCalendarReader.formatCalendarTargetLabel("Personal", "user@gmail.com"),
        )
        assertEquals(
            "user@gmail.com",
            com.krillion.calendar.data.DeviceCalendarReader.formatCalendarTargetLabel("user@gmail.com", "user@gmail.com"),
        )
        assertEquals(
            "user@gmail.com",
            com.krillion.calendar.data.DeviceCalendarReader.formatCalendarTargetLabel("", "user@gmail.com"),
        )

        val writable = listOf(10L, 20L, 30L)
        assertEquals(
            null,
            com.krillion.calendar.data.DeviceCalendarReader.resolveDefaultTargetCalendarId(
                savedTargetCalendarId = -1L,
                defaultToDeviceCalendar = true,
                writableCalendarIds = writable,
                disabledCalendarIds = emptySet(),
            ),
        )
        assertEquals(
            20L,
            com.krillion.calendar.data.DeviceCalendarReader.resolveDefaultTargetCalendarId(
                savedTargetCalendarId = 20L,
                defaultToDeviceCalendar = false,
                writableCalendarIds = writable,
                disabledCalendarIds = emptySet(),
            ),
        )
        assertEquals(
            20L,
            com.krillion.calendar.data.DeviceCalendarReader.resolveDefaultTargetCalendarId(
                savedTargetCalendarId = 999L,
                defaultToDeviceCalendar = true,
                writableCalendarIds = writable,
                disabledCalendarIds = setOf(10L),
            ),
        )
        assertEquals(
            null,
            com.krillion.calendar.data.DeviceCalendarReader.resolveDefaultTargetCalendarId(
                savedTargetCalendarId = Long.MIN_VALUE,
                defaultToDeviceCalendar = false,
                writableCalendarIds = writable,
                disabledCalendarIds = emptySet(),
            ),
        )
    }
}
