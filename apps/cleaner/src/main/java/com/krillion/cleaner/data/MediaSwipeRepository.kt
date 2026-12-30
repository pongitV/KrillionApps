package com.krillion.cleaner.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import com.krillion.cleaner.model.MediaSwipeProgressCodec
import com.krillion.cleaner.model.MediaSwipeProgressEngine
import com.krillion.cleaner.model.MediaSwipeProgressState
import com.krillion.cleaner.model.SwipeMediaItem
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionImageCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaSwipeRepository {
    private const val PROGRESS_FILE = "cleaner_media_swipe_progress.json"

    fun loadProgress(context: Context): MediaSwipeProgressState {
        val file = File(context.filesDir, PROGRESS_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return MediaSwipeProgressState()
        return MediaSwipeProgressCodec.decode(raw)
    }

    fun saveProgress(context: Context, state: MediaSwipeProgressState) {
        val file = File(context.filesDir, PROGRESS_FILE)
        AtomicFileStore.writeTextAtomic(file, MediaSwipeProgressCodec.encode(state))
    }

    fun loadReviewedUris(context: Context): Set<String> =
        loadProgress(context).reviewedUris

    fun saveReviewedUris(context: Context, reviewed: Set<String>) {
        val current = loadProgress(context)
        saveProgress(context, current.copy(reviewedUris = reviewed))
    }

    suspend fun queryAllMedia(context: Context): List<SwipeMediaItem> = withContext(Dispatchers.IO) {
        val images = queryCollection(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false)
        val videos = queryCollection(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true)
        (images + videos).sortedByDescending { it.dateTakenMs }
    }

    @Suppress("DEPRECATION")
    private fun queryCollection(
        context: Context,
        collectionUri: Uri,
        isVideo: Boolean,
    ): List<SwipeMediaItem> = runCatching {
        val items = mutableListOf<SwipeMediaItem>()
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.DATA)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.MediaColumns.DATE_TAKEN)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()

        context.contentResolver.query(
            collectionUri,
            projection,
            null,
            null,
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
            val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val wCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
            val hCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
            val takenCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val durCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collectionUri, id)
                val displayName = (if (nameCol >= 0) cursor.getString(nameCol) else null).orEmpty().ifBlank { "Media" }
                val path = (if (dataCol >= 0) cursor.getString(dataCol) else null).orEmpty()
                val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                val takenMs = if (takenCol >= 0) cursor.getLong(takenCol) else 0L
                val modSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                val effectiveMs = if (takenMs > 0L) takenMs else (modSec * 1000L)
                val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                items += SwipeMediaItem(
                    id = id,
                    uriString = uri.toString(),
                    filePath = path,
                    displayName = displayName,
                    sizeBytes = sizeBytes,
                    dateTakenMs = effectiveMs,
                    isVideo = isVideo,
                    durationMs = durationMs,
                    width = if (wCol >= 0) cursor.getInt(wCol) else 0,
                    height = if (hCol >= 0) cursor.getInt(hCol) else 0,
                    yearMonth = MediaSwipeProgressEngine.yearMonthFromTimestamp(effectiveMs),
                )
            }
        }
        items
    }.getOrDefault(emptyList())

    suspend fun deleteMediaItems(
        context: Context,
        items: List<SwipeMediaItem>,
    ): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var freedBytes = 0L
        for (item in items) {
            val uri = runCatching { Uri.parse(item.uriString) }.getOrNull() ?: continue
            var removed = false
            if (item.filePath.isNotBlank()) {
                val f = File(item.filePath)
                if (f.exists()) {
                    removed = runCatching { f.delete() }.getOrDefault(false)
                }
            }
            val resolverDeleted = runCatching {
                context.contentResolver.delete(uri, null, null)
            }.getOrDefault(0)
            if (removed || resolverDeleted > 0) {
                deletedCount++
                freedBytes += item.sizeBytes
            }
        }
        deletedCount to freedBytes
    }

    suspend fun loadPhotoPreview(context: Context, uriString: String, maxDim: Int = 960): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val sample = KrillionImageCache.calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null

                val rot = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { s ->
                        when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                }.getOrDefault(0f)

                if (rot != 0f) {
                    val matrix = Matrix().apply { postRotate(rot) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                    if (rotated !== bmp) bmp.recycle()
                    rotated
                } else {
                    bmp
                }
            }.getOrNull()
        }

    suspend fun loadVideoThumbnail(context: Context, uriString: String): Bitmap? =
        withContext(Dispatchers.IO) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, Uri.parse(uriString))
                mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: mmr.frameAtTime
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
}
