package com.krillion.reader

import com.krillion.reader.data.KomikkuBackupCategory
import com.krillion.reader.data.KomikkuBackupChapter
import com.krillion.reader.data.KomikkuBackupCodec
import com.krillion.reader.data.KomikkuBackupData
import com.krillion.reader.data.KomikkuBackupHistory
import com.krillion.reader.data.KomikkuBackupManga
import com.krillion.reader.data.KomikkuBackupRepo
import com.krillion.reader.data.KomikkuBackupSource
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
    }
}
