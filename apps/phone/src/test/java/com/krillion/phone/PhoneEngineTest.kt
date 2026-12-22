package com.krillion.phone

import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.CallBlockRule
import com.krillion.phone.model.CallBlockerEngine
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry
import com.krillion.phone.model.PhoneDatabase
import com.krillion.phone.model.PhoneFilterEngine
import com.krillion.phone.model.PhoneJsonCodec
import com.krillion.phone.model.SpeedDialSlot
import com.krillion.phone.model.T9DialerEngine
import com.krillion.phone.model.defaultPhoneFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneEngineTest {
    @Test
    fun matchesT9ContactsWithDiacriticsAndDigits() {
        val contacts = listOf(
            DialContactEntry("João Silva", "+5511999991111"),
            DialContactEntry("Maria Costa", "+5511888882222"),
        )
        assertEquals("5626", T9DialerEngine.toT9Digits("João"))
        val byName = T9DialerEngine.matchContacts("5626", contacts)
        assertEquals(1, byName.size)
        assertEquals("João Silva", byName.first().name)

        val byDigits = T9DialerEngine.matchContacts("88888", contacts)
        assertEquals("Maria Costa", byDigits.first().name)
    }

    @Test
    fun evaluatesWildcardRegexUnknownBlockersFiltersAndJson() {
        val rules = listOf(
            CallBlockRule("1", "+27*", BlockRuleKind.WILDCARD, "South Africa"),
            CallBlockRule("2", "^0800\\d{4,}$", BlockRuleKind.REGEX, "Telemarketing"),
        )
        assertEquals("South Africa", CallBlockerEngine.findMatchingRule("+27115551234", rules, false)?.label)
        assertEquals("Telemarketing", CallBlockerEngine.findMatchingRule("0800123456", rules, false)?.label)
        assertNotNull(CallBlockerEngine.findMatchingRule("Unknown", rules, blockUnknownNumbers = true))
        assertNull(CallBlockerEngine.findMatchingRule("+5511912345678", rules, false))

        val log = CallLogEntry("1", "0800123456", "", CallDirection.MISSED, 1000L, 420L)
        val filters = defaultPhoneFilters()
        assertTrue(PhoneFilterEngine.matches(log, isBlocked = true, filters.first { it.id == "missed" }))
        assertTrue(PhoneFilterEngine.matches(log, isBlocked = true, filters.first { it.id == "blocked" }))
        assertTrue(PhoneFilterEngine.matches(log, isBlocked = true, filters.first { it.id == "long" }))
        assertTrue(PhoneFilterEngine.matches(log, isBlocked = true, filters.first { it.id == "unknown" }))

        val db = PhoneDatabase(blockRules = rules, blockUnknownNumbers = true, speedDials = listOf(SpeedDialSlot(1, "Voicemail", "*86")))
        val decoded = PhoneJsonCodec.decode(PhoneJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(2, decoded?.blockRules?.size)
        assertEquals("*86", decoded?.speedDials?.first()?.number)
    }
}
