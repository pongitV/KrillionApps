package com.krillion.reader.data

import android.content.Context
import com.krillion.reader.model.ReaderChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Gerenciador de download local de capítulos de mangás/HQs para leitura sem rede.
 */
object ChapterDownloadManager {
    private fun hash(raw: String): String =
        MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .take(10).joinToString("") { "%02x".format(it) }

    fun chapterDir(context: Context, sourceId: Long, workUrl: String, chapterUrl: String): File =
        File(context.filesDir, "downloads/$sourceId/${hash(workUrl)}/${hash(chapterUrl)}")

    internal fun completedFiles(dir: File, chapter: ReaderChapter): List<File> {
        if (!chapter.downloaded || chapter.totalPages <= 0 || !dir.isDirectory) return emptyList()
        val files = dir.listFiles { f -> f.isFile && f.extension == "img" && f.length() > 0L }.orEmpty()
        if (files.size != chapter.totalPages) return emptyList()
        val sorted = files.sortedBy { it.nameWithoutExtension.substringAfter("page_").toIntOrNull() }
        if (sorted.withIndex().any { (i, f) -> f.nameWithoutExtension.substringAfter("page_").toIntOrNull() != i }) {
            return emptyList()
        }
        return sorted
    }

    suspend fun downloadChapter(
        context: Context,
        source: HttpSource,
        workUrl: String,
        chapter: ReaderChapter,
        sourceId: Long,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val pages = ChapterPages.list(source, chapter)
            val dir = chapterDir(context, sourceId, workUrl, chapter.url).apply { mkdirs() }
            pages.forEachIndexed { idx, page ->
                val tmp = File.createTempFile("page-", ".part", dir)
                try {
                    ChapterPages.writeImage(source, page, tmp)
                    tmp.inputStream().use { PdfAndCbzLoader.sampleOptions(it, 1280) }
                    check(tmp.renameTo(File(dir, "page_${idx.toString().padStart(4, '0')}.img")))
                } finally {
                    tmp.delete()
                }
                onProgress(idx + 1, pages.size)
            }
            pages.size
        }
    }

    fun deleteChapter(context: Context, sourceId: Long, workUrl: String, chapterUrl: String) {
        val dir = chapterDir(context, sourceId, workUrl, chapterUrl)
        if (dir.exists()) dir.deleteRecursively()
    }
}
