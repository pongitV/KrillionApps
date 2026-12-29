package com.krillion.launcher

import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.model.LauncherJsonCodec
import com.krillion.launcher.model.LauncherWidgetFeedPageConfig
import com.krillion.launcher.model.WidgetFeedBgMode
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
    fun shrimpSeaWaterLevelTracksScrollAndClamps() {
        assertEquals(0.68f, ShrimpSeaMath.computeWaterSurfaceFraction(0f), 0.001f)
        assertEquals(0.41f, ShrimpSeaMath.computeWaterSurfaceFraction(0.5f), 0.001f)
        assertEquals(0.14f, ShrimpSeaMath.computeWaterSurfaceFraction(1f), 0.001f)
        assertEquals(0.68f, ShrimpSeaMath.computeWaterSurfaceFraction(-0.5f), 0.001f)
        assertEquals(0.14f, ShrimpSeaMath.computeWaterSurfaceFraction(1.5f), 0.001f)
    }
}
