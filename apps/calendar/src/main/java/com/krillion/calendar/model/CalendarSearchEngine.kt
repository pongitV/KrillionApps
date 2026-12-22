package com.krillion.calendar.model

import java.time.LocalDate

data class EventSearchOccurrence(
    val event: CalendarEvent,
    val occurrenceEpochDay: Long,
)

// Busca global expandindo ocorrências de eventos recorrentes dentro de uma janela segura
object CalendarSearchEngine {
    fun searchAcrossRecurrences(
        events: List<CalendarEvent>,
        query: String,
        startEpochDay: Long,
        windowDays: Int = 180,
        maxResults: Int = 50,
    ): List<EventSearchOccurrence> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val matchedEvents = events.filter { event ->
            event.title.lowercase().contains(q) ||
                event.description.lowercase().contains(q) ||
                event.location.lowercase().contains(q)
        }
        if (matchedEvents.isEmpty()) return emptyList()

        val startDate = LocalDate.ofEpochDay(startEpochDay)
        val safeWindow = windowDays.coerceIn(0, 730)
        val safeMax = maxResults.coerceIn(1, 200)
        val results = mutableListOf<EventSearchOccurrence>()

        for (offset in 0..safeWindow) {
            if (results.size >= safeMax) break
            val day = startDate.plusDays(offset.toLong())
            val dayEvents = CalendarEngine.eventsForDate(matchedEvents, day)
            for (ev in dayEvents) {
                if (results.size >= safeMax) break
                results.add(EventSearchOccurrence(event = ev, occurrenceEpochDay = day.toEpochDay()))
            }
        }
        return results
    }
}
