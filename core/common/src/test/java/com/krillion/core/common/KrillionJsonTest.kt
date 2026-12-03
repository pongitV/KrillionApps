package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class KrillionJsonTest {
    @Test
    fun parsesNestedObjectsArraysEscapesAndPrimitives() {
        val raw = buildString {
            append("{\"title\":")
            KrillionJson.appendQuoted(this, "Line 1\n\"Quoted\" \\ End")
            append(",\"count\":42,\"ratio\":3.5,\"active\":true,\"opt\":")
            KrillionJson.appendNullableString(this, null)
            append(",\"tags\":")
            KrillionJson.appendStringList(this, listOf("foss", "offline"))
            append('}')
        }

        val obj = KrillionJson.parseObject(raw)
        assertNotNull(obj)
        assertEquals("Line 1\n\"Quoted\" \\ End", obj!!["title"])
        assertEquals(42L, (obj["count"] as Number).toLong())
        assertEquals(3.5, (obj["ratio"] as Number).toDouble(), 0.001)
        assertEquals(true, obj["active"])
        assertNull(obj["opt"])
        assertEquals(listOf("foss", "offline"), obj["tags"])
        assertNull(KrillionJson.parseObject("   "))
    }
}
