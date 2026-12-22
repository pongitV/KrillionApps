package com.krillion.calendar.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TimelineBlock(
    val event: CalendarEvent,
    val dayOffset: Int,
    val startMinute: Int,
    val endMinute: Int,
)

/**
 * Motor puro para grade de linha do tempo de 3 dias e formatação de horário por fuso independente.
 */
object TimelineGridEngine {
    val commonTimeZones: List<String> = listOf(
        "",
        "UTC",
        "America/Sao_Paulo",
        "America/New_York",
        "America/Los_Angeles",
        "Europe/London",
        "Europe/Berlin",
        "Asia/Tokyo",
    )

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun buildThreeDayBlocks(
        events: List<CalendarEvent>,
        startEpochDay: Long,
    ): List<TimelineBlock> = buildList {
        for (offset in 0..2) {
            val day = startEpochDay + offset
            val dayEvents = CalendarEngine.eventsForDate(events, LocalDate.ofEpochDay(day))
            dayEvents.forEach { ev ->
                if (!ev.allDay) {
                    val start = ev.startMinute.coerceIn(0, 1439)
                    val end = ev.endMinute.coerceIn(start + 15, 1440)
                    add(TimelineBlock(event = ev, dayOffset = offset, startMinute = start, endMinute = end))
                }
            }
        }
    }

    fun resolveZone(timeZoneId: String): ZoneId =
        if (timeZoneId.isBlank()) {
            ZoneId.systemDefault()
        } else {
            runCatching { ZoneId.of(timeZoneId.trim()) }.getOrElse { ZoneId.systemDefault() }
        }

    fun formatTimeInZone(
        dateEpochDay: Long,
        minuteOfDay: Int,
        timeZoneId: String,
    ): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val localDate = LocalDate.ofEpochDay(dateEpochDay)
        val localTime = LocalTime.of(clamped / 60, clamped % 60)
        if (timeZoneId.isBlank()) {
            return localTime.format(timeFormatter)
        }
        val zone = runCatching { ZoneId.of(timeZoneId.trim()) }.getOrNull()
            ?: return localTime.format(timeFormatter)
        val zdt: ZonedDateTime = ZonedDateTime.of(localDate, localTime, zone)
        val shortLabel = zone.id.substringAfterLast('/').replace('_', ' ')
        return "${zdt.format(timeFormatter)} ($shortLabel)"
    }

    fun formatZoneOffset(timeZoneId: String, epochMillis: Long = System.currentTimeMillis()): String {
        if (timeZoneId.isBlank()) return ""
        val zone = runCatching { ZoneId.of(timeZoneId.trim()) }.getOrNull() ?: return ""
        val offset = zone.rules.getOffset(Instant.ofEpochMilli(epochMillis))
        return "UTC${offset.id.replace("Z", "+00:00")}"
    }
}
