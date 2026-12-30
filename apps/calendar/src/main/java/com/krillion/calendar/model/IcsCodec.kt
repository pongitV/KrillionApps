package com.krillion.calendar.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Codec iCalendar (RFC 5545 `.ics`) em Kotlin puro para interoperabilidade local com outros calendários.
 */
object IcsCodec {
    private val DATE_BASIC = DateTimeFormatter.BASIC_ISO_DATE

    fun exportToIcs(events: List<CalendarEvent>): String = buildString {
        appendLine("BEGIN:VCALENDAR")
        appendLine("VERSION:2.0")
        appendLine("PRODID:-//KrillionApps//Krillion Calendar 0.1//EN")
        appendLine("CALSCALE:GREGORIAN")

        for (event in events) {
            val date = LocalDate.ofEpochDay(event.dateEpochDay)
            val dateStr = date.format(DATE_BASIC)
            appendLine("BEGIN:VEVENT")
            append("UID:").appendLine(event.id)
            append("SUMMARY:").appendLine(escapeText(event.title))
            if (event.description.isNotBlank()) {
                append("DESCRIPTION:").appendLine(escapeText(event.description))
            }
            if (event.location.isNotBlank()) {
                append("LOCATION:").appendLine(escapeText(event.location))
            }
            if (event.allDay) {
                append("DTSTART;VALUE=DATE:").appendLine(dateStr)
                append("DTEND;VALUE=DATE:").appendLine(date.plusDays(1).format(DATE_BASIC))
            } else {
                append("DTSTART:").append(dateStr).append('T')
                    .append("%02d%02d00".format(event.startMinute / 60, event.startMinute % 60)).appendLine()
                append("DTEND:").append(dateStr).append('T')
                    .append("%02d%02d00".format(event.endMinute / 60, event.endMinute % 60)).appendLine()
            }
            when (event.recurrence) {
                EventRecurrence.NONE -> Unit
                EventRecurrence.DAILY -> appendLine("RRULE:FREQ=DAILY")
                EventRecurrence.WEEKLY -> appendLine("RRULE:FREQ=WEEKLY")
                EventRecurrence.MONTHLY -> appendLine("RRULE:FREQ=MONTHLY")
                EventRecurrence.YEARLY -> appendLine("RRULE:FREQ=YEARLY")
                EventRecurrence.CUSTOM_DAYS -> appendLine("RRULE:FREQ=DAILY;INTERVAL=${event.customRecurrenceDays.coerceAtLeast(1)}")
            }
            appendLine("END:VEVENT")
        }

        appendLine("END:VCALENDAR")
    }

    fun importFromIcs(rawIcs: String): List<CalendarEvent> {
        // Desdobra linhas continuadas (RFC 5545 line folding)
        val unfolded = rawIcs
            .replace("\r\n", "\n")
            .replace("\n ", "")
            .replace("\n\t", "")

        val events = mutableListOf<CalendarEvent>()
        var inEvent = false
        var uid: String? = null
        var title = ""
        var description = ""
        var location = ""
        var dateEpochDay: Long? = null
        var startMinute = 9 * 60
        var endMinute = 10 * 60
        var allDay = false
        var recurrence = EventRecurrence.NONE

        for (rawLine in unfolded.lineSequence()) {
            val line = rawLine.trim()
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    uid = null
                    title = ""
                    description = ""
                    location = ""
                    dateEpochDay = null
                    startMinute = 9 * 60
                    endMinute = 10 * 60
                    allDay = false
                    recurrence = EventRecurrence.NONE
                }

                line == "END:VEVENT" && inEvent -> {
                    inEvent = false
                    val resolvedDate = dateEpochDay
                    if (resolvedDate != null && title.isNotBlank()) {
                        events += CalendarEvent(
                            id = uid?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
                            title = title,
                            description = description,
                            location = location,
                            dateEpochDay = resolvedDate,
                            startMinute = startMinute,
                            endMinute = endMinute.coerceAtLeast(startMinute),
                            allDay = allDay,
                            recurrence = recurrence,
                        )
                    }
                }

                inEvent -> {
                    val colonIdx = line.indexOf(':')
                    if (colonIdx <= 0) continue
                    val keyPart = line.substring(0, colonIdx)
                    val value = line.substring(colonIdx + 1)
                    val baseKey = keyPart.substringBefore(';').uppercase()

                    when (baseKey) {
                        "UID" -> uid = value.trim()
                        "SUMMARY" -> title = unescapeText(value)
                        "DESCRIPTION" -> description = unescapeText(value)
                        "LOCATION" -> location = unescapeText(value)
                        "DTSTART" -> {
                            val parsed = parseIcsDateTime(value, keyPart)
                            if (parsed != null) {
                                dateEpochDay = parsed.first
                                val parsedMin = parsed.second
                                allDay = parsedMin == null
                                if (parsedMin != null) startMinute = parsedMin
                            }
                        }

                        "DTEND" -> {
                            val parsed = parseIcsDateTime(value, keyPart)
                            val parsedEndMin = parsed?.second
                            if (parsedEndMin != null) {
                                endMinute = parsedEndMin
                            }
                        }

                        "RRULE" -> {
                            recurrence = when {
                                value.contains("FREQ=DAILY", ignoreCase = true) -> EventRecurrence.DAILY
                                value.contains("FREQ=WEEKLY", ignoreCase = true) -> EventRecurrence.WEEKLY
                                value.contains("FREQ=MONTHLY", ignoreCase = true) -> EventRecurrence.MONTHLY
                                value.contains("FREQ=YEARLY", ignoreCase = true) -> EventRecurrence.YEARLY
                                else -> EventRecurrence.NONE
                            }
                        }
                    }
                }
            }
        }
        return events
    }

    private fun parseIcsDateTime(value: String, keyPart: String): Pair<Long, Int?>? {
        val clean = value.trim().removeSuffix("Z")
        val datePart = clean.take(8)
        val date = runCatching { LocalDate.parse(datePart, DATE_BASIC) }.getOrNull() ?: return null
        val isDateOnly = keyPart.contains("VALUE=DATE", ignoreCase = true) || !clean.contains('T')
        if (isDateOnly) return date.toEpochDay() to null

        val timePart = clean.substringAfter('T', "")
        if (timePart.length < 4) return date.toEpochDay() to null
        val hour = timePart.substring(0, 2).toIntOrNull()?.coerceIn(0, 23) ?: 0
        val minute = timePart.substring(2, 4).toIntOrNull()?.coerceIn(0, 59) ?: 0
        return date.toEpochDay() to (hour * 60 + minute)
    }

    private fun escapeText(text: String): String =
        text.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    private fun unescapeText(text: String): String =
        text.replace("\\n", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
}
