package com.krillion.reader.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.krillion.reader.model.ReaderChapter
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.io.IOException

@Suppress("DEPRECATION")
internal fun ReaderChapter.toSourceChapter() = SChapter.create().also {
    it.url = url
    it.name = name
    it.chapter_number = chapterNumber
    it.scanlator = scanlator.ifBlank { null }
    it.date_upload = dateUpload
}

internal object ChapterPages {
    // Share recent manifests between the detail screen and reader, never mutable page state.
    private data class Manifest(val created: Long, val pages: List<Pair<String, String?>>)
    private val manifests = LinkedHashMap<Pair<HttpSource, String>, Manifest>()
    // A slow count for another chapter must not block the chapter being opened.
    private val locks = Array(32) { Mutex() }
    private val loads = Semaphore(2)

    private suspend fun manifest(source: HttpSource, chapter: ReaderChapter, refresh: Boolean): Manifest {
        val key = source to chapter.url
        return locks[key.hashCode() and locks.lastIndex].withLock {
            val cached = synchronized(manifests) { manifests[key] }
            if (!refresh && cached != null && System.nanoTime() - cached.created < 60_000_000_000L) {
                return@withLock cached
            }
            val pages = source.getPageList(chapter.toSourceChapter()).map { it.url to it.imageUrl }
            if (pages.isEmpty()) throw IOException("No pages returned")
            synchronized(manifests) {
                if (manifests.size >= 12 && key !in manifests) manifests.remove(manifests.keys.first())
                Manifest(System.nanoTime(), pages).also { manifests[key] = it }
            }
        }
    }

    // Counts come from the chapter itself. No image requests or reader page state are needed.
    suspend fun count(source: HttpSource, chapter: ReaderChapter, refresh: Boolean = false): Int =
        manifest(source, chapter, refresh).pages.size

    suspend fun list(source: HttpSource, chapter: ReaderChapter, refresh: Boolean = false): List<Page> =
        manifest(source, chapter, refresh).pages.mapIndexed { index, (url, imageUrl) -> Page(index, url, imageUrl) }

    suspend fun writeImage(source: HttpSource, page: Page, file: File) {
        if (page.imageUrl.isNullOrBlank()) page.imageUrl = source.getImageUrl(page)
        source.getImage(page).use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val job = currentCoroutineContext()
            val input = response.body.byteStream()
            file.outputStream().buffered().use { out ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    job.ensureActive()
                    val n = input.read(buffer)
                    if (n == -1) break
                    out.write(buffer, 0, n)
                }
            }
        }
        if (file.length() == 0L) throw IOException("Empty page")
    }

    fun decode(file: File, width: Int): Bitmap? {
        val options = file.inputStream().use { PdfAndCbzLoader.sampleOptions(it, width) }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    suspend fun load(source: HttpSource, page: Page, cache: File, width: Int): Bitmap? = loads.withPermit {
        // Read dimensions from the full file before allocating pixels. Network streams cannot rewind.
        val file = File.createTempFile("reader-page-", ".img", cache)
        try {
            writeImage(source, page, file)
            currentCoroutineContext().ensureActive()
            decode(file, width)
        } finally {
            file.delete()
        }
    }
}
