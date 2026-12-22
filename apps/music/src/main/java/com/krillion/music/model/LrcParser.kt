package com.krillion.music.model

data class LrcLine(
    val timeMs: Long,
    val text: String,
)

/**
 * Parser offline para letras sincronizadas `.lrc` (incluindo múltiplas marcas de tempo por linha).
 */
object LrcParser {
    private val TIMESTAMP_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:\\.(\\d{1,3}))?]")

    fun parse(rawLrc: String): List<LrcLine> {
        if (rawLrc.isBlank()) return emptyList()
        val lines = mutableListOf<LrcLine>()
        rawLrc.lineSequence().forEach { rawLine ->
            val matches = TIMESTAMP_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) return@forEach
            val text = rawLine.replace(TIMESTAMP_REGEX, "").trim()
            if (text.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = m.groupValues[3]
                val ms = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                lines += LrcLine(timeMs = (min * 60_000L) + (sec * 1000L) + ms, text = text)
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    fun findActiveLineIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) active = i else break
        }
        return active
    }
}
