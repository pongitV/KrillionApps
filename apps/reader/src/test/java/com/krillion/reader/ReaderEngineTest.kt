package com.krillion.reader

import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.EpubParser
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.ReaderBookmark
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderJsonCodec
import com.krillion.reader.model.ReaderSettings
import com.krillion.reader.model.ReaderThemeMode
import com.krillion.reader.model.ReaderWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ReaderEngineTest {
    @Test
    fun epubParserReadsMetadataSpineAndSearchesText() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun add(name: String, body: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(body.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add(
                "META-INF/container.xml",
                """<container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>""",
            )
            add(
                "OEBPS/content.opf",
                """
                <package>
                  <metadata>
                    <dc:title>Krillion Field Manual</dc:title>
                    <dc:creator>Ada</dc:creator>
                  </metadata>
                  <manifest>
                    <item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
                  </manifest>
                  <spine><itemref idref="c1"/></spine>
                </package>
                """.trimIndent(),
            )
            add(
                "OEBPS/ch1.xhtml",
                """<html><head><title>Introduction</title></head><body><h1>Welcome</h1><p>Local reading keeps every book private.</p></body></html>""",
            )
        }
        val parsed = EpubParser.parseEpubBytes(baos.toByteArray(), "Fallback")
        assertEquals("Krillion Field Manual", parsed.title)
        assertEquals("Ada", parsed.author)
        assertEquals(1, parsed.chapters.size)
        val hits = EpubParser.search(parsed, "private")
        assertTrue(hits.isNotEmpty())
        assertEquals("Introduction", hits.first().chapterTitle)
    }

    @Test
    fun readerJsonCodecRoundTripsBooksAndSettings() {
        val db = ReaderDatabase(
            works = listOf(
                ReaderWork(
                    id = "b1",
                    type = LibraryItemType.LOCAL_PDF,
                    title = "Spec",
                    author = "Krillion",
                    format = DocumentFormat.PDF,
                    localFileName = "book_1.pdf",
                    totalUnits = 12,
                    currentUnit = 4,
                    isFavorite = true,
                    bookmarks = listOf(ReaderBookmark(id = "bm1", positionIndex = 4, label = "Key note")),
                ),
            ),
            settings = ReaderSettings(themeMode = ReaderThemeMode.SEPIA, fontSizeSp = 20),
        )
        val decoded = ReaderJsonCodec.decode(ReaderJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(ReaderThemeMode.SEPIA, decoded!!.settings.themeMode)
        assertEquals(20, decoded.settings.fontSizeSp)
        assertEquals(1, decoded.works.size)
        assertEquals("Key note", decoded.works.first().bookmarks.first().label)
    }
}
