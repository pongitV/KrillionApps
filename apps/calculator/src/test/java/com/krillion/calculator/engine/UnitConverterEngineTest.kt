package com.krillion.calculator.engine

import com.krillion.calculator.data.CalculatorToolsCodec
import com.krillion.calculator.data.CalculatorToolsDatabase
import com.krillion.calculator.data.CustomFormulaItem
import com.krillion.core.common.KrillionFilterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitConverterEngineTest {
    @Test
    fun convertsUnitsAcrossDomainsAccurately() {
        assertEquals(2500.0, UnitConverterEngine.convert(UnitCategory.LENGTH, 2.5, "km", "m"), 1e-6)
        assertEquals(212.0, UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 100.0, "c", "f"), 1e-6)
        assertEquals(273.15, UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 32.0, "f", "k"), 1e-6)
        assertEquals(2048.0, UnitConverterEngine.convert(UnitCategory.DATA, 2.0, "gb", "mb"), 1e-6)
    }

    @Test
    fun computesProgrammerBasesAndTimeDeltas() {
        val val255 = ProgrammerBaseEngine.parseLong("FF", NumberBase.HEX)
        assertEquals(255L, val255)
        val formats = ProgrammerBaseEngine.formatAllBases(255L)
        assertEquals("11111111", formats[NumberBase.BIN])
        assertEquals("377", formats[NumberBase.OCT])
        assertEquals(15L, ProgrammerBaseEngine.applyBitwise(255L, 15L, BitwiseOp.AND))

        assertEquals(30L, TimeDeltaEngine.daysBetween("2026-11-01", "2026-12-01"))
        assertEquals("2026-12-11", TimeDeltaEngine.addDays("2026-12-01", 10L))
        assertEquals(7 to 30, TimeDeltaEngine.scaleDuration(2, 30, 3.0))
    }

    @Test
    fun roundTripsCalculatorToolsDatabase() {
        val db = CalculatorToolsDatabase(
            filters = listOf(KrillionFilterItem(id = "f1", label = "Work", rule = "ohm")),
            formulas = listOf(CustomFormulaItem(id = "c1", name = "Square", expression = "5^2", filterId = "f1")),
        )
        val decoded = CalculatorToolsCodec.decode(CalculatorToolsCodec.encode(db))
        assertEquals(1, decoded.filters.size)
        assertEquals("Work", decoded.filters.first().label)
        assertTrue(decoded.formulas.any { it.name == "Square" })
    }
}
