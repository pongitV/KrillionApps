package com.krillion.clock.model

import java.util.UUID

/**
 * Representa um alarme local configurável por horário e dias da semana.
 */
data class AlarmItem(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = emptySet(), // 1 = Segunda .. 7 = Domingo (ISO DayOfWeek)
    val snoozeMinutes: Int = 5,
    val vibrate: Boolean = true,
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
 * Volta registrada pelo cronômetro.
 */
data class StopwatchLap(
    val index: Int,
    val lapMillis: Long,
    val totalMillis: Long,
)

/**
 * Banco local do Krillion Clock serializado em JSON via AtomicFileStore.
 */
data class ClockDatabase(
    val schemaVersion: Int = 1,
    val alarms: List<AlarmItem> = emptyList(),
    val worldClocks: List<WorldClockEntry> = defaultWorldClocks(),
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
