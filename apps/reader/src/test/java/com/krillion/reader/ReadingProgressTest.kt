package com.krillion.reader

import com.krillion.reader.ui.ShelfDrag
import com.krillion.reader.ui.shelfDrag
import com.krillion.reader.extensions.ExtensionSigner
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.resumeChapter
import com.krillion.reader.model.savedPageNumber
import org.junit.Assert.*
import org.junit.Test

class ReadingProgressTest {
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
