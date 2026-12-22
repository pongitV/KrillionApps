package com.krillion.music.data

import android.content.Context
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

data class LrcLibResult(
    val syncedLyrics: String?,
    val plainLyrics: String?,
)

data class MusicBrainzMatch(
    val title: String,
    val artist: String,
    val album: String,
    val year: Int?,
    val genre: String?,
    val releaseMbid: String?,
)

/**
 * Cliente HTTP leve em Kotlin puro para consultas opt-in gratuitas e sem API key:
 * - LRCLIB (letras sincronizadas .lrc)
 * - MusicBrainz + Cover Art Archive (metadados e capas de álbum)
 */
object OnlineMetadataClient {
    private const val USER_AGENT = "KrillionMusic/0.1.0 (https://github.com/KrillionApps)"
    private const val TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 5

    suspend fun fetchLyricsFromLrcLib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
    ): LrcLibResult? = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isEmpty()) return@withContext null

        val durationSec = (durationMs / 1000L).coerceAtLeast(0L)
        val params = buildString {
            append("track_name=").append(enc(cleanTitle))
            if (cleanArtist.isNotEmpty()) append("&artist_name=").append(enc(cleanArtist))
            if (album.isNotBlank()) append("&album_name=").append(enc(album.trim()))
            if (durationSec > 0L) append("&duration=").append(durationSec)
        }
        val directBody = httpGetText("https://lrclib.net/api/get?$params")
        parseLrcLibJson(directBody)?.let { return@withContext it }

        val query = listOf(cleanArtist, cleanTitle).filter { it.isNotEmpty() }.joinToString(" ")
        val searchBody = httpGetText("https://lrclib.net/api/search?q=${enc(query)}")
        parseLrcLibJson(searchBody)
    }

    suspend fun searchMusicBrainz(title: String, artist: String): List<MusicBrainzMatch> =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim()
            if (cleanTitle.isEmpty()) return@withContext emptyList()
            val queryParts = buildList {
                add("recording:\"$cleanTitle\"")
                if (artist.isNotBlank() && !artist.equals("Unknown Artist", ignoreCase = true)) {
                    add("artist:\"${artist.trim()}\"")
                }
            }
            val url = "https://musicbrainz.org/ws/2/recording/?query=${enc(queryParts.joinToString(" AND "))}&fmt=json&limit=5"
            val body = httpGetText(url)
            parseMusicBrainzJson(body)
        }

    suspend fun downloadCoverArt(context: Context, trackUri: String, releaseMbid: String): String? =
        withContext(Dispatchers.IO) {
            if (releaseMbid.isBlank()) return@withContext null
            val bytes = httpGetBytes("https://coverartarchive.org/release/$releaseMbid/front-500") ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            runCatching {
                val dir = File(context.filesDir, "cover_art").apply { mkdirs() }
                val hash = sha256Short(trackUri)
                val outFile = File(dir, "$hash.jpg")
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }.getOrNull()
        }

    /**
     * Parser puro para respostas JSON de `/api/get` (objeto) ou `/api/search` (array) do LRCLIB.
     */
    fun parseLrcLibJson(raw: String?): LrcLibResult? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return runCatching {
            if (trimmed.startsWith('[')) {
                val firstObjBody = extractFirstObjectFromArray(trimmed) ?: return@runCatching null
                val obj = KrillionJson.parseObject(firstObjBody) ?: return@runCatching null
                extractLrcFromObject(obj)
            } else {
                val obj = KrillionJson.parseObject(trimmed) ?: return@runCatching null
                extractLrcFromObject(obj)
            }
        }.getOrNull()
    }

    /**
     * Parser puro para resposta JSON de `/ws/2/recording/?fmt=json` do MusicBrainz.
     */
    fun parseMusicBrainzJson(raw: String?): List<MusicBrainzMatch> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return@runCatching emptyList()
            val recordings = root["recordings"] as? List<*> ?: return@runCatching emptyList()
            recordings.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val title = (o["title"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val artistCredit = (o["artist-credit"] as? List<*>)?.firstOrNull() as? Map<*, *>
                val artistName = (artistCredit?.get("name") as? String).orEmpty()
                val release = (o["releases"] as? List<*>)?.firstOrNull() as? Map<*, *>
                val albumTitle = (release?.get("title") as? String).orEmpty()
                val releaseMbid = (release?.get("id") as? String)?.takeIf { it.isNotBlank() }
                val dateStr = (release?.get("date") as? String).orEmpty()
                val year = Regex("\\b(19|20)\\d{2}\\b").find(dateStr)?.value?.toIntOrNull()
                val tagObj = (o["tags"] as? List<*>)?.firstOrNull() as? Map<*, *>
                val genre = (tagObj?.get("name") as? String)?.takeIf { it.isNotBlank() }
                    ?.replaceFirstChar { it.uppercase() }
                MusicBrainzMatch(
                    title = title,
                    artist = artistName,
                    album = albumTitle,
                    year = year,
                    genre = genre,
                    releaseMbid = releaseMbid,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun extractLrcFromObject(obj: Map<*, *>): LrcLibResult? {
        val synced = (obj["syncedLyrics"] as? String)?.takeIf { it.isNotBlank() }
        val plain = (obj["plainLyrics"] as? String)?.takeIf { it.isNotBlank() }
        if (synced == null && plain == null) return null
        return LrcLibResult(syncedLyrics = synced, plainLyrics = plain)
    }

    private fun extractFirstObjectFromArray(arrayJson: String): String? {
        val start = arrayJson.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until arrayJson.length) {
            val c = arrayJson[i]
            if (inString) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') inString = false
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return arrayJson.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun httpGetText(urlString: String): String? =
        httpGetBytes(urlString)?.toString(Charsets.UTF_8)

    private fun httpGetBytes(initialUrl: String): ByteArray? = runCatching {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json, image/*")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return@runCatching null
                currentUrl = URL(URL(currentUrl), loc).toString()
            } else if (code in 200..299) {
                return@runCatching conn.inputStream.use { it.readBytes() }.also { conn.disconnect() }
            } else {
                conn.disconnect()
                return@runCatching null
            }
        }
        null
    }.getOrNull()

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun sha256Short(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
