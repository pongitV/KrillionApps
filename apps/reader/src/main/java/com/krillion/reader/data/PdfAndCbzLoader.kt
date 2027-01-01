package com.krillion.reader.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import java.io.File
import java.util.zip.ZipFile

/**
 * Carregador local de páginas PDF (via `PdfRenderer` nativo) e imagens CBZ (ZIP) com cache LRU em memória.
 */
object PdfAndCbzLoader {
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "bmp")

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun countPdfPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int = 1280): Bitmap? {
        val key = "pdf:${file.absolutePath}:$pageIndex:$targetWidthPx"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = (targetWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 3.0f)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmapCache.put(key, bmp)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    fun listCbzImageNames(file: File): List<String> {
        return runCatching {
            ZipFile(file).use { zip ->
                val names = mutableListOf<String>()
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (!e.isDirectory) {
                        val ext = e.name.substringAfterLast('.', "").lowercase()
                        if (ext in imageExtensions) names += e.name
                    }
                }
                names.sortedWith(String.CASE_INSENSITIVE_ORDER)
            }
        }.getOrDefault(emptyList())
    }

    /** A leitura das dimensões usa um fluxo independente, sem duplicar o arquivo na memória. */
    fun sampleOptions(header: java.io.InputStream, width: Int): BitmapFactory.Options {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(header, null, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        require(w > 0 && h > 0) { "Invalid page dimensions" }
        var sample = 1
        while (w / sample > width.coerceIn(640, 2048) * 2 ||
            (w / sample).toLong() * (h / sample) > 4_000_000L || h / sample > 4096
        ) sample *= 2
        return BitmapFactory.Options().apply { inSampleSize = sample }
    }

    fun loadCbzImage(file: File, entryName: String): Bitmap? {
        val key = "cbz:${file.absolutePath}:$entryName"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        return runCatching {
            ZipFile(file).use { zip ->
                val entry = zip.getEntry(entryName) ?: return null
                val options = zip.getInputStream(entry).use { sampleOptions(it, 1600) }
                zip.getInputStream(entry).use { input ->
                    val bmp = BitmapFactory.decodeStream(input, null, options) ?: return null
                    bitmapCache.put(key, bmp)
                    bmp
                }
            }
        }.getOrNull()
    }
}
