package com.krillion.contacts

import com.krillion.contacts.model.BirthdayCalendarBridge
import com.krillion.contacts.model.ContactItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdayCalendarBridgeTest {
    @Test
    fun parsesBirthdayFormatsAndGeneratesYearlyIcs() {
        assertEquals(4 to 15, BirthdayCalendarBridge.parseMonthDay("1995-04-15"))
        assertEquals(12 to 3, BirthdayCalendarBridge.parseMonthDay("12-03"))
        assertNull(BirthdayCalendarBridge.parseMonthDay("invalid"))

        val contacts = listOf(
            ContactItem(id = "c1", displayName = "Ana Silva", birthday = "1992-07-20"),
            ContactItem(id = "c2", displayName = "No Bday", birthday = ""),
        )
        val ics = BirthdayCalendarBridge.buildYearlyBirthdayIcs(contacts, baseYear = 2026)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20260720"))
        assertTrue(ics.contains("RRULE:FREQ=YEARLY"))
        assertTrue(ics.contains("SUMMARY:Ana Silva (Birthday)"))
        assertTrue(!ics.contains("No Bday"))
    }
}
