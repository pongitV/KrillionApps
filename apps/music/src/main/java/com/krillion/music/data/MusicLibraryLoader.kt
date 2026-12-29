package com.krillion.music.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.krillion.music.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scanner local via MediaStore.Audio e leitor SAF individual sem permissões de rede.
 */
object MusicLibraryLoader {
    suspend fun queryTracks(context: Context): List<AudioTrackItem> = withContext(Dispatchers.IO) {
        runCatching {
            val result = mutableListOf<AudioTrackItem>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.TRACK,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.RELATIVE_PATH,
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 15000"
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val pathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val relPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                    val cleanRel = relPath.trimEnd('/').ifBlank { "Music" }
                    val folder = cleanRel.substringAfterLast('/').ifBlank { "Music" }
                    result += AudioTrackItem(
                        uriString = uri.toString(),
                        title = (if (titleCol >= 0) cursor.getString(titleCol) else null).orEmpty().ifBlank { "Track" },
                        artist = (if (artistCol >= 0) cursor.getString(artistCol) else null).orEmpty().ifBlank { "Unknown Artist" },
                        album = (if (albumCol >= 0) cursor.getString(albumCol) else null).orEmpty().ifBlank { "Unknown Album" },
                        folderName = folder,
                        durationMs = if (durCol >= 0) cursor.getLong(durCol) else 0L,
                        sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L,
                        mimeType = (if (mimeCol >= 0) cursor.getString(mimeCol) else null).orEmpty(),
                        year = if (yearCol >= 0) cursor.getInt(yearCol) else 0,
                        trackNumber = if (trackCol >= 0) cursor.getInt(trackCol) else 0,
                        albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L,
                        relativePath = cleanRel,
                    )
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    suspend fun inspectSafTrack(context: Context, uri: Uri): AudioTrackItem = withContext(Dispatchers.IO) {
        var displayName = "Track"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (nameIdx >= 0) displayName = c.getString(nameIdx).orEmpty().ifBlank { "Track" }
                if (sizeIdx >= 0) size = c.getLong(sizeIdx)
            }
        }
        val mmr = MediaMetadataRetriever()
        val (title, artist, album, durationMs) = try {
            mmr.setDataSource(context, uri)
            listOf(
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
            )
        } catch (_: Exception) {
            listOf("", "", "", 0L)
        } finally {
            mmr.release()
        }
        AudioTrackItem(
            uriString = uri.toString(),
            title = (title as String).ifBlank { displayName.substringBeforeLast('.') },
            artist = (artist as String).ifBlank { "Unknown Artist" },
            album = (album as String).ifBlank { "SAF" },
            folderName = "SAF",
            durationMs = durationMs as Long,
            sizeBytes = size,
            mimeType = context.contentResolver.getType(uri).orEmpty(),
        )
    }
}
