package com.krillion.music.dsp

import android.content.Context
import android.net.Uri
import java.nio.charset.StandardCharsets

/**
 * Informações de ReplayGain extraídas de tags Vorbis Comment (FLAC/OGG/Opus) ou ID3v2 TXXX (MP3/WAV).
 */
data class ReplayGainInfo(
    val trackGainDb: Float,
    val trackPeak: Float? = null,
)

/**
 * Parser leve em Kotlin puro para leitura de ReplayGain nos primeiros 64 KB do arquivo de áudio.
 */
object ReplayGainParser {
    private const val MAX_HEADER_BYTES = 64 * 1024
    private val TRACK_GAIN_REGEX = Regex(
        pattern = "REPLAYGAIN_TRACK_GAIN[=:\\u0000\\s]{1,4}([+-]?\\d+(?:\\.\\d+)?)\\s*(?:dB)?",
        option = RegexOption.IGNORE_CASE,
    )
    private val TRACK_PEAK_REGEX = Regex(
        pattern = "REPLAYGAIN_TRACK_PEAK[=:\\u0000\\s]{1,4}(\\d+(?:\\.\\d+)?)",
        option = RegexOption.IGNORE_CASE,
    )

    fun parseFromHeaderBytes(bytes: ByteArray): ReplayGainInfo? {
        if (bytes.isEmpty()) return null
        val text = String(bytes, StandardCharsets.ISO_8859_1)
        val gainMatch = TRACK_GAIN_REGEX.find(text) ?: return null
        val gainDb = gainMatch.groupValues[1].toFloatOrNull()?.coerceIn(-30f, 30f) ?: return null
        val peak = TRACK_PEAK_REGEX.find(text)?.groupValues?.getOrNull(1)?.toFloatOrNull()
        return ReplayGainInfo(trackGainDb = gainDb, trackPeak = peak)
    }

    fun readFromUri(context: Context, uri: Uri): ReplayGainInfo? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(MAX_HEADER_BYTES)
            var total = 0
            while (total < MAX_HEADER_BYTES) {
                val read = input.read(buffer, total, MAX_HEADER_BYTES - total)
                if (read <= 0) break
                total += read
            }
            if (total <= 0) null else parseFromHeaderBytes(buffer.copyOf(total))
        }
    }.getOrNull()
}
