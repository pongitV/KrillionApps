package com.krillion.music.model

import kotlin.math.abs

enum class SmartPlaylistKind {
    FAVORITES,
    LOSSLESS_HIRES,
    LONG_TRACKS,
    EDITED_TAGS,
}

// Resolve playlists inteligentes dinâmicas e gera amplitudes determinísticas para preview de waveform
object SmartPlaylistEngine {
    fun resolveSmartPlaylist(
        kind: SmartPlaylistKind,
        tracks: List<AudioTrackItem>,
        database: MusicDatabase,
    ): List<AudioTrackItem> = when (kind) {
        SmartPlaylistKind.FAVORITES -> tracks.filter { it.uriString in database.favoriteUris }
        SmartPlaylistKind.LOSSLESS_HIRES -> tracks.filter { t ->
            val mime = t.mimeType.lowercase()
            mime.contains("flac") || mime.contains("wav") || mime.contains("alac") || mime.contains("aiff")
        }
        SmartPlaylistKind.LONG_TRACKS -> tracks.filter { it.durationMs >= 6L * 60_000L }
        SmartPlaylistKind.EDITED_TAGS -> tracks.filter { it.uriString in database.tagOverrides }
    }

    fun buildWaveformBars(seedKey: String, barCount: Int = 36): List<Float> {
        val safeCount = barCount.coerceIn(8, 96)
        var state = seedKey.hashCode().toLong() and 0xFFFFFFFFL
        if (state == 0L) state = 0x5A5A5A5AL
        return List(safeCount) { idx ->
            state = (state * 1664525L + 1013904223L) and 0xFFFFFFFFL
            val raw = ((state ushr 16) and 0xFFFFL).toFloat() / 65535f
            val envelope = 0.55f + 0.45f * kotlin.math.sin((idx.toDouble() / safeCount) * Math.PI).toFloat()
            (0.2f + 0.8f * abs(raw * envelope)).coerceIn(0.2f, 1.0f)
        }
    }
}
