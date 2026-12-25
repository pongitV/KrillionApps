package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class KrillionImageCacheTest {
    @Test
    fun calculateInSampleSizeHandlesExactMatchAndSmallerImages() {
        assertEquals(1, KrillionImageCache.calculateInSampleSize(400, 300, 400, 300))
        assertEquals(1, KrillionImageCache.calculateInSampleSize(200, 150, 400, 300))
    }

    @Test
    fun calculateInSampleSizeScalesDownByPowersOfTwo() {
        assertEquals(4, KrillionImageCache.calculateInSampleSize(1600, 1200, 400, 300))
        assertEquals(8, KrillionImageCache.calculateInSampleSize(3200, 2400, 400, 300))
        assertEquals(16, KrillionImageCache.calculateInSampleSize(6400, 4800, 400, 300))
    }

    @Test
    fun calculateInSampleSizeHandlesAspectRatios() {
        assertEquals(4, KrillionImageCache.calculateInSampleSize(1080, 2400, 270, 600))
        assertEquals(1, KrillionImageCache.calculateInSampleSize(300, 1200, 200, 200))
        assertEquals(4, KrillionImageCache.calculateInSampleSize(1200, 800, 300, 200))
    }

    @Test
    fun calculateInSampleSizeGuardsNonPositiveInputs() {
        assertEquals(1, KrillionImageCache.calculateInSampleSize(0, 1000, 200, 200))
        assertEquals(1, KrillionImageCache.calculateInSampleSize(1000, -5, 200, 200))
        assertEquals(1, KrillionImageCache.calculateInSampleSize(1000, 1000, 0, 200))
        assertEquals(1, KrillionImageCache.calculateInSampleSize(1000, 1000, 200, -1))
    }
}
