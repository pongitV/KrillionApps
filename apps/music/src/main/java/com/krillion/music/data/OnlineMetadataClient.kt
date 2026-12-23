package com.krillion.music.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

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
    val artworkUrl: String? = null,
    val source: String = "MusicBrainz",
)

/**
 * Cliente HTTP leve em Kotlin puro para consultas opt-in gratuitas e sem API key:
 * - iTunes Search API (primário, rápido e com capas 600x600 diretas)
 * - MusicBrainz + Cover Art Archive (fallback / enriquecimento)
 * - LRCLIB (letras sincronizadas .lrc)
 */
object OnlineMetadataClient {
    private const val USER_AGENT = "KrillionMusic/0.2.0 (https://github.com/pongitV/KrillionApps)"
    private const val TIMEOUT_MS = 10_000
    private const val MAX_REDIRECTS = 5

    /**
     * Limpa ruídos comuns de nomes de arquivo (ex.: "01 - Track (Official Audio) [FLAC].flac").
     */
    fun sanitizeQueryText(raw: String): String {
        var cleaned = raw.trim()
        cleaned = cleaned.replace(Regex("\\.(mp3|flac|wav|ogg|opus|m4a|aac|dsf|dff|wma)$", RegexOption.IGNORE_CASE), "")
        cleaned = cleaned.replace(Regex("^\\d{1,3}\\s*[-._)]\\s*"), "")
        cleaned = cleaned.replace(Regex("\\[[^\\]]*]"), " ")
        cleaned = cleaned.replace(Regex("\\((official|audio|video|lyrics?|remaster(ed)?|hd|hq|flac|mp3|feat\\.?[^)]*)\\)", RegexOption.IGNORE_CASE), " ")
        cleaned = cleaned.replace(Regex("[_]+"), " ")
        cleaned = cleaned.replace(Regex("\\s{2,}"), " ").trim()
        return cleaned
    }

    private fun isUnknownArtist(artist: String): Boolean {
        val low = artist.trim().lowercase(Locale.US)
        return low.isEmpty() || low == "<unknown>" || low == "unknown" || low == "unknown artist" || low == "desconhecido"
    }

    suspend fun fetchLyricsFromLrcLib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
    ): LrcLibResult? = withContext(Dispatchers.IO) {
        val cleanTitle = sanitizeQueryText(title)
        val cleanArtist = if (isUnknownArtist(artist)) "" else sanitizeQueryText(artist)
        if (cleanTitle.isEmpty()) return@withContext null

        val durationSec = (durationMs / 1000L).coerceAtLeast(0L)
        val params = buildString {
            append("track_name=").append(enc(cleanTitle))
            if (cleanArtist.isNotEmpty()) append("&artist_name=").append(enc(cleanArtist))
            if (album.isNotBlank() && !album.equals("<unknown>", true)) append("&album_name=").append(enc(album.trim()))
            if (durationSec > 0L) append("&duration=").append(durationSec)
        }
        val directBody = httpGetText("https://lrclib.net/api/get?$params")
        parseLrcLibJson(directBody)?.let { return@withContext it }

        val query = listOf(cleanArtist, cleanTitle).filter { it.isNotEmpty() }.joinToString(" ")
        val searchBody = httpGetText("https://lrclib.net/api/search?q=${enc(query)}")
        parseLrcLibJson(searchBody)?.let { return@withContext it }

        // Fallback LRCLIB apenas pelo título caso o artista esteja sujo/incompleto
        if (cleanArtist.isNotEmpty()) {
            val titleOnlyBody = httpGetText("https://lrclib.net/api/search?q=${enc(cleanTitle)}")
            parseLrcLibJson(titleOnlyBody)?.let { return@withContext it }
            // Último fallback gratuito em texto simples: lyrics.ovh
            val ovhBody = httpGetText("https://api.lyrics.ovh/v1/${enc(cleanArtist)}/${enc(cleanTitle)}")
            parseLyricsOvhJson(ovhBody)?.let { return@withContext it }
        }
        null
    }

    /**
     * Parser puro para resposta JSON da API gratuita `api.lyrics.ovh`.
     */
    fun parseLyricsOvhJson(raw: String?): LrcLibResult? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = KrillionJson.parseObject(raw.trim()) ?: return@runCatching null
            val plain = (obj["lyrics"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@runCatching null
            LrcLibResult(syncedLyrics = null, plainLyrics = plain)
        }.getOrNull()
    }

    /**
     * Busca metadados confiáveis combinando iTunes Search API + fallback flexível no MusicBrainz.
     */
    suspend fun searchMusicBrainz(title: String, artist: String): List<MusicBrainzMatch> =
        withContext(Dispatchers.IO) {
            val cleanTitle = sanitizeQueryText(title)
            if (cleanTitle.isEmpty()) return@withContext emptyList()
            val cleanArtist = if (isUnknownArtist(artist)) "" else sanitizeQueryText(artist)
            val combined = LinkedHashMap<String, MusicBrainzMatch>()

            // 1. iTunes Search API (alta taxa de acerto e sem rate-limit rígido)
            val term = listOf(cleanTitle, cleanArtist).filter { it.isNotEmpty() }.joinToString(" ")
            val itunesBody = httpGetText("https://itunes.apple.com/search?term=${enc(term)}&entity=song&limit=8")
            parseItunesJson(itunesBody).forEach { m ->
                val key = "${m.title.lowercase(Locale.US)}|${m.artist.lowercase(Locale.US)}|${m.album.lowercase(Locale.US)}"
                combined.putIfAbsent(key, m)
            }

            // 2. Fallback MusicBrainz sem aspas rígidas para cobrir faixas raras / independentes
            if (combined.size < 4) {
                val relaxedQuery = buildList {
                    add(cleanTitle)
                    if (cleanArtist.isNotEmpty()) add("artist:$cleanArtist")
                }.joinToString(" ")
                val mbUrl = "https://musicbrainz.org/ws/2/recording/?query=${enc(relaxedQuery)}&fmt=json&limit=6"
                val mbBody = httpGetText(mbUrl)
                parseMusicBrainzJson(mbBody).forEach { m ->
                    val key = "${m.title.lowercase(Locale.US)}|${m.artist.lowercase(Locale.US)}|${m.album.lowercase(Locale.US)}"
                    combined.putIfAbsent(key, m)
                }
            }

            combined.values.toList()
        }

    suspend fun fetchCoverPreviewBitmap(urlOrMbid: String): Bitmap? = withContext(Dispatchers.IO) {
        if (urlOrMbid.isBlank()) return@withContext null
        val targetUrl = if (urlOrMbid.startsWith("http://") || urlOrMbid.startsWith("https://")) {
            urlOrMbid
        } else {
            "https://coverartarchive.org/release/$urlOrMbid/front-500"
        }
        val bytes = httpGetBytes(targetUrl) ?: return@withContext null
        if (bytes.isEmpty()) return@withContext null
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
    }

    suspend fun downloadCoverArt(context: Context, trackUri: String, releaseMbidOrUrl: String): String? =
        withContext(Dispatchers.IO) {
            if (releaseMbidOrUrl.isBlank()) return@withContext null
            val targetUrl = if (releaseMbidOrUrl.startsWith("http://") || releaseMbidOrUrl.startsWith("https://")) {
                releaseMbidOrUrl
            } else {
                "https://coverartarchive.org/release/$releaseMbidOrUrl/front-500"
            }
            val bytes = httpGetBytes(targetUrl) ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            runCatching {
                val dir = File(context.filesDir, "cover_art").apply { mkdirs() }
                val hash = sha256Short(trackUri)
                val outFile = File(dir, "$hash.jpg")
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }.getOrNull()
        }

    fun parseItunesJson(raw: String?): List<MusicBrainzMatch> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return@runCatching emptyList()
            val results = root["results"] as? List<*> ?: return@runCatching emptyList()
            results.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val title = (o["trackName"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val artistName = (o["artistName"] as? String).orEmpty()
                val albumTitle = (o["collectionName"] as? String).orEmpty()
                val dateStr = (o["releaseDate"] as? String).orEmpty()
                val year = Regex("\\b(19|20)\\d{2}\\b").find(dateStr)?.value?.toIntOrNull()
                val genre = (o["primaryGenreName"] as? String)?.takeIf { it.isNotBlank() }
                val art100 = (o["artworkUrl100"] as? String)?.takeIf { it.isNotBlank() }
                val art600 = art100?.replace("100x100bb", "600x600bb")
                MusicBrainzMatch(
                    title = title,
                    artist = artistName,
                    album = albumTitle,
                    year = year,
                    genre = genre,
                    releaseMbid = art600,
                    artworkUrl = art600,
                    source = "iTunes",
                )
            }
        }.getOrDefault(emptyList())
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
                    artworkUrl = releaseMbid?.let { "https://coverartarchive.org/release/$it/front-500" },
                    source = "MusicBrainz",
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
