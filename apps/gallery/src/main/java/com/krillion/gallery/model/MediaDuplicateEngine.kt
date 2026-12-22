package com.krillion.gallery.model

data class DuplicateMediaGroup(
    val key: String,
    val items: List<GalleryMediaItem>,
)

// Agrupa mídias potencialmente duplicadas usando tamanho exato em bytes e resolução
object MediaDuplicateEngine {
    fun findPotentialDuplicates(items: List<GalleryMediaItem>): List<DuplicateMediaGroup> =
        items.filter { it.sizeBytes > 0L && it.width > 0 && it.height > 0 }
            .groupBy { "${it.sizeBytes}_${it.width}x${it.height}" }
            .filterValues { it.size > 1 }
            .entries
            .sortedByDescending { it.value.sumOf { item -> item.sizeBytes } }
            .map { (key, group) -> DuplicateMediaGroup(key = key, items = group) }
}
