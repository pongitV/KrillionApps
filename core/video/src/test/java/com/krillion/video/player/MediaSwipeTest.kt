package com.krillion.video.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaSwipeTest {
    @Test fun shortOrReversedDragsDoNotChangeMedia() {
        for (distance in listOf(-47f, 0f, 47f)) {
            assertNull(mediaSwipeStep(distance, 48f, rtl = false))
        }
    }

    @Test fun horizontalSwipeMovesOneItemInReadingOrder() {
        assertEquals(1, mediaSwipeStep(-48f, 48f, rtl = false))
        assertEquals(-1, mediaSwipeStep(900f, 48f, rtl = false))
        assertEquals(-1, mediaSwipeStep(-48f, 48f, rtl = true))
        assertEquals(1, mediaSwipeStep(900f, 48f, rtl = true))
    }
}
