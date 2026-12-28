package com.krillion.files

import com.krillion.core.common.KrillionFilterItem
import com.krillion.files.lan.LocalSendProtocol
import com.krillion.files.model.FileBookmark
import com.krillion.files.model.FileCryptoEngine
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FileKind
import com.krillion.files.model.FileSortOrder
import com.krillion.files.model.FilesDatabase
import com.krillion.files.model.FilesEngine
import com.krillion.files.model.FilesJsonCodec
import com.krillion.files.model.ZipInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FilesEngineTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun classifiesSortsAndComputesSha256() {
        assertEquals(FileKind.DIRECTORY, FilesEngine.classifyKind("docs", true))
        assertEquals(FileKind.TEXT, FilesEngine.classifyKind("notes.md", false))
        assertEquals(FileKind.ARCHIVE, FilesEngine.classifyKind("pack.zip", false))
        assertEquals(FileKind.APK, FilesEngine.classifyKind("app.apk", false))

        val entries = listOf(
            FileEntry("1", "z_note.txt", false, 50L, 100L, "text/plain", FileKind.TEXT),
            FileEntry("2", "alpha", true, 0L, 50L, "dir", FileKind.DIRECTORY),
            FileEntry("3", "a_doc.md", false, 200L, 300L, "text/markdown", FileKind.TEXT),
            FileEntry("4", "photo.png", false, 300L, 400L, "image/png", FileKind.IMAGE),
        )
        val sorted = FilesEngine.sortAndFilter(entries, query = "", sortOrder = FileSortOrder.NAME_ASC)
        assertEquals(listOf("alpha", "a_doc.md", "photo.png", "z_note.txt"), sorted.map { it.name })

        val imgFilter = KrillionFilterItem(id = "img", label = "Images", rule = "kind:IMAGE")
        assertEquals(listOf("photo.png"), FilesEngine.sortAndFilter(entries, "", FileSortOrder.NAME_ASC, imgFilter).map { it.name })

        val extFilter = KrillionFilterItem(id = "md", label = "Markdown", rule = ".md")
        assertEquals(listOf("a_doc.md"), FilesEngine.sortAndFilter(entries, "", FileSortOrder.NAME_ASC, extFilter).map { it.name })

        val renamed = FilesEngine.previewBatchRegexRename(entries.filter { !it.isDirectory }, "^a_", "draft_")
        assertEquals(1, renamed.size)
        assertEquals("draft_doc.md", renamed.first().second)

        val sha = FilesEngine.sha256Hex(ByteArrayInputStream("krillion".toByteArray()))
        assertEquals(64, sha.length)
        assertEquals("1.50 GB", FilesEngine.formatSize(1_610_612_736L))
    }

    @Test
    fun encryptsDecryptsAndFindsDuplicatesSafely() {
        val raw = "Krillion private secret payload".toByteArray()
        val encrypted = FileCryptoEngine.encryptBytes(raw, "correct-horse-battery")
        val decrypted = FileCryptoEngine.decryptBytes(encrypted, "correct-horse-battery")
        assertEquals(String(raw), String(decrypted))

        var failed = false
        try {
            FileCryptoEngine.decryptBytes(encrypted, "wrong-password")
        } catch (_: Exception) {
            failed = true
        }
        assertTrue(failed)

        val dupGroups = FilesEngine.findDuplicateGroups(
            listOf(
                "/a.txt" to "hash1",
                "/b.txt" to "hash1",
                "/c.txt" to "hash2",
            ),
        )
        assertEquals(listOf(listOf("/a.txt", "/b.txt")), dupGroups)
    }

    @Test
    fun createsInspectsExtractsAndBlocksZipSlip() {
        val srcDir = tempFolder.newFolder("src")
        File(srcDir, "hello.txt").writeText("hello krillion")
        val sub = File(srcDir, "sub").apply { mkdirs() }
        File(sub, "data.json").writeText("{\"ok\":true}")

        val zipBytes = ByteArrayOutputStream().use { out ->
            val count = ZipInspector.createZip(listOf(srcDir), out)
            assertEquals(2, count)
            out.toByteArray()
        }

        val inspected = ZipInspector.listEntries(ByteArrayInputStream(zipBytes))
        assertTrue(inspected.any { it.name.endsWith("hello.txt") })
        assertTrue(inspected.any { it.name.endsWith("data.json") })

        val destDir = tempFolder.newFolder("out")
        val extractedCount = ZipInspector.extractAll(ByteArrayInputStream(zipBytes), destDir)
        assertEquals(2, extractedCount)
        assertEquals("hello krillion", File(destDir, "src/hello.txt").readText())

        val evilBytes = ByteArrayOutputStream().use { out ->
            ZipOutputStream(out).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.txt"))
                zos.write("bad".toByteArray())
                zos.closeEntry()
            }
            out.toByteArray()
        }
        var blocked = false
        try {
            ZipInspector.extractAll(ByteArrayInputStream(evilBytes), destDir)
        } catch (_: SecurityException) {
            blocked = true
        }
        assertTrue(blocked)
    }

    @Test
    fun roundTripsDatabaseFiltersAndLocalSendProtocol() {
        val db = FilesDatabase(
            bookmarks = listOf(
                FileBookmark(id = "b1", label = "Downloads", isSafTree = true, target = "content://tree/downloads"),
            ),
            filters = listOf(
                KrillionFilterItem(id = "f1", label = "Docs", rule = ".pdf,.md"),
            ),
        )
        val decoded = FilesJsonCodec.decode(FilesJsonCodec.encode(db))
        assertEquals(1, decoded.bookmarks.size)
        assertEquals(listOf("Docs" to ".pdf,.md"), decoded.filters.map { it.label to it.rule })

        val f = tempFolder.newFile("sample.txt").apply { writeText("hi") }
        val prepJson = LocalSendProtocol.buildPrepareUploadRequestJson(
            senderAlias = "Sender",
            senderModel = "Pixel",
            senderFingerprint = "fp1",
            senderPort = 53317,
            files = listOf("id1" to f),
        )
        val parsedReq = LocalSendProtocol.parsePrepareUploadRequest(prepJson, "192.168.1.20", "sess1")
        assertNotNull(parsedReq)
        assertEquals("Sender", parsedReq?.senderAlias)
        assertEquals("sample.txt", parsedReq?.files?.first()?.fileName)

        assertEquals("evil.txt", LocalSendProtocol.sanitizeFileName("../../evil.txt"))
    }

    @Test
    fun classifiesAndResolvesMediaMimeTypes() {
        val expected = mapOf(
            "photo.jpg" to (FileKind.IMAGE to "image/jpeg"),
            "shot.heic" to (FileKind.IMAGE to "image/heic"),
            "banner.avif" to (FileKind.IMAGE to "image/avif"),
            "icon.png" to (FileKind.IMAGE to "image/png"),
            "clip.mp4" to (FileKind.VIDEO to "video/mp4"),
            "movie.mkv" to (FileKind.VIDEO to "video/x-matroska"),
            "raw.mov" to (FileKind.VIDEO to "video/quicktime"),
            "trailer.m4v" to (FileKind.VIDEO to "video/mp4"),
        )
        expected.forEach { (fileName, pair) ->
            val (kind, mime) = pair
            assertEquals(kind, FilesEngine.classifyKind(fileName, false))
            assertEquals(mime, FilesEngine.resolveMimeType(fileName, false, null))
            assertEquals(mime, FilesEngine.resolveMimeType(fileName, false, "application/octet-stream"))
        }
    }

    @Test
    fun resolvesApkAndExtendedFileTypes() {
        // APK always resolves to package-archive even if platform MIME is generic or mismatched
        assertEquals(FileKind.APK, FilesEngine.classifyKind("installer.apk", false))
        assertEquals(
            "application/vnd.android.package-archive",
            FilesEngine.resolveMimeType("installer.apk", false, null),
        )
        assertEquals(
            "application/vnd.android.package-archive",
            FilesEngine.resolveMimeType("installer.apk", false, "application/octet-stream"),
        )
        assertEquals(
            "application/vnd.android.package-archive",
            FilesEngine.resolveMimeType("installer.apk", false, "application/zip"),
        )

        // Split APK packages classify as APK
        listOf("bundle.apks", "split.xapk", "mirror.apkm").forEach { name ->
            assertEquals(FileKind.APK, FilesEngine.classifyKind(name, false))
        }

        // Office docs and ebooks
        val docs = mapOf(
            "report.docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "sheet.xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "deck.pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "book.epub" to "application/epub+zip",
        )
        docs.forEach { (name, mime) ->
            assertEquals(mime, FilesEngine.resolveMimeType(name, false, null))
        }

        // Archives
        val archives = mapOf(
            "pack.rar" to "application/vnd.rar",
            "backup.7z" to "application/x-7z-compressed",
            "dump.tar" to "application/x-tar",
            "logs.gz" to "application/gzip",
        )
        archives.forEach { (name, mime) ->
            assertEquals(FileKind.ARCHIVE, FilesEngine.classifyKind(name, false))
            assertEquals(mime, FilesEngine.resolveMimeType(name, false, null))
        }

        // Text and code
        val textFiles = mapOf(
            "readme.txt" to "text/plain",
            "script.py" to "text/x-python",
            "query.sql" to "application/sql",
            "data.json" to "application/json",
        )
        textFiles.forEach { (name, mime) ->
            assertEquals(FileKind.TEXT, FilesEngine.classifyKind(name, false))
            assertEquals(mime, FilesEngine.resolveMimeType(name, false, null))
        }
    }
}
