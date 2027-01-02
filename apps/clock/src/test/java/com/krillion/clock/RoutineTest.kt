package com.krillion.clock
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineTest {
    @Test fun wrapsAtMondayOnlyForPreviousNight() {
        assertEquals(setOf(7,1), bedDays(setOf(1,2),true))
        assertEquals(setOf(1,2), bedDays(setOf(1,2),false))
    }
}
