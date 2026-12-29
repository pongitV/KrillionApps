package com.krillion.weather.data

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.krillion.weather.ui.MapTileCoord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections

data class FallbackTileMatch(
    val bitmap: ImageBitmap,
    val srcOffsetX: Int,
    val srcOffsetY: Int,
    val srcSize: Int,
)

/**
 * Carregador FOSS de tiles cartográficos (CARTO Voyager/Dark com fallback OpenStreetMap)
 * com cache LRU em memória e cache em disco por 14 dias. Zero API key e zero telemetria.
 */
object WeatherMapTileLoader {
    private const val TILE_CACHE_DIR = "weather_map_tiles"
    private const val MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L
    private const val USER_AGENT = "KrillionWeather/0.3.1 (FOSS offline-first weather app)"

    private val memoryCache = LruCache<String, ImageBitmap>(72)
    private val inFlight = Collections.synchronizedSet(mutableSetOf<String>())

    private fun styleKey(isDark: Boolean): String = if (isDark) "dark" else "voyager"

    private fun cacheKey(coord: MapTileCoord, isDark: Boolean): String =
        "${styleKey(isDark)}_${coord.z}_${coord.x}_${coord.y}"

    fun getCachedSync(coord: MapTileCoord, isDark: Boolean): ImageBitmap? =
        memoryCache.get(cacheKey(coord, isDark))

    fun findFallbackParentTile(coord: MapTileCoord, isDark: Boolean): FallbackTileMatch? {
        for (delta in 1..2) {
            val pz = coord.z - delta
            if (pz < 3) break
            val div = 1 shl delta
            val px = coord.x / div
            val py = coord.y / div
            val parent = memoryCache.get(cacheKey(MapTileCoord(pz, px, py), isDark)) ?: continue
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
        isDark: Boolean,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = cacheKey(coord, isDark)
        memoryCache.get(key)?.let { return@withContext it }

        val dir = File(context.cacheDir, "$TILE_CACHE_DIR/${styleKey(isDark)}").apply { mkdirs() }
        val file = File(dir, "${coord.z}_${coord.x}_${coord.y}.png")

        if (file.exists() && file.length() > 128L && (System.currentTimeMillis() - file.lastModified()) < MAX_AGE_MS) {
            decodeAndCache(key, file.readBytes())?.let { return@withContext it }
        }

        if (!inFlight.add(key)) return@withContext null
        try {
            val urls = if (isDark) {
                listOf(
                    "https://a.basemaps.cartocdn.com/dark_all/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://b.basemaps.cartocdn.com/dark_all/${coord.z}/${coord.x}/${coord.y}.png",
                )
            } else {
                listOf(
                    "https://a.basemaps.cartocdn.com/rastertiles/voyager/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://b.basemaps.cartocdn.com/rastertiles/voyager/${coord.z}/${coord.x}/${coord.y}.png",
                    "https://tile.openstreetmap.org/${coord.z}/${coord.x}/${coord.y}.png",
                )
            }

            for (urlStr in urls) {
                val bytes = downloadBytes(urlStr) ?: continue
                if (bytes.size > 128) {
                    runCatching { file.writeBytes(bytes) }
                    val bmp = decodeAndCache(key, bytes)
                    if (bmp != null) return@withContext bmp
                }
            }
            if (file.exists() && file.length() > 128L) {
                return@withContext decodeAndCache(key, file.readBytes())
            }
            null
        } finally {
            inFlight.remove(key)
        }
    }

    private fun downloadBytes(urlStr: String): ByteArray? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "image/png, image/*")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun decodeAndCache(key: String, bytes: ByteArray): ImageBitmap? = runCatching {
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() ?: return@runCatching null
        memoryCache.put(key, decoded)
        decoded
    }.getOrNull()
}
