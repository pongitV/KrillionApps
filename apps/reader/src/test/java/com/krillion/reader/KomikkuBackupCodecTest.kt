package com.krillion.reader

import com.krillion.reader.data.KomikkuBackupCategory
import com.krillion.reader.data.KomikkuBackupChapter
import com.krillion.reader.data.KomikkuBackupCodec
import com.krillion.reader.data.KomikkuBackupData
import com.krillion.reader.data.KomikkuBackupHistory
import com.krillion.reader.data.KomikkuBackupManga
import com.krillion.reader.data.KomikkuBackupMapper
import com.krillion.reader.data.KomikkuBackupRepo
import com.krillion.reader.data.KomikkuBackupSource
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class KomikkuBackupCodecTest {

    @Test
    fun roundTripEncodeDecode() {
        val original = KomikkuBackupData(
            mangas = listOf(
                KomikkuBackupManga(
                    sourceId = 2131019126180322627L,
                    url = "/series/sample",
                    title = "Sample Manga",
                    author = "Author A",
                    genres = listOf("Action", "Drama"),
                    status = 2,
                    thumbnailUrl = "https://example.com/cover.jpg",
                    dateAdded = 1700000000000L,
                    chapters = listOf(
                        KomikkuBackupChapter(
                            url = "/ch/1",
                            name = "Chapter 1",
                            read = true,
                            bookmark = true,
                            lastPageRead = 14,
                            chapterNumber = 1.5f,
                        ),
                    ),
                    categories = listOf(0L, 2L),
                    favorite = true,
                    history = listOf(KomikkuBackupHistory("/ch/1", 1700001000000L, 42000L)),
                ),
            ),
            categories = listOf(
                KomikkuBackupCategory("Finished", order = 0L, id = 1L),
                KomikkuBackupCategory("Completed", order = 2L, id = 2L),
            ),
            sources = listOf(KomikkuBackupSource("Weeb Central", 2131019126180322627L)),
            extensionRepos = listOf(
                KomikkuBackupRepo(
                    baseUrl = "https://github.com/keiyoushi/extensions/raw/repo/index.pb",
                    name = "Keiyoushi",
                    shortName = "KEI",
                    website = "https://keiyoushi.github.io",
                    signingKeyFingerprint = "9add655a78e96c4ec7a53ef89dccb557cb5d767489fac5e785d671a5a75d4da2",
                ),
            ),
        )
        val encoded = KomikkuBackupCodec.encode(original)
        val decoded = KomikkuBackupCodec.decode(encoded)

        assertEquals(1, decoded.mangas.size)
        assertEquals("Sample Manga", decoded.mangas[0].title)
        assertEquals(2131019126180322627L, decoded.mangas[0].sourceId)
        assertEquals(1.5f, decoded.mangas[0].chapters[0].chapterNumber, 0.001f)
        assertTrue(decoded.mangas[0].chapters[0].read)
        assertEquals(listOf(0L, 2L), decoded.mangas[0].categories)
        assertEquals(2, decoded.categories.size)
        assertEquals("Finished", decoded.categories[0].name)
        assertEquals(0L, decoded.categories[0].order)
        assertEquals(1, decoded.sources.size)
        assertEquals(1, decoded.extensionRepos.size)
        assertEquals("Keiyoushi", decoded.extensionRepos[0].name)
    }

    @Test
    fun decodesRealUserKomikkuBackupIfPresent() {
        val realFile = File(
            "C:/Users/Dell_G3/.gemini/antigravity/brain/ad23895f-f07f-4f68-be17-ce3f820f63ce/.user_uploaded/media_1798589266888_94840eb8.tachibk",
        )
        if (!realFile.exists()) return
        val decoded = KomikkuBackupCodec.decode(realFile.readBytes())
        assertEquals(219, decoded.mangas.size)
        assertEquals(6, decoded.categories.size)
        assertEquals(18, decoded.sources.size)
        assertEquals(1, decoded.extensionRepos.size)
        assertEquals("Keiyoushi", decoded.extensionRepos[0].name)
        assertTrue(decoded.mangas.any { it.title.contains("Baki", ignoreCase = true) })

        val (mergedDb, summary) = KomikkuBackupMapper.mergeKomikkuIntoDatabase(ReaderDatabase(), decoded)
        assertEquals(219, summary.worksAdded)
        assertEquals(6, summary.shelvesAdded)
        assertEquals(1, summary.reposAdded)
        assertEquals(decoded.mangas.count { it.favorite }, mergedDb.works.count { it.inLibrary })
        assertEquals(decoded.mangas.count { !it.favorite }, mergedDb.works.count { !it.inLibrary })

        val nativeJson = ReaderJsonCodec.encode(mergedDb)
        val restoredDb = ReaderJsonCodec.decode(nativeJson)!!
        assertEquals(mergedDb.works.size, restoredDb.works.size)
        assertEquals(mergedDb.shelves.size, restoredDb.shelves.size)
        assertEquals(mergedDb.history.size, restoredDb.history.size)
        assertEquals(mergedDb.knownSources.size, restoredDb.knownSources.size)
        assertEquals(mergedDb.extensionRepos.size, restoredDb.extensionRepos.size)

        val reExported = KomikkuBackupCodec.encode(KomikkuBackupMapper.buildKomikkuBackupData(restoredDb))
        val reDecoded = KomikkuBackupCodec.decode(reExported)
        assertEquals(219, reDecoded.mangas.size)
        assertEquals(decoded.mangas.count { it.favorite }, reDecoded.mangas.count { it.favorite })
        assertEquals(decoded.mangas.count { !it.favorite }, reDecoded.mangas.count { !it.favorite })
        assertEquals(6, reDecoded.categories.size)
        assertEquals(decoded.mangas.sumOf { it.chapters.size }, reDecoded.mangas.sumOf { it.chapters.size })
        assertEquals(decoded.mangas.sumOf { m -> m.history.count { it.lastRead > 0L } }, reDecoded.mangas.sumOf { it.history.size })
        assertEquals(18, reDecoded.sources.size)
        assertEquals(1, reDecoded.extensionRepos.size)
        assertEquals(decoded.extensionRepos[0].signingKeyFingerprint, reDecoded.extensionRepos[0].signingKeyFingerprint)
    }
}
