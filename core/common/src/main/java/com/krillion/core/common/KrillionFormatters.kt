package com.krillion.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formatadores thread-safe compartilhados usados em toda a suíte Krillion.
 */
object KrillionFormatters {
    private val SHORT_DATE_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")
    private val FULL_DATE_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    private val TIME_HM_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val FILE_TIMESTAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)
    private val ISO_TIMESTAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

    /**
     * Formata tamanhos em bytes usando múltiplos binários legíveis (`B`, `KB`, `MB`, `GB`).
     */
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L) return "$safe B"
        val kb = safe / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    /**
     * Formata tamanhos de APK em KB inteiro (abaixo de 1 MB) ou MB com uma casa decimal.
     */
    fun formatKilobytesOrMegabytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L * 1024L) {
            return String.format(Locale.US, "%.0f KB", safe / 1024.0)
        }
        return String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
    }

    /**
     * Formata uma duração em milissegundos como `M:SS` ou `H:MM:SS` quando `includeHours` está ativo.
     */
    fun formatDurationMs(ms: Long, includeHours: Boolean = true, padMinutes: Boolean = false): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val totalMin = totalSec / 60L
        val sec = totalSec % 60L
        if (includeHours) {
            val h = totalSec / 3600L
            if (h > 0L) {
                val m = (totalSec % 3600L) / 60L
                return String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
            }
        }
        return if (padMinutes) {
            String.format(Locale.US, "%02d:%02d", totalMin, sec)
        } else {
            String.format(Locale.US, "%d:%02d", totalMin, sec)
        }
    }

    fun formatShortDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(SHORT_DATE_TIME_FMT)
    }

    fun formatFullDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(FULL_DATE_TIME_FMT)
    }

    fun formatTimeHm(millis: Long): String {
        if (millis <= 0L) return ""
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(TIME_HM_FMT)
    }

    fun formatMonthDayTime(millis: Long): String {
        if (millis <= 0L) return ""
        val fmt = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.getDefault())
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(fmt)
    }

    fun formatFileTimestamp(millis: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(FILE_TIMESTAMP_FMT)

    fun formatIsoTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(ISO_TIMESTAMP_FMT)
    }
}
