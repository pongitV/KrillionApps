package com.krillion.gallery.model

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class FaceEmbeddingRecord(
    val photoUri: String,
    val faceId: String,
    val embedding: FloatArray,
    val eulerY: Float,
    val area: Int,
    val avatarPath: String,
) {
    val qualityScore: Float
        get() = (area.coerceAtLeast(1).toFloat()) / (1f + abs(eulerY) / 15f)
}

data class FaceCluster(
    val clusterId: String,
    val representativeFaceId: String,
    val avatarPath: String,
    val photoUris: List<String>,
    val customName: String?,
)

data class EventPhotoRecord(
    val uriString: String,
    val bucketName: String,
    val timestampSec: Long,
    val lat: Double?,
    val lon: Double?,
    val visualSig: FloatArray?,
)

data class EventCluster(
    val id: String,
    val startTimestampSec: Long,
    val endTimestampSec: Long,
    val avgLat: Double?,
    val avgLon: Double?,
    val isTripAwayFromHome: Boolean,
    val photoUris: List<String>,
)

/**
 * Pure clustering engine for Google Photos-style People (average-linkage + min-link guard)
 * and Events (spatio-temporal + HSV visual similarity + non-event folder exclusion).
 */
object SmartGroupingClusterer {
    const val FACE_AVG_SIM_THRESHOLD = 0.58f
    const val FACE_MIN_SIM_THRESHOLD = 0.44f

    private const val EVENT_HARD_GPS_SPLIT_KM = 15.0
    private const val EVENT_SHORT_GAP_SEC = 3L * 3600L
    private const val EVENT_SHORT_GPS_KM = 10.0
    private const val EVENT_SAME_DAY_GAP_SEC = 8L * 3600L
    private const val EVENT_SAME_DAY_GPS_KM = 2.0
    private const val EVENT_VISUAL_GAP_SEC = 45L * 60L
    private const val EVENT_VISUAL_SIM_THRESHOLD = 0.72f
    private const val HOME_AWAY_KM = 40.0

    private val NON_EVENT_BUCKETS = listOf(
        "screenshot",
        "whatsapp images",
        "whatsapp documents",
        "whatsapp animated",
        "telegram",
        "download",
        "stickers",
        "memes",
        "reddit",
        "pinterest",
    )

    fun l2Normalize(vec: FloatArray): FloatArray {
        var sumSq = 0.0
        for (v in vec) sumSq += v * v
        val norm = sqrt(sumSq).toFloat()
        if (norm <= 1e-6f) return vec.copyOf()
        return FloatArray(vec.size) { vec[it] / norm }
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var na = 0f
        var nb = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = sqrt(na * nb)
        return if (denom <= 1e-6f) 0f else (dot / denom).coerceIn(-1f, 1f)
    }

    /**
     * Agglomerative clustering with BOTH average-linkage and minimum-link guards.
     * Prevents transitive chaining between different people.
     */
    fun clusterFaces(
        faces: List<FaceEmbeddingRecord>,
        customNames: Map<String, String> = emptyMap(),
        avgThreshold: Float = FACE_AVG_SIM_THRESHOLD,
        minThreshold: Float = FACE_MIN_SIM_THRESHOLD,
    ): List<FaceCluster> {
        if (faces.isEmpty()) return emptyList()
        val normalized = faces.map { it.copy(embedding = l2Normalize(it.embedding)) }
        val clusters = normalized.map { mutableListOf(it) }.toMutableList()

        // Pairwise similarity matrix for fast lookups
        val simCache = HashMap<Long, Float>(normalized.size * 4)
        fun pairKey(i: Int, j: Int): Long {
            val lo = if (i < j) i else j
            val hi = if (i < j) j else i
            return (lo.toLong() shl 32) or (hi.toLong() and 0xFFFFFFFFL)
        }
        val indexMap = HashMap<String, Int>(normalized.size)
        normalized.forEachIndexed { idx, f -> indexMap[f.faceId] = idx }

        fun simBetween(a: FaceEmbeddingRecord, b: FaceEmbeddingRecord): Float {
            val ia = indexMap[a.faceId] ?: return cosineSimilarity(a.embedding, b.embedding)
            val ib = indexMap[b.faceId] ?: return cosineSimilarity(a.embedding, b.embedding)
            val key = pairKey(ia, ib)
            return simCache.getOrPut(key) { cosineSimilarity(a.embedding, b.embedding) }
        }

        while (clusters.size > 1) {
            var bestI = -1
            var bestJ = -1
            var bestAvg = avgThreshold
            for (i in 0 until clusters.size) {
                for (j in i + 1 until clusters.size) {
                    val ca = clusters[i]
                    val cb = clusters[j]
                    var sum = 0f
                    var minSim = 1f
                    var aborted = false
                    for (fa in ca) {
                        for (fb in cb) {
                            val s = simBetween(fa, fb)
                            if (s < minThreshold) {
                                aborted = true
                                break
                            }
                            sum += s
                            if (s < minSim) minSim = s
                        }
                        if (aborted) break
                    }
                    if (!aborted) {
                        val avg = sum / (ca.size * cb.size).toFloat()
                        if (avg >= bestAvg) {
                            bestAvg = avg
                            bestI = i
                            bestJ = j
                        }
                    }
                }
            }
            if (bestI < 0 || bestJ < 0) break
            clusters[bestI].addAll(clusters[bestJ])
            clusters.removeAt(bestJ)
        }

        return clusters
            .map { members ->
                val rep = members.maxBy { it.qualityScore }
                val uris = members.map { it.photoUri }.distinct()
                val clusterId = "person_${rep.faceId}"
                val customName = customNames[clusterId]
                    ?: members.firstNotNullOfOrNull { customNames["person_${it.faceId}"] }
                FaceCluster(
                    clusterId = clusterId,
                    representativeFaceId = rep.faceId,
                    avatarPath = rep.avatarPath,
                    photoUris = uris,
                    customName = customName?.takeIf { it.isNotBlank() },
                )
            }
            .sortedWith(compareByDescending<FaceCluster> { it.photoUris.size }.thenBy { it.clusterId })
    }

    fun isNonEventBucket(bucketName: String): Boolean {
        val lower = bucketName.trim().lowercase(Locale.US)
        return NON_EVENT_BUCKETS.any { lower.contains(it) }
    }

    /**
     * Spatio-temporal + visual event clustering.
     * Excludes non-event folders and splits immediately on large GPS jumps.
     */
    fun clusterEvents(
        records: List<EventPhotoRecord>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<EventCluster> {
        val eligible = records
            .filter { it.timestampSec > 0L && !isNonEventBucket(it.bucketName) }
            .sortedBy { it.timestampSec }
        if (eligible.size < 2) return emptyList()

        // Estimate "home" coordinates from the largest 15km GPS cluster
        val gpsPoints = eligible.mapNotNull { r ->
            if (r.lat != null && r.lon != null) r.lat to r.lon else null
        }
        val homeCoord: Pair<Double, Double>? = if (gpsPoints.size >= 4) {
            val buckets = mutableListOf<MutableList<Pair<Double, Double>>>()
            for (pt in gpsPoints) {
                val match = buckets.firstOrNull { b -> haversineKm(b.first().first, b.first().second, pt.first, pt.second) <= 15.0 }
                if (match != null) match += pt else buckets += mutableListOf(pt)
            }
            val biggest = buckets.maxByOrNull { it.size }
            if (biggest != null && biggest.size >= 3) {
                biggest.map { it.first }.average() to biggest.map { it.second }.average()
            } else {
                null
            }
        } else {
            null
        }

        val clusters = mutableListOf<MutableList<EventPhotoRecord>>()
        for (rec in eligible) {
            val current = clusters.lastOrNull()
            if (current != null && shouldMergeIntoEvent(current.last(), rec, zoneId)) {
                current += rec
            } else {
                clusters += mutableListOf(rec)
            }
        }

        return clusters
            .filter { grp ->
                when {
                    grp.size >= 3 -> true
                    grp.size == 2 -> {
                        val a = grp[0]
                        val b = grp[1]
                        val hasCloseGps = a.lat != null && a.lon != null && b.lat != null && b.lon != null &&
                            haversineKm(a.lat, a.lon, b.lat, b.lon) <= EVENT_SAME_DAY_GPS_KM
                        val hasHighVis = a.visualSig != null && b.visualSig != null &&
                            cosineSimilarity(a.visualSig, b.visualSig) >= EVENT_VISUAL_SIM_THRESHOLD
                        hasCloseGps || hasHighVis
                    }
                    else -> false
                }
            }
            .mapIndexed { idx, grp ->
                val startSec = grp.first().timestampSec
                val endSec = grp.last().timestampSec
                val gpsInGrp = grp.filter { it.lat != null && it.lon != null }
                val avgLat = if (gpsInGrp.isNotEmpty()) gpsInGrp.map { it.lat!! }.average() else null
                val avgLon = if (gpsInGrp.isNotEmpty()) gpsInGrp.map { it.lon!! }.average() else null
                val startDay = Instant.ofEpochSecond(startSec).atZone(zoneId).toLocalDate()
                val endDay = Instant.ofEpochSecond(endSec).atZone(zoneId).toLocalDate()
                val spanDays = ChronoUnit.DAYS.between(startDay, endDay)
                val awayFromHome = homeCoord != null && avgLat != null && avgLon != null &&
                    haversineKm(homeCoord.first, homeCoord.second, avgLat, avgLon) >= HOME_AWAY_KM
                EventCluster(
                    id = "evt_${idx}_$startSec",
                    startTimestampSec = startSec,
                    endTimestampSec = endSec,
                    avgLat = avgLat,
                    avgLon = avgLon,
                    isTripAwayFromHome = spanDays >= 1 && awayFromHome,
                    photoUris = grp.sortedByDescending { it.timestampSec }.map { it.uriString },
                )
            }
            .sortedByDescending { it.startTimestampSec }
            .take(36)
    }

    private fun shouldMergeIntoEvent(
        prev: EventPhotoRecord,
        next: EventPhotoRecord,
        zoneId: ZoneId,
    ): Boolean {
        val dt = (next.timestampSec - prev.timestampSec).coerceAtLeast(0L)
        val hasBothGps = prev.lat != null && prev.lon != null && next.lat != null && next.lon != null
        val distKm = if (hasBothGps) haversineKm(prev.lat!!, prev.lon!!, next.lat!!, next.lon!!) else null

        if (distKm != null && distKm > EVENT_HARD_GPS_SPLIT_KM) return false

        if (dt <= EVENT_SHORT_GAP_SEC && (distKm == null || distKm <= EVENT_SHORT_GPS_KM)) {
            return true
        }

        val prevDay = Instant.ofEpochSecond(prev.timestampSec).atZone(zoneId).toLocalDate()
        val nextDay = Instant.ofEpochSecond(next.timestampSec).atZone(zoneId).toLocalDate()
        if (prevDay == nextDay && dt <= EVENT_SAME_DAY_GAP_SEC && distKm != null && distKm <= EVENT_SAME_DAY_GPS_KM) {
            return true
        }

        if (dt <= EVENT_VISUAL_GAP_SEC && prev.visualSig != null && next.visualSig != null) {
            if (cosineSimilarity(prev.visualSig, next.visualSig) >= EVENT_VISUAL_SIM_THRESHOLD) {
                return true
            }
        }
        return false
    }

    /**
     * Compact 36-dim L2-normalized HSV histogram (18 Hue + 9 Sat + 9 Val) for fast visual similarity.
     */
    fun computeHsvVisualSignature(argbPixels: IntArray): FloatArray {
        val vec = FloatArray(36)
        if (argbPixels.isEmpty()) return vec
        for (px in argbPixels) {
            val r = ((px shr 16) and 0xFF) / 255f
            val g = ((px shr 8) and 0xFF) / 255f
            val b = (px and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val delta = max - min
            val hue = when {
                delta <= 1e-5f -> 0f
                max == r -> 60f * (((g - b) / delta) % 6f)
                max == g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }
            val sat = if (max <= 1e-5f) 0f else delta / max
            val value = max

            val hBin = ((hue / 360f) * 18f).toInt().coerceIn(0, 17)
            val sBin = (sat * 9f).toInt().coerceIn(0, 8)
            val vBin = (value * 9f).toInt().coerceIn(0, 8)
            vec[hBin] += 1f
            vec[18 + sBin] += 1f
            vec[27 + vBin] += 1f
        }
        return l2Normalize(vec)
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}
