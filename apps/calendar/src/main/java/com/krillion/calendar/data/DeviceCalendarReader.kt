package com.krillion.calendar.data

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import com.krillion.calendar.model.CalendarEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * Leitor local somente leitura dos calendários sincronizados no Android (incluindo Google Calendar
 * e aniversários de contatos) via `CalendarContract`.
 */
object DeviceCalendarReader {
    suspend fun readInstances(
        context: Context,
        startMillis: Long,
        endMillis: Long,
    ): List<CalendarEvent> = withContext(Dispatchers.IO) {
        runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMillis)
            ContentUris.appendId(builder, endMillis)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            )
            val zone = ZoneId.systemDefault()
            val out = mutableListOf<CalendarEvent>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                val idCol = c.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleCol = c.getColumnIndex(CalendarContract.Instances.TITLE)
                val descCol = c.getColumnIndex(CalendarContract.Instances.DESCRIPTION)
                val beginCol = c.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endCol = c.getColumnIndex(CalendarContract.Instances.END)
                val allDayCol = c.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val locCol = c.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val calNameCol = c.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                var count = 0
                while (c.moveToNext() && count < 400) {
                    val eventId = if (idCol >= 0) c.getLong(idCol) else count.toLong()
                    val title = (if (titleCol >= 0) c.getString(titleCol) else null).orEmpty().ifBlank { "Event" }
                    val begin = if (beginCol >= 0) c.getLong(beginCol) else continue
                    val end = if (endCol >= 0) c.getLong(endCol) else begin
                    val allDay = if (allDayCol >= 0) c.getInt(allDayCol) == 1 else false
                    val desc = (if (descCol >= 0) c.getString(descCol) else null).orEmpty()
                    val loc = (if (locCol >= 0) c.getString(locCol) else null).orEmpty()
                    val calName = (if (calNameCol >= 0) c.getString(calNameCol) else null).orEmpty()
                    val startZdt = Instant.ofEpochMilli(begin).atZone(if (allDay) java.time.ZoneOffset.UTC else zone)
                    val endZdt = Instant.ofEpochMilli(end).atZone(if (allDay) java.time.ZoneOffset.UTC else zone)
                    val note = listOfNotNull(
                        calName.takeIf { it.isNotBlank() }?.let { "[$it]" },
                        desc.takeIf { it.isNotBlank() },
                    ).joinToString(" ")
                    out += CalendarEvent(
                        id = "gcal_${eventId}_$begin",
                        title = title,
                        description = note,
                        location = loc,
                        dateEpochDay = startZdt.toLocalDate().toEpochDay(),
                        allDay = allDay,
                        startMinute = startZdt.hour * 60 + startZdt.minute,
                        endMinute = (endZdt.hour * 60 + endZdt.minute).coerceAtLeast(startZdt.hour * 60 + startZdt.minute),
                        categoryId = "personal",
                    )
                    count++
                }
            }
            out
        }.getOrDefault(emptyList())
    }
}
