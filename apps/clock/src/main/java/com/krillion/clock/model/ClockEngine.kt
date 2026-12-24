package com.krillion.clock.model

import com.krillion.core.common.KrillionShareHelper
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Motor puro de cálculos temporais: próximo disparo de alarme, formatação, voltas e exportação Markdown.
 */
object ClockEngine {
    /**
     * Calcula o próximo instante exato em que [alarm] será acionado a partir de [now].
     */
    fun computeNextAlarmTrigger(
        alarm: AlarmItem,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): ZonedDateTime? {
        if (!alarm.enabled) return null
        val targetTime = LocalTime.of(alarm.hour.coerceIn(0, 23), alarm.minute.coerceIn(0, 59))

        for (dayOffset in 0..7) {
            val candidateDate = now.toLocalDate().plusDays(dayOffset.toLong())
            val candidate = ZonedDateTime.of(candidateDate, targetTime, now.zone)
            if (!candidate.isAfter(now)) continue

            val isoDay = candidateDate.dayOfWeek.value // 1..7
            if (alarm.repeatDays.isEmpty() || isoDay in alarm.repeatDays) {
                return candidate
            }
        }
        return null
    }

    /**
     * Formata a diferença até [target] no formato `2d 4h 12m` ou `< 1m`.
     */
    fun formatCountdownToAlarm(
        now: ZonedDateTime,
        target: ZonedDateTime,
    ): String {
        val duration = Duration.between(now, target)
        val totalMinutes = duration.toMinutes().coerceAtLeast(0L)
        if (totalMinutes < 1L) return "< 1m"
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L

        return buildList {
            if (days > 0L) add("${days}d")
            if (hours > 0L) add("${hours}h")
            if (mins > 0L || (days == 0L && hours == 0L)) add("${mins}m")
        }.joinToString(" ")
    }

    /**
     * Formata uma duração em milissegundos como `HH:MM:SS` ou `MM:SS` para temporizadores.
     */
    fun formatTimerMillis(millis: Long): String {
        val safeSec = ((millis + 999L) / 1000L).coerceAtLeast(0L)
        val hours = safeSec / 3600L
        val minutes = (safeSec % 3600L) / 60L
        val seconds = safeSec % 60L
        return if (hours > 0L) {
            "%02d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    /**
     * Formata milissegundos de cronômetro como `MM:SS.cc` (ou `HH:MM:SS.cc` acima de 1 hora).
     */
    fun formatStopwatchMillis(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val centiseconds = (safe / 10L) % 100L
        val totalSeconds = safe / 1000L
        val seconds = totalSeconds % 60L
        val minutes = (totalSeconds / 60L) % 60L
        val hours = totalSeconds / 3600L
        return if (hours > 0L) {
            "%02d:%02d:%02d.%02d".format(hours, minutes, seconds, centiseconds)
        } else {
            "%02d:%02d.%02d".format(minutes, seconds, centiseconds)
        }
    }

    /**
     * Retorna um par `(indiceMaisRapida, indiceMaisLenta)` entre as voltas quando há pelo menos 2 registros.
     */
    fun findFastestAndSlowestLapIndices(laps: List<StopwatchLap>): Pair<Int?, Int?> {
        if (laps.size < 2) return null to null
        val fastest = laps.minByOrNull { it.lapMillis }?.index
        val slowest = laps.maxByOrNull { it.lapMillis }?.index
        return if (fastest == slowest) null to null else fastest to slowest
    }

    /**
     * Formata horário e deslocamento relativo ao UTC para um fuso mundial.
     */
    fun formatWorldClockSummary(
        zoneId: String,
        now: ZonedDateTime = ZonedDateTime.now(),
        use24HourFormat: Boolean = true,
    ): Pair<String, String> = runCatching {
        val zone = ZoneId.of(zoneId)
        val zoned = now.withZoneSameInstant(zone)
        val pattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
        val time = zoned.format(DateTimeFormatter.ofPattern(pattern))
        val offsetHours = zoned.offset.totalSeconds / 3600.0
        val offsetText = if (offsetHours == offsetHours.toInt().toDouble()) {
            val whole = offsetHours.toInt()
            if (whole >= 0) "UTC+$whole" else "UTC$whole"
        } else {
            if (offsetHours >= 0) "UTC+$offsetHours" else "UTC$offsetHours"
        }
        time to offsetText
    }.getOrDefault("--:--" to zoneId)

    /**
     * Exporta as voltas do cronômetro em Markdown para envio direto ao Krillion Notes.
     */
    fun exportLapsToMarkdown(
        totalMillis: Long,
        laps: List<StopwatchLap>,
    ): String {
        val lapsText = laps.joinToString("\n") { lap ->
            "#${lap.index}: +${formatStopwatchMillis(lap.lapMillis)} (Total ${formatStopwatchMillis(lap.totalMillis)})"
        }
        return KrillionShareHelper.formatMarkdownDocument(
            title = "Stopwatch Laps",
            sections = listOf(
                "Total Time" to formatStopwatchMillis(totalMillis),
                "Laps (${laps.size})" to lapsText,
            ),
        )
    }

    // Exporta as voltas do cronômetro em CSV (RFC 4180) em ordem cronológica
    fun exportLapsToCsv(
        totalMillis: Long,
        laps: List<StopwatchLap>,
    ): String = buildString {
        append("lap,split_ms,split_formatted,total_ms,total_formatted\n")
        laps.sortedBy { it.index }.forEach { lap ->
            append(lap.index)
            append(',')
            append(lap.lapMillis)
            append(',')
            append(formatStopwatchMillis(lap.lapMillis))
            append(',')
            append(lap.totalMillis)
            append(',')
            append(formatStopwatchMillis(lap.totalMillis))
            append('\n')
        }
        if (laps.isEmpty() && totalMillis > 0L) {
            append("0,")
            append(totalMillis)
            append(',')
            append(formatStopwatchMillis(totalMillis))
            append(',')
            append(totalMillis)
            append(',')
            append(formatStopwatchMillis(totalMillis))
            append('\n')
        }
    }

    /**
     * Gera desafio aritmético determinístico para confirmar desligamento de alarme.
     */
    fun generateMathChallenge(seed: Long): Pair<String, Int> {
        val safeSeed = kotlin.math.abs(seed)
        val a = ((safeSeed % 12L) + 6L).toInt()
        val b = (((safeSeed / 7L) % 8L) + 3L).toInt()
        val c = (((safeSeed / 17L) % 15L) + 4L).toInt()
        val answer = a * b + c
        return "$a x $b + $c" to answer
    }

    /**
     * Calcula horários sugeridos para dormir visando acordar às [wakeHour]:[wakeMinute]
     * considerando ciclos completos de 90 minutos + 15 minutos para adormecer.
     */
    fun calculateSleepCycles(wakeHour: Int, wakeMinute: Int, cyclesList: List<Int> = listOf(6, 5, 4)): List<Triple<Int, Int, Int>> {
        val totalWakeMin = (wakeHour.coerceIn(0, 23) * 60 + wakeMinute.coerceIn(0, 59))
        return cyclesList.map { cycles ->
            val sleepDurationMin = cycles * 90 + 15
            var bedtimeMin = (totalWakeMin - sleepDurationMin) % (24 * 60)
            if (bedtimeMin < 0) bedtimeMin += 24 * 60
            Triple(cycles, bedtimeMin / 60, bedtimeMin % 60)
        }
    }

    /**
     * Converte um horário digitado em "HH:mm", "H:mm" ou "HHmm" para minutos desde 00:00.
     * Retorna null caso o texto esteja incompleto ou fora do intervalo válido (00:00 a 23:59).
     */
    fun parseMeetingTimeMinutes(raw: String): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val colonMatch = Regex("^(\\d{1,2}):(\\d{2})$").find(trimmed)
        if (colonMatch != null) {
            val h = colonMatch.groupValues[1].toIntOrNull() ?: return null
            val m = colonMatch.groupValues[2].toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }
        val compactMatch = Regex("^(\\d{2})(\\d{2})$").find(trimmed)
        if (compactMatch != null) {
            val h = compactMatch.groupValues[1].toIntOrNull() ?: return null
            val m = compactMatch.groupValues[2].toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }
        return null
    }
}
