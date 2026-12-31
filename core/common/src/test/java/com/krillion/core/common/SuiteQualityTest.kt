package com.krillion.core.common

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.Executors

class SuiteQualityTest {
    @Test fun failedWritePreservesPreviousFile() {
        val dir = Files.createTempDirectory("atomic-test")
        val file = dir.resolve("settings").toFile()
        try {
            file.writeText("original")
            assertThrows(IOException::class.java) {
                AtomicFileStore.writeAtomic(file) {
                    it.write(0)
                    throw IOException("interrupted")
                }
            }
            assertEquals("original", file.readText())
            assertEquals(listOf("settings"), dir.toFile().list()!!.toList())
        } finally {
            file.delete()
            Files.delete(dir)
        }
    }

    @Test fun concurrentReplacementsNeverMixContents() {
        val file = Files.createTempFile("state", ".json").toFile()
        val workers = Executors.newFixedThreadPool(4)
        try {
            val values = (1..12).map { it.toString().repeat(8192) }
            values.map { workers.submit { AtomicFileStore.writeTextAtomic(file, it) } }.forEach { it.get() }
            assertTrue(file.readText() in values)
        } finally {
            workers.shutdown()
            file.delete()
        }
    }

    @Test fun boundedInputNeverReturnsPartialData() {
        val data = ByteArray(8193) { it.toByte() }
        assertArrayEquals(data, KrillionDocumentIO.readLimited(data.inputStream(), data.size))
        assertThrows(IOException::class.java) {
            KrillionDocumentIO.readLimited(data.inputStream(), data.size - 1)
        }
    }

    @Test fun densitySurvivesSyncAndOverridesRemainLocal() {
        val app = "com.krillion.notes"
        val original = KrillionSuiteAppearance(
            spacing = KrillionSpacing.COMFORTABLE,
            appOverrides = mapOf(app to KrillionAppAppearanceOverride(spacing = KrillionSpacing.COMPACT)),
        )
        val decoded = KrillionSuiteAppearanceJson.decode(KrillionSuiteAppearanceJson.encode(original))
        assertEquals(KrillionSpacing.COMPACT, decoded.resolveForPackage(app).spacing)
        assertEquals(KrillionSpacing.COMFORTABLE, decoded.resolveForPackage("com.krillion.phone").spacing)
        assertEquals(KrillionSpacing.STANDARD, KrillionSuiteAppearanceJson.decode("{}").spacing)
    }
}
