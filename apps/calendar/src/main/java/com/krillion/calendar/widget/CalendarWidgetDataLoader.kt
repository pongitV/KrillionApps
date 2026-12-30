package com.krillion.calendar.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.krillion.calendar.R
import com.krillion.calendar.data.DeviceCalendarReader
import com.krillion.calendar.data.KrillionTasksCalendarReader
import com.krillion.calendar.model.CalendarDatabase
import com.krillion.calendar.model.CalendarEngine
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.CalendarJsonCodec
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfigStore
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

data class CalendarWidgetEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val allDay: Boolean,
    val location: String = "",
    val colorIndex: Int = 0,
)

object CalendarWidgetDataLoader {
    private const val DB_FILE_NAME = "krillion_calendar_db.json"

    private val EVENT_PALETTE = intArrayOf(
        Color.rgb(255, 109, 26),
        Color.rgb(14, 165, 233),
        Color.rgb(16, 185, 129),
        Color.rgb(139, 92, 246),
        Color.rgb(244, 63, 94),
        Color.rgb(245, 158, 11),
    )

    fun colorForIndex(colorIndex: Int): Int {
        val idx = colorIndex.mod(EVENT_PALETTE.size)
        return EVENT_PALETTE[idx]
    }

    fun loadLocalDatabase(context: Context): CalendarDatabase {
        val dbFile = File(context.filesDir, DB_FILE_NAME)
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return CalendarDatabase()
        return runCatching { CalendarJsonCodec.decode(raw) }.getOrDefault(CalendarDatabase())
    }

    fun loadEventsInRange(
        context: Context,
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int = 120,
    ): List<CalendarWidgetEvent> {
        if (endDate.isBefore(startDate)) return emptyList()
        val db = loadLocalDatabase(context)
        val taskEvents = KrillionTasksCalendarReader.readScheduledTasksSync(context)
        val systemEvents = loadSystemEventsInRange(context, startDate, endDate, limit)
        return expandAndMergeEvents(
            localEvents = db.events + taskEvents,
            systemEvents = systemEvents,
            startDate = startDate,
            endDate = endDate,
            limit = limit,
        )
    }

    internal fun expandAndMergeEvents(
        localEvents: List<CalendarEvent>,
        systemEvents: List<CalendarWidgetEvent>,
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int = 120,
    ): List<CalendarWidgetEvent> {
        val expanded = mutableListOf<CalendarWidgetEvent>()
        var day = startDate
        while (!day.isAfter(endDate)) {
            val matching = CalendarEngine.eventsForDate(localEvents, day)
            for (ev in matching) {
                expanded += CalendarWidgetEvent(
                    id = "${ev.id}_${day.toEpochDay()}",
                    title = ev.title.ifBlank { "Event" },
                    date = day,
                    startMinute = ev.startMinute,
                    endMinute = ev.endMinute,
                    allDay = ev.allDay,
                    location = ev.location,
                    colorIndex = ev.colorIndex,
                )
            }
            day = day.plusDays(1)
        }
        return (expanded + systemEvents)
            .distinctBy { "${it.title.trim().lowercase(Locale.US)}|${it.date.toEpochDay()}|${it.allDay}|${it.startMinute}" }
            .sortedWith(
                compareBy<CalendarWidgetEvent> { it.date }
                    .thenByDescending { it.allDay }
                    .thenBy { it.startMinute }
                    .thenBy { it.title.lowercase(Locale.US) },
            )
            .take(limit)
    }

    private fun loadSystemEventsInRange(
        context: Context,
        startDate: LocalDate,
        endDate: LocalDate,
        limit: Int,
    ): List<CalendarWidgetEvent> {
        val hasRead = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasRead) return emptyList()

        return runCatching {
            val zone = ZoneId.systemDefault()
            val startMs = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
            val endMs = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMs)
            ContentUris.appendId(builder, endMs)
            val disabledKeys = DeviceCalendarReader.readDisabledAccountKeys(context)
            val disabledCalIds = DeviceCalendarReader.readDisabledCalendarIds(context)
            val calAccountMap = DeviceCalendarReader.readCalendarAccountMap(context)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.CALENDAR_ID,
            )
            val results = mutableListOf<CalendarWidgetEvent>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                var idx = 0
                while (c.moveToNext() && idx < limit) {
                    val calId = c.getLong(6)
                    val accKey = calAccountMap[calId].orEmpty()
                    if (!DeviceCalendarReader.shouldIncludeCalendar(accKey, calId, disabledKeys, disabledCalIds)) continue

                    val eventId = c.getLong(0)
                    val title = c.getString(1).orEmpty().ifBlank { "Event" }
                    val beginMs = c.getLong(2)
                    val endInstMs = c.getLong(3)
                    val allDay = c.getInt(4) == 1
                    val location = c.getString(5).orEmpty()
                    val startZdt = Instant.ofEpochMilli(beginMs).atZone(if (allDay) ZoneOffset.UTC else zone)
                    val endZdt = Instant.ofEpochMilli(endInstMs.coerceAtLeast(beginMs)).atZone(if (allDay) ZoneOffset.UTC else zone)
                    val startMin = if (allDay) 0 else startZdt.hour * 60 + startZdt.minute
                    val endMin = if (allDay) 23 * 60 + 59 else (endZdt.hour * 60 + endZdt.minute).coerceAtLeast(startMin)
                    results += CalendarWidgetEvent(
                        id = "sys_${eventId}_$beginMs",
                        title = title,
                        date = startZdt.toLocalDate(),
                        startMinute = startMin,
                        endMinute = endMin,
                        allDay = allDay,
                        location = location,
                        colorIndex = (eventId.toInt() and 0x7FFFFFFF) % EVENT_PALETTE.size,
                    )
                    idx++
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    fun loadMonthEventCounts(context: Context, yearMonth: YearMonth): Map<LocalDate, Int> {
        val grid = CalendarEngine.buildMonthGrid(yearMonth)
        val events = loadEventsInRange(context, grid.first(), grid.last(), limit = 400)
        return events.groupingBy { it.date }.eachCount()
    }

    fun loadNextUpcomingEvent(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(),
    ): Pair<CalendarWidgetEvent, String>? {
        val events = loadEventsInRange(context, now.toLocalDate(), now.toLocalDate().plusDays(60), limit = 120)
        val next = findNextUpcoming(events, now) ?: return null
        val countdown = formatCountdown(next, now)
        return next to countdown
    }

    internal fun findNextUpcoming(
        events: List<CalendarWidgetEvent>,
        now: LocalDateTime,
    ): CalendarWidgetEvent? {
        val today = now.toLocalDate()
        val nowMin = now.hour * 60 + now.minute
        return events.firstOrNull { ev ->
            when {
                ev.date.isAfter(today) -> true
                ev.date.isBefore(today) -> false
                ev.allDay -> true
                else -> ev.endMinute >= nowMin || ev.startMinute >= nowMin
            }
        }
    }

    internal fun formatCountdown(event: CalendarWidgetEvent, now: LocalDateTime): String {
        val today = now.toLocalDate()
        val days = Duration.between(today.atStartOfDay(), event.date.atStartOfDay()).toDays()
        if (event.allDay) {
            return when {
                days <= 0L -> "Today"
                days == 1L -> "Tomorrow"
                else -> "In ${days}d"
            }
        }
        val eventStart = event.date.atTime(
            (event.startMinute / 60).coerceIn(0, 23),
            (event.startMinute % 60).coerceIn(0, 59),
        )
        if (!eventStart.isAfter(now)) {
            return "Now"
        }
        val mins = Duration.between(now, eventStart).toMinutes()
        val hours = mins / 60
        val remMins = mins % 60
        return when {
            mins < 60 -> "In ${mins}m"
            days == 0L && remMins == 0L -> "In ${hours}h"
            days == 0L -> "In ${hours}h ${remMins}m"
            days == 1L -> "Tomorrow"
            else -> "In ${days}d"
        }
    }

    fun endDateForMode(startDate: LocalDate, mode: String): LocalDate = when (mode) {
        "today" -> startDate
        "next_14_days" -> startDate.plusDays(13)
        "next_30_days", "upcoming" -> startDate.plusDays(29)
        "month" -> startDate.withDayOfMonth(startDate.lengthOfMonth())
        else -> startDate.plusDays(6)
    }

    fun formatTimeRange(event: CalendarWidgetEvent, allDayLabel: String): String {
        if (event.allDay) return allDayLabel
        val start = String.format(Locale.US, "%02d:%02d", event.startMinute / 60, event.startMinute % 60)
        val end = String.format(Locale.US, "%02d:%02d", event.endMinute / 60, event.endMinute % 60)
        return if (event.endMinute > event.startMinute) "$start - $end" else start
    }
}

object CalendarWidgetUpdater {
    @Suppress("DEPRECATION")
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return

        val listIds = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
        listIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "week")
            CalendarWidgetProvider.renderWidget(context, manager, id, cfg)
        }
        if (listIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(listIds, R.id.cal_events_list_view)
        }

        val monthIds = manager.getAppWidgetIds(ComponentName(context, CalendarMonthWidgetProvider::class.java))
        monthIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "month")
            CalendarMonthWidgetProvider.renderWidget(context, manager, id, cfg)
        }

        val scheduleIds = manager.getAppWidgetIds(ComponentName(context, CalendarScheduleWidgetProvider::class.java))
        scheduleIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "next_7_days")
            CalendarScheduleWidgetProvider.renderWidget(context, manager, id, cfg)
        }
        if (scheduleIds.isNotEmpty()) {
            manager.notifyAppWidgetViewDataChanged(scheduleIds, R.id.cal_schedule_list_view)
        }

        val nextIds = manager.getAppWidgetIds(ComponentName(context, CalendarNextEventWidgetProvider::class.java))
        nextIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "next_event")
            CalendarNextEventWidgetProvider.renderWidget(context, manager, id, cfg)
        }
    }
}
