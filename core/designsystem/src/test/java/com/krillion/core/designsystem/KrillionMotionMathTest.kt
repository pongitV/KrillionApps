package com.krillion.core.designsystem

import com.krillion.core.designsystem.components.KrillionMotionMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionMotionMathTest {
    @Test
    fun toggleKnobStretchReturnsToRoundAtEndpoints() {
        assertEquals(1f, KrillionMotionMath.toggleKnobStretchFactor(0f), 1e-5f)
        assertEquals(1f, KrillionMotionMath.toggleKnobStretchFactor(1f), 1e-5f)
        assertEquals(1.42f, KrillionMotionMath.toggleKnobStretchFactor(0.5f), 1e-4f)

        assertEquals(1f, KrillionMotionMath.toggleKnobHeightFactor(0f), 1e-5f)
        assertEquals(1f, KrillionMotionMath.toggleKnobHeightFactor(1f), 1e-5f)
        assertEquals(0.86f, KrillionMotionMath.toggleKnobHeightFactor(0.5f), 1e-4f)
    }

    @Test
    fun magneticDisplacementIsSymmetricAndBounded() {
        assertEquals(0f, KrillionMotionMath.magneticDisplacement(0f, 10f), 1e-5f)
        val pos = KrillionMotionMath.magneticDisplacement(500f, 10f)
        val neg = KrillionMotionMath.magneticDisplacement(-500f, 10f)
        assertTrue(pos in 0f..10f)
        assertEquals(-pos, neg, 1e-5f)
        assertEquals(0f, KrillionMotionMath.magneticDisplacement(40f, 0f), 1e-5f)
    }

    @Test
    fun velocityTiltStaysWithinMaxDegrees() {
        assertEquals(0f, KrillionMotionMath.velocityTiltDegrees(0f, 3.5f), 1e-5f)
        assertEquals(3.5f, KrillionMotionMath.velocityTiltDegrees(10_000f, 3.5f), 1e-5f)
        assertEquals(-3.5f, KrillionMotionMath.velocityTiltDegrees(-10_000f, 3.5f), 1e-5f)
        assertTrue(KrillionMotionMath.velocityTiltDegrees(900f, 3.0f) in 1.4f..1.6f)
    }

    @Test
    fun liquidHeartScaleAndBurstAreContinuousAtBoundaries() {
        assertEquals(1f, KrillionMotionMath.liquidHeartScale(0f), 1e-5f)
        assertEquals(1f, KrillionMotionMath.liquidHeartScale(1f), 1e-5f)
        assertTrue(KrillionMotionMath.liquidHeartScale(0.22f) < 0.82f)
        assertTrue(KrillionMotionMath.liquidHeartScale(0.55f) > 1.24f)

        assertEquals(0f, KrillionMotionMath.liquidBurstAlpha(0f), 1e-5f)
        assertEquals(0f, KrillionMotionMath.liquidBurstAlpha(1f), 1e-5f)
        assertEquals(1f, KrillionMotionMath.liquidBurstAlpha(0.5f), 1e-4f)

        assertEquals(0f, KrillionMotionMath.liquidBurstRadiusFraction(0f), 1e-5f)
        assertEquals(1f, KrillionMotionMath.liquidBurstRadiusFraction(1f), 1e-5f)
    }

    @Test
    fun swipeIconScaleGrowsSmoothlyAndClamps() {
        assertEquals(0.72f, KrillionMotionMath.swipeIconScale(0f), 1e-4f)
        assertTrue(KrillionMotionMath.swipeIconScale(0.5f) > 0.95f)
        assertTrue(KrillionMotionMath.swipeIconScale(1f) <= 1.16f)
        assertEquals(KrillionMotionMath.swipeIconScale(1f), KrillionMotionMath.swipeIconScale(2.5f), 1e-4f)
    }
}
