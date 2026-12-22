package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionCoreExtensionsTest {
    @Test
    fun filterMutationsAndJsonRoundTripWorkCleanly() {
        var list = listOf(
            KrillionFilterItem(id = "a", label = "Work", rule = "#work"),
            KrillionFilterItem(id = "b", label = "Personal", rule = "personal"),
        )
        list = KrillionFilterMutations.addFilter(list, "Urgent", "priority:HIGH", id = "c")
        list = KrillionFilterMutations.addFilter(list, "work", "dup") // case-insensitive dup ignored
        assertEquals(3, list.size)

        list = KrillionFilterMutations.updateFilter(list, "b", "Home", "home,family")
        assertEquals("Home", list[1].label)
        assertEquals("home,family", list[1].rule)

        list = KrillionFilterMutations.moveFilter(list, "c", -1)
        assertEquals("c", list[1].id)

        list = KrillionFilterMutations.deleteFilter(list, "a")
        assertEquals(listOf("c", "b"), list.map { it.id })

        val json = buildString {
            append("{\"filters\":")
            KrillionFilterJson.appendFilterList(this, list)
            append('}')
        }
        val parsed = KrillionFilterJson.parseFilterList(KrillionJson.parseObject(json)?.get("filters"))
        assertEquals(list, parsed)
    }

    @Test
    fun qrEncoderBuildsValidFinderAndTimingPatterns() {
        val qrUrl = KrillionQrEncoder.encode("http://192.168.1.10:53317")
        assertTrue(qrUrl.size >= 25)
        assertEquals(qrUrl.size * qrUrl.size, qrUrl.modules.size)
        // Top-left finder corners and outer ring
        assertTrue(qrUrl.get(0, 0))
        assertFalse(qrUrl.get(1, 1))
        assertTrue(qrUrl.get(3, 3))
        // Top-right and bottom-left finder corners
        assertTrue(qrUrl.get(qrUrl.size - 7, 0))
        assertTrue(qrUrl.get(0, qrUrl.size - 7))
        // Timing strip
        assertTrue(qrUrl.get(8, 6))
        assertFalse(qrUrl.get(9, 6))

        val qrVcard = KrillionQrEncoder.encode("BEGIN:VCARD\nVERSION:3.0\nFN:Ada Lovelace\nTEL:+5511999990000\nEND:VCARD")
        assertTrue(qrVcard.size >= 29)
    }
}
