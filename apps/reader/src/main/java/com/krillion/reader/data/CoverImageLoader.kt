package com.krillion.reader.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Carregador e cache em memoria + disco de capas de mangas, livros EPUB, CBZ e PDFs literarios.
 * Sempre decodifica com downsampling seguro (`inSampleSize`) e protege contra OOM e bitmaps reciclados.
 */
object CoverImageLoader {
    private val remoteSemaphore = Semaphore(permits = 6)

    private val memoryCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            if (value.isRecycled) 1 else value.allocationByteCount.coerceAtLeast(1)
    }

    private const val MAX_BITMAP_BYTES = 8 * 1024 * 1024

    private fun isUsable(bitmap: Bitmap?): Boolean =
        bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0 &&
            bitmap.allocationByteCount <= MAX_BITMAP_BYTES

    private fun coversDir(context: Context): File =
        File(context.filesDir, "covers").apply { mkdirs() }

    private fun hashKey(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .take(12).joinToString("") { "%02x".format(it) }

    fun generateLocalCover(context: Context, workFile: File, format: DocumentFormat, workId: String): String? {
        return try {
            val rawBmp: Bitmap? = when (format) {
                DocumentFormat.PDF -> PdfAndCbzLoader.renderPdfPage(workFile, 0, targetWidthPx = 420)
                DocumentFormat.CBZ -> {
                    val first = PdfAndCbzLoader.listCbzImageNames(workFile).firstOrNull() ?: return null
                    PdfAndCbzLoader.loadCbzImage(workFile, first)?.let { downsample(it, 420) }
                }
                DocumentFormat.EPUB -> extractEpubCoverBitmap(workFile)
                else -> null
            }
            if (rawBmp == null) return null
            val fileName = "cover_${hashKey(workId)}.jpg"
            val outFile = File(coversDir(context), fileName)
            val tmpFile = File(coversDir(context), "$fileName.${Thread.currentThread().id}.tmp")
            tmpFile.outputStream().use { rawBmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
            memoryCache.put(fileName, rawBmp)
            fileName
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadCover(
        context: Context,
        work: ReaderWork,
        source: HttpSource? = null,
        reqWidth: Int = 420,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safeReqW = reqWidth.coerceIn(120, 640)
        val localName = work.localCoverFile
        if (!localName.isNullOrBlank()) {
            val memKey = "${localName}_$safeReqW"
            memoryCache.get(memKey)?.let { if (isUsable(it)) return@withContext it }
            val f = File(coversDir(context), localName)
            if (f.exists() && f.length() > 0L) {
                val bmp = decodeSampledFile(f, reqWidth = safeReqW)
                if (isUsable(bmp)) {
                    memoryCache.put(memKey, bmp!!)
                    return@withContext bmp
                }
            }
        }
        val url = work.coverUrl?.takeIf { it.startsWith("http") } ?: return@withContext null
        loadRemoteCover(context, url, source, reqWidth = safeReqW)
    }

    suspend fun loadRemoteCover(
        context: Context,
        url: String,
        source: HttpSource? = null,
        reqWidth: Int = 420,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val safeReqW = reqWidth.coerceIn(120, 640)
        val baseKey = "url_${hashKey(url)}"
        val memKey = "${baseKey}_$safeReqW"
        memoryCache.get(memKey)?.let { if (isUsable(it)) return@withContext it }
        remoteSemaphore.withPermit {
            memoryCache.get(memKey)?.let { if (isUsable(it)) return@withPermit it }
            val dir = coversDir(context)
            val diskFile = File(dir, "$baseKey.img")
            if (diskFile.exists() && diskFile.length() > 0L) {
                val bmp = decodeSampledFile(diskFile, reqWidth = safeReqW)
                if (isUsable(bmp)) {
                    memoryCache.put(memKey, bmp!!)
                    return@withPermit bmp
                }
                runCatching { diskFile.delete() }
            }
            try {
                val client = source?.client ?: Injekt.get<NetworkHelper>().client
                val parsedUrl = url.toHttpUrlOrNull()
                val fallbackReferer = if (source == null && parsedUrl != null) {
                    "${parsedUrl.scheme}://${parsedUrl.host}/"
                } else {
                    null
                }

                fun fetchBytes(includeReferer: Boolean): Pair<Int, ByteArray?> {
                    val reqBuilder = Request.Builder().url(url)
                    if (source != null) {
                        reqBuilder.headers(source.headers)
                    } else {
                        reqBuilder.header("Accept", "image/webp,image/apng,image/*,*/*;q=0.8")
                        if (includeReferer && fallbackReferer != null) {
                            reqBuilder.header("Referer", fallbackReferer)
                        }
                    }
                    return client.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            resp.code to null
                        } else {
                            resp.code to resp.body.bytes()
                        }
                    }
                }

                var (code, bytes) = fetchBytes(includeReferer = true)
                if ((code == 403 || code == 401) && source == null && fallbackReferer != null) {
                    val retry = fetchBytes(includeReferer = false)
                    bytes = retry.second
                }
                if (bytes == null || bytes.isEmpty()) return@withPermit null

                val decoded = decodeSampled(bytes, reqWidth = safeReqW, reqHeight = (safeReqW * 1.6f).toInt())
                if (isUsable(decoded)) {
                    val tmp = File(dir, "$baseKey.${Thread.currentThread().id}.tmp")
                    try {
                        tmp.writeBytes(bytes)
                        if (!tmp.renameTo(diskFile)) {
                            tmp.copyTo(diskFile, overwrite = true)
                            tmp.delete()
                        }
                    } catch (_: Throwable) {
                        runCatching { tmp.delete() }
                    }
                    memoryCache.put(memKey, decoded!!)
                    decoded
                } else {
                    null
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun decodeSampledFile(
        file: File,
        reqWidth: Int,
        reqHeight: Int = reqWidth,
    ): Bitmap? = try {
        val maxDim = maxOf(reqWidth, reqHeight).coerceIn(120, 640)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val bounded = downsampleBox(decoded, maxDim)
        bounded.takeIf { isUsable(it) }
    } catch (_: Throwable) {
        null
    }

    private fun extractEpubCoverBitmap(epubFile: File): Bitmap? {
        return try {
            ZipFile(epubFile).use { zip ->
                val entries = zip.entries().toList().filter { !it.isDirectory }
                val coverCandidate = entries.firstOrNull { e ->
                    val name = e.name.lowercase()
                    (name.contains("cover") || name.contains("capa")) &&
                        (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp"))
                } ?: return null
                zip.getInputStream(coverCandidate).use { input ->
                    val bytes = input.readBytes()
                    decodeSampled(bytes, 420, 672)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeSampled(
        bytes: ByteArray,
        reqWidth: Int,
        reqHeight: Int = reqWidth,
    ): Bitmap? = try {
        val maxDim = maxOf(reqWidth, reqHeight).coerceIn(120, 640)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val bounded = downsampleBox(decoded, maxDim)
        bounded.takeIf { isUsable(it) }
    } catch (_: Throwable) {
        null
    }

    private fun downsampleBox(src: Bitmap, maxDim: Int): Bitmap {
        if (src.width <= maxDim && src.height <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / src.width.toFloat(), maxDim.toFloat() / src.height.toFloat())
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        if (scaled !== src && !src.isRecycled) src.recycle()
        return scaled
    }

    private fun downsample(src: Bitmap, maxWidth: Int): Bitmap {
        if (src.width <= maxWidth) return src
        val ratio = maxWidth.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxWidth, h, true)
    }
}
