package com.krillion.calendar.model

import com.krillion.core.common.KrillionFilterItem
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
    CUSTOM_DAYS,
}

/**
 * Evento de calendário local e offline.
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
    val customRecurrenceDays: Int = 1,
    val categoryId: String = "personal",
    val reminderMinutesBefore: Int? = null,
    val colorIndex: Int = 0,
    val timeZoneId: String = "",
    val deviceEventId: Long? = null,
    val deviceCalendarId: Long? = null,
    val sourceAccountKey: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isReadOnly: Boolean = false,
)

/**
 * Categorias editáveis padrão do Krillion Calendar.
 */
fun defaultCalendarCategories(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "personal", label = "Personal", rule = "0"),
    KrillionFilterItem(id = "work", label = "Work", rule = "1"),
    KrillionFilterItem(id = "health", label = "Health", rule = "2"),
    KrillionFilterItem(id = "birthdays", label = "Birthdays", rule = "3"),
)

/**
 * Banco local de eventos e categorias editáveis do Krillion Calendar.
 */
data class CalendarDatabase(
    val schemaVersion: Int = 2,
    val events: List<CalendarEvent> = emptyList(),
    val filters: List<KrillionFilterItem> = defaultCalendarCategories(),
)
