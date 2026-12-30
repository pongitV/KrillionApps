package com.krillion.reader.data

import android.content.Context
import eu.kanade.tachiyomi.source.model.SChapter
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

    fun listDownloadedPages(context: Context, sourceId: Long, workUrl: String, chapterUrl: String): List<File> {
        val dir = chapterDir(context, sourceId, workUrl, chapterUrl)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.length() > 0L }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    suspend fun downloadChapter(
        context: Context,
        source: HttpSource,
        workUrl: String,
        chapterUrl: String,
        chapterName: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val sChapter = SChapter.create().apply {
                url = chapterUrl
                name = chapterName
            }
            val pages = source.getPageList(sChapter)
            if (pages.isEmpty()) error("No pages returned")
            val dir = chapterDir(context, source.id, workUrl, chapterUrl).apply { mkdirs() }
            pages.forEachIndexed { idx, page ->
                if (page.imageUrl.isNullOrBlank()) {
                    page.imageUrl = source.getImageUrl(page)
                }
                val resp = source.getImage(page)
                resp.use {
                    val outFile = File(dir, "page_%04d.img".format(idx))
                    outFile.outputStream().use { out -> it.body.byteStream().copyTo(out) }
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
