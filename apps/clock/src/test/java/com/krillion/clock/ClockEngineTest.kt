package com.krillion.clock

import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockEngine
import com.krillion.clock.model.ClockJsonCodec
import com.krillion.clock.model.StopwatchLap
import com.krillion.clock.model.WorldClockEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ClockEngineTest {
    @Test
    fun computesNextAlarmForOneShotAndRecurringDays() {
        val now = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, ZoneId.of("UTC")) // Quinta (dia 4)
        val laterToday = AlarmItem(hour = 16, minute = 30)
        val earlierToday = AlarmItem(hour = 8, minute = 0)
        val mondayOnly = AlarmItem(hour = 7, minute = 0, repeatDays = setOf(1)) // Segunda

        val nextLater = ClockEngine.computeNextAlarmTrigger(laterToday, now)
        assertEquals(3, nextLater!!.dayOfMonth)

        val nextTomorrow = ClockEngine.computeNextAlarmTrigger(earlierToday, now)
        assertEquals(4, nextTomorrow!!.dayOfMonth)

        val nextMonday = ClockEngine.computeNextAlarmTrigger(mondayOnly, now)
        assertEquals(7, nextMonday!!.dayOfMonth)

        assertNull(ClockEngine.computeNextAlarmTrigger(laterToday.copy(enabled = false), now))
    }

    @Test
    fun formatsCountdownTimerAndStopwatchDurations() {
        val start = ZonedDateTime.of(2026, 12, 3, 10, 0, 0, 0, ZoneId.of("UTC"))
        val target = start.plusHours(2).plusMinutes(15)
        assertEquals("2h 15m", ClockEngine.formatCountdownToAlarm(start, target))
        assertEquals("05:00", ClockEngine.formatTimerMillis(300_000L))
        assertEquals("01:02:03", ClockEngine.formatTimerMillis(3_723_000L))
        assertEquals("01:05.23", ClockEngine.formatStopwatchMillis(65_230L))
    }

    @Test
    fun detectsFastestAndSlowestLapAndExportsMarkdown() {
        val laps = listOf(
            StopwatchLap(index = 3, lapMillis = 12_500L, totalMillis = 45_000L),
            StopwatchLap(index = 2, lapMillis = 20_000L, totalMillis = 32_500L),
            StopwatchLap(index = 1, lapMillis = 12_500L, totalMillis = 12_500L),
        )
        val (fastest, slowest) = ClockEngine.findFastestAndSlowestLapIndices(laps)
        assertEquals(3, fastest)
        assertEquals(2, slowest)

        val md = ClockEngine.exportLapsToMarkdown(45_000L, laps)
        assertTrue(md.contains("# Stopwatch Laps"))
        assertTrue(md.contains("#2: +00:20.00"))
    }

    @Test
    fun roundTripsDatabaseThroughClockJsonCodec() {
        val db = ClockDatabase(
            use24HourFormat = false,
            alarms = listOf(
                AlarmItem(id = "a1", hour = 6, minute = 45, label = "Wake up", repeatDays = setOf(1, 3, 5)),
            ),
            worldClocks = listOf(
                WorldClockEntry(id = "w1", zoneId = "America/Sao_Paulo", cityLabel = "Sao Paulo"),
            ),
        )
        val encoded = ClockJsonCodec.encode(db)
        val decoded = ClockJsonCodec.decode(encoded)
        assertEquals(false, decoded.use24HourFormat)
        assertEquals(1, decoded.alarms.size)
        assertEquals(setOf(1, 3, 5), decoded.alarms.first().repeatDays)
        assertEquals("America/Sao_Paulo", decoded.worldClocks.first().zoneId)
        assertTrue(decoded.alarmGroups.isNotEmpty())
        assertTrue(decoded.intervalPresets.isNotEmpty())
        assertNotNull(ClockEngine.formatWorldClockSummary("America/Sao_Paulo"))
        assertTrue(ClockEngine.formatWorldClockSummary("UTC", use24HourFormat = false).first.contains("M"))

        val (expr, ans) = ClockEngine.generateMathChallenge(12345L)
        assertTrue(expr.contains("x") && expr.contains("+"))
        assertTrue(ans > 0)

        val cycles = ClockEngine.calculateSleepCycles(7, 0)
        assertEquals(3, cycles.size)
        assertEquals(Triple(6, 21, 45), cycles[0])
    }

    @Test
    fun exportsStopwatchLapsToCsvInChronologicalOrder() {
        val laps = listOf(
            StopwatchLap(index = 2, lapMillis = 1500L, totalMillis = 3500L),
            StopwatchLap(index = 1, lapMillis = 2000L, totalMillis = 2000L),
        )
        val csv = ClockEngine.exportLapsToCsv(totalMillis = 3500L, laps = laps)
        val lines = csv.trim().lines()
        assertEquals("lap,split_ms,split_formatted,total_ms,total_formatted", lines[0])
        assertTrue(lines[1].startsWith("1,2000,"))
        assertTrue(lines[2].startsWith("2,1500,"))
    }

    @Test
    fun parsesMeetingTimeFormatsAndRejectsInvalidValues() {
        assertEquals(9 * 60 + 30, ClockEngine.parseMeetingTimeMinutes("09:30"))
        assertEquals(9 * 60 + 30, ClockEngine.parseMeetingTimeMinutes("9:30"))
        assertEquals(14 * 60 + 5, ClockEngine.parseMeetingTimeMinutes("14:05"))
        assertEquals(14 * 60 + 30, ClockEngine.parseMeetingTimeMinutes("1430"))
        assertEquals(23 * 60 + 59, ClockEngine.parseMeetingTimeMinutes("23:59"))
        assertNull(ClockEngine.parseMeetingTimeMinutes("25:00"))
        assertNull(ClockEngine.parseMeetingTimeMinutes("12:60"))
        assertNull(ClockEngine.parseMeetingTimeMinutes("abc"))
        assertNull(ClockEngine.parseMeetingTimeMinutes(""))
    }
}
