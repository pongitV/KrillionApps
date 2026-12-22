package com.krillion.camera

import com.krillion.camera.model.HistogramAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistogramAnalyzerTest {
    @Test
    fun computesNormalizedBinsAndHighlightClipping() {
        val bytes = ByteArray(100) { idx -> if (idx < 80) 128.toByte() else 255.toByte() }
        val stats = HistogramAnalyzer.computeFromLumaBytes(bytes, step = 1)
        assertEquals(32, stats.bins.size)
        assertEquals(20f, stats.highlightClipPercent, 0.01f)
        assertEquals(0f, stats.shadowClipPercent, 0.01f)
        assertTrue(stats.bins.maxOrNull() == 1f)
    }
}
