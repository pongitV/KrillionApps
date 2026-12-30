package com.krillion.cleaner.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.cleaner.model.CleanerRulesEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Loads and caches real thumbnails/icons for images, videos, APKs, PDFs, and audio files locally.
 */
object CleanerThumbnailLoader {
    private val cache = object : LruCache<String, Bitmap>(96) {}

    private fun cacheKey(path: String, lastModifiedMs: Long, sizePx: Int): String =
        "${path}_${lastModifiedMs}_$sizePx"

    fun getCached(path: String, lastModifiedMs: Long, sizePx: Int = 144): Bitmap? =
        cache.get(cacheKey(path, lastModifiedMs, sizePx))

    suspend fun loadThumbnail(
        context: Context,
        path: String,
        fileName: String,
        lastModifiedMs: Long,
        sizePx: Int = 144,
    ): Bitmap? {
        if (path.isBlank()) return null
        val key = cacheKey(path, lastModifiedMs, sizePx)
        cache.get(key)?.let { return it }

        val appCtx = context.applicationContext
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.isFile || !file.canRead()) return@runCatching null
                val category = CleanerRulesEngine.classifyCategory(fileName)
                when {
                    category == "Images" -> loadImageThumb(path, sizePx, cropSquare = true)
                    category == "Videos" -> loadVideoThumb(path, sizePx, cropSquare = true)
                    category == "APKs" && fileName.endsWith(".apk", ignoreCase = true) ->
                        loadApkIcon(appCtx, path, sizePx)
                    category == "Documents" && fileName.endsWith(".pdf", ignoreCase = true) ->
                        loadPdfThumb(path, sizePx)
                    category == "Audio" -> loadAudioCover(path, sizePx, cropSquare = true)
                    else -> null
                }
            }.getOrNull()
        }
        if (decoded != null) {
            cache.put(key, decoded)
        }
        return decoded
    }

    suspend fun loadLargePreview(
        context: Context,
        path: String,
        fileName: String,
        maxDim: Int = 960,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        val appCtx = context.applicationContext
        runCatching {
            val file = File(path)
            if (!file.isFile || !file.canRead()) return@runCatching null
            val category = CleanerRulesEngine.classifyCategory(fileName)
            when {
                category == "Images" -> loadImageThumb(path, maxDim, cropSquare = false)
                category == "Videos" -> loadVideoThumb(path, maxDim, cropSquare = false)
                category == "APKs" && fileName.endsWith(".apk", ignoreCase = true) ->
                    loadApkIcon(appCtx, path, 256)
                category == "Documents" && fileName.endsWith(".pdf", ignoreCase = true) ->
                    loadPdfThumb(path, minOf(maxDim, 640))
                category == "Audio" -> loadAudioCover(path, minOf(maxDim, 640), cropSquare = false)
                else -> null
            }
        }.getOrNull()
    }

    private fun loadImageThumb(path: String, sizePx: Int, cropSquare: Boolean): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > sizePx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(path, opts) ?: return null
        val rotation = runCatching {
            when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        val oriented = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }
        return if (cropSquare) centerCropScale(oriented, sizePx) else oriented
    }

    private fun loadVideoThumb(path: String, sizePx: Int, cropSquare: Boolean): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && cropSquare) {
                retriever.getScaledFrameAtTime(
                    500_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    sizePx * 2,
                    sizePx * 2,
                )
            } else {
                retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } ?: retriever.frameAtTime ?: return null
            if (cropSquare) centerCropScale(frame, sizePx) else frame
        } finally {
            runCatching { retriever.release() }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadApkIcon(context: Context, path: String, sizePx: Int): Bitmap? {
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

    private fun loadPdfThumb(path: String, sizePx: Int): Bitmap? {
        val pfd = ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
        return pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                if (renderer.pageCount <= 0) return@use null
                renderer.openPage(0).use { page ->
                    val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val targetW = if (ratio <= 1f) sizePx else (sizePx / ratio).toInt().coerceAtLeast(1)
                    val targetH = if (ratio <= 1f) (sizePx * ratio).toInt().coerceAtLeast(1) else sizePx
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }

    private fun loadAudioCover(path: String, sizePx: Int, cropSquare: Boolean): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val art = retriever.embeddedPicture ?: return null
            val raw = BitmapFactory.decodeByteArray(art, 0, art.size) ?: return null
            if (cropSquare) centerCropScale(raw, sizePx) else raw
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun centerCropScale(src: Bitmap, sizePx: Int): Bitmap {
        val side = minOf(src.width, src.height).coerceAtLeast(1)
        val x = ((src.width - side) / 2).coerceAtLeast(0)
        val y = ((src.height - side) / 2).coerceAtLeast(0)
        val cropped = if (src.width != side || src.height != side) {
            Bitmap.createBitmap(src, x, y, side, side).also {
                if (it !== src) src.recycle()
            }
        } else {
            src
        }
        return if (cropped.width != sizePx || cropped.height != sizePx) {
            Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }
    }
}

fun cleanerCategoryColor(category: String): ComposeColor = when (category) {
    "Videos" -> ComposeColor(0xFF2563EB)
    "Images" -> ComposeColor(0xFF059669)
    "Audio" -> ComposeColor(0xFF7C3AED)
    "APKs" -> ComposeColor(0xFFDC2626)
    "Documents" -> ComposeColor(0xFFD97706)
    "Archives" -> ComposeColor(0xFF0891B2)
    "Cache" -> ComposeColor(0xFFEA580C)
    "Android" -> ComposeColor(0xFF475569)
    "Folder" -> ComposeColor(0xFF334155)
    else -> ComposeColor(0xFF52525B)
}

private fun cleanerCategoryIcon(category: String, isDirectory: Boolean): ImageVector = when {
    isDirectory -> Icons.Outlined.Folder
    category == "Images" -> Icons.Outlined.Image
    category == "Videos" -> Icons.Outlined.Videocam
    category == "Audio" -> Icons.Outlined.AudioFile
    category == "Documents" -> Icons.Outlined.Description
    category == "APKs" -> Icons.Outlined.Android
    category == "Archives" -> Icons.Outlined.FolderZip
    else -> Icons.Outlined.InsertDriveFile
}

@Composable
fun CleanerFileThumbnail(
    path: String,
    fileName: String,
    category: String,
    lastModifiedMs: Long,
    isDirectory: Boolean = false,
    size: Dp = 48.dp,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolvedCategory = remember(category, fileName) {
        if (category.isNotBlank() && category != "Folder") category else CleanerRulesEngine.classifyCategory(fileName)
    }
    var thumb by remember(path, lastModifiedMs) {
        mutableStateOf(
            if (isDirectory) null else CleanerThumbnailLoader.getCached(path, lastModifiedMs, sizePx = 144),
        )
    }
    LaunchedEffect(path, fileName, lastModifiedMs, isDirectory) {
        if (!isDirectory && thumb == null) {
            thumb = CleanerThumbnailLoader.loadThumbnail(context, path, fileName, lastModifiedMs, sizePx = 144)
        }
    }

    val tint = cleanerCategoryColor(if (isDirectory) "Folder" else resolvedCategory)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tint.copy(alpha = 0.16f))
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = thumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (resolvedCategory == "Videos") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(16.dp)
                        .background(ComposeColor.Black.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = ComposeColor.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        } else {
            Icon(
                imageVector = cleanerCategoryIcon(resolvedCategory, isDirectory),
                contentDescription = fileName,
                tint = tint,
                modifier = Modifier.size(size * 0.48f),
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(18.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}
