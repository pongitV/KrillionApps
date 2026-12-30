package com.krillion.calendar.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.EventRecurrence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class DeviceDeleteOutcome {
    DELETED,
    READ_ONLY,
    FAILED,
}

data class DeviceWriteResult(
    val eventId: Long,
    val calendarId: Long,
    val accountName: String,
    val accountType: String,
)

/**
 * Gravacao, edicao e exclusao bidirecional de eventos no calendario do dispositivo / Google Calendar
 * (`CalendarContract.Events`).
 */
object DeviceCalendarWriter {
    suspend fun insertEvent(
        context: Context,
        event: CalendarEvent,
        preferredCalendarId: Long? = null,
        disabledAccountKeys: Set<String> = DeviceCalendarReader.readDisabledAccountKeys(context),
        disabledCalendarIds: Set<Long> = DeviceCalendarReader.readDisabledCalendarIds(context),
    ): DeviceWriteResult? = withContext(Dispatchers.IO) {
        runCatching {
            val target = (preferredCalendarId?.let { findWritableCalendarById(context, it) })
                ?: findPrimaryWritableCalendar(context, disabledAccountKeys, disabledCalendarIds)
                ?: return@runCatching null
            val values = buildEventContentValues(event, includeCalendarId = target.first)
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val eventId = uri?.lastPathSegment?.toLongOrNull() ?: return@runCatching null
            if (target.third == "com.google") {
                DeviceCalendarReader.requestGoogleCalendarSync(target.second, target.third)
            }
            DeviceWriteResult(
                eventId = eventId,
                calendarId = target.first,
                accountName = target.second,
                accountType = target.third,
            )
        }.getOrNull()
    }

    suspend fun updateEvent(context: Context, deviceEventId: Long, event: CalendarEvent): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val calInfo = lookupEventCalendar(context, deviceEventId)
                if (calInfo != null && !calInfo.third) return@runCatching false
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, deviceEventId)
                val values = buildEventContentValues(event, includeCalendarId = null)
                val rows = context.contentResolver.update(uri, values, null, null)
                if (rows > 0 && calInfo != null && calInfo.second == "com.google") {
                    DeviceCalendarReader.requestGoogleCalendarSync(calInfo.first, calInfo.second)
                }
                rows > 0
            }.getOrDefault(false)
        }

    suspend fun deleteEvent(context: Context, deviceEventId: Long): DeviceDeleteOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                val calInfo = lookupEventCalendar(context, deviceEventId)
                if (calInfo != null && !calInfo.third) {
                    return@runCatching DeviceDeleteOutcome.READ_ONLY
                }
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, deviceEventId)
                var rows = context.contentResolver.delete(uri, null, null)
                if (rows <= 0) {
                    rows = context.contentResolver.delete(
                        CalendarContract.Events.CONTENT_URI,
                        "${CalendarContract.Events._ID} = ?",
                        arrayOf(deviceEventId.toString()),
                    )
                }
                if (rows > 0) {
                    if (calInfo != null && calInfo.second == "com.google") {
                        DeviceCalendarReader.requestGoogleCalendarSync(calInfo.first, calInfo.second)
                    }
                    DeviceDeleteOutcome.DELETED
                } else {
                    DeviceDeleteOutcome.FAILED
                }
            }.getOrDefault(DeviceDeleteOutcome.FAILED)
        }

    private fun buildEventContentValues(event: CalendarEvent, includeCalendarId: Long?): ContentValues {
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
            EventRecurrence.CUSTOM_DAYS -> "FREQ=DAILY;INTERVAL=${event.customRecurrenceDays.coerceAtLeast(1)}"
        }
        return ContentValues().apply {
            if (includeCalendarId != null) put(CalendarContract.Events.CALENDAR_ID, includeCalendarId)
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, event.description)
            put(CalendarContract.Events.EVENT_LOCATION, event.location)
            put(CalendarContract.Events.DTSTART, startMs)
            put(CalendarContract.Events.DTEND, endMs)
            put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, if (event.allDay) "UTC" else zone.id)
            if (rrule != null) put(CalendarContract.Events.RRULE, rrule) else putNull(CalendarContract.Events.RRULE)
        }
    }

    private fun lookupEventCalendar(context: Context, deviceEventId: Long): Triple<String, String, Boolean>? {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, deviceEventId)
        val calId = context.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Events.CALENDAR_ID),
            null,
            null,
            null,
        )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null } ?: return null
        val calUri = ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, calId)
        return context.contentResolver.query(
            calUri,
            arrayOf(
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            ),
            null,
            null,
            null,
        )?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getString(0).orEmpty()
                val t = c.getString(1).orEmpty()
                val access = if (c.isNull(2)) 0 else c.getInt(2)
                val writable = access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR
                if (n.isNotBlank() && t.isNotBlank()) Triple(n, t, writable) else null
            } else null
        }
    }

    private fun findWritableCalendarById(
        context: Context,
        calendarId: Long,
    ): Triple<Long, String, String>? {
        val proj = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
        )
        return context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            proj,
            "${CalendarContract.Calendars._ID} = ? AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
            arrayOf(calendarId.toString(), CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
            null,
        )?.use { c ->
            if (c.moveToFirst()) {
                val id = c.getLong(0)
                val accName = c.getString(1).orEmpty().trim()
                val accType = c.getString(2).orEmpty().trim()
                Triple(id, accName, accType)
            } else null
        }
    }

    private fun findPrimaryWritableCalendar(
        context: Context,
        disabledAccountKeys: Set<String>,
        disabledCalendarIds: Set<Long>,
    ): Triple<Long, String, String>? {
        val proj = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
        )
        var primaryGoogle: Triple<Long, String, String>? = null
        var anyGoogle: Triple<Long, String, String>? = null
        var fallback: Triple<Long, String, String>? = null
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
                val accName = c.getString(2).orEmpty().trim()
                val accType = c.getString(3).orEmpty().trim()
                val key = if (accName.isNotBlank() && accType.isNotBlank()) "$accType|$accName" else ""
                if (!DeviceCalendarReader.shouldIncludeCalendar(key, id, disabledAccountKeys, disabledCalendarIds)) continue
                val triple = Triple(id, accName, accType)
                if (accType == "com.google") {
                    if (isPrimary && primaryGoogle == null) primaryGoogle = triple
                    if (anyGoogle == null) anyGoogle = triple
                }
                if (isPrimary && fallback == null) fallback = triple
                if (fallback == null) fallback = triple
            }
        }
        return primaryGoogle ?: anyGoogle ?: fallback
    }
}
