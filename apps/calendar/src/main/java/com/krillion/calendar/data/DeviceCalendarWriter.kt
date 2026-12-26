package com.krillion.calendar.data

import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.EventRecurrence
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Gravação opcional de eventos criados no Krillion Calendar diretamente no calendário primário
 * gravável do dispositivo (`CalendarContract.Events`).
 */
object DeviceCalendarWriter {
    fun insertEvent(context: Context, event: CalendarEvent): Long? = runCatching {
        val calendarId = findPrimaryWritableCalendarId(context) ?: return@runCatching null
        val zone = event.timeZoneId.takeIf { it.isNotBlank() }
            ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
            ?: ZoneId.systemDefault()
        val date = LocalDate.ofEpochDay(event.dateEpochDay)
        val startMs = if (event.allDay) {
            date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        } else {
            val st = LocalTime.of((event.startMinute / 60).coerceIn(0, 23), (event.startMinute % 60).coerceIn(0, 59))
            date.atTime(st).atZone(zone).toInstant().toEpochMilli()
        }
        val endMs = if (event.allDay) {
            date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        } else {
            val et = LocalTime.of((event.endMinute / 60).coerceIn(0, 23), (event.endMinute % 60).coerceIn(0, 59))
            date.atTime(et).atZone(zone).toInstant().toEpochMilli().coerceAtLeast(startMs + 60_000L)
        }
        val rrule = when (event.recurrence) {
            EventRecurrence.NONE -> null
            EventRecurrence.DAILY -> "FREQ=DAILY"
            EventRecurrence.WEEKLY -> "FREQ=WEEKLY"
            EventRecurrence.MONTHLY -> "FREQ=MONTHLY"
            EventRecurrence.YEARLY -> "FREQ=YEARLY"
        }
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, event.description)
            put(CalendarContract.Events.EVENT_LOCATION, event.location)
            put(CalendarContract.Events.DTSTART, startMs)
            put(CalendarContract.Events.DTEND, endMs)
            put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, if (event.allDay) "UTC" else zone.id)
            if (rrule != null) put(CalendarContract.Events.RRULE, rrule)
        }
        val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        uri?.lastPathSegment?.toLongOrNull()
    }.getOrNull()

    private fun findPrimaryWritableCalendarId(context: Context): Long? {
        val proj = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        )
        var fallbackId: Long? = null
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            proj,
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
            arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val isPrimary = c.getInt(1) == 1
                if (isPrimary) return id
                if (fallbackId == null) fallbackId = id
            }
        }
        return fallbackId
    }
}
