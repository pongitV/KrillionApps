package com.krillion.gallery

import org.junit.Assert.*
import org.junit.Test

class PhotoDistanceTest {
    @Test fun ranksLocalColoursAndLayout() {
        val a = intArrayOf(0x000000, 0xffffff)
        val close = intArrayOf(0x101010, 0xfefefe)
        assertEquals(0, photoDistance(a, a))
        assertEquals(51, photoDistance(a, close))
        assertTrue(photoDistance(a, close) < photoDistance(a, a.reversedArray()))
    }
}
