package com.krillion.files

import com.krillion.files.model.SevenZip
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SevenZipTest {
    @get:Rule val tmp = TemporaryFolder()
    @Test fun listAndExtract() {
        val source = tmp.newFile().apply { writeText("text") }
        val archive = tmp.newFile()
        val dest = tmp.newFolder()
        for (path in listOf("book/file.txt", "../bad")) {
            SevenZOutputFile(archive).use {
                it.putArchiveEntry(it.createArchiveEntry(source, path))
                it.write(source.readBytes())
                it.closeArchiveEntry()
            }
            val result = runCatching { archive.inputStream().use { SevenZip.read(it, tmp.root, dest) } }
            if (path.startsWith("..")) assertTrue(result.isFailure)
            else {
                assertEquals(path, result.getOrThrow().single().name)
                assertEquals("text", dest.resolve(path).readText())
            }
        }
    }
}
