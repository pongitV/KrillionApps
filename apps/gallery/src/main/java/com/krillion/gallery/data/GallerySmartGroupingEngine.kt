package com.krillion.gallery.data

import android.content.Context
import android.graphics.Bitmap
import android.location.Geocoder
import android.media.ExifInterface
import android.net.Uri
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionJson
import com.krillion.gallery.model.EventPhotoRecord
import com.krillion.gallery.model.FaceEmbeddingRecord
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.SmartGroupingClusterer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val avatarPath: String? = null,
)

data class SmartGroupingResult(
    val locations: List<SmartPhotoGroup> = emptyList(),
    val people: List<SmartPhotoGroup> = emptyList(),
    val events: List<SmartPhotoGroup> = emptyList(),
    val scannedCount: Int = 0,
) {
    fun isEmpty(): Boolean = locations.isEmpty() && people.isEmpty() && events.isEmpty()
}

private data class CachedPhotoFeatures(
    val uriString: String,
    val dateModifiedSec: Long,
    val dateTakenSec: Long,
    val lat: Double?,
    val lon: Double?,
    val visualSig: FloatArray?,
    val faces: List<FaceEmbeddingRecord>,
)

/**
 * High-precision local virtual album grouper powered by ML Kit Face Detection,
 * eye-landmark alignment, MobileFaceNet TFLite embeddings, incremental JSON indexing,
 * and spatio-temporal + visual event clustering.
 * Never moves, renames, or modifies any real file or MediaStore album on disk.
 */
object GallerySmartGroupingEngine {
    private const val MAX_SCAN_PHOTOS = 800
    private const val LOCATION_CLUSTER_KM = 15.0
    private const val INDEX_FILE = "gallery_smart_index_v2.json"
    private const val NAMES_FILE = "gallery_person_names.json"

    private val EXIF_DATE_FMT = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)

    private data class GeoPhoto(val item: GalleryMediaItem, val lat: Double, val lon: Double)

    fun loadPersonNames(context: Context): Map<String, String> {
        val file = File(context.filesDir, NAMES_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return emptyMap()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return emptyMap()
            buildMap {
                root.forEach { (k, v) ->
                    val key = k as? String
                    val name = v as? String
                    if (!key.isNullOrBlank() && !name.isNullOrBlank()) put(key, name)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun renamePerson(context: Context, clusterId: String, newName: String) {
        val current = loadPersonNames(context).toMutableMap()
        val clean = newName.trim()
        if (clean.isEmpty()) current.remove(clusterId) else current[clusterId] = clean
        val sb = StringBuilder("{\n")
        current.entries.toList().forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("  ")
            KrillionJson.appendQuoted(sb, k)
            sb.append(": ")
            KrillionJson.appendQuoted(sb, v)
        }
        sb.append("\n}")
        AtomicFileStore.writeTextAtomic(File(context.filesDir, NAMES_FILE), sb.toString())
    }

    suspend fun buildGroups(
        context: Context,
        allItems: List<GalleryMediaItem>,
        locationFallbackLabel: String = "Location",
        personFallbackFormatter: (Int) -> String = { "Person $it" },
        eventFallbackLabel: String = "Event",
        tripPrefixLabel: String = "Trip",
        itemCountFormatter: (Int) -> String = { "$it items" },
        morningLabel: String = "Morning",
        afternoonLabel: String = "Afternoon",
        eveningLabel: String = "Evening",
        nightLabel: String = "Night",
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): SmartGroupingResult = withContext(Dispatchers.IO) {
        val photos = allItems
            .filter { !it.isVideo }
            .sortedByDescending { it.dateTakenSec.takeIf { ts -> ts > 0L } ?: it.dateModifiedSec }
            .take(MAX_SCAN_PHOTOS)

        if (photos.isEmpty()) return@withContext SmartGroupingResult()

        val indexFile = File(context.filesDir, INDEX_FILE)
        val cachedMap = loadIndex(indexFile).toMutableMap()
        val byUri = photos.associateBy { it.uriString }
        val extractedList = ArrayList<CachedPhotoFeatures>(photos.size)
        var dirtyCache = false
        var extractor: FaceEmbeddingExtractor? = null

        try {
            val total = photos.size
            var done = 0
            for (item in photos) {
                val existing = cachedMap[item.uriString]
                val validAvatars = existing?.faces?.all { File(it.avatarPath).exists() } ?: false
                val features = if (existing != null && existing.dateModifiedSec == item.dateModifiedSec && validAvatars) {
                    existing
                } else {
                    dirtyCache = true
                    if (extractor == null) {
                        extractor = FaceEmbeddingExtractor(context.applicationContext)
                    }
                    extractPhotoFeatures(context, item, extractor!!).also {
                        cachedMap[item.uriString] = it
                    }
                }
                extractedList += features
                done++
                if (dirtyCache && (done % 4 == 0 || done == total)) {
                    onProgress(done, total)
                }
            }
            if (dirtyCache) {
                // Prune entries no longer in scan window to keep cache bounded
                val activeKeys = photos.mapTo(HashSet()) { it.uriString }
                cachedMap.keys.retainAll(activeKeys)
                saveIndex(indexFile, cachedMap)
            }
        } finally {
            extractor?.close()
        }

        // 1. Locations (EXIF GPS clusters)
        val geoPhotos = extractedList.mapNotNull { feat ->
            val item = byUri[feat.uriString] ?: return@mapNotNull null
            if (feat.lat != null && feat.lon != null) GeoPhoto(item, feat.lat, feat.lon) else null
        }
        val geocoder = runCatching {
            if (Geocoder.isPresent()) Geocoder(context, Locale.getDefault()) else null
        }.getOrNull()
        val locationGroups = clusterByLocation(
            geocoder = geocoder,
            geoPhotos = geoPhotos,
            fallbackLabel = locationFallbackLabel,
            itemCountFormatter = itemCountFormatter,
        )

        // 2. People (ML Kit aligned faces + MobileFaceNet cosine clustering)
        val allFaces = extractedList.flatMap { it.faces }
        val customNames = loadPersonNames(context)
        val faceClusters = SmartGroupingClusterer.clusterFaces(allFaces, customNames)
        val peopleGroups = faceClusters.mapIndexed { idx, cluster ->
            val items = cluster.photoUris
                .mapNotNull { byUri[it] }
                .sortedByDescending { it.dateTakenSec.takeIf { ts -> ts > 0L } ?: it.dateModifiedSec }
            SmartPhotoGroup(
                id = cluster.clusterId,
                kind = SmartGroupKind.PEOPLE,
                title = cluster.customName ?: personFallbackFormatter(idx + 1),
                subtitle = itemCountFormatter(items.size),
                items = items,
                avatarPath = cluster.avatarPath,
            )
        }.filter { it.items.isNotEmpty() }

        // 3. Events (spatio-temporal + HSV visual similarity + non-event bucket exclusion)
        val eventRecords = extractedList.mapNotNull { feat ->
            val item = byUri[feat.uriString] ?: return@mapNotNull null
            val ts = feat.dateTakenSec.takeIf { it > 0L }
                ?: item.dateTakenSec.takeIf { it > 0L }
                ?: item.dateModifiedSec
            EventPhotoRecord(
                uriString = item.uriString,
                bucketName = item.bucketName,
                timestampSec = ts,
                lat = feat.lat,
                lon = feat.lon,
                visualSig = feat.visualSig,
            )
        }
        val eventClusters = SmartGroupingClusterer.clusterEvents(eventRecords)
        val zone = ZoneId.systemDefault()
        val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
        val eventGroups = eventClusters.map { cluster ->
            val items = cluster.photoUris.mapNotNull { byUri[it] }
            val zdt = Instant.ofEpochSecond(cluster.startTimestampSec).atZone(zone)
            val dateLabel = runCatching { zdt.format(dateFmt) }.getOrDefault(eventFallbackLabel)
            val dayPart = when (zdt.hour) {
                in 5..11 -> morningLabel
                in 12..17 -> afternoonLabel
                in 18..22 -> eveningLabel
                else -> nightLabel
            }
            val place = if (cluster.avgLat != null && cluster.avgLon != null) {
                resolveLocationName(geocoder, cluster.avgLat, cluster.avgLon, "")
            } else {
                ""
            }
            val title = when {
                cluster.isTripAwayFromHome && place.isNotBlank() -> "$tripPrefixLabel • $place ($dateLabel)"
                cluster.isTripAwayFromHome -> "$tripPrefixLabel • $dateLabel"
                place.isNotBlank() -> "$place • $dateLabel • $dayPart"
                else -> "$dateLabel • $dayPart"
            }
            SmartPhotoGroup(
                id = cluster.id,
                kind = SmartGroupKind.EVENT,
                title = title,
                subtitle = itemCountFormatter(items.size),
                items = items,
            )
        }.filter { it.items.isNotEmpty() }

        SmartGroupingResult(
            locations = locationGroups,
            people = peopleGroups,
            events = eventGroups,
            scannedCount = photos.size,
        )
    }

    private suspend fun extractPhotoFeatures(
        context: Context,
        item: GalleryMediaItem,
        extractor: FaceEmbeddingExtractor,
    ): CachedPhotoFeatures {
        val uri = runCatching { Uri.parse(item.uriString) }.getOrNull()
            ?: return CachedPhotoFeatures(item.uriString, item.dateModifiedSec, item.dateTakenSec, null, null, null, emptyList())

        var lat: Double? = null
        var lon: Double? = null
        var exifDateSec: Long = item.dateTakenSec.takeIf { it > 0L } ?: item.dateModifiedSec

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val latLong = FloatArray(2)
                if (exif.getLatLong(latLong)) {
                    lat = latLong[0].toDouble()
                    lon = latLong[1].toDouble()
                }
                val dtRaw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!dtRaw.isNullOrBlank()) {
                    val parsed = runCatching {
                        java.time.LocalDateTime.parse(dtRaw.trim(), EXIF_DATE_FMT)
                            .atZone(ZoneId.systemDefault())
                            .toEpochSecond()
                    }.getOrNull()
                    if (parsed != null && parsed > 0L) exifDateSec = parsed
                }
            }
        }

        val bitmap = GalleryMediaLoader.loadFullBitmap(context, uri, maxDim = 720)
        var visualSig: FloatArray? = null
        var faces: List<FaceEmbeddingRecord> = emptyList()
        if (bitmap != null) {
            try {
                // Compute compact 36-dim HSV visual signature from a 48x48 downscale
                val tiny = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
                val pixels = IntArray(48 * 48)
                tiny.getPixels(pixels, 0, 48, 0, 0, 48, 48)
                if (tiny !== bitmap) tiny.recycle()
                visualSig = SmartGroupingClusterer.computeHsvVisualSignature(pixels)

                // Extract aligned MobileFaceNet face embeddings
                faces = extractor.extractFaces(item.uriString, bitmap)
            } finally {
                bitmap.recycle()
            }
        }

        return CachedPhotoFeatures(
            uriString = item.uriString,
            dateModifiedSec = item.dateModifiedSec,
            dateTakenSec = exifDateSec,
            lat = lat,
            lon = lon,
            visualSig = visualSig,
            faces = faces,
        )
    }

    private fun clusterByLocation(
        geocoder: Geocoder?,
        geoPhotos: List<GeoPhoto>,
        fallbackLabel: String,
        itemCountFormatter: (Int) -> String,
    ): List<SmartPhotoGroup> {
        if (geoPhotos.isEmpty()) return emptyList()
        val clusters = mutableListOf<MutableList<GeoPhoto>>()
        for (gp in geoPhotos) {
            val match = clusters.firstOrNull { cluster ->
                val c = cluster.first()
                SmartGroupingClusterer.haversineKm(c.lat, c.lon, gp.lat, gp.lon) <= LOCATION_CLUSTER_KM
            }
            if (match != null) match += gp else clusters += mutableListOf(gp)
        }
        return clusters
            .sortedByDescending { it.size }
            .mapIndexed { idx, cluster ->
                val avgLat = cluster.map { it.lat }.average()
                val avgLon = cluster.map { it.lon }.average()
                val title = resolveLocationName(geocoder, avgLat, avgLon, fallbackLabel)
                    .ifBlank { "$fallbackLabel ${String.format(Locale.US, "%.2f, %.2f", avgLat, avgLon)}" }
                SmartPhotoGroup(
                    id = "loc_${idx}_${(avgLat * 100).toInt()}_${(avgLon * 100).toInt()}",
                    kind = SmartGroupKind.LOCATION,
                    title = title,
                    subtitle = itemCountFormatter(cluster.size),
                    items = cluster.map { it.item }.sortedByDescending { it.dateTakenSec.takeIf { ts -> ts > 0L } ?: it.dateModifiedSec },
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
        return fallbackLabel
    }

    private fun saveIndex(file: File, map: Map<String, CachedPhotoFeatures>) {
        val sb = StringBuilder("[\n")
        val entries = map.values.toList()
        entries.forEachIndexed { idx, f ->
            if (idx > 0) sb.append(",\n")
            sb.append("  {\"u\": "); KrillionJson.appendQuoted(sb, f.uriString)
            sb.append(", \"m\": ").append(f.dateModifiedSec)
            sb.append(", \"t\": ").append(f.dateTakenSec)
            if (f.lat != null && f.lon != null) {
                sb.append(", \"lat\": ").append(f.lat).append(", \"lon\": ").append(f.lon)
            }
            if (f.visualSig != null) {
                sb.append(", \"vs\": [")
                f.visualSig.forEachIndexed { i, v -> if (i > 0) sb.append(','); sb.append(String.format(Locale.US, "%.4f", v)) }
                sb.append(']')
            }
            sb.append(", \"faces\": [")
            f.faces.forEachIndexed { fi, face ->
                if (fi > 0) sb.append(',')
                sb.append("{\"id\": "); KrillionJson.appendQuoted(sb, face.faceId)
                sb.append(", \"ey\": ").append(String.format(Locale.US, "%.2f", face.eulerY))
                sb.append(", \"ar\": ").append(face.area)
                sb.append(", \"av\": "); KrillionJson.appendQuoted(sb, face.avatarPath)
                sb.append(", \"em\": [")
                face.embedding.forEachIndexed { ei, ev -> if (ei > 0) sb.append(','); sb.append(String.format(Locale.US, "%.4f", ev)) }
                sb.append("]}")
            }
            sb.append("]}")
        }
        sb.append("\n]")
        AtomicFileStore.writeTextAtomic(file, sb.toString())
    }

    private fun loadIndex(file: File): Map<String, CachedPhotoFeatures> {
        val raw = AtomicFileStore.readTextOrNull(file) ?: return emptyMap()
        return runCatching {
            val wrapped = KrillionJson.parseObject("{\"items\":$raw}") ?: return emptyMap()
            val list = wrapped["items"] as? List<*> ?: return emptyMap()
            val result = LinkedHashMap<String, CachedPhotoFeatures>(list.size)
            for (el in list) {
                val o = el as? Map<*, *> ?: continue
                val uri = o["u"] as? String ?: continue
                val mod = (o["m"] as? Number)?.toLong() ?: 0L
                val taken = (o["t"] as? Number)?.toLong() ?: mod
                val lat = (o["lat"] as? Number)?.toDouble()
                val lon = (o["lon"] as? Number)?.toDouble()
                val vs = (o["vs"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }?.toFloatArray()
                val faces = (o["faces"] as? List<*>)?.mapNotNull { fe ->
                    val fo = fe as? Map<*, *> ?: return@mapNotNull null
                    val id = fo["id"] as? String ?: return@mapNotNull null
                    val ey = (fo["ey"] as? Number)?.toFloat() ?: 0f
                    val ar = (fo["ar"] as? Number)?.toInt() ?: 0
                    val av = fo["av"] as? String ?: return@mapNotNull null
                    val em = (fo["em"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }?.toFloatArray()
                        ?: return@mapNotNull null
                    if (em.isEmpty()) return@mapNotNull null
                    FaceEmbeddingRecord(uri, id, em, ey, ar, av)
                }.orEmpty()
                result[uri] = CachedPhotoFeatures(uri, mod, taken, lat, lon, vs, faces)
            }
            result
        }.getOrDefault(emptyMap())
    }
}
