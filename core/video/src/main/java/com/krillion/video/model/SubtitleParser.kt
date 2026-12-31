package com.krillion.video.model

/**
 * Parser offline puro para legendas `.srt`, `.vtt` e `.ass`/`.ssa` com suporte a atraso configurável.
 */
object SubtitleParser {
    private val TIME_ARROW_REGEX = Regex("(\\d{1,2}:)?\\d{1,2}:\\d{2}[,.]\\d{2,3}\\s*-->\\s*(\\d{1,2}:)?\\d{1,2}:\\d{2}[,.]\\d{2,3}")
    private val ASS_OVERRIDE_REGEX = Regex("\\{[^}]*\\}")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")

    fun parse(raw: String): List<SubtitleCue> {
        if (raw.isBlank()) return emptyList()
        val trimmed = raw.trimStart('\uFEFF').trim()
        return if (trimmed.contains("[Events]", ignoreCase = true) || trimmed.contains("Dialogue:", ignoreCase = true)) {
            parseAss(trimmed)
        } else {
            parseSrtOrVtt(trimmed)
        }
    }

    private fun parseSrtOrVtt(raw: String): List<SubtitleCue> {
        val blocks = raw.replace("\r\n", "\n").split(Regex("\\n\\s*\\n"))
        val cues = mutableListOf<SubtitleCue>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timingIdx = lines.indexOfFirst { TIME_ARROW_REGEX.containsMatchIn(it) }
            if (timingIdx < 0) continue
            val timingLine = lines[timingIdx]
            val parts = timingLine.split("-->")
            if (parts.size < 2) continue
            val start = parseTimestampMs(parts[0].trim()) ?: continue
            val endRaw = parts[1].trim().substringBefore(' ').trim()
            val end = parseTimestampMs(endRaw) ?: continue
            val text = lines.drop(timingIdx + 1)
                .joinToString("\n")
                .replace(HTML_TAG_REGEX, "")
                .trim()
            if (text.isNotEmpty() && end > start) {
                cues += SubtitleCue(start, end, text)
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseAss(raw: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        raw.lineSequence().forEach { line ->
            if (!line.startsWith("Dialogue:", ignoreCase = true)) return@forEach
            val body = line.substringAfter(':')
            val parts = body.split(',', limit = 10)
            if (parts.size < 10) return@forEach
            val start = parseAssTimeMs(parts[1].trim()) ?: return@forEach
            val end = parseAssTimeMs(parts[2].trim()) ?: return@forEach
            val cleanText = parts[9]
                .replace(ASS_OVERRIDE_REGEX, "")
                .replace("\\N", "\n")
                .replace("\\n", "\n")
                .replace("\\h", " ")
                .trim()
            if (cleanText.isNotEmpty() && end > start) {
                cues += SubtitleCue(start, end, cleanText)
            }
        }
        return cues.sortedBy { it.startMs }
    }

    private fun parseTimestampMs(token: String): Long? {
        val normalized = token.replace(',', '.')
        val parts = normalized.split(':')
        if (parts.size !in 2..3) return null
        val h = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        val m = (if (parts.size == 3) parts[1] else parts[0]).toLongOrNull() ?: return null
        val secPart = if (parts.size == 3) parts[2] else parts[1]
        val secSplit = secPart.split('.')
        val s = secSplit[0].toLongOrNull() ?: return null
        val msStr = secSplit.getOrElse(1) { "0" }
        val ms = when (msStr.length) {
            1 -> (msStr.toLongOrNull() ?: 0L) * 100L
            2 -> (msStr.toLongOrNull() ?: 0L) * 10L
            else -> msStr.take(3).toLongOrNull() ?: 0L
        }
        return (h * 3_600_000L) + (m * 60_000L) + (s * 1000L) + ms
    }

    private fun parseAssTimeMs(token: String): Long? {
        // Formato H:MM:SS.cc (centésimos)
        val parts = token.split(':')
        if (parts.size != 3) return null
        val h = parts[0].toLongOrNull() ?: return null
        val m = parts[1].toLongOrNull() ?: return null
        val secSplit = parts[2].split('.')
        val s = secSplit[0].toLongOrNull() ?: return null
        val cs = secSplit.getOrElse(1) { "0" }.take(2).toLongOrNull() ?: 0L
        return (h * 3_600_000L) + (m * 60_000L) + (s * 1000L) + (cs * 10L)
    }

    fun findActiveCue(cues: List<SubtitleCue>, positionMs: Long, delayOffsetMs: Long = 0L): SubtitleCue? {
        val shifted = positionMs - delayOffsetMs
        return cues.firstOrNull { shifted in it.startMs..it.endMs }
    }
}
