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
import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.extensions.ExtensionRepoCodec
import com.krillion.reader.extensions.OpdsFeedConfig
import com.krillion.reader.extensions.RepoExtensionInfo
import com.krillion.reader.extensions.RepoSourceInfo
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.EpubParser
import com.krillion.reader.model.LibraryDisplayMode
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.ProtoWire
import com.krillion.reader.model.ReaderBookmark
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderHistoryEntry
import com.krillion.reader.model.ReaderJsonCodec
import com.krillion.reader.model.ReaderSettings
import com.krillion.reader.model.ReaderShelf
import com.krillion.reader.model.ReaderThemeMode
import com.krillion.reader.model.ReaderWork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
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

    @Test
    fun komikkuBackupRoundTripPreservesAllFieldsAndWireContract() {
        val fp = "9add655a78e96c4ec7a53ef89dccb557cb5d767489fac5e785d671a5a75d4da2"
        val sourceId = 2131019126180322627L
        val original = KomikkuBackupData(
            mangas = listOf(
                KomikkuBackupManga(
                    sourceId = sourceId,
                    url = "/series/fav-one",
                    title = "Favorite Manga",
                    artist = "Artist A",
                    author = "Author A",
                    description = "Desc A",
                    genres = listOf("Action", "Sci-Fi"),
                    status = 1,
                    thumbnailUrl = "https://example.org/cover1.jpg",
                    dateAdded = 1763353235761L,
                    viewerFlags = 2,
                    chapters = listOf(
                        KomikkuBackupChapter(
                            url = "/chapters/c319",
                            name = "Chapter 319.5",
                            scanlator = "Team X",
                            read = true,
                            bookmark = true,
                            lastPageRead = 27,
                            dateFetch = 1763353325264L,
                            dateUpload = 1761956351284L,
                            chapterNumber = 319.5f,
                            sourceOrder = 3,
                            lastModifiedAt = 1794931134L,
                        ),
                    ),
                    categories = listOf(0L, 1L),
                    favorite = true,
                    chapterFlags = 16,
                    history = listOf(
                        KomikkuBackupHistory(url = "/chapters/c319", lastRead = 1794931134733L, readDuration = 141806L),
                    ),
                    lastModifiedAt = 1798472160L,
                    favoriteModifiedAt = 1763353235L,
                    version = 5411L,
                    notes = "top pick",
                    initialized = true,
                ),
                KomikkuBackupManga(
                    sourceId = sourceId,
                    url = "/series/non-fav",
                    title = "History Only Manga",
                    favorite = false,
                    history = listOf(
                        KomikkuBackupHistory(url = "/chapters/c1", lastRead = 1700000000000L, readDuration = 5000L),
                    ),
                ),
            ),
            categories = listOf(
                KomikkuBackupCategory(name = "Finished", order = 0L, id = 1L, flags = 64L),
                KomikkuBackupCategory(name = "Ongoing", order = 1L, id = 3L, flags = 64L),
            ),
            sources = listOf(
                KomikkuBackupSource(name = "Weeb Central", sourceId = sourceId),
            ),
            extensionRepos = listOf(
                KomikkuBackupRepo(
                    baseUrl = "https://github.com/keiyoushi/extensions/raw/repo/index.pb",
                    name = "Keiyoushi",
                    shortName = "KEI",
                    website = "https://keiyoushi.github.io",
                    signingKeyFingerprint = fp,
                ),
            ),
        )

        val encoded = KomikkuBackupCodec.encode(original)
        // Inspect raw protobuf wire contract directly
        val top = ProtoWire.parseMessage(ProtoWire.maybeGunzip(encoded))
        val rawMangas = top[1].orEmpty()
        assertEquals(2, rawMangas.size)

        val favMsg = ProtoWire.parseMessage(rawMangas[0].bytes)
        assertNull("favorite=true must be omitted on wire (Komikku default)", favMsg[100])
        assertEquals(sourceId, favMsg[1]!!.first().varint)
        assertEquals(16L, favMsg[101]!!.first().varint)
        assertEquals(5411L, favMsg[109]!!.first().varint)
        assertEquals(1L, favMsg[111]!!.first().varint)

        val nonFavMsg = ProtoWire.parseMessage(rawMangas[1].bytes)
        assertEquals(0L, nonFavMsg[100]!!.first().varint)

        val rawCat0 = ProtoWire.parseMessage(top[2]!![0].bytes)
        assertEquals(64L, rawCat0[100]!!.first().varint)

        val rawRepo = ProtoWire.parseMessage(top[106]!!.first().bytes)
        assertEquals("https://keiyoushi.github.io", rawRepo[4]!!.first().asString())
        assertEquals(fp, rawRepo[5]!!.first().asString())

        // Verify full decode parity
        val decoded = KomikkuBackupCodec.decode(encoded)
        assertEquals(2, decoded.mangas.size)
        assertTrue(decoded.mangas[0].favorite)
        assertFalse(decoded.mangas[1].favorite)
        assertEquals(319.5f, decoded.mangas[0].chapters.first().chapterNumber, 0.001f)
        assertEquals(1763353325264L, decoded.mangas[0].chapters.first().dateFetch)
        assertEquals(1794931134L, decoded.mangas[0].chapters.first().lastModifiedAt)
        assertEquals(141806L, decoded.mangas[0].history.first().readDuration)
        assertEquals(listOf(0L, 1L), decoded.mangas[0].categories)
        assertEquals(64L, decoded.categories[0].flags)
        assertEquals(fp, decoded.extensionRepos.first().signingKeyFingerprint)
    }

    @Test
    fun komikkuMapperNormalizesCategoryOrdersAndBuildsCompleteSources() {
        val currentDb = ReaderDatabase(
            shelves = listOf(
                ReaderShelf(id = "s-a", name = "Shelf A", order = 0, komikkuOrder = 0L),
                ReaderShelf(id = "s-b", name = "Shelf B", order = 1, komikkuOrder = 0L),
            ),
            works = listOf(
                ReaderWork(
                    id = "w-direct",
                    type = LibraryItemType.EXTENSION_MANGA,
                    title = "Direct Ext Manga",
                    sourceId = 9876543210123456L,
                    sourceName = "DirectSource",
                    remoteUrl = "/manga/direct",
                    shelfIds = listOf("s-a", "s-b"),
                    inLibrary = true,
                ),
            ),
            history = (1..750).map { idx ->
                ReaderHistoryEntry(
                    id = "h-$idx",
                    workId = "w-direct",
                    chapterUrl = "/ch/$idx",
                    chapterName = "Ch $idx",
                    lastReadMillis = 1700000000000L + idx,
                )
            },
            extensionRepos = listOf(
                ExtensionRepo(baseUrl = "https://example.org/no-fp/index.pb", name = "NoFP", signingKeyFingerprint = ""),
                ExtensionRepo(
                    baseUrl = "https://example.org/valid/index.pb",
                    name = "ValidRepo",
                    website = "https://example.org",
                    signingKeyFingerprint = "a".repeat(64),
                ),
            ),
        )

        val exported = KomikkuBackupMapper.buildKomikkuBackupData(currentDb)
        assertEquals(listOf(0L, 1L), exported.categories.map { it.order })
        assertEquals(listOf(0L, 1L), exported.mangas.first().categories)
        assertTrue(exported.sources.any { it.sourceId == 9876543210123456L && it.name == "DirectSource" })
        assertEquals(1, exported.extensionRepos.size)
        assertEquals("https://example.org/valid/index.pb", exported.extensionRepos.first().baseUrl)
        assertEquals(750, exported.mangas.first().history.size)
    }

    @Test
    fun readerNativeJsonBackupRoundTripAndValidation() {
        val bigSourceId = 2131019126180322627L
        val negSourceId = -4512345678901234567L
        val db = ReaderDatabase(
            works = listOf(
                ReaderWork(
                    id = "w1",
                    type = LibraryItemType.EXTENSION_MANGA,
                    title = "Manga 64bit",
                    sourceId = bigSourceId,
                    sourceName = "Weeb Central",
                    remoteUrl = "/series/m1",
                    shelfIds = listOf("sh1"),
                    inLibrary = true,
                    isFavorite = true,
                    viewerFlags = 2,
                    chapterFlags = 8,
                    lastModifiedAtSec = 1798472160L,
                    favoriteModifiedAtSec = 1763353235L,
                    version = 42L,
                    initialized = true,
                    chapters = listOf(
                        ReaderChapter(
                            url = "/ch/1",
                            name = "Chapter 1",
                            chapterNumber = 1.5f,
                            dateFetch = 1763353325264L,
                            dateUpload = 1761956351284L,
                            read = true,
                            bookmarked = true,
                            lastPageRead = 12,
                            lastModifiedAt = 1794931134L,
                        ),
                    ),
                ),
                ReaderWork(
                    id = "w1", // duplicate id must be deduplicated
                    type = LibraryItemType.EXTENSION_MANGA,
                    title = "Duplicate",
                ),
                ReaderWork(
                    id = "w2",
                    type = LibraryItemType.OPDS_BOOK,
                    title = "OPDS Book",
                    sourceId = negSourceId,
                    localFileName = "opds_1.epub",
                    format = DocumentFormat.EPUB,
                ),
            ),
            shelves = listOf(
                ReaderShelf(
                    id = "sh1",
                    name = "Favorites",
                    order = 0,
                    komikkuOrder = 0L,
                    komikkuId = 10L,
                    komikkuFlags = 64L,
                    displayModeOverride = LibraryDisplayMode.COMPACT_GRID,
                ),
                ReaderShelf(id = "sh1", name = "Dup Shelf", order = 1),
            ),
            history = (1..650).map { i ->
                ReaderHistoryEntry(
                    id = "hi-$i",
                    workId = "w1",
                    chapterUrl = "/ch/$i",
                    chapterName = "Ch $i",
                    lastReadMillis = 1700000000000L + i,
                    readDurationMillis = 1000L * i,
                )
            },
            extensionRepos = listOf(
                ExtensionRepo(
                    baseUrl = "https://repo.example/index.pb",
                    name = "Repo One",
                    shortName = "R1",
                    website = "https://repo.example",
                    signingKeyFingerprint = "b".repeat(64),
                    cachedExtensions = listOf(
                        RepoExtensionInfo(
                            name = "Sample Ext",
                            pkgName = "eu.kanade.tachiyomi.extension.en.sample",
                            apkUrl = "https://repo.example/sample.apk",
                            sources = listOf(RepoSourceInfo(id = bigSourceId, name = "Weeb Central", lang = "en")),
                        ),
                    ),
                ),
            ),
            knownSources = mapOf(bigSourceId to "Weeb Central", negSourceId to "NegSource"),
            opdsFeeds = listOf(OpdsFeedConfig(id = "op1", name = "Standard Ebooks", url = "https://standardebooks.org/feeds/opds")),
            settings = ReaderSettings(themeMode = ReaderThemeMode.DARK, gridColumns = 4),
        )

        val encoded = "\uFEFF" + ReaderJsonCodec.encode(db)
        val decoded = ReaderJsonCodec.decode(encoded)
        assertNotNull(decoded)
        decoded!!
        assertEquals(2, decoded.works.size)
        assertEquals(1, decoded.shelves.size)
        assertEquals(650, decoded.history.size)
        val w1 = decoded.works.first { it.id == "w1" }
        assertEquals(bigSourceId, w1.sourceId)
        assertEquals(negSourceId, decoded.works.first { it.id == "w2" }.sourceId)
        assertEquals(1763353325264L, w1.chapters.first().dateFetch)
        assertEquals(1794931134L, w1.chapters.first().lastModifiedAt)
        assertEquals(42L, w1.version)
        assertTrue(w1.initialized)
        assertEquals(10L, decoded.shelves.first().komikkuId)
        assertEquals(LibraryDisplayMode.COMPACT_GRID, decoded.shelves.first().displayModeOverride)
        assertEquals(bigSourceId, decoded.extensionRepos.first().cachedExtensions.first().sources.first().id)
        assertEquals("Weeb Central", decoded.knownSources[bigSourceId])
        assertEquals(1, decoded.opdsFeeds.size)

        // Reject empty, malformed, and foreign app JSON
        assertNull(ReaderJsonCodec.decode(""))
        assertNull(ReaderJsonCodec.decode("{}"))
        assertNull(ReaderJsonCodec.decode("{invalid json"))
        assertNull(ReaderJsonCodec.decode("""{"app":"krillion-notes","notes":[]}"""))

        // Backwards compatibility with schema v2 and legacy v1 (`books`)
        val legacyV1 = """{"books":[{"id":"old1","title":"Legacy PDF","format":"PDF","localFileName":"old.pdf","totalUnits":5,"currentUnit":2}]}"""
        val decodedV1 = ReaderJsonCodec.decode(legacyV1)
        assertNotNull(decodedV1)
        assertEquals(1, decodedV1!!.works.size)
        assertEquals("Legacy PDF", decodedV1.works.first().title)
    }

    @Test
    fun fullCrossFormatRoundTripKomikkuToNativeToKomikku() {
        val fp = "9add655a78e96c4ec7a53ef89dccb557cb5d767489fac5e785d671a5a75d4da2"
        val sourceId = 2499283573021220255L
        val incoming = KomikkuBackupData(
            mangas = listOf(
                KomikkuBackupManga(
                    sourceId = sourceId,
                    url = "/title/abc",
                    title = "Cross Format Series",
                    categories = listOf(0L),
                    favorite = true,
                    chapters = listOf(
                        KomikkuBackupChapter(
                            url = "/chapter/1",
                            name = "Ch 1",
                            read = true,
                            lastPageRead = 9,
                            dateFetch = 1700000001000L,
                            lastModifiedAt = 1700000002L,
                            chapterNumber = 1f,
                        ),
                    ),
                    history = listOf(KomikkuBackupHistory(url = "/chapter/1", lastRead = 1700000003000L, readDuration = 3000L)),
                    version = 77L,
                    initialized = true,
                ),
            ),
            categories = listOf(KomikkuBackupCategory(name = "Reading", order = 0L, id = 1L, flags = 64L)),
            sources = listOf(KomikkuBackupSource(name = "MangaDex", sourceId = sourceId)),
            extensionRepos = listOf(
                KomikkuBackupRepo(
                    baseUrl = "https://github.com/keiyoushi/extensions/raw/repo/index.pb",
                    name = "Keiyoushi",
                    shortName = "KEI",
                    website = "https://keiyoushi.github.io",
                    signingKeyFingerprint = fp,
                ),
            ),
        )

        val (mergedDb, summary) = KomikkuBackupMapper.mergeKomikkuIntoDatabase(ReaderDatabase(), incoming)
        assertEquals(1, summary.worksAdded)
        assertEquals(1, summary.shelvesAdded)
        assertEquals(1, summary.reposAdded)
        assertEquals(1, summary.historyAdded)

        val nativeJson = ReaderJsonCodec.encode(mergedDb)
        val restoredDb = ReaderJsonCodec.decode(nativeJson)!!
        val exportedBytes = KomikkuBackupCodec.encode(KomikkuBackupMapper.buildKomikkuBackupData(restoredDb))
        val redecoded = KomikkuBackupCodec.decode(exportedBytes)

        assertEquals(1, redecoded.mangas.size)
        assertEquals("Cross Format Series", redecoded.mangas.first().title)
        assertEquals(sourceId, redecoded.mangas.first().sourceId)
        assertTrue(redecoded.mangas.first().favorite)
        assertEquals(listOf(0L), redecoded.mangas.first().categories)
        assertEquals(1, redecoded.mangas.first().chapters.size)
        assertEquals(1700000001000L, redecoded.mangas.first().chapters.first().dateFetch)
        assertEquals(1, redecoded.mangas.first().history.size)
        assertEquals(fp, redecoded.extensionRepos.first().signingKeyFingerprint)
        assertEquals("MangaDex", redecoded.sources.first().name)
    }

    @Test
    fun extensionRepoCodecPreservesHexFingerprint() {
        val hexFp = "9add655a78e96c4ec7a53ef89dccb557cb5d767489fac5e785d671a5a75d4da2"
        val rawFpBytes = hexFp.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

        fun buildIndex(fpBytes: ByteArray): ByteArray {
            val w = ProtoWire.Writer()
            w.writeStringField(1, "TestRepo")
            w.writeStringField(2, "TST")
            w.writeBytesField(3, fpBytes)
            w.writeMessageField(4) { writeStringField(1, "https://example.org") }
            return w.toByteArray()
        }

        val parsedRaw = ExtensionRepoCodec.parseProtobufIndex("https://example.org/index.pb", buildIndex(rawFpBytes))
        val parsedAscii = ExtensionRepoCodec.parseProtobufIndex("https://example.org/index.pb", buildIndex(hexFp.toByteArray(Charsets.UTF_8)))
        assertEquals(hexFp, parsedRaw?.signingKeyFingerprint)
        assertEquals(hexFp, parsedAscii?.signingKeyFingerprint)
    }

    @Test
    fun optionalRealTachibkRoundTripWhenProvided() {
        val path = System.getProperty("realTachibkPath") ?: System.getenv("READER_TEST_BACKUP") ?: return
        val file = File(path)
        if (!file.exists()) return
        val rawBytes = file.readBytes()
        val decoded = KomikkuBackupCodec.decode(rawBytes)
        val (mergedDb, summary) = KomikkuBackupMapper.mergeKomikkuIntoDatabase(ReaderDatabase(), decoded)
        assertEquals(decoded.mangas.size, mergedDb.works.size)
        assertEquals(decoded.categories.size, mergedDb.shelves.size)
        assertEquals(decoded.extensionRepos.size, mergedDb.extensionRepos.size)

        val nativeJson = ReaderJsonCodec.encode(mergedDb)
        val restoredDb = ReaderJsonCodec.decode(nativeJson)!!
        assertEquals(mergedDb.works.size, restoredDb.works.size)
        assertEquals(mergedDb.shelves.size, restoredDb.shelves.size)
        assertEquals(mergedDb.history.size, restoredDb.history.size)

        val reExported = KomikkuBackupCodec.encode(KomikkuBackupMapper.buildKomikkuBackupData(restoredDb))
        val reDecoded = KomikkuBackupCodec.decode(reExported)
        assertEquals(decoded.mangas.size, reDecoded.mangas.size)
        assertEquals(decoded.mangas.count { it.favorite }, reDecoded.mangas.count { it.favorite })
        assertEquals(decoded.mangas.count { !it.favorite }, reDecoded.mangas.count { !it.favorite })
        assertEquals(decoded.categories.size, reDecoded.categories.size)
        assertEquals(decoded.mangas.sumOf { it.chapters.size }, reDecoded.mangas.sumOf { it.chapters.size })
        assertEquals(decoded.mangas.sumOf { m -> m.history.count { it.lastRead > 0L } }, reDecoded.mangas.sumOf { it.history.size })
        assertEquals(decoded.extensionRepos.size, reDecoded.extensionRepos.size)
        assertTrue(summary.worksAdded == decoded.mangas.size)
    }
}
