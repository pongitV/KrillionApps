package com.krillion.clock.model

import com.krillion.core.common.KrillionFilterItem
import java.util.UUID

/**
 * Representa um alarme local configurável por horário, dias da semana, grupo e desafio matemático.
 */
data class AlarmItem(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = emptySet(), // 1 = Segunda .. 7 = Domingo (ISO DayOfWeek)
    val snoozeMinutes: Int = 10,
    val vibrate: Boolean = true,
    val groupId: String? = null,
    val requireMathChallenge: Boolean = false,
)

/**
 * Fuso horário salvo na aba Relógio Mundial.
 */
data class WorldClockEntry(
    val id: String = UUID.randomUUID().toString(),
    val zoneId: String,
    val cityLabel: String,
)

/**
 * Temporizador regressivo independente com suporte a múltiplos timers simultâneos.
 */
data class CountdownTimerItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "",
    val totalMillis: Long,
    val remainingMillis: Long = totalMillis,
    val isRunning: Boolean = false,
)

/**
 * Predefinição de treino intervalado (Pomodoro, HIIT, Tabata).
 */
data class IntervalPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
)

/**
 * Volta registrada pelo cronômetro.
 */
data class StopwatchLap(
    val index: Int,
    val lapMillis: Long,
    val totalMillis: Long,
)

fun defaultAlarmGroups(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "workdays", label = "Workdays", rule = "1,2,3,4,5"),
    KrillionFilterItem(id = "weekend", label = "Weekend", rule = "6,7"),
    KrillionFilterItem(id = "routine", label = "Routine", rule = ""),
)

fun defaultIntervalPresets(): List<IntervalPreset> = listOf(
    IntervalPreset(id = "pomodoro", name = "Pomodoro", workSeconds = 25 * 60, restSeconds = 5 * 60, rounds = 4),
    IntervalPreset(id = "hiit", name = "HIIT 40/20", workSeconds = 40, restSeconds = 20, rounds = 8),
    IntervalPreset(id = "tabata", name = "Tabata 20/10", workSeconds = 20, restSeconds = 10, rounds = 8),
)

/**
 * Banco local do Krillion Clock serializado em JSON via AtomicFileStore.
 */
data class ClockDatabase(
    val schemaVersion: Int = 2,
    val alarms: List<AlarmItem> = emptyList(),
    val worldClocks: List<WorldClockEntry> = defaultWorldClocks(),
    val use24HourFormat: Boolean = true,
    val alarmGroups: List<KrillionFilterItem> = defaultAlarmGroups(),
    val intervalPresets: List<IntervalPreset> = defaultIntervalPresets(),
    val alarmScreenSolidBg: Boolean = false,
) {
    companion object {
        fun defaultWorldClocks(): List<WorldClockEntry> = listOf(
            WorldClockEntry(id = "utc", zoneId = "UTC", cityLabel = "UTC"),
            WorldClockEntry(id = "ny", zoneId = "America/New_York", cityLabel = "New York"),
            WorldClockEntry(id = "london", zoneId = "Europe/London", cityLabel = "London"),
            WorldClockEntry(id = "tokyo", zoneId = "Asia/Tokyo", cityLabel = "Tokyo"),
        )
    }
}
