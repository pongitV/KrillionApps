package com.krillion.manager

import com.krillion.manager.data.UpdateScheduler
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateSchedulerTest {
    @Test
    fun computesPeriodicIntervalInMillisWithMinimumFloor() {
        assertEquals(24L * 60L * 60L * 1000L, UpdateScheduler.computeIntervalMillis(24))
        assertEquals(1L * 60L * 60L * 1000L, UpdateScheduler.computeIntervalMillis(0))
        assertEquals(1L * 60L * 60L * 1000L, UpdateScheduler.computeIntervalMillis(-5))
    }
}
