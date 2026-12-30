package com.krillion.music.data

import com.krillion.core.common.KrillionJson
import com.krillion.music.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

/**
 * Cliente HTTP leve para servidores Subsonic / Navidrome (API 1.16.1) com streaming lossless (`format=raw`).
 */
object SubsonicClient {
    private const val TIMEOUT_MS = 10_000
    private const val API_VERSION = "1.16.1"
    private const val CLIENT_NAME = "KrillionMusic"

    private val saltRng = java.security.SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(8)
        saltRng.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildAuthParams(user: String, pass: String, salt: String = generateSalt()): String {
        val token = md5Hex(pass + salt)
        val u = URLEncoder.encode(user, "UTF-8")
        val s = URLEncoder.encode(salt, "UTF-8")
        return "u=$u&t=$token&s=$s&v=$API_VERSION&c=$CLIENT_NAME&f=json"
    }

    fun buildStreamUrl(
        serverUrl: String,
        user: String,
        pass: String,
        songId: String,
        salt: String = generateSalt(),
    ): String {
        val base = serverUrl.trim().trimEnd('/')
        val sid = URLEncoder.encode(songId, "UTF-8")
        return "$base/rest/stream?id=$sid&format=raw&${buildAuthParams(user, pass, salt)}"
    }

    fun parseAlbumIdsJson(rawJson: String): List<String> {
        val root = KrillionJson.parseObject(rawJson) ?: return emptyList()
        val resp = root["subsonic-response"] as? Map<*, *> ?: return emptyList()
        val albumList = resp["albumList2"] as? Map<*, *> ?: return emptyList()
        val albums = albumList["album"] as? List<*> ?: return emptyList()
        return albums.mapNotNull { (it as? Map<*, *>)?.get("id")?.toString() }
    }

    fun parseAlbumSongsJson(
        rawJson: String,
        serverUrl: String,
        user: String,
        pass: String,
    ): List<AudioTrackItem> {
        val root = KrillionJson.parseObject(rawJson) ?: return emptyList()
        val resp = root["subsonic-response"] as? Map<*, *> ?: return emptyList()
        val album = resp["album"] as? Map<*, *> ?: return emptyList()
        val albumName = album["name"] as? String ?: ""
        val songs = album["song"] as? List<*> ?: return emptyList()
        return songs.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"]?.toString() ?: return@mapNotNull null
            val title = (obj["title"] as? String).orEmpty().ifBlank { "Track $id" }
            val artist = (obj["artist"] as? String).orEmpty()
            val durationSec = (obj["duration"] as? Number)?.toLong() ?: 0L
            val size = (obj["size"] as? Number)?.toLong() ?: 0L
            val suffix = (obj["suffix"] as? String).orEmpty().lowercase(Locale.US)
            val mime = (obj["contentType"] as? String).orEmpty().ifBlank {
                when (suffix) {
                    "flac" -> "audio/flac"
                    "wav" -> "audio/wav"
                    "opus" -> "audio/opus"
                    else -> "audio/mpeg"
                }
            }
            AudioTrackItem(
                uriString = buildStreamUrl(serverUrl, user, pass, id),
                title = title,
                artist = artist,
                album = (obj["album"] as? String).orEmpty().ifBlank { albumName },
                folderName = "Subsonic LAN",
                durationMs = durationSec * 1000L,
                sizeBytes = size,
                mimeType = mime,
                year = (obj["year"] as? Number)?.toInt() ?: 0,
                trackNumber = (obj["track"] as? Number)?.toInt() ?: 0,
                genre = (obj["genre"] as? String).orEmpty(),
            )
        }
    }

    suspend fun fetchLanLibrary(
        serverUrl: String,
        user: String,
        pass: String,
        albumLimit: Int = 15,
    ): Result<List<AudioTrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = serverUrl.trim().trimEnd('/')
            require(base.startsWith("http://") || base.startsWith("https://")) { "Invalid server URL" }
            val auth = buildAuthParams(user, pass)
            val listRaw = httpGet("$base/rest/getAlbumList2?type=newest&size=$albumLimit&$auth")
            val albumIds = parseAlbumIdsJson(listRaw)
            buildList {
                albumIds.forEach { albumId ->
                    val aid = URLEncoder.encode(albumId, "UTF-8")
                    val albumRaw = runCatching { httpGet("$base/rest/getAlbum?id=$aid&$auth") }.getOrNull()
                    if (albumRaw != null) {
                        addAll(parseAlbumSongsJson(albumRaw, base, user, pass))
                    }
                }
            }
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Subsonic HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }
}
