package com.krillion.automations

import com.krillion.core.common.Entry
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    val now = LocalDateTime.parse("2026-12-28T08:00:22")
    val rule = Entry("rule", "a", listOf("Battery", "6", "20", "2", "3", "", "1", "1"))
    @Test fun crossingOnce() {
        assertTrue(rule.matches(BATTERY, now, 21, 20, ""))
        assertFalse(rule.matches(BATTERY, now, 20, 19, ""))
        assertFalse(rule.matches(BATTERY, now, -1, 19, ""))
    }
    @Test fun daysAndConditions() {
        val d = Device(false, false, true, 20)
        assertTrue(rule.allowed(d, now))
        assertFalse(rule.allowed(d, now.plusDays(1)))
        assertFalse(rule.allowed(d.copy(charging = true), now))
    }
    @Test fun rejectInvalidInput() {
        assertFalse(validValue(CLOCK, "28:00", true))
        assertTrue(validValue(CLOCK, "08:00", true))
        assertFalse(validValue(2, "101", false))
        assertFalse(validValue(APP, "invalid value", true))
    }
}
