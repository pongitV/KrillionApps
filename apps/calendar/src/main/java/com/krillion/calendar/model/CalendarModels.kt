package com.krillion.calendar.model

import java.util.UUID

/**
 * Frequência de repetição suportada nos eventos locais e compatível com RRULE do iCalendar (.ics).
 */
enum class EventRecurrence {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

/**
 * Evento de calendário 100% local e offline.
 */
data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val location: String = "",
    val dateEpochDay: Long,
    val startMinute: Int = 9 * 60,
    val endMinute: Int = 10 * 60,
    val allDay: Boolean = false,
    val recurrence: EventRecurrence = EventRecurrence.NONE,
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Banco local de eventos do Krillion Calendar.
 */
data class CalendarDatabase(
    val schemaVersion: Int = 1,
    val events: List<CalendarEvent> = emptyList(),
)
