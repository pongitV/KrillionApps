package com.krillion.contacts.model

import android.content.Intent
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.ZoneOffset

// Ponte entre aniversários de contatos e eventos anuais no formato iCalendar / CalendarContract
object BirthdayCalendarBridge {
    private val FULL_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val SHORT_DATE_REGEX = Regex("^(\\d{2})-(\\d{2})$")

    fun parseMonthDay(birthday: String): Pair<Int, Int>? {
        val clean = birthday.trim()
        FULL_DATE_REGEX.matchEntire(clean)?.let { m ->
            val month = m.groupValues[2].toIntOrNull() ?: return null
            val day = m.groupValues[3].toIntOrNull() ?: return null
            if (month in 1..12 && day in 1..31) return month to day
        }
        SHORT_DATE_REGEX.matchEntire(clean)?.let { m ->
            val month = m.groupValues[1].toIntOrNull() ?: return null
            val day = m.groupValues[2].toIntOrNull() ?: return null
            if (month in 1..12 && day in 1..31) return month to day
        }
        return null
    }

    fun buildYearlyBirthdayIcs(
        contacts: List<ContactItem>,
        baseYear: Int = LocalDate.now().year,
    ): String = buildString {
        append("BEGIN:VCALENDAR\r\n")
        append("VERSION:2.0\r\n")
        append("PRODID:-//KrillionApps//Krillion Contacts//EN\r\n")
        contacts.forEach { contact ->
            val (month, day) = parseMonthDay(contact.birthday) ?: return@forEach
            val safeDate = runCatching { LocalDate.of(baseYear, month, day) }
                .getOrElse { LocalDate.of(baseYear, month, 28) }
            val dtStart = "%04d%02d%02d".format(safeDate.year, safeDate.monthValue, safeDate.dayOfMonth)
            val summary = escapeIcs("${contact.displayName} (Birthday)")
            append("BEGIN:VEVENT\r\n")
            append("UID:birthday-${contact.id}@krillion.local\r\n")
            append("DTSTART;VALUE=DATE:$dtStart\r\n")
            append("RRULE:FREQ=YEARLY\r\n")
            append("SUMMARY:$summary\r\n")
            append("END:VEVENT\r\n")
        }
        append("END:VCALENDAR\r\n")
    }

    fun buildInsertCalendarIntent(
        contact: ContactItem,
        baseYear: Int = LocalDate.now().year,
    ): Intent? {
        val (month, day) = parseMonthDay(contact.birthday) ?: return null
        val safeDate = runCatching { LocalDate.of(baseYear, month, day) }
            .getOrElse { LocalDate.of(baseYear, month, 28) }
        val startMillis = safeDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${contact.displayName} (Birthday)")
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
        }
    }

    private fun escapeIcs(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(",", "\\,")
        .replace(";", "\\;")
        .replace("\n", "\\n")
}
