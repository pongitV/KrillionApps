package com.krillion.video.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.krillion.video.model.VideoLibraryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scanner local de vídeos via MediaStore e inspetor individual via SAF.
 */
object VideoLibraryLoader {
    suspend fun queryVideos(context: Context): List<VideoLibraryItem> = withContext(Dispatchers.IO) {
        runCatching {
            val result = mutableListOf<VideoLibraryItem>()
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.DATE_ADDED,
            )
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = c.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = c.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = c.getColumnIndex(MediaStore.Video.Media.SIZE)
                val wCol = c.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val hCol = c.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeCol = c.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = c.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    result += VideoLibraryItem(
                        uriString = uri.toString(),
                        title = c.getString(nameCol).orEmpty().ifBlank { "Video" },
                        folderName = if (bucketCol >= 0) c.getString(bucketCol).orEmpty().ifBlank { "Videos" } else "Videos",
                        durationMs = if (durCol >= 0) c.getLong(durCol) else 0L,
                        sizeBytes = if (sizeCol >= 0) c.getLong(sizeCol) else 0L,
                        width = if (wCol >= 0) c.getInt(wCol) else 0,
                        height = if (hCol >= 0) c.getInt(hCol) else 0,
                        mimeType = if (mimeCol >= 0) c.getString(mimeCol).orEmpty() else "",
                        dateAddedSec = if (dateCol >= 0) c.getLong(dateCol) else 0L,
                    )
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    suspend fun inspectSafDisplayName(context: Context, uri: Uri, fallback: String = "Image"): String =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            var name = fallback
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && nIdx >= 0 && !c.isNull(nIdx)) {
                        name = c.getString(nIdx).orEmpty().ifBlank { fallback }
                    }
                }
            }
            name
        }

    suspend fun inspectSafVideo(context: Context, uri: Uri): VideoLibraryItem = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        var name = "Video"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx).orEmpty().ifBlank { "Video" }
                    if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                }
            }
        }
        val mmr = MediaMetadataRetriever()
        val (dur, w, h) = try {
            mmr.setDataSource(context, uri)
            Triple(
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
            )
        } catch (_: Exception) {
            Triple(0L, 0, 0)
        } finally {
            runCatching { mmr.release() }
        }
        VideoLibraryItem(
            uriString = uri.toString(),
            title = name,
            folderName = "SAF",
            durationMs = dur,
            sizeBytes = size,
            width = w,
            height = h,
            mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty(),
            dateAddedSec = System.currentTimeMillis() / 1000L,
        )
    }
}
