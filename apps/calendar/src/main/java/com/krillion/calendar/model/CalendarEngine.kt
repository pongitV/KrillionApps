package com.krillion.calendar.model

import com.krillion.core.common.KrillionShareHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields

/**
 * Representa uma ocorrência expandida em um dia específico (para agenda ou grid mensal).
 */
data class CalendarOccurrence(
    val event: CalendarEvent,
    val date: LocalDate,
)

/**
 * Motor puro de grade mensal, expansão de recorrências e resumo Markdown do calendário.
 */
object CalendarEngine {
    /**
     * Gera as 42 células (6 semanas x 7 colunas, Domingo..Sábado) para exibir [yearMonth] sem saltos.
     */
    fun buildMonthGrid(
        yearMonth: YearMonth,
        firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    ): List<LocalDate> {
        val firstOfMonth = yearMonth.atDay(1)
        val shift = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val gridStart = firstOfMonth.minusDays(shift.toLong())
        return List(42) { index -> gridStart.plusDays(index.toLong()) }
    }

    /**
     * Verifica se [event] ocorre em [date] considerando a regra de repetição configurada.
     */
    fun occursOnDate(event: CalendarEvent, date: LocalDate): Boolean {
        val startDate = LocalDate.ofEpochDay(event.dateEpochDay)
        if (date.isBefore(startDate)) return false
        return when (event.recurrence) {
            EventRecurrence.NONE -> date == startDate
            EventRecurrence.DAILY -> true
            EventRecurrence.WEEKLY -> date.dayOfWeek == startDate.dayOfWeek
            EventRecurrence.MONTHLY -> {
                val expectedDay = startDate.dayOfMonth.coerceAtMost(date.lengthOfMonth())
                date.dayOfMonth == expectedDay
            }
            EventRecurrence.YEARLY -> {
                date.month == startDate.month &&
                    date.dayOfMonth == startDate.dayOfMonth.coerceAtMost(date.lengthOfMonth())
            }
            EventRecurrence.CUSTOM_DAYS -> {
                val interval = event.customRecurrenceDays.coerceAtLeast(1).toLong()
                ((date.toEpochDay() - startDate.toEpochDay()) % interval) == 0L
            }
        }
    }

    /**
     * Retorna os eventos ordenados por dia inteiro e horário inicial para uma data específica.
     */
    fun eventsForDate(events: List<CalendarEvent>, date: LocalDate): List<CalendarEvent> =
        events.filter { occursOnDate(it, date) }
            .sortedWith(
                compareByDescending<CalendarEvent> { it.allDay }
                    .thenBy { it.startMinute }
                    .thenBy { it.title.lowercase() },
            )

    /**
     * Lista as próximas ocorrências dentro de uma janela de [daysAhead] dias, filtradas por busca opcional.
     */
    fun upcomingAgenda(
        events: List<CalendarEvent>,
        fromDate: LocalDate,
        daysAhead: Int = 30,
        query: String = "",
    ): List<CalendarOccurrence> {
        val q = query.trim().lowercase()
        val matchingEvents = if (q.isEmpty()) {
            events
        } else {
            events.filter {
                it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.location.lowercase().contains(q)
            }
        }
        return buildList {
            for (offset in 0..daysAhead.coerceAtLeast(0)) {
                val date = fromDate.plusDays(offset.toLong())
                eventsForDate(matchingEvents, date).forEach { event ->
                    add(CalendarOccurrence(event = event, date = date))
                }
            }
        }
    }

    /**
     * Formata intervalo de horário (`09:00 - 10:00` ou rótulo passado para dia inteiro).
     */
    fun formatTimeRange(event: CalendarEvent, allDayLabel: String): String {
        if (event.allDay) return allDayLabel
        return "${formatMinutes(event.startMinute)} - ${formatMinutes(event.endMinute)}"
    }

    fun formatMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceIn(0, 23 * 60 + 59)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }

    /**
     * Exporta um evento em Markdown limpo para enviar diretamente ao Krillion Notes ou Tasks.
     */
    fun toMarkdown(event: CalendarEvent, allDayLabel: String = "All day"): String {
        val date = LocalDate.ofEpochDay(event.dateEpochDay)
        val schedule = "$date • ${formatTimeRange(event, allDayLabel)}"
        return KrillionShareHelper.formatMarkdownDocument(
            title = event.title.ifBlank { "Event" },
            sections = listOf(
                "When" to schedule,
                "Location" to event.location,
                "Description" to event.description,
            ),
        )
    }

    /**
     * Filtra eventos por categoria editável quando [categoryId] estiver selecionado.
     */
    fun filterByCategory(events: List<CalendarEvent>, categoryId: String?): List<CalendarEvent> {
        if (categoryId.isNullOrBlank()) return events
        return events.filter { it.categoryId == categoryId }
    }

    /**
     * Retorna os 7 dias da semana (Domingo..Sábado) contendo [anchorDate].
     */
    fun buildWeekDays(
        anchorDate: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    ): List<LocalDate> {
        val shift = ((anchorDate.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val start = anchorDate.minusDays(shift.toLong())
        return List(7) { offset -> start.plusDays(offset.toLong()) }
    }

    /**
     * Retorna o número da semana ISO-8601 do ano.
     */
    fun isoWeekNumber(date: LocalDate): Int = date.get(WeekFields.ISO.weekOfWeekBasedYear())

    /**
     * Encontra janelas livres com duração mínima de [minDurationMinutes] dentro do expediente configurado.
     */
    fun findFreeSlots(
        eventsOnDay: List<CalendarEvent>,
        dayStartMinute: Int = 8 * 60,
        dayEndMinute: Int = 22 * 60,
        minDurationMinutes: Int = 30,
    ): List<Pair<Int, Int>> {
        val busy = eventsOnDay
            .filter { !it.allDay && it.endMinute > dayStartMinute && it.startMinute < dayEndMinute }
            .map { maxOf(it.startMinute, dayStartMinute) to minOf(it.endMinute, dayEndMinute) }
            .filter { it.second > it.first }
            .sortedBy { it.first }

        val slots = mutableListOf<Pair<Int, Int>>()
        var cursor = dayStartMinute
        for ((start, end) in busy) {
            if (start - cursor >= minDurationMinutes) {
                slots += cursor to start
            }
            if (end > cursor) cursor = end
        }
        if (dayEndMinute - cursor >= minDurationMinutes) {
            slots += cursor to dayEndMinute
        }
        return slots
    }

    fun daysUntil(dateEpochDay: Long, todayEpochDay: Long): Long = dateEpochDay - todayEpochDay
}
