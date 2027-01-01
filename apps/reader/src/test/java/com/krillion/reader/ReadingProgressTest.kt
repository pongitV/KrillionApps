package com.krillion.reader

import com.krillion.reader.ui.ShelfDrag
import com.krillion.reader.ui.spreads
import com.krillion.reader.ui.stripInset
import com.krillion.reader.ui.tapDirection
import com.krillion.reader.ui.boundaryTurn
import com.krillion.reader.ui.orderedReaderChapters
import com.krillion.reader.ui.shelfDrag
import com.krillion.reader.extensions.ExtensionSigner
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.progressLabel
import com.krillion.reader.data.ChapterPages
import com.krillion.reader.data.ChapterDownloadManager
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.rules.TemporaryFolder
import org.junit.Rule
import okhttp3.Request
import okhttp3.Response
import okhttp3.Protocol
import okhttp3.ResponseBody.Companion.toResponseBody
import com.krillion.reader.model.resumeChapter
import com.krillion.reader.model.savedPageNumber
import org.junit.Assert.*
import org.junit.Test

class ReadingProgressTest {
    @Test fun stripRatiosLimitWidthBeforePadding() {
        assertEquals(0f, stripInset(400, 900, 2, 0), .01f)
        assertEquals(200f, stripInset(1000, 800, 2, 0), .01f)
        assertEquals(320f, stripInset(1000, 800, 4, 10), .01f)
        assertEquals(40f, stripInset(400, 900, 0, 10), .01f)
    }

    @get:Rule val temp = TemporaryFolder()

    @Test fun spreadsPreserveAllPagesAndCoverOffset() {
        for (count in 0..60) for (pair in listOf(false, true)) for (shift in listOf(false, true)) {
            val groups = spreads(count, pair, shift)
            assertEquals((0 until count).toList(), groups.flatMap { it.toList() })
            assertTrue(groups.all { it.count() in 1..2 })
        }
        assertEquals(listOf(0..0, 1..2, 3..4), spreads(5, true, true))
    }

    @Test fun tapZonesFollowReadingDirectionAndInversion() {
        assertEquals(1, tapDirection(.1f, .5f, true, false, 0, 0, false))
        assertEquals(-1, tapDirection(.1f, .5f, true, false, 0, 1, false))
        assertEquals(0, tapDirection(.5f, .5f, false, true, 0, 0, false))
        assertEquals(1, tapDirection(.5f, .9f, false, true, 0, 0, false))
        assertEquals(-1, tapDirection(.5f, .1f, false, false, 1, 0, true))
        assertEquals(0, tapDirection(.1f, .1f, false, true, 4, 0, false))
    }

    @Test fun crossingChapterBoundaryRequiresDeliberateOverscroll() {
        assertEquals(0, boundaryTurn(20f, 64f))
        assertEquals(1, boundaryTurn(65f, 64f))
        assertEquals(-1, boundaryTurn(-72f, 64f))
        val chapters = List(4) { ReaderChapter("$it", "$it", sourceOrder = it) }
        assertEquals(chapters.reversed(), orderedReaderChapters(chapters))
    }

    @Test fun displaysPageFractionsForEveryChapterState() {
        val c = ReaderChapter("chapter", "Chapter", totalPages = 60)
        assertEquals("00/60", c.progressLabel(false))
        assertEquals("01/60", c.progressLabel(true))
        assertEquals("12/60", c.copy(lastPageRead = 11).progressLabel(false))
        assertEquals("60/60", c.copy(read = true, lastPageRead = 11).progressLabel(true))
        assertEquals("60/60", c.copy(read = true).progressLabel(false))
        assertEquals("12/—", c.copy(lastPageRead = 11, totalPages = 0).progressLabel(true))
        assertEquals("00/—", c.copy(totalPages = 0).progressLabel(false))
    }

    @Test fun incompleteDownloadsDoNotReplaceRemoteChapters() {
        val dir = temp.newFolder()
        val chapter = ReaderChapter("ch", "ch", downloaded = true, totalPages = 2)
        File(dir, "page_0000.img").writeText("one")
        File(dir, "page_0001.part").writeText("partial")
        assertTrue(ChapterDownloadManager.completedFiles(dir, chapter).isEmpty())
        File(dir, "page_0001.img").writeText("two")
        assertEquals(2, ChapterDownloadManager.completedFiles(dir, chapter).size)
        assertTrue(ChapterDownloadManager.completedFiles(dir, chapter.copy(downloaded = false)).isEmpty())
    }

    @Test fun countAndViewerUseSameManifestWithIndependentPageState() = runBlocking {
        val source = object : HttpSource() {
            override val name = "Test"
            @Suppress("OVERRIDE_DEPRECATION")
            override val lang = "en"
            override val baseUrl = "https://example.invalid"
            override val supportsLatest = false
            override suspend fun getImageUrl(page: Page) = "https://example.invalid/${page.url}"
            override suspend fun getImage(page: Page) = Response.Builder()
                .request(Request.Builder().url(requireNotNull(page.imageUrl)).build())
                .protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("image-${page.index}".toResponseBody()).build()
            var requests = 0
            @Suppress("DEPRECATION")
            override suspend fun getPageList(chapter: SChapter): List<Page> {
                requests++
                assertEquals("group", chapter.scanlator)
                assertEquals(2.5f, chapter.chapter_number, 0f)
                return listOf(Page(7, "a"), Page(7, "b"))
            }
        }
        val chapter = ReaderChapter("ch", "chapter", "group", 2.5f)
        assertEquals(2, ChapterPages.count(source, chapter))
        val pages = ChapterPages.list(source, chapter)
        pages.first().imageUrl = "changed"
        val reopened = ChapterPages.list(source, chapter)
        assertEquals(1, source.requests)
        assertEquals(listOf(0, 1), reopened.map { it.index })
        assertNull(reopened.first().imageUrl)
        val file = temp.newFile()
        ChapterPages.writeImage(source, reopened.last(), file)
        assertEquals("image-1", file.readText())
        ChapterPages.list(source, chapter, refresh = true)
        assertEquals(2, source.requests)
    }

    @Test fun scrollingNeverOpensFocusedOrRestingShelves() {
        for (focused in listOf(true, false)) {
            for (dy in listOf(-100f, 100f)) {
                assertEquals(ShelfDrag.SCROLL, shelfDrag(6f, dy, focused, held = false))
                assertEquals(ShelfDrag.SCROLL, shelfDrag(110f, dy, focused, held = false))
            }
            assertEquals(ShelfDrag.BROWSE, shelfDrag(120f, 10f, focused, held = false))
        }
        assertEquals(ShelfDrag.LIFT, shelfDrag(2f, -100f, focused = true, held = true))
    }

    @Test fun startsAtOneAndBoundsImportedProgress() {
        val chapter = ReaderChapter("a", "a", totalPages = 20)
        assertNull(chapter.savedPageNumber(false))
        assertEquals(1, chapter.savedPageNumber(true))
        assertEquals(12, chapter.copy(lastPageRead = 11).savedPageNumber(false))
        assertEquals(20, chapter.copy(lastPageRead = 33).savedPageNumber(true))
    }

    @Test fun resumesMostRecentIncompleteChapterBeforeOlderUnread() {
        val old = ReaderChapter("a", "a", chapterNumber = 1f)
        val latest = ReaderChapter("b", "b", chapterNumber = 3f, lastPageRead = 7, totalPages = 10)
        assertEquals(latest, listOf(old, latest).resumeChapter("b"))
        assertEquals(old, listOf(old, latest.copy(read = true, lastPageRead = 9)).resumeChapter("b"))
    }

    @Test fun normalizesFingerprintsButRejectsConflictingSigners() {
        val cert = "ab".repeat(32)
        val next = "cd".repeat(32)
        val formatted = "SHA-256: " + cert.uppercase().chunked(2).joinToString(":")
        assertTrue(ExtensionSigner.matches(setOf(cert), formatted, null))
        assertTrue(ExtensionSigner.matches(setOf(cert, next), next, cert))
        assertFalse(ExtensionSigner.matches(setOf(next), next, cert))
        assertFalse(ExtensionSigner.matches(setOf(cert), next, null))
        assertFalse(ExtensionSigner.matches(setOf(cert), "malformed", null))
        assertFalse(ExtensionSigner.matches(emptySet(), "", null))
    }

    @Test fun comparesBackupWithRepositoryAndPublicCertificatesWhenProvided() {
        val backup = System.getenv("READER_TEST_BACKUP") ?: return
        val checks = System.getenv("READER_TEST_CERTS")?.let { java.io.File(it) } ?: return
        val repo = com.krillion.reader.data.KomikkuBackupCodec.decode(java.io.File(backup).readBytes()).extensionRepos.single()
        val index = com.krillion.reader.extensions.ExtensionRepoCodec.parseRepoIndex(repo.baseUrl, checks.resolve("index.pb").readBytes())!!
        val certs = checks.listFiles()!!.filter { it.extension == "der" }
        assertTrue(certs.isNotEmpty())
        val fingerprints = certs.map { ExtensionSigner.fingerprint(it.readBytes()) }.toSet()
        assertEquals(setOf(repo.signingKeyFingerprint), fingerprints)
        assertTrue(index.cachedExtensions.isNotEmpty())
        assertTrue(index.cachedExtensions.all { ExtensionSigner.matches(fingerprints, it.repoFingerprint, repo.signingKeyFingerprint) })
    }
}
