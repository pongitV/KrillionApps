package com.krillion.core.common

import java.util.Locale

/**
 * Formatadores compartilhados usados em toda a suíte Krillion para evitar duplicação.
 */
object KrillionFormatters {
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
    fun formatDurationMs(ms: Long, includeHours: Boolean = true): String {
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
        return String.format(Locale.US, "%d:%02d", totalMin, sec)
    }
}
