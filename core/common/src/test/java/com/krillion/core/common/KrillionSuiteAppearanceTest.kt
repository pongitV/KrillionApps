package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionSuiteAppearanceTest {
    @Test
    fun roundTripEncodeDecodePreservesValues() {
        val original = KrillionSuiteAppearance(
            dark = KrillionThemePalette(
                accentHex = "#4F46E5",
                backgroundHex = "#02030A",
                cardSurfaceHex = "#0E1120",
                cardBorderHex = "#1E2440",
                dockSurfaceHex = "#0B0E1A",
            ),
            light = KrillionThemePalette(
                accentHex = "#0F766E",
                backgroundHex = "#FAFAFA",
                cardSurfaceHex = "#EEF2F3",
                cardBorderHex = "#D2DBDD",
                dockSurfaceHex = "#E8EEEE",
            ),
            dockStyle = KrillionDockStyle.COMPACT,
            dockAlignment = KrillionDockAlignment.CENTER,
            dockLabelMode = KrillionDockLabelMode.SELECTED_ONLY,
            dockBottomOffsetDp = 12,
            dockReverseOrder = true,
            cardCornerRadiusDp = 24,
            showCardAccentStripe = false,
            appTabOrders = mapOf("com.krillion.notes" to listOf(2, 0, 1, 3)),
            updatedAtMillis = 123456L,
        )

        val decoded = KrillionSuiteAppearanceJson.decode(KrillionSuiteAppearanceJson.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun normalizeAndClampProtectAgainstInvalidInput() {
        assertEquals("#AABBCC", KrillionThemePalette.normalizeHex("aabbcc", "#000000"))
        assertEquals("#FF7222", KrillionThemePalette.normalizeHex("not-a-color", "#ff7222"))

        val clamped = KrillionSuiteAppearance(
            dockBottomOffsetDp = 99,
            cardCornerRadiusDp = 2,
        )
        val decoded = KrillionSuiteAppearanceJson.decode(KrillionSuiteAppearanceJson.encode(clamped))
        assertEquals(KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP, decoded.dockBottomOffsetDp)
        assertEquals(KrillionSuiteAppearance.MIN_CARD_RADIUS_DP, decoded.cardCornerRadiusDp)
        assertTrue(decoded.showCardAccentStripe)
        assertFalse(decoded.dockReverseOrder)
    }

    @Test
    fun resolveTabDisplayOrderValidatesPermutations() {
        assertEquals(
            listOf(2, 0, 1),
            KrillionSuiteAppearance.resolveTabDisplayOrder(3, listOf(2, 0, 1), reverse = false),
        )
        assertEquals(
            listOf(2, 0, 1),
            KrillionSuiteAppearance.resolveTabDisplayOrder(3, listOf(2, 0, 1), reverse = true),
        )
        assertEquals(
            listOf(2, 1, 0),
            KrillionSuiteAppearance.resolveTabDisplayOrder(3, listOf(0, 0, 1), reverse = true),
        )
        assertEquals(
            listOf(0, 1, 2),
            KrillionSuiteAppearance.resolveTabDisplayOrder(3, null, reverse = false),
        )
        assertEquals(
            listOf(2, 1, 0),
            KrillionSuiteAppearance.resolveTabDisplayOrder(3, null, reverse = true),
        )
    }
}
