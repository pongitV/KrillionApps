package com.krillion.calculator.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class UnitCategory {
    LENGTH,
    MASS,
    TEMPERATURE,
    AREA,
    VOLUME,
    SPEED,
    DATA,
    TIME,
    ENERGY,
    PRESSURE,
}

data class UnitDef(
    val id: String,
    val label: String,
    val symbol: String,
    val toBaseFactor: Double = 1.0,
)

enum class NumberBase(val radix: Int, val label: String) {
    BIN(2, "BIN"),
    OCT(8, "OCT"),
    DEC(10, "DEC"),
    HEX(16, "HEX"),
}

enum class BitwiseOp {
    AND,
    OR,
    XOR,
    SHL,
    SHR,
    NOT,
}

/**
 * Conversor de unidades (estilo Unitto), operações de programador em bases BIN/OCT/DEC/HEX
 * e aritmética de datas e blocos de tempo.
 */
object UnitConverterEngine {
    val unitsByCategory: Map<UnitCategory, List<UnitDef>> = mapOf(
        UnitCategory.LENGTH to listOf(
            UnitDef("m", "Meter", "m", 1.0),
            UnitDef("km", "Kilometer", "km", 1000.0),
            UnitDef("cm", "Centimeter", "cm", 0.01),
            UnitDef("mm", "Millimeter", "mm", 0.001),
            UnitDef("mi", "Mile", "mi", 1609.344),
            UnitDef("yd", "Yard", "yd", 0.9144),
            UnitDef("ft", "Foot", "ft", 0.3048),
            UnitDef("in", "Inch", "in", 0.0254),
        ),
        UnitCategory.MASS to listOf(
            UnitDef("kg", "Kilogram", "kg", 1.0),
            UnitDef("g", "Gram", "g", 0.001),
            UnitDef("mg", "Milligram", "mg", 1e-6),
            UnitDef("t", "Metric Ton", "t", 1000.0),
            UnitDef("lb", "Pound", "lb", 0.45359237),
            UnitDef("oz", "Ounce", "oz", 0.028349523125),
        ),
        UnitCategory.TEMPERATURE to listOf(
            UnitDef("c", "Celsius", "°C"),
            UnitDef("f", "Fahrenheit", "°F"),
            UnitDef("k", "Kelvin", "K"),
        ),
        UnitCategory.AREA to listOf(
            UnitDef("m2", "Square Meter", "m²", 1.0),
            UnitDef("km2", "Square Km", "km²", 1_000_000.0),
            UnitDef("ha", "Hectare", "ha", 10_000.0),
            UnitDef("ft2", "Square Foot", "ft²", 0.09290304),
            UnitDef("ac", "Acre", "ac", 4046.8564224),
        ),
        UnitCategory.VOLUME to listOf(
            UnitDef("l", "Liter", "L", 1.0),
            UnitDef("ml", "Milliliter", "mL", 0.001),
            UnitDef("m3", "Cubic Meter", "m³", 1000.0),
            UnitDef("gal", "US Gallon", "gal", 3.785411784),
            UnitDef("floz", "US Fl Oz", "fl oz", 0.0295735295625),
        ),
        UnitCategory.SPEED to listOf(
            UnitDef("mps", "m/s", "m/s", 1.0),
            UnitDef("kmh", "km/h", "km/h", 1.0 / 3.6),
            UnitDef("mph", "mph", "mph", 0.44704),
            UnitDef("knot", "Knot", "kn", 0.514444444444),
        ),
        UnitCategory.DATA to listOf(
            UnitDef("b", "Byte", "B", 1.0),
            UnitDef("kb", "Kilobyte", "KB", 1024.0),
            UnitDef("mb", "Megabyte", "MB", 1024.0 * 1024.0),
            UnitDef("gb", "Gigabyte", "GB", 1024.0 * 1024.0 * 1024.0),
            UnitDef("tb", "Terabyte", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
        ),
        UnitCategory.TIME to listOf(
            UnitDef("s", "Second", "s", 1.0),
            UnitDef("min", "Minute", "min", 60.0),
            UnitDef("h", "Hour", "h", 3600.0),
            UnitDef("d", "Day", "d", 86400.0),
            UnitDef("wk", "Week", "wk", 604800.0),
        ),
        UnitCategory.ENERGY to listOf(
            UnitDef("j", "Joule", "J", 1.0),
            UnitDef("kj", "Kilojoule", "kJ", 1000.0),
            UnitDef("kcal", "Kilocalorie", "kcal", 4184.0),
            UnitDef("wh", "Watt-hour", "Wh", 3600.0),
            UnitDef("kwh", "Kilowatt-hour", "kWh", 3_600_000.0),
        ),
        UnitCategory.PRESSURE to listOf(
            UnitDef("pa", "Pascal", "Pa", 1.0),
            UnitDef("kpa", "Kilopascal", "kPa", 1000.0),
            UnitDef("bar", "Bar", "bar", 100_000.0),
            UnitDef("atm", "Atmosphere", "atm", 101_325.0),
            UnitDef("psi", "PSI", "psi", 6894.757293168),
        ),
    )

    fun convert(category: UnitCategory, value: Double, fromId: String, toId: String): Double {
        if (!value.isFinite()) return Double.NaN
        if (fromId == toId) return value
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromId) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> return Double.NaN
            }
            return when (toId) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> Double.NaN
            }
        }
        val units = unitsByCategory[category].orEmpty()
        val from = units.firstOrNull { it.id == fromId } ?: return Double.NaN
        val to = units.firstOrNull { it.id == toId } ?: return Double.NaN
        return (value * from.toBaseFactor) / to.toBaseFactor
    }
}

object ProgrammerBaseEngine {
    fun parseLong(raw: String, base: NumberBase): Long? {
        val clean = raw.trim().removePrefix("0x").removePrefix("0X").removePrefix("0b").removePrefix("0B")
        if (clean.isEmpty()) return null
        return clean.toLongOrNull(base.radix)
    }

    fun formatAllBases(value: Long): Map<NumberBase, String> = mapOf(
        NumberBase.DEC to value.toString(10),
        NumberBase.HEX to value.toULong().toString(16).uppercase(),
        NumberBase.BIN to value.toULong().toString(2),
        NumberBase.OCT to value.toULong().toString(8),
    )

    fun applyBitwise(a: Long, b: Long, op: BitwiseOp): Long = when (op) {
        BitwiseOp.AND -> a and b
        BitwiseOp.OR -> a or b
        BitwiseOp.XOR -> a xor b
        BitwiseOp.SHL -> a shl (b.toInt().coerceIn(0, 63))
        BitwiseOp.SHR -> a shr (b.toInt().coerceIn(0, 63))
        BitwiseOp.NOT -> a.inv()
    }
}

object TimeDeltaEngine {
    fun daysBetween(startIso: String, endIso: String): Long? = runCatching {
        val s = LocalDate.parse(startIso.trim())
        val e = LocalDate.parse(endIso.trim())
        ChronoUnit.DAYS.between(s, e)
    }.getOrNull()

    fun addDays(startIso: String, daysDelta: Long): String? = runCatching {
        LocalDate.parse(startIso.trim()).plusDays(daysDelta).toString()
    }.getOrNull()

    fun scaleDuration(hours: Int, minutes: Int, multiplier: Double): Pair<Int, Int>? {
        if (!multiplier.isFinite()) return null
        val totalMinutes = kotlin.math.round((hours * 60 + minutes) * multiplier).toInt().coerceAtLeast(0)
        return (totalMinutes / 60) to (totalMinutes % 60)
    }
}
