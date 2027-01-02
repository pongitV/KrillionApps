package com.krillion.habits

import com.krillion.core.common.Entry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HabitsTest {
    private val start = LocalDate.of(2026, 12, 28)
    private val habit = Entry("habit", "walk", listOf("Walk", "2", "135"), start)
    @Test fun skipsRestDaysAndDoesNotBreakUnfinishedToday() {
        val counts = mapOf(start to 2, start.plusDays(2) to 3)
        assertEquals(2 to 2, streaks(habit, start.plusDays(4), counts))
        assertEquals(0 to 2, streaks(habit, start.plusDays(5), counts))
    }
    @Test fun recordsAndReversalsStaySeparatedByDate() {
        val rows = listOf(1, 1, -1).map { Entry("count", "walk", listOf(it.toString()), start) }
        assertEquals(1, recordCounts(rows)["walk"]?.get(start))
    }
}
