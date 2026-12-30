package com.krillion.weather.data

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.krillion.core.common.KrillionJson
import com.krillion.weather.ui.MapTileCoord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections

enum class WeatherMapStyle {
    STANDARD_OSM,
    DARK,
    SATELLITE,
    TOPO,
}

data class RainRadarFrame(
    val host: String,
    val path: String,
    val timeEpochSec: Long,
)

data class FallbackTileMatch(
    val bitmap: ImageBitmap,
    val srcOffsetX: Int,
    val srcOffsetY: Int,
    val srcSize: Int,
)

/**
 * Carregador FOSS de tiles cartograficos (OpenStreetMap, CARTO Dark, Esri Satellite,
 * OpenTopoMap Relevo) + overlay de radar de chuva em tempo real via RainViewer.
 * Zero API key e zero telemetria.
 */
object WeatherMapTileLoader {
    private const val TILE_CACHE_DIR = "weather_map_tiles"
    private const val MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L
    private const val RADAR_META_MAX_AGE_MS = 10L * 60L * 1000L
    private const val USER_AGENT = "KrillionWeather/0.3.2 (https://github.com/pongitV/KrillionApps)"

    private val memoryCache = LruCache<String, ImageBitmap>(84)
    private val radarMemoryCache = LruCache<String, ImageBitmap>(48)
    private val inFlight = Collections.synchronizedSet(mutableSetOf<String>())

    @Volatile
    private var cachedRadarFrame: RainRadarFrame? = null

    @Volatile
    private var cachedRadarFetchedAtMs: Long = 0L

    private fun styleKey(style: WeatherMapStyle): String = when (style) {
        WeatherMapStyle.STANDARD_OSM -> "osm"
        WeatherMapStyle.DARK -> "dark"
        WeatherMapStyle.SATELLITE -> "sat"
        WeatherMapStyle.TOPO -> "topo"
    }

    private fun cacheKey(coord: MapTileCoord, style: WeatherMapStyle): String =
        "${styleKey(style)}_${coord.z}_${coord.x}_${coord.y}"

    private fun radarCacheKey(coord: MapTileCoord, frame: RainRadarFrame): String =
        "radar_${frame.timeEpochSec}_${coord.z}_${coord.x}_${coord.y}"

    fun attributionFor(style: WeatherMapStyle, showRadar: Boolean): String {
        val base = when (style) {
            WeatherMapStyle.STANDARD_OSM -> "© OpenStreetMap"
            WeatherMapStyle.DARK -> "© CARTO / OSM"
            WeatherMapStyle.SATELLITE -> "© Esri"
            WeatherMapStyle.TOPO -> "© OpenTopoMap"
        }
        return if (showRadar) "$base · RainViewer" else base
    }

    fun getCachedSync(coord: MapTileCoord, style: WeatherMapStyle): ImageBitmap? =
        memoryCache.get(cacheKey(coord, style))

    fun getCachedRadarSync(coord: MapTileCoord, frame: RainRadarFrame): ImageBitmap? =
        radarMemoryCache.get(radarCacheKey(coord, frame))

    fun findFallbackParentTile(coord: MapTileCoord, style: WeatherMapStyle): FallbackTileMatch? =
        findParentInCache(memoryCache, coord) { c -> cacheKey(c, style) }

    fun findFallbackRadarParentTile(coord: MapTileCoord, frame: RainRadarFrame): FallbackTileMatch? =
        findParentInCache(radarMemoryCache, coord) { c -> radarCacheKey(c, frame) }

    private fun findParentInCache(
        cache: LruCache<String, ImageBitmap>,
        coord: MapTileCoord,
        keyBuilder: (MapTileCoord) -> String,
    ): FallbackTileMatch? {
        for (delta in 1..3) {
            val pz = coord.z - delta
            if (pz < 2) break
            val div = 1 shl delta
            val px = coord.x / div
            val py = coord.y / div
            val parent = cache.get(keyBuilder(MapTileCoord(pz, px, py))) ?: continue
            val tileSize = parent.width
            if (tileSize <= 0) continue
            val subSize = (tileSize / div).coerceAtLeast(1)
            val subX = (coord.x % div) * subSize
            val subY = (coord.y % div) * subSize
            return FallbackTileMatch(
                bitmap = parent,
                srcOffsetX = subX,
                srcOffsetY = subY,
                srcSize = subSize,
            )
        }
        return null
    }

    suspend fun loadTile(
        context: Context,
        coord: MapTileCoord,
        style: WeatherMapStyle,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = cacheKey(coord, style)
        memoryCache.get(key)?.let { return@withContext it }

        val dir = File(context.cacheDir, "$TILE_CACHE_DIR/${styleKey(style)}").apply { mkdirs() }
        val file = File(dir, "${coord.z}_${coord.x}_${coord.y}.png")

        if (file.exists() && file.length() > 128L && (System.currentTimeMillis() - file.lastModified()) < MAX_AGE_MS) {
            decodeAndCache(memoryCache, key, file.readBytes())?.let { return@withContext it }
        }

        if (!inFlight.add(key)) return@withContext null
        try {
            val urls = when (style) {
                WeatherMapStyle.STANDARD_OSM -> listOf(
                    "https://tile.openstreetmap.org/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/${coord.z}/${coord.x}/${coord.y}.png",
                )
                WeatherMapStyle.DARK -> listOf(
                    "https://a.basemaps.cartocdn.com/dark_all/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://b.basemaps.cartocdn.com/dark_all/${coord.z}/${coord.x}/${coord.y}.png",
                )
                WeatherMapStyle.SATELLITE -> listOf(
                    // Esri World Imagery usa ordem /{z}/{y}/{x}
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/${coord.z}/${coord.y}/${coord.x}",
                )
                WeatherMapStyle.TOPO -> listOf(
                    "https://a.tile.opentopomap.org/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://b.tile.opentopomap.org/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://tile.openstreetmap.org/${coord.z}/${coord.x}/${coord.y}.png",
                )
            }

            for (urlStr in urls) {
                val bytes = downloadBytes(urlStr) ?: continue
                if (bytes.size > 128) {
                    writeAtomicBytes(file, bytes)
                    val bmp = decodeAndCache(memoryCache, key, bytes)
                    if (bmp != null) return@withContext bmp
                }
            }
            if (file.exists() && file.length() > 128L) {
                return@withContext decodeAndCache(memoryCache, key, file.readBytes())
            }
            null
        } finally {
            inFlight.remove(key)
        }
    }

    suspend fun fetchLatestRainRadarFrame(): RainRadarFrame? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cachedRadarFrame?.let { frame ->
            if ((now - cachedRadarFetchedAtMs) < RADAR_META_MAX_AGE_MS) {
                return@withContext frame
            }
        }
        val bytes = downloadBytes("https://api.rainviewer.com/public/weather-maps.json", accept = "application/json")
            ?: return@withContext cachedRadarFrame
        val parsed = runCatching {
            val root = KrillionJson.parseObject(bytes.toString(Charsets.UTF_8)) ?: return@runCatching null
            val host = (root["host"] as? String)?.trimEnd('/').orEmpty().ifBlank { "https://tilecache.rainviewer.com" }
            val radarObj = root["radar"] as? Map<*, *> ?: return@runCatching null
            val pastList = radarObj["past"] as? List<*> ?: return@runCatching null
            val latest = pastList.lastOrNull() as? Map<*, *> ?: return@runCatching null
            val path = (latest["path"] as? String)?.takeIf { it.isNotBlank() } ?: return@runCatching null
            val timeSec = (latest["time"] as? Number)?.toLong() ?: (now / 1000L)
            RainRadarFrame(host = host, path = path, timeEpochSec = timeSec)
        }.getOrNull()
        if (parsed != null) {
            cachedRadarFrame = parsed
            cachedRadarFetchedAtMs = now
        }
        parsed ?: cachedRadarFrame
    }

    suspend fun loadRadarTile(
        context: Context,
        coord: MapTileCoord,
        frame: RainRadarFrame,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        // RainViewer suporta zoom ate 12 nativamente
        if (coord.z > 12 || coord.z < 1) return@withContext null
        val key = radarCacheKey(coord, frame)
        radarMemoryCache.get(key)?.let { return@withContext it }
        if (!inFlight.add(key)) return@withContext null
        try {
            val url = "${frame.host}${frame.path}/256/${coord.z}/${coord.x}/${coord.y}/2/1_1.png"
            val bytes = downloadBytes(url) ?: return@withContext null
            if (bytes.size <= 64) return@withContext null
            val bmp = decodeAndCache(radarMemoryCache, key, bytes)
            // Persiste em cache temporario opcional (somente ultimo frame)
            if (bmp != null) {
                val dir = File(context.cacheDir, "$TILE_CACHE_DIR/radar").apply { mkdirs() }
                writeAtomicBytes(File(dir, "${frame.timeEpochSec}_${coord.z}_${coord.x}_${coord.y}.png"), bytes)
            }
            bmp
        } finally {
            inFlight.remove(key)
        }
    }

    private fun writeAtomicBytes(target: File, bytes: ByteArray) {
        runCatching {
            val tmp = File(target.parentFile, "${target.name}.${Thread.currentThread().id}.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun downloadBytes(
        urlStr: String,
        accept: String = "image/png, image/jpeg, image/*",
    ): ByteArray? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", accept)
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun decodeAndCache(
        cache: LruCache<String, ImageBitmap>,
        key: String,
        bytes: ByteArray,
    ): ImageBitmap? = try {
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() ?: return null
        cache.put(key, decoded)
        decoded
    } catch (_: Throwable) {
        null
    }
}
