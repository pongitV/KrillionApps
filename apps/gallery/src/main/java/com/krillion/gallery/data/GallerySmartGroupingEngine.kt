package com.krillion.gallery.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.media.ExifInterface
import android.media.FaceDetector
import android.net.Uri
import com.krillion.gallery.model.GalleryMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class SmartGroupKind {
    LOCATION,
    PEOPLE,
    EVENT,
}

data class SmartPhotoGroup(
    val id: String,
    val kind: SmartGroupKind,
    val title: String,
    val subtitle: String,
    val items: List<GalleryMediaItem>,
)

data class SmartGroupingResult(
    val locations: List<SmartPhotoGroup> = emptyList(),
    val people: List<SmartPhotoGroup> = emptyList(),
    val events: List<SmartPhotoGroup> = emptyList(),
    val scannedCount: Int = 0,
) {
    fun isEmpty(): Boolean = locations.isEmpty() && people.isEmpty() && events.isEmpty()
}

/**
 * Pure read-only virtual album grouper for Krillion Gallery.
 * Never moves, renames, or alters any real file or MediaStore album on disk.
 */
object GallerySmartGroupingEngine {
    private const val MAX_SCAN_PHOTOS = 140
    private const val LOCATION_CLUSTER_KM = 15.0
    private const val EVENT_GAP_SEC = 4L * 3600L

    private data class GeoPhoto(val item: GalleryMediaItem, val lat: Double, val lon: Double)

    suspend fun buildGroups(
        context: Context,
        allItems: List<GalleryMediaItem>,
        locationFallbackLabel: String = "Location",
        soloLabel: String = "Portraits (1 face)",
        groupPeopleLabel: String = "Group photos (2+ faces)",
        eventFallbackLabel: String = "Event",
        itemCountFormatter: (Int) -> String = { "$it items" },
        morningLabel: String = "Morning",
        afternoonLabel: String = "Afternoon",
        eveningLabel: String = "Evening",
        nightLabel: String = "Night",
    ): SmartGroupingResult = withContext(Dispatchers.IO) {
        val photos = allItems
            .filter { !it.isVideo }
            .sortedByDescending { it.dateModifiedSec }
            .take(MAX_SCAN_PHOTOS)

        if (photos.isEmpty()) return@withContext SmartGroupingResult()

        val geoPhotos = mutableListOf<GeoPhoto>()
        val soloItems = mutableListOf<GalleryMediaItem>()
        val multiFaceItems = mutableListOf<GalleryMediaItem>()

        for (item in photos) {
            val uri = runCatching { Uri.parse(item.uriString) }.getOrNull() ?: continue

            // 1. EXIF GPS coordinates (read-only)
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    val latLong = FloatArray(2)
                    if (exif.getLatLong(latLong)) {
                        geoPhotos += GeoPhoto(item, latLong[0].toDouble(), latLong[1].toDouble())
                    }
                }
            }

            // 2. Local on-device FaceDetector (RGB_565, strictly even width)
            val faceCount = detectFaceCount(context, uri)
            when {
                faceCount == 1 -> soloItems += item
                faceCount >= 2 -> multiFaceItems += item
            }
        }

        val locationGroups = clusterByLocation(
            context = context,
            geoPhotos = geoPhotos,
            fallbackLabel = locationFallbackLabel,
            itemCountFormatter = itemCountFormatter,
        )

        val peopleGroups = buildList {
            if (soloItems.isNotEmpty()) {
                add(
                    SmartPhotoGroup(
                        id = "people_solo",
                        kind = SmartGroupKind.PEOPLE,
                        title = soloLabel,
                        subtitle = itemCountFormatter(soloItems.size),
                        items = soloItems,
                    ),
                )
            }
            if (multiFaceItems.isNotEmpty()) {
                add(
                    SmartPhotoGroup(
                        id = "people_group",
                        kind = SmartGroupKind.PEOPLE,
                        title = groupPeopleLabel,
                        subtitle = itemCountFormatter(multiFaceItems.size),
                        items = multiFaceItems,
                    ),
                )
            }
        }

        // 3. Similar events / moments by 4-hour capture window
        val eventGroups = clusterByEvents(
            photos = photos,
            fallbackLabel = eventFallbackLabel,
            itemCountFormatter = itemCountFormatter,
            morningLabel = morningLabel,
            afternoonLabel = afternoonLabel,
            eveningLabel = eveningLabel,
            nightLabel = nightLabel,
        )

        SmartGroupingResult(
            locations = locationGroups,
            people = peopleGroups,
            events = eventGroups,
            scannedCount = photos.size,
        )
    }

    private fun detectFaceCount(context: Context, uri: Uri): Int = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching 0

        val targetMax = 240
        var sample = 1
        while (maxOf(boundsOpts.outWidth / sample, boundsOpts.outHeight / sample) > targetMax) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return@runCatching 0

        val evenWidth = raw.width and 1.inv()
        if (evenWidth < 2 || raw.height < 2) {
            raw.recycle()
            return@runCatching 0
        }
        val work = if (raw.config != Bitmap.Config.RGB_565 || raw.width != evenWidth) {
            val cropped = if (raw.width != evenWidth) {
                Bitmap.createBitmap(raw, 0, 0, evenWidth, raw.height)
            } else {
                raw
            }
            val rgb565 = cropped.copy(Bitmap.Config.RGB_565, false)
            if (cropped !== raw) cropped.recycle()
            raw.recycle()
            rgb565
        } else {
            raw
        }

        val faces = arrayOfNulls<FaceDetector.Face>(5)
        val count = FaceDetector(work.width, work.height, faces.size).findFaces(work, faces)
        work.recycle()
        count
    }.getOrDefault(0)

    private fun clusterByLocation(
        context: Context,
        geoPhotos: List<GeoPhoto>,
        fallbackLabel: String,
        itemCountFormatter: (Int) -> String,
    ): List<SmartPhotoGroup> {
        if (geoPhotos.isEmpty()) return emptyList()
        val clusters = mutableListOf<MutableList<GeoPhoto>>()
        for (gp in geoPhotos) {
            val match = clusters.firstOrNull { cluster ->
                val c = cluster.first()
                haversineKm(c.lat, c.lon, gp.lat, gp.lon) <= LOCATION_CLUSTER_KM
            }
            if (match != null) match += gp else clusters += mutableListOf(gp)
        }

        val geocoder = runCatching {
            if (Geocoder.isPresent()) Geocoder(context, Locale.getDefault()) else null
        }.getOrNull()

        return clusters
            .sortedByDescending { it.size }
            .mapIndexed { idx, cluster ->
                val avgLat = cluster.map { it.lat }.average()
                val avgLon = cluster.map { it.lon }.average()
                val title = resolveLocationName(geocoder, avgLat, avgLon, fallbackLabel)
                SmartPhotoGroup(
                    id = "loc_${idx}_${(avgLat * 100).toInt()}_${(avgLon * 100).toInt()}",
                    kind = SmartGroupKind.LOCATION,
                    title = title,
                    subtitle = itemCountFormatter(cluster.size),
                    items = cluster.map { it.item }.sortedByDescending { it.dateModifiedSec },
                )
            }
    }

    @Suppress("DEPRECATION")
    private fun resolveLocationName(
        geocoder: Geocoder?,
        lat: Double,
        lon: Double,
        fallbackLabel: String,
    ): String {
        if (geocoder != null) {
            val name = runCatching {
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.let { addr ->
                    listOfNotNull(
                        addr.subLocality?.takeIf { it.isNotBlank() },
                        addr.locality?.takeIf { it.isNotBlank() } ?: addr.subAdminArea?.takeIf { it.isNotBlank() },
                    ).distinct().take(2).joinToString(", ").takeIf { it.isNotBlank() }
                        ?: addr.adminArea?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()
            if (!name.isNullOrBlank()) return name
        }
        return "$fallbackLabel ${String.format(Locale.US, "%.2f, %.2f", lat, lon)}"
    }

    private fun clusterByEvents(
        photos: List<GalleryMediaItem>,
        fallbackLabel: String,
        itemCountFormatter: (Int) -> String,
        morningLabel: String,
        afternoonLabel: String,
        eveningLabel: String,
        nightLabel: String,
    ): List<SmartPhotoGroup> {
        val dated = photos.filter { it.dateModifiedSec > 0L }.sortedBy { it.dateModifiedSec }
        if (dated.size < 2) return emptyList()

        val clusters = mutableListOf<MutableList<GalleryMediaItem>>()
        for (item in dated) {
            val current = clusters.lastOrNull()
            if (current != null && (item.dateModifiedSec - current.last().dateModifiedSec) <= EVENT_GAP_SEC) {
                current += item
            } else {
                clusters += mutableListOf(item)
            }
        }

        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        return clusters
            .filter { it.size >= 2 }
            .sortedByDescending { it.first().dateModifiedSec }
            .take(24)
            .mapIndexed { idx, cluster ->
                val zdt = Instant.ofEpochSecond(cluster.first().dateModifiedSec).atZone(zone)
                val dayPart = when (zdt.hour) {
                    in 5..11 -> morningLabel
                    in 12..17 -> afternoonLabel
                    in 18..22 -> eveningLabel
                    else -> nightLabel
                }
                val dateLabel = runCatching { zdt.format(fmt) }.getOrDefault(fallbackLabel)
                SmartPhotoGroup(
                    id = "evt_${idx}_${cluster.first().dateModifiedSec}",
                    kind = SmartGroupKind.EVENT,
                    title = "$dateLabel • $dayPart",
                    subtitle = itemCountFormatter(cluster.size),
                    items = cluster.sortedByDescending { it.dateModifiedSec },
                )
            }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}
