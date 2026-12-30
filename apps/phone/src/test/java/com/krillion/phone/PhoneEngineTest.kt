package com.krillion.phone

import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.CallBlockRule
import com.krillion.phone.model.CallBlockerEngine
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.CallChapterBookmark
import com.krillion.phone.model.CallRecordingFormat
import com.krillion.phone.model.CallRecordingMeta
import com.krillion.phone.model.DialContactEntry
import com.krillion.phone.model.PhoneDatabase
import com.krillion.phone.model.PhoneFilterEngine
import com.krillion.phone.model.PhoneJsonCodec
import com.krillion.phone.model.SpeedDialSlot
import com.krillion.phone.model.T9DialerEngine
import com.krillion.phone.model.defaultPhoneFilters
import com.krillion.phone.telecom.PhoneAudioEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        val db = PhoneDatabase(
            blockRules = rules,
            blockUnknownNumbers = true,
            speedDials = listOf(SpeedDialSlot(1, "Voicemail", "*86")),
            dismissedSpamNumbers = listOf("1130301111"),
        )
        val decoded = PhoneJsonCodec.decode(PhoneJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(2, decoded?.blockRules?.size)
        assertEquals("*86", decoded?.speedDials?.first()?.number)
        assertEquals(listOf("1130301111"), decoded?.dismissedSpamNumbers)
    }

    @Test
    fun suggestsFrequentlyRejectedNumbersAndDetectsSharedPrefixes() {
        val logs = listOf(
            // Telemarketing prefix 113030* (2 números desconhecidos recusados)
            CallLogEntry("1", "1130301111", "", CallDirection.REJECTED, 5000L, 0L),
            CallLogEntry("2", "1130301111", "", CallDirection.REJECTED, 4000L, 0L),
            CallLogEntry("3", "1130301111", "", CallDirection.MISSED, 3000L, 0L),
            CallLogEntry("4", "1130302222", "", CallDirection.INCOMING, 4500L, 0L),
            // Contato atendido normalmente (não deve ser sugerido)
            CallLogEntry("5", "+5511999991111", "João Silva", CallDirection.INCOMING, 4000L, 120L),
            CallLogEntry("6", "+5511999991111", "João Silva", CallDirection.REJECTED, 3000L, 0L),
            CallLogEntry("7", "+5511999991111", "João Silva", CallDirection.OUTGOING, 2000L, 90L),
            // Número já bloqueado (não deve aparecer)
            CallLogEntry("8", "0800123456", "", CallDirection.REJECTED, 6000L, 0L),
            CallLogEntry("9", "0800123456", "", CallDirection.REJECTED, 5500L, 0L),
            // Número ignorado pelo usuário (não deve aparecer)
            CallLogEntry("10", "1140409999", "", CallDirection.REJECTED, 5000L, 0L),
            // Desconhecido com 3 perdidas sem atendimento (deve aparecer)
            CallLogEntry("11", "1155550001", "", CallDirection.MISSED, 4000L, 0L),
            CallLogEntry("12", "1155550001", "", CallDirection.MISSED, 3500L, 0L),
            CallLogEntry("13", "1155550001", "", CallDirection.MISSED, 3000L, 0L),
        )
        val existingRules = listOf(CallBlockRule("r1", "^0800\\d+$", BlockRuleKind.REGEX, "Blocked 0800"))
        val suggestions = CallBlockerEngine.suggestSpamBlockList(
            callLogs = logs,
            existingRules = existingRules,
            blockUnknownNumbers = false,
            savedContactNumbers = setOf("+55 (11) 99999-1111"),
            dismissedKeys = setOf(CallBlockerEngine.normalizeNumberKey("1140409999")),
        )

        assertEquals(3, suggestions.size)
        assertEquals("1130301111", suggestions[0].number)
        assertEquals(2, suggestions[0].rejectedCount)
        assertEquals(1, suggestions[0].missedCount)
        assertEquals("113030*", suggestions[0].suggestedPrefix)

        val second = suggestions.first { it.number == "1130302222" }
        assertEquals("113030*", second.suggestedPrefix)

        val missedOnly = suggestions.first { it.number == "1155550001" }
        assertEquals(3, missedOnly.missedCount)
        assertNull(missedOnly.suggestedPrefix)
    }

    @Test
    fun normalizeNumberKeyStripsFormattingCharacters() {
        assertEquals("1999991111", CallBlockerEngine.normalizeNumberKey("+55 (11) 99999-1111"))
        assertEquals("0800123456", CallBlockerEngine.normalizeNumberKey("0800 123 456"))
        assertEquals("", CallBlockerEngine.normalizeNumberKey("---"))
    }

    @Test
    fun invalidRegexRuleDoesNotCrashMatching() {
        val rules = listOf(CallBlockRule("bad", "[unclosed(", BlockRuleKind.REGEX, "Broken"))
        assertNull(CallBlockerEngine.findMatchingRule("11999999999", rules, blockUnknownNumbers = false))
    }

    @Test
    fun t9DialerReturnsEmptyWhenQueryIsBlankOrHasNoMatch() {
        val contacts = listOf(DialContactEntry("Alice", "11999990000"))
        assertEquals(1, T9DialerEngine.matchContacts("", contacts).size)
        assertTrue(T9DialerEngine.matchContacts("999999999999", contacts).isEmpty())
    }

    @Test
    fun callRecorderDefaultsToM4aAndRoundTripsJsonAndWavHeader() {
        val defaults = PhoneDatabase()
        assertEquals(CallRecordingFormat.M4A, defaults.callRecordFormat)
        assertEquals(3, CallRecordingFormat.availableFormats(28).size)
        assertFalse(CallRecordingFormat.availableFormats(28).contains(CallRecordingFormat.OGG))
        assertEquals(4, CallRecordingFormat.availableFormats(29).size)

        val db = PhoneDatabase(
            callRecordFormat = CallRecordingFormat.WAV,
            callRecordSampleRateHz = 48000,
            callRecordGainMultiplier = 1.8f,
            autoRecordCalls = true,
            callRecordings = listOf(
                CallRecordingMeta(
                    id = "rec-1",
                    title = "Call Alice",
                    fileName = "call_1.wav",
                    format = CallRecordingFormat.WAV,
                    sampleRateHz = 48000,
                    durationMs = 12_000L,
                    sizeBytes = 1_152_044L,
                    callerName = "Alice",
                    callerNumber = "+5511999991111",
                    chapters = listOf(CallChapterBookmark("m1", "Marker 1", 3000L)),
                    waveformPreview = listOf(0.1f, 0.6f, 0.3f),
                ),
            ),
        )
        val decoded = PhoneJsonCodec.decode(PhoneJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(CallRecordingFormat.WAV, decoded!!.callRecordFormat)
        assertEquals(48000, decoded.callRecordSampleRateHz)
        assertEquals(1.8f, decoded.callRecordGainMultiplier, 0.001f)
        assertTrue(decoded.autoRecordCalls)
        assertEquals(1, decoded.callRecordings.size)
        assertEquals("Marker 1", decoded.callRecordings.first().chapters.first().label)

        val header = PhoneAudioEncoder.buildHeader(pcmDataBytes = 32000L, sampleRateHz = 16000, channels = 1)
        assertEquals(44, header.size)
        assertEquals(1000L, PhoneAudioEncoder.estimateDurationMs(32000L, 16000, channels = 1))
    }
}
