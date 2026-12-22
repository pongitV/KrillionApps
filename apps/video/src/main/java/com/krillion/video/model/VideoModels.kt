package com.krillion.video.model

import com.krillion.core.common.KrillionFilterItem

enum class VideoAspectMode {
    FIT,
    FILL,
    RATIO_16_9,
    RATIO_4_3,
}

data class VideoLibraryItem(
    val uriString: String,
    val title: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateAddedSec: Long,
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class VideoDatabase(
    val filters: List<KrillionFilterItem> = defaultVideoFilters(),
    val favoriteUris: List<String> = emptyList(),
    val resumePositionsMs: Map<String, Long> = emptyMap(),
    val subtitleFontScale: Float = 1.0f,
    val defaultSpeed: Float = 1.0f,
)

/**
 * Filtros editáveis padrão do reprodutor de vídeo.
 */
fun defaultVideoFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "hd", label = "HD / 4K", rule = "res:>=1080"),
    KrillionFilterItem(id = "short", label = "<2 min", rule = "dur_min:<2"),
    KrillionFilterItem(id = "long", label = ">15 min", rule = "dur_min:>15"),
    KrillionFilterItem(id = "progress", label = "In Progress", rule = "state:in_progress"),
    KrillionFilterItem(id = "favorites", label = "Favorites", rule = "tag:fav"),
)
