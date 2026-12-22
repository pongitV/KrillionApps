package com.krillion.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.krillion.music.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cache em memória leve para capas de álbum carregadas localmente via arquivo customizado,
 * MediaMetadataRetriever ou miniatura do MediaStore.
 */
object AlbumArtLoader {
    private val cache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getCached(uriString: String): Bitmap? = cache.get(uriString)

    fun evict(uriString: String) {
        cache.remove(uriString)
    }

    suspend fun loadArt(
        context: Context,
        track: AudioTrackItem,
        customArtPath: String? = null,
        targetPx: Int = 320,
    ): Bitmap? {
        cache.get(track.uriString)?.let { return it }
        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                loadFromCustomFile(customArtPath, targetPx)
                    ?: loadFromEmbeddedPicture(context, Uri.parse(track.uriString), targetPx)
                    ?: if (track.albumId > 0L) loadFromAlbumThumbnail(context, track.albumId, targetPx) else null
            }.getOrNull()
            if (loaded != null) {
                cache.put(track.uriString, loaded)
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

    private fun decodeSampledBitmap(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetPx && bounds.outHeight / (sample * 2) >= targetPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
