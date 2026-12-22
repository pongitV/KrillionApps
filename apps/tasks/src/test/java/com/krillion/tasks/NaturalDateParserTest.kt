package com.krillion.tasks

import com.krillion.tasks.model.NaturalDateParser
import com.krillion.tasks.model.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class NaturalDateParserTest {
    @Test
    fun parsesRelativeAndWeekdayDatesInEnAndPt() {
        // 2026-12-21 is Monday
        val monday = LocalDate.of(2026, 12, 21).toEpochDay()
        assertEquals(monday, NaturalDateParser.parseDueEpochDay("hoje", monday))
        assertEquals(monday, NaturalDateParser.parseDueEpochDay("today", monday))
        assertEquals(monday + 1L, NaturalDateParser.parseDueEpochDay("amanhã", monday))
        assertEquals(monday + 1L, NaturalDateParser.parseDueEpochDay("tomorrow", monday))
        assertEquals(monday + 5L, NaturalDateParser.parseDueEpochDay("em 5 dias", monday))
        assertEquals(monday + 3L, NaturalDateParser.parseDueEpochDay("in 3 days", monday))
        assertEquals(monday + 4L, NaturalDateParser.parseDueEpochDay("próxima sexta", monday))
        assertEquals(monday + 7L, NaturalDateParser.parseDueEpochDay("next monday", monday))
        assertEquals(LocalDate.of(2027, 1, 10).toEpochDay(), NaturalDateParser.parseDueEpochDay("2027-01-10", monday))
        assertNull(NaturalDateParser.parseDueEpochDay("invalid date", monday))
    }

    @Test
    fun computesPomodoroStatsFromTasks() {
        val tasks = listOf(
            TaskItem(title = "Study", focusedMinutes = 50),
            TaskItem(title = "Code", focusedMinutes = 75),
            TaskItem(title = "Inbox", focusedMinutes = 0),
        )
        val stats = NaturalDateParser.computePomodoroStats(tasks)
        assertEquals(125, stats.totalMinutes)
        assertEquals(2, stats.focusedTaskCount)
        assertEquals("Code", stats.topTaskTitle)
    }
}
