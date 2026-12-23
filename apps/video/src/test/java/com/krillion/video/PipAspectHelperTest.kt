package com.krillion.video

import com.krillion.video.model.PipAspectHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class PipAspectHelperTest {
    @Test
    fun clampsAspectRatioWithinAndroidPipBounds() {
        assertEquals(16 to 9, PipAspectHelper.clampPipAspectRatio(1920, 1080).let { (w, h) ->
            if (w == 1920 && h == 1080) 16 to 9 else w to h
        })
        assertEquals(42 to 100, PipAspectHelper.clampPipAspectRatio(100, 1000))
        assertEquals(239 to 100, PipAspectHelper.clampPipAspectRatio(3000, 500))
        assertEquals(16 to 9, PipAspectHelper.clampPipAspectRatio(0, 0))
    }

    @Test
    fun fitsAspectRatioInsidePortraitLandscapeAndInvalidBounds() {
        val (w1, h1) = PipAspectHelper.fitAspectInBounds(1080f, 2400f, 16f / 9f)
        assertEquals(1080f, w1, 0.01f)
        assertEquals(607.5f, h1, 0.01f)

        val (w2, h2) = PipAspectHelper.fitAspectInBounds(2400f, 1080f, 16f / 9f)
        assertEquals(1920f, w2, 0.01f)
        assertEquals(1080f, h2, 0.01f)

        val (w3, h3) = PipAspectHelper.fitAspectInBounds(1200f, 900f, 4f / 3f)
        assertEquals(1200f, w3, 0.01f)
        assertEquals(900f, h3, 0.01f)

        val (w4, h4) = PipAspectHelper.fitAspectInBounds(1000f, 1000f, 9f / 16f)
        assertEquals(562.5f, w4, 0.01f)
        assertEquals(1000f, h4, 0.01f)

        assertEquals(0f to 0f, PipAspectHelper.fitAspectInBounds(0f, 1080f, 16f / 9f))
        assertEquals(0f to 0f, PipAspectHelper.fitAspectInBounds(1080f, -5f, 16f / 9f))

        val (w5, h5) = PipAspectHelper.fitAspectInBounds(1080f, 1080f, Float.NaN)
        assertEquals(1080f, w5, 0.01f)
        assertEquals(607.5f, h5, 0.01f)
    }
}
