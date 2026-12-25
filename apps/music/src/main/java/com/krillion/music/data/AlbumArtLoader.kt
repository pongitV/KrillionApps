package com.krillion.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import com.krillion.core.common.KrillionImageCache
import com.krillion.music.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cache em memória leve para capas de álbum carregadas localmente via arquivo customizado,
 * MediaMetadataRetriever ou miniatura do MediaStore.
 */
object AlbumArtLoader {
    private fun cacheKey(uriString: String): String = "album:$uriString"

    fun getCached(uriString: String): Bitmap? = KrillionImageCache.get(cacheKey(uriString))

    fun evict(uriString: String) {
        KrillionImageCache.evict(cacheKey(uriString))
    }

    suspend fun loadArt(
        context: Context,
        track: AudioTrackItem,
        customArtPath: String? = null,
        targetPx: Int = 320,
    ): Bitmap? {
        getCached(track.uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                loadFromCustomFile(customArtPath, targetPx)
                    ?: loadFromEmbeddedPicture(context, Uri.parse(track.uriString), targetPx)
                    ?: if (track.albumId > 0L) loadFromAlbumThumbnail(context, track.albumId, targetPx) else null
            }.getOrNull()
            if (loaded != null) {
                KrillionImageCache.put(cacheKey(track.uriString), loaded)
            }
            loaded
        }
    }

    private fun loadFromCustomFile(path: String?, targetPx: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { decodeSampledBitmap(file.readBytes(), targetPx) }.getOrNull()
    }

    private fun loadFromEmbeddedPicture(context: Context, uri: Uri, targetPx: Int): Bitmap? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val bytes = mmr.embeddedPicture ?: return null
            decodeSampledBitmap(bytes, targetPx)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun loadFromAlbumThumbnail(context: Context, albumId: Long, targetPx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val albumUri = ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, albumId)
        return runCatching {
            context.contentResolver.loadThumbnail(albumUri, Size(targetPx, targetPx), null)
        }.getOrNull()
    }

    private fun decodeSampledBitmap(bytes: ByteArray, targetPx: Int): Bitmap? =
        KrillionImageCache.decodeSampledBytes(bytes, targetPx, targetPx)
}
