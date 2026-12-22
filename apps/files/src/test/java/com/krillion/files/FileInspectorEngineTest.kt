package com.krillion.files

import com.krillion.files.model.FileInspectorEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileInspectorEngineTest {
    @Test
    fun detectsTextVsBinaryAndFormatsHexAndLines() {
        val text = "Hello\nWorld".toByteArray(Charsets.UTF_8)
        val binary = byteArrayOf(0x00, 0x7F, 0x41, 0x42, 0x01)
        assertTrue(FileInspectorEngine.isLikelyText(text))
        assertFalse(FileInspectorEngine.isLikelyText(binary))

        val numbered = FileInspectorEngine.formatNumberedText("alpha\nbeta")
        assertTrue(numbered.contains("   1 | alpha"))
        assertTrue(numbered.contains("   2 | beta"))

        val hex = FileInspectorEngine.formatHexDump("Hi!".toByteArray(Charsets.US_ASCII))
        assertTrue(hex.contains("0000  48 69 21"))
        assertTrue(hex.contains("Hi!"))
    }
}
