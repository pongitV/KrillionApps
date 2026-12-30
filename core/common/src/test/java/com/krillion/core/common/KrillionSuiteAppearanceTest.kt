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
            highRefreshRate120Hz = true,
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
        assertFalse(decoded.highRefreshRate120Hz)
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

    @Test
    fun appOverridesRoundTripEncodeDecode() {
        val original = KrillionSuiteAppearance(
            appTabOrders = mapOf("com.krillion.calculator" to listOf(3, 0, 1, 2)),
            appOverrides = mapOf(
                "com.krillion.calculator" to KrillionAppAppearanceOverride(
                    dark = KrillionPaletteOverride(accentHex = "#34D399", cardSurfaceHex = "#0C1813"),
                    light = KrillionPaletteOverride(accentHex = "#059669"),
                    dockStyle = KrillionDockStyle.COMPACT,
                    dockAlignment = KrillionDockAlignment.RIGHT,
                    dockLabelMode = KrillionDockLabelMode.SELECTED_ONLY,
                    dockBottomOffsetDp = 10,
                    dockReverseOrder = true,
                    cardCornerRadiusDp = 14,
                    showCardAccentStripe = false,
                ),
            ),
            updatedAtMillis = 999L,
        )

        val decoded = KrillionSuiteAppearanceJson.decode(KrillionSuiteAppearanceJson.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun resolveForPackageMergesPartialOverrideWithoutAffectingOthers() {
        val base = KrillionSuiteAppearance(
            dark = KrillionThemePalette.DefaultDark,
            dockStyle = KrillionDockStyle.FLOATING,
            cardCornerRadiusDp = 20,
            appOverrides = mapOf(
                "com.krillion.calculator" to KrillionAppAppearanceOverride(
                    dark = KrillionPaletteOverride(accentHex = "#34D399"),
                    dockStyle = KrillionDockStyle.DOCKED,
                    cardCornerRadiusDp = 12,
                ),
            ),
        )

        val calc = base.resolveForPackage("com.krillion.calculator")
        assertEquals("#34D399", calc.dark.accentHex)
        assertEquals(KrillionThemePalette.DefaultDark.backgroundHex, calc.dark.backgroundHex)
        assertEquals(KrillionDockStyle.DOCKED, calc.dockStyle)
        assertEquals(12, calc.cardCornerRadiusDp)
        assertTrue(calc.showCardAccentStripe)

        val notes = base.resolveForPackage("com.krillion.notes")
        assertEquals(KrillionThemePalette.DefaultDark.accentHex, notes.dark.accentHex)
        assertEquals(KrillionDockStyle.FLOATING, notes.dockStyle)
        assertEquals(20, notes.cardCornerRadiusDp)
    }

    @Test
    fun withAppOverrideAndClearPruneEmptyEntries() {
        var appearance = KrillionSuiteAppearance.Default
        appearance = appearance.withAppOverride("com.krillion.notes") { ov ->
            ov.withPaletteOverride(isDark = true, palette = KrillionPaletteOverride(accentHex = "#38BDF8"))
        }
        assertTrue(appearance.hasCustomizationsFor("com.krillion.notes"))

        // Limpando o último campo deve podar tanto a paleta quanto o appOverride inteiro
        appearance = appearance.withAppOverride("com.krillion.notes") { ov ->
            ov.withPaletteOverride(isDark = true, palette = ov.dark?.copy(accentHex = null))
        }
        assertFalse(appearance.hasCustomizationsFor("com.krillion.notes"))
        assertTrue(appearance.appOverrides.isEmpty())

        appearance = appearance
            .withAppOverride("com.krillion.calculator") { it.copy(cardCornerRadiusDp = 16) }
            .copy(appTabOrders = mapOf("com.krillion.calculator" to listOf(1, 0, 2, 3)))
        assertTrue(appearance.hasCustomizationsFor("com.krillion.calculator"))

        appearance = appearance.clearAppCustomizations("com.krillion.calculator")
        assertFalse(appearance.hasCustomizationsFor("com.krillion.calculator"))
        assertFalse("com.krillion.calculator" in appearance.appTabOrders)
        assertFalse("com.krillion.calculator" in appearance.appOverrides)
    }
}
