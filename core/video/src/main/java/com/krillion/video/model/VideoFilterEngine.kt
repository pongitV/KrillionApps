package com.krillion.video.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Motor puro de avaliação de regras customizadas para biblioteca de vídeos.
 */
object VideoFilterEngine {
    fun matches(
        item: VideoLibraryItem,
        isFavorite: Boolean,
        resumeMs: Long,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val minDim = minOf(item.width, item.height).takeIf { it > 0 } ?: item.height
        return tokens.any { token ->
            when {
                token == "tag:fav" -> isFavorite
                token.startsWith("res:>=") -> {
                    val minRes = token.removePrefix("res:>=").toIntOrNull() ?: 0
                    minDim >= minRes || item.width >= minRes
                }
                token.startsWith("dur_min:>") -> {
                    val min = token.removePrefix("dur_min:>").toLongOrNull() ?: 0L
                    item.durationMs >= min * 60_000L
                }
                token.startsWith("dur_min:<") -> {
                    val max = token.removePrefix("dur_min:<").toLongOrNull() ?: Long.MAX_VALUE
                    item.durationMs in 1L..(max * 60_000L)
                }
                token == "state:in_progress" -> resumeMs > 3000L
                token == "state:unwatched" -> resumeMs <= 3000L
                token.startsWith("folder:") -> {
                    val f = token.removePrefix("folder:").trim()
                    f.isEmpty() || item.folderName.lowercase().contains(f)
                }
                else -> item.title.lowercase().contains(token) ||
                    item.folderName.lowercase().contains(token) ||
                    item.mimeType.lowercase().contains(token)
            }
        }
    }
}
