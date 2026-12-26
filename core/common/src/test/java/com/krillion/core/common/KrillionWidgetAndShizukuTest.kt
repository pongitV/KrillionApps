package com.krillion.core.common

import com.krillion.core.common.shizuku.KrillionShizukuBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionWidgetAndShizukuTest {
    @Test
    fun parseExecShellResultHandlesSuccessAndFailure() {
        val ok = KrillionShizukuBridge.parseExecShellResult("EXIT:0\nSuccess\n")
        assertTrue(ok.isSuccess)
        assertEquals("Success", ok.getOrNull())

        val err = KrillionShizukuBridge.parseExecShellResult("EXIT:127\nnot found\n")
        assertTrue(err.isFailure)
        assertEquals("not found", err.exceptionOrNull()?.message)

        val emptyErr = KrillionShizukuBridge.parseExecShellResult("EXIT:1\n")
        assertTrue(emptyErr.isFailure)
        assertEquals("Exit 1", emptyErr.exceptionOrNull()?.message)
    }

    @Test
    fun widgetConfigRoundTripsAndClamps() {
        val input = listOf(
            KrillionWidgetConfig(
                appWidgetId = 42,
                mode = "priority",
                titleOverride = "Focus",
                bgColorHex = "0d1b2a",
                bgOpacityPct = 140,
                accentColorHex = "0ea5e9",
                maxItems = 10,
                showMeta = false,
            ),
        )
        val decoded = KrillionWidgetConfigStore.decode(KrillionWidgetConfigStore.encode(input))
        val cfg = decoded[42]!!
        assertEquals("priority", cfg.mode)
        assertEquals("Focus", cfg.titleOverride)
        assertEquals("#0D1B2A", cfg.bgColorHex)
        assertEquals(100, cfg.bgOpacityPct)
        assertEquals("#0EA5E9", cfg.accentColorHex)
        assertEquals(6, cfg.maxItems)
        assertFalse(cfg.showMeta)
        assertTrue(KrillionWidgetConfigStore.isLightColorHex("#FFFFFF"))
        assertFalse(KrillionWidgetConfigStore.isLightColorHex("#121418"))
    }

    @Test
    fun widgetMetricsAdaptByDimensions() {
        val small = KrillionWidgetConfigStore.computeWidgetMetrics(120, 80, 6)
        val large = KrillionWidgetConfigStore.computeWidgetMetrics(320, 220, 6)
        assertEquals(2, small.visibleRows)
        assertFalse(small.showSubtitle)
        assertEquals(6, large.visibleRows)
        assertTrue(large.showSubtitle)
        assertTrue(large.paddingDp > small.paddingDp)
    }
}
