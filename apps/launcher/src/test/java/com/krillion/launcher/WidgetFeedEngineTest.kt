package com.krillion.launcher

import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherJsonCodec
import com.krillion.launcher.model.LauncherWidgetFeedPageConfig
import com.krillion.launcher.model.WidgetFeedBgMode
import com.krillion.launcher.ui.ShrimpAccessory
import com.krillion.launcher.ui.ShrimpSeaMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetFeedEngineTest {
    @Test
    fun jsonCodecRoundTripsWidgetFeedPagesAndTallWidgetBounds() {
        val db = LauncherDatabase(
            pageCount = 4,
            freeformPlacements = listOf(
                LauncherHomePlacement(
                    id = "widget_42",
                    kind = HomeItemKind.WIDGET,
                    page = 1,
                    appWidgetId = 42,
                    xFraction = 0.05f,
                    yFraction = 1.65f,
                    widthFraction = 0.90f,
                    heightFraction = 0.35f,
                    freePosition = true,
                ),
            ),
            widgetFeedPages = mapOf(
                0 to LauncherWidgetFeedPageConfig(enabled = false, bgMode = WidgetFeedBgMode.TRANSPARENT),
                1 to LauncherWidgetFeedPageConfig(
                    enabled = true,
                    bgMode = WidgetFeedBgMode.SHRIMP_SEA,
                    customBgColorHex = "#123456",
                    canvasHeightMultiplier = 3.5f,
                ),
                2 to LauncherWidgetFeedPageConfig(
                    enabled = true,
                    bgMode = WidgetFeedBgMode.CUSTOM_COLOR,
                    customBgColorHex = "#1A2B3C",
                    canvasHeightMultiplier = 2.0f,
                ),
            ),
        )

        val encoded = LauncherJsonCodec.encode(db)
        val decoded = LauncherJsonCodec.decode(encoded)
        assertNotNull(decoded)
        decoded!!

        assertEquals(3, decoded.widgetFeedPages.size)
        assertFalse(decoded.widgetFeedPages[0]!!.enabled)
        assertEquals(WidgetFeedBgMode.TRANSPARENT, decoded.widgetFeedPages[0]!!.bgMode)
        assertTrue(decoded.widgetFeedPages[1]!!.enabled)
        assertEquals(WidgetFeedBgMode.SHRIMP_SEA, decoded.widgetFeedPages[1]!!.bgMode)
        assertEquals(3.5f, decoded.widgetFeedPages[1]!!.canvasHeightMultiplier, 0.001f)
        assertEquals("#1A2B3C", decoded.widgetFeedPages[2]!!.customBgColorHex)
        assertEquals(WidgetFeedBgMode.CUSTOM_COLOR, decoded.widgetFeedPages[2]!!.bgMode)

        val widget = decoded.freeformPlacements.single { it.id == "widget_42" }
        assertEquals(1.65f, widget.yFraction, 0.001f)
        assertEquals(0.35f, widget.heightFraction, 0.001f)
    }

    @Test
    fun swapAndRemoveWidgetFeedPagesRemapIndicesCleanly() {
        val initial = mapOf(
            0 to LauncherWidgetFeedPageConfig(enabled = true, bgMode = WidgetFeedBgMode.SHRIMP_SEA),
            2 to LauncherWidgetFeedPageConfig(enabled = true, bgMode = WidgetFeedBgMode.CUSTOM_COLOR, customBgColorHex = "#ABCDEF"),
        )

        val swapped = LauncherCategoryEngine.swapWidgetFeedPages(initial, 0, 2, pageCount = 4)
        assertEquals(WidgetFeedBgMode.CUSTOM_COLOR, swapped[0]?.bgMode)
        assertEquals(WidgetFeedBgMode.SHRIMP_SEA, swapped[2]?.bgMode)

        val removed = LauncherCategoryEngine.removeWidgetFeedPage(initial, pageToRemove = 1, pageCount = 4)
        assertEquals(WidgetFeedBgMode.SHRIMP_SEA, removed[0]?.bgMode)
        assertEquals(WidgetFeedBgMode.CUSTOM_COLOR, removed[1]?.bgMode)
        assertNull(removed[2])
    }

    @Test
    fun shrimpSeaDiveMathHandlesEndlessDepthAndAccessories() {
        assertEquals(640f, ShrimpSeaMath.computeSurfaceScreenY(1000f, 0f), 0.01f)
        assertEquals(140f, ShrimpSeaMath.computeSurfaceScreenY(1000f, 500f), 0.01f)
        assertEquals(-1360f, ShrimpSeaMath.computeSurfaceScreenY(1000f, 2000f), 0.01f)

        val tint0 = ShrimpSeaMath.computeDepthTintFactor(0f, 1000f)
        val tintMid = ShrimpSeaMath.computeDepthTintFactor(2500f, 1000f)
        val tintDeep = ShrimpSeaMath.computeDepthTintFactor(20000f, 1000f)
        assertEquals(0f, tint0, 0.001f)
        assertTrue(tintMid > tint0 && tintDeep > tintMid && tintDeep < 1f)

        val shallowBands = ShrimpSeaMath.computeVisibleBandRange(
            cameraY = 0f,
            viewportHeightPx = 1000f,
            surfaceWorldY = 640f,
            bandHeightPx = 240f,
        )
        assertTrue(!shallowBands.isEmpty() && shallowBands.first == 0)

        val deepBands = ShrimpSeaMath.computeVisibleBandRange(
            cameraY = 50000f,
            viewportHeightPx = 1000f,
            surfaceWorldY = 640f,
            bandHeightPx = 240f,
        )
        assertTrue(!deepBands.isEmpty() && deepBands.count() <= 10 && deepBands.first > 100)

        // Determinístico e inclui todas as variações divertidas ao longo das bandas
        val found = mutableSetOf<ShrimpAccessory>()
        for (band in 0..80) {
            for (slot in 0..21) {
                val acc = ShrimpSeaMath.accessoryFor(band, slot)
                assertEquals(acc, ShrimpSeaMath.accessoryFor(band, slot))
                found.add(acc)
            }
        }
        assertTrue(ShrimpAccessory.NONE in found)
        assertTrue(ShrimpAccessory.TOP_HAT in found)
        assertTrue(ShrimpAccessory.SUN_HAT in found)
        assertTrue(ShrimpAccessory.LOLLIPOP in found)
        assertTrue(ShrimpAccessory.HAT_AND_LOLLIPOP in found)
    }

    @Test
    fun snapWidgetToCenterSnapsWithinThresholdAndRoundTripsSetting() {
        val (snappedX, didSnap) = LauncherCategoryEngine.snapWidgetToCenter(xFraction = 0.11f, widthFraction = 0.80f)
        assertTrue(didSnap)
        assertEquals(0.10f, snappedX, 0.001f)

        val (freeX, didSnapFree) = LauncherCategoryEngine.snapWidgetToCenter(xFraction = 0.02f, widthFraction = 0.60f)
        assertFalse(didSnapFree)
        assertEquals(0.02f, freeX, 0.001f)

        val encoded = LauncherJsonCodec.encode(LauncherDatabase(snapWidgetsToCenter = false))
        val decoded = LauncherJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertFalse(decoded!!.snapWidgetsToCenter)
    }
}
