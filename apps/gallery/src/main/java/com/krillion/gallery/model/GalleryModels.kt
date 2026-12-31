package com.krillion.gallery.model

import androidx.compose.runtime.Immutable
import com.krillion.video.model.VideoLibraryItem
import com.krillion.core.common.KrillionFilterItem

enum class MediaKind {
    IMAGE,
    VIDEO,
}

@Immutable
data class GalleryMediaItem(
    val uriString: String,
    val displayName: String,
    val bucketName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val dateModifiedSec: Long,
    val isVideo: Boolean,
    val dateTakenSec: Long = 0L,
) {
    val kind: MediaKind get() = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE
}

internal fun GalleryMediaItem.toVideoLibraryItem(): VideoLibraryItem = VideoLibraryItem(
    uriString = uriString,
    title = displayName,
    folderName = bucketName,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    width = width,
    height = height,
    mimeType = mimeType.takeIf { it.startsWith("video/", ignoreCase = true) } ?: "video/*",
    dateAddedSec = dateModifiedSec,
)

data class ExifMetadataSnapshot(
    val cameraMake: String = "",
    val cameraModel: String = "",
    val dateTime: String = "",
    val exposureTime: String = "",
    val fNumber: String = "",
    val iso: String = "",
    val focalLength: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val hasGps: Boolean = false,
    val gpsCoords: String = "",
)

data class MediaAnnotation(
    val tags: List<String> = emptyList(),
    val rating: Int = 0,
)

@Immutable
data class VaultMediaEntry(
    val id: String,
    val fileName: String,
    val originalName: String,
    val mimeType: String,
    val addedAtMillis: Long,
    val sizeBytes: Long,
)

data class GalleryDatabase(
    val filters: List<KrillionFilterItem> = defaultGalleryFilters(),
    val annotations: Map<String, MediaAnnotation> = emptyMap(),
    val vaultPinHash: String = "",
    val vaultPinSalt: String = "",
    val vaultItems: List<VaultMediaEntry> = emptyList(),
)

/**
 * Filtros editáveis padrão da galeria (estilo Aves + Fossify).
 */
fun defaultGalleryFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "photos", label = "Photos", rule = "type:image"),
    KrillionFilterItem(id = "videos", label = "Videos", rule = "type:video"),
    KrillionFilterItem(id = "favorites", label = "Favorites", rule = "tag:fav"),
    KrillionFilterItem(id = "top_rated", label = "Top Rated", rule = "rating:>=4"),
    KrillionFilterItem(id = "screenshots", label = "Screenshots", rule = "folder:screenshot"),
    KrillionFilterItem(id = "large", label = ">5 MB", rule = "size_mb:>5"),
    KrillionFilterItem(id = "portrait", label = "Portrait", rule = "orient:portrait"),
    KrillionFilterItem(id = "landscape", label = "Landscape", rule = "orient:landscape"),
)
