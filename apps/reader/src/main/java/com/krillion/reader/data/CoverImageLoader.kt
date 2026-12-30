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
import kotlinx.coroutines.withContext
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * Carregador e cache em memória + disco de capas de mangás, livros EPUB, CBZ e PDFs literários.
 */
object CoverImageLoader {
    private val memoryCache = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun coversDir(context: Context): File =
        File(context.filesDir, "covers").apply { mkdirs() }

    private fun hashKey(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .take(12).joinToString("") { "%02x".format(it) }

    fun generateLocalCover(context: Context, workFile: File, format: DocumentFormat, workId: String): String? {
        return runCatching {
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
            outFile.outputStream().use { rawBmp.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            memoryCache.put(fileName, rawBmp)
            fileName
        }.getOrNull()
    }

    suspend fun loadCover(
        context: Context,
        work: ReaderWork,
        source: HttpSource? = null,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val localName = work.localCoverFile
        if (!localName.isNullOrBlank()) {
            memoryCache.get(localName)?.let { if (!it.isRecycled) return@withContext it }
            val f = File(coversDir(context), localName)
            if (f.exists()) {
                val bmp = BitmapFactory.decodeFile(f.absolutePath)
                if (bmp != null) {
                    memoryCache.put(localName, bmp)
                    return@withContext bmp
                }
            }
        }
        val url = work.coverUrl?.takeIf { it.startsWith("http") } ?: return@withContext null
        loadRemoteCover(context, url, source)
    }

    suspend fun loadRemoteCover(
        context: Context,
        url: String,
        source: HttpSource? = null,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "url_${hashKey(url)}"
        memoryCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
        val diskFile = File(coversDir(context), "$cacheKey.img")
        if (diskFile.exists() && diskFile.length() > 0L) {
            val bmp = BitmapFactory.decodeFile(diskFile.absolutePath)
            if (bmp != null) {
                memoryCache.put(cacheKey, bmp)
                return@withContext bmp
            }
        }
        runCatching {
            val client = source?.client ?: Injekt.get<NetworkHelper>().client
            val reqBuilder = Request.Builder().url(url)
            source?.headers?.let { reqBuilder.headers(it) }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body.bytes()
                if (bytes.isEmpty()) return@use null
                diskFile.writeBytes(bytes)
                val decoded = decodeSampled(bytes, 420)
                if (decoded != null) memoryCache.put(cacheKey, decoded)
                decoded
            }
        }.getOrNull()
    }

    private fun extractEpubCoverBitmap(epubFile: File): Bitmap? {
        return runCatching {
            ZipFile(epubFile).use { zip ->
                val entries = zip.entries().toList().filter { !it.isDirectory }
                val coverCandidate = entries.firstOrNull { e ->
                    val name = e.name.lowercase()
                    (name.contains("cover") || name.contains("capa")) &&
                        (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp"))
                } ?: return null
                zip.getInputStream(coverCandidate).use { input ->
                    val bytes = input.readBytes()
                    decodeSampled(bytes, 420)
                }
            }
        }.getOrNull()
    }

    private fun decodeSampled(bytes: ByteArray, reqWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun downsample(src: Bitmap, maxWidth: Int): Bitmap {
        if (src.width <= maxWidth) return src
        val ratio = maxWidth.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxWidth, h, true)
    }
}
