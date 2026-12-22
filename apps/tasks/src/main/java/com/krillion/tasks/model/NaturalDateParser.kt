package com.krillion.tasks.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

data class PomodoroStats(
    val totalMinutes: Int,
    val focusedTaskCount: Int,
    val topTaskTitle: String?,
)

// Interpreta datas em linguagem natural (PT-BR e EN) e agrega estatísticas de foco Pomodoro
object NaturalDateParser {
    private val IN_DAYS_REGEX = Regex("^(?:in|em)\\s+(\\d{1,3})\\s+(?:day|days|dia|dias)$")
    private val ISO_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    private val WEEKDAY_MAP = mapOf(
        "monday" to DayOfWeek.MONDAY,
        "mon" to DayOfWeek.MONDAY,
        "segunda" to DayOfWeek.MONDAY,
        "seg" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY,
        "tue" to DayOfWeek.TUESDAY,
        "terca" to DayOfWeek.TUESDAY,
        "terça" to DayOfWeek.TUESDAY,
        "ter" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY,
        "wed" to DayOfWeek.WEDNESDAY,
        "quarta" to DayOfWeek.WEDNESDAY,
        "qua" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY,
        "thu" to DayOfWeek.THURSDAY,
        "quinta" to DayOfWeek.THURSDAY,
        "qui" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY,
        "fri" to DayOfWeek.FRIDAY,
        "sexta" to DayOfWeek.FRIDAY,
        "sex" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY,
        "sat" to DayOfWeek.SATURDAY,
        "sabado" to DayOfWeek.SATURDAY,
        "sábado" to DayOfWeek.SATURDAY,
        "sab" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY,
        "sun" to DayOfWeek.SUNDAY,
        "domingo" to DayOfWeek.SUNDAY,
        "dom" to DayOfWeek.SUNDAY,
    )

    fun parseDueEpochDay(input: String, todayEpochDay: Long): Long? {
        val norm = input.trim().lowercase(Locale.ROOT)
        if (norm.isEmpty()) return null
        val today = LocalDate.ofEpochDay(todayEpochDay)

        if (norm == "today" || norm == "hoje") return todayEpochDay
        if (norm == "tomorrow" || norm == "amanha" || norm == "amanhã") return todayEpochDay + 1L
        if (norm == "next week" || norm == "proxima semana" || norm == "próxima semana") return todayEpochDay + 7L

        IN_DAYS_REGEX.matchEntire(norm)?.let { m ->
            val days = m.groupValues[1].toLongOrNull() ?: return null
            return todayEpochDay + days
        }

        ISO_DATE_REGEX.matchEntire(norm)?.let { m ->
            return runCatching {
                LocalDate.of(
                    m.groupValues[1].toInt(),
                    m.groupValues[2].toInt(),
                    m.groupValues[3].toInt(),
                ).toEpochDay()
            }.getOrNull()
        }

        val cleanedDay = norm
            .removePrefix("next ")
            .removePrefix("proxima ")
            .removePrefix("próxima ")
            .removePrefix("proximo ")
            .removePrefix("próximo ")
            .trim()
        val targetDow = WEEKDAY_MAP[cleanedDay] ?: return null
        val delta = ((targetDow.value - today.dayOfWeek.value) + 7) % 7
        val forwardDays = if (delta == 0) 7L else delta.toLong()
        return today.plusDays(forwardDays).toEpochDay()
    }

    fun computePomodoroStats(tasks: List<TaskItem>): PomodoroStats {
        val focused = tasks.filter { it.focusedMinutes > 0 }
        val total = focused.sumOf { it.focusedMinutes }
        val top = focused.maxByOrNull { it.focusedMinutes }?.title
        return PomodoroStats(
            totalMinutes = total,
            focusedTaskCount = focused.size,
            topTaskTitle = top,
        )
    }
}
