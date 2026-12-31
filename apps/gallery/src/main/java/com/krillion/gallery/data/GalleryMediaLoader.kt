package com.krillion.gallery.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.krillion.core.common.KrillionImageCache
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.krillion.gallery.model.ExifMetadataSnapshot
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.VaultMediaEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Carregador local via MediaStore/SAF com inspetor de metadados EXIF e remoção completa de EXIF/GPS.
 */
object GalleryMediaLoader {
    suspend fun queryDeviceMedia(context: Context): List<GalleryMediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<GalleryMediaItem>()
        result += queryCollection(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false)
        result += queryCollection(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true)
        result.sortedByDescending { it.dateModifiedSec }
    }

    private fun queryCollection(
        context: Context,
        collectionUri: Uri,
        isVideo: Boolean,
    ): List<GalleryMediaItem> = runCatching {
        val items = mutableListOf<GalleryMediaItem>()
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.DATE_TAKEN)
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
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val wCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
            val hCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
            val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val takenCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            val durCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

            var count = 0
            while (cursor.moveToNext() && count < 5000) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collectionUri, id)
                val modSec = if (modCol >= 0) cursor.getLong(modCol) else 0L
                val takenMs = if (takenCol >= 0) cursor.getLong(takenCol) else 0L
                val takenSec = if (takenMs > 0L) takenMs / 1000L else modSec
                items += GalleryMediaItem(
                    uriString = uri.toString(),
                    displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Media" },
                    bucketName = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty().ifBlank { "Storage" } else "Storage",
                    mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else "",
                    sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L,
                    width = if (wCol >= 0) cursor.getInt(wCol) else 0,
                    height = if (hCol >= 0) cursor.getInt(hCol) else 0,
                    durationMs = if (durCol >= 0) cursor.getLong(durCol) else 0L,
                    dateModifiedSec = modSec,
                    isVideo = isVideo,
                    dateTakenSec = takenSec,
                )
                count++
            }
        }
        items
    }.getOrDefault(emptyList())

    private fun previewKey(item: GalleryMediaItem) =
        "gallery-preview:${item.uriString}:${item.dateModifiedSec}:${item.sizeBytes}"

    fun cachedPreview(item: GalleryMediaItem): Bitmap? = KrillionImageCache.get(previewKey(item))

    suspend fun loadThumbnail(context: Context, item: GalleryMediaItem, reqSizePx: Int = 360): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(item.uriString)
                if (item.isVideo) {
                    MediaMetadataRetriever().useCompat(context, uri, reqSizePx)
                } else {
                    decodeSampledBitmap(context, uri, reqSizePx)
                }
            }.getOrNull()?.also { bitmap ->
                if (reqSizePx <= 360) KrillionImageCache.put(previewKey(item), bitmap)
            }
        }

    suspend fun loadFullBitmap(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching { decodeSampledBitmap(context, uri, maxDim) }.getOrNull()
        }

    private fun MediaMetadataRetriever.useCompat(context: Context, uri: Uri, size: Int): Bitmap? = try {
        setDataSource(context, uri)
        val frame = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            getScaledFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, size, size)
        } else {
            getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
        frame ?: frameAtTime
    } finally {
        release()
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val inSample = KrillionImageCache.calculateInSampleSize(
            srcWidth = boundsOpts.outWidth,
            srcHeight = boundsOpts.outHeight,
            reqWidth = maxDim,
            reqHeight = maxDim,
        )
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val exifRot = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        return if (exifRot != 0f) {
            val matrix = Matrix().apply { postRotate(exifRot) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        } else {
            bmp
        }
    }

    suspend fun readExif(context: Context, uri: Uri): ExifMetadataSnapshot = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val latRaw = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE).orEmpty()
                val lonRaw = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE).orEmpty()
                val latRef = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF).orEmpty()
                val lonRef = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF).orEmpty()
                val hasGps = latRaw.isNotBlank() && lonRaw.isNotBlank()
                ExifMetadataSnapshot(
                    cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE).orEmpty(),
                    cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL).orEmpty(),
                    dateTime = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                        ?: exif.getAttribute(ExifInterface.TAG_DATETIME).orEmpty(),
                    exposureTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME).orEmpty(),
                    fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER).orEmpty(),
                    iso = exif.getAttribute("ISOSpeedRatings").orEmpty(),
                    focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH).orEmpty(),
                    width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
                    height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
                    hasGps = hasGps,
                    gpsCoords = if (hasGps) "$latRaw $latRef, $lonRaw $lonRef".trim() else "",
                )
            } ?: ExifMetadataSnapshot()
        }.getOrDefault(ExifMetadataSnapshot())
    }

    /**
     * Recodifica a imagem em JPEG limpo sem quaisquer metadados EXIF ou coordenadas GPS.
     */
    suspend fun stripExifAndWriteJpeg(
        context: Context,
        sourceUri: Uri,
        output: OutputStream,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampledBitmap(context, sourceUri, 4096) ?: return@runCatching false
            bitmap.compress(Bitmap.CompressFormat.JPEG, 94, output)
            true
        }.getOrDefault(false)
    }

    suspend fun prepareCleanShareFile(context: Context, sourceUri: Uri, fileName: String): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "clean_share").apply { mkdirs() }
                val base = fileName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                val out = File(dir, "${base}_clean.jpg")
                FileOutputStream(out).use { stream ->
                    if (!stripExifAndWriteJpeg(context, sourceUri, stream)) return@runCatching null
                }
                out
            }.getOrNull()
        }

    suspend fun importIntoVault(context: Context, sourceUri: Uri): VaultMediaEntry? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "vault").apply { mkdirs() }
                val id = UUID.randomUUID().toString()
                var origName = "item.bin"
                context.contentResolver.query(sourceUri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) origName = c.getString(idx).orEmpty().ifBlank { "item.bin" }
                }
                val mime = context.contentResolver.getType(sourceUri) ?: "image/jpeg"
                val dest = File(dir, "${id}_${origName.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                } ?: return@runCatching null
                VaultMediaEntry(
                    id = id,
                    fileName = dest.name,
                    originalName = origName,
                    mimeType = mime,
                    addedAtMillis = System.currentTimeMillis(),
                    sizeBytes = dest.length(),
                )
            }.getOrNull()
        }

    fun resolveVaultFile(context: Context, entry: VaultMediaEntry): File =
        File(File(context.filesDir, "vault"), entry.fileName)
}
