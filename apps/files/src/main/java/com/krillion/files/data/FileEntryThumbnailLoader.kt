package com.krillion.files.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import android.util.Size
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FileKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads and caches real thumbnails/icons for APKs, images, videos, PDFs, and audio files.
 * Returns null when no embedded preview exists so callers can fall back to vector badges.
 */
object FileEntryThumbnailLoader {
    private val cache = object : LruCache<String, Bitmap>(72) {}

    private fun cacheKey(entry: FileEntry, sizePx: Int): String =
        "${entry.id}_${entry.lastModifiedMillis}_$sizePx"

    fun getCached(entry: FileEntry, sizePx: Int = 128): Bitmap? =
        cache.get(cacheKey(entry, sizePx))

    suspend fun loadThumbnail(
        context: Context,
        entry: FileEntry,
        sizePx: Int = 128,
    ): Bitmap? {
        if (entry.isDirectory) return null
        val key = cacheKey(entry, sizePx)
        cache.get(key)?.let { return it }

        val appContext = context.applicationContext
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    entry.kind == FileKind.APK && entry.localPath != null && entry.name.endsWith(".apk", ignoreCase = true) ->
                        loadApkIcon(appContext, entry.localPath, sizePx)
                    entry.kind == FileKind.IMAGE ->
                        loadImageThumb(appContext, entry, sizePx)
                    entry.kind == FileKind.VIDEO ->
                        loadVideoThumb(appContext, entry, sizePx)
                    entry.kind == FileKind.PDF ->
                        loadPdfThumb(appContext, entry, sizePx)
                    entry.kind == FileKind.AUDIO ->
                        loadAudioCover(appContext, entry, sizePx)
                    else -> null
                }
            }.getOrNull()
        }
        if (decoded != null) {
            cache.put(key, decoded)
        }
        return decoded
    }

    @Suppress("DEPRECATION")
    private fun loadApkIcon(context: Context, path: String, sizePx: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        val pm = context.packageManager
        val pkgInfo = pm.getPackageArchiveInfo(path, 0) ?: return null
        val appInfo = pkgInfo.applicationInfo ?: return null
        appInfo.sourceDir = path
        appInfo.publicSourceDir = path
        val drawable = appInfo.loadIcon(pm) ?: return null
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    private fun loadImageThumb(context: Context, entry: FileEntry, sizePx: Int): Bitmap? {
        if (entry.documentUriString != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = Uri.parse(entry.documentUriString)
            runCatching {
                return context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream1 = openStream(context, entry) ?: return null
        stream1.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > sizePx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val stream2 = openStream(context, entry) ?: return null
        val raw = stream2.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null

        val rotation = runCatching {
            openStream(context, entry)?.use { exStream ->
                when (ExifInterface(exStream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val oriented = if (rotation != 0f) {
            val m = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }
        return centerCropScale(oriented, sizePx)
    }

    private fun loadVideoThumb(context: Context, entry: FileEntry, sizePx: Int): Bitmap? {
        if (entry.documentUriString != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = Uri.parse(entry.documentUriString)
            runCatching {
                return context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            when {
                entry.localPath != null -> retriever.setDataSource(entry.localPath)
                entry.documentUriString != null -> retriever.setDataSource(context, Uri.parse(entry.documentUriString))
                else -> return null
            }
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    500_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    sizePx * 2,
                    sizePx * 2,
                )
            } else {
                retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: retriever.frameAtTime ?: return null
            centerCropScale(frame, sizePx)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadPdfThumb(context: Context, entry: FileEntry, sizePx: Int): Bitmap? {
        val pfd = when {
            entry.localPath != null -> ParcelFileDescriptor.open(File(entry.localPath), ParcelFileDescriptor.MODE_READ_ONLY)
            entry.documentUriString != null -> context.contentResolver.openFileDescriptor(Uri.parse(entry.documentUriString), "r")
            else -> null
        } ?: return null
        return pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount <= 0) return@use null
                renderer.openPage(0).use { page ->
                    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }

    private fun loadAudioCover(context: Context, entry: FileEntry, sizePx: Int): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            when {
                entry.localPath != null -> retriever.setDataSource(entry.localPath)
                entry.documentUriString != null -> retriever.setDataSource(context, Uri.parse(entry.documentUriString))
                else -> return null
            }
            val art = retriever.embeddedPicture ?: return null
            val raw = BitmapFactory.decodeByteArray(art, 0, art.size) ?: return null
            centerCropScale(raw, sizePx)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun openStream(context: Context, entry: FileEntry) = when {
        entry.localPath != null -> File(entry.localPath).takeIf { it.exists() }?.inputStream()
        entry.documentUriString != null -> context.contentResolver.openInputStream(Uri.parse(entry.documentUriString))
        else -> null
    }

    private fun centerCropScale(src: Bitmap, sizePx: Int): Bitmap {
        val side = minOf(src.width, src.height)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val cropped = if (src.width != src.height) {
            Bitmap.createBitmap(src, x, y, side, side).also { if (it !== src) src.recycle() }
        } else {
            src
        }
        if (cropped.width == sizePx && cropped.height == sizePx) return cropped
        return Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true).also {
            if (it !== cropped) cropped.recycle()
        }
    }
}
