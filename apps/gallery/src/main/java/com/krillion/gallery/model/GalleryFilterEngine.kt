package com.krillion.gallery.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Motor puro de avaliação de regras customizadas da galeria (tipo, tag, nota, pasta, tamanho e orientação).
 */
object GalleryFilterEngine {
    fun matches(
        item: GalleryMediaItem,
        annotation: MediaAnnotation?,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val tags = annotation?.tags.orEmpty().map { it.lowercase() }
        val rating = annotation?.rating ?: 0
        return tokens.any { token ->
            when {
                token == "type:image" -> !item.isVideo
                token == "type:video" -> item.isVideo
                token.startsWith("tag:") -> {
                    val t = token.removePrefix("tag:").trim()
                    t.isEmpty() || tags.any { it.contains(t) }
                }
                token.startsWith("rating:>=") -> {
                    val minRating = token.removePrefix("rating:>=").toIntOrNull() ?: 1
                    rating >= minRating
                }
                token.startsWith("folder:") -> {
                    val f = token.removePrefix("folder:").trim()
                    f.isEmpty() || item.bucketName.lowercase().contains(f)
                }
                token.startsWith("size_mb:>") -> {
                    val mb = token.removePrefix("size_mb:>").toLongOrNull() ?: 0L
                    item.sizeBytes >= mb * 1024L * 1024L
                }
                token == "orient:portrait" -> item.height > item.width
                token == "orient:landscape" -> item.width > item.height
                else -> item.displayName.lowercase().contains(token) ||
                    item.bucketName.lowercase().contains(token) ||
                    tags.any { it.contains(token) }
            }
        }
    }

    fun resolveViewerSession(
        targetUri: String,
        externalItem: GalleryMediaItem?,
        filteredItems: List<GalleryMediaItem>,
        allMediaItems: List<GalleryMediaItem>,
        fallbackItem: GalleryMediaItem,
    ): Pair<List<GalleryMediaItem>, Int> {
        if (externalItem != null && externalItem.uriString == targetUri) {
            return listOf(externalItem) to 0
        }
        val idxInFiltered = filteredItems.indexOfFirst { it.uriString == targetUri }
        if (idxInFiltered >= 0) {
            return filteredItems to idxInFiltered
        }
        val foundInAll = allMediaItems.firstOrNull { it.uriString == targetUri }
        if (foundInAll != null) {
            return listOf(foundInAll) to 0
        }
        return listOf(fallbackItem) to 0
    }
}
