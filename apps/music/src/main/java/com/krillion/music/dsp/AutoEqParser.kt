package com.krillion.music.dsp

enum class ParametricFilterType {
    PEAKING,
    LOW_SHELF,
    HIGH_SHELF,
}

data class ParametricBand(
    val frequencyHz: Float,
    val gainDb: Float,
    val q: Float = 1.414f,
    val type: ParametricFilterType = ParametricFilterType.PEAKING,
    val enabled: Boolean = true,
)

data class AutoEqProfile(
    val name: String,
    val preampDb: Float,
    val bands: List<ParametricBand>,
)

/**
 * Parser puro para perfis ParametricEQ.txt no formato EqualizerAPO / AutoEQ.
 */
object AutoEqParser {
    private val PREAMP_REGEX = Regex("(?i)^Preamp:\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*dB")
    private val FILTER_REGEX = Regex(
        "(?i)^Filter\\s+\\d+:\\s*(ON|OFF)\\s+(PK|PEQ|LSC|LS|HSC|HS)\\s+Fc\\s+(\\d+(?:\\.\\d+)?)\\s*Hz\\s+Gain\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*dB(?:\\s+Q\\s+(\\d+(?:\\.\\d+)?))?",
    )

    fun parse(raw: String, profileName: String = "AutoEQ"): AutoEqProfile? {
        if (raw.isBlank()) return null
        var preampDb = 0f
        val bands = mutableListOf<ParametricBand>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith('#')) return@forEach
            PREAMP_REGEX.find(trimmed)?.let { m ->
                preampDb = (m.groupValues[1].toFloatOrNull() ?: 0f).coerceIn(-18f, 12f)
                return@forEach
            }
            FILTER_REGEX.find(trimmed)?.let { m ->
                val enabled = m.groupValues[1].equals("ON", ignoreCase = true)
                val type = when (m.groupValues[2].uppercase()) {
                    "LSC", "LS" -> ParametricFilterType.LOW_SHELF
                    "HSC", "HS" -> ParametricFilterType.HIGH_SHELF
                    else -> ParametricFilterType.PEAKING
                }
                val freq = (m.groupValues[3].toFloatOrNull() ?: return@forEach).coerceIn(10f, 22_000f)
                val gain = (m.groupValues[4].toFloatOrNull() ?: 0f).coerceIn(-20f, 20f)
                val q = (m.groupValues[5].toFloatOrNull() ?: 0.707f).coerceIn(0.1f, 16f)
                bands += ParametricBand(
                    frequencyHz = freq,
                    gainDb = gain,
                    q = q,
                    type = type,
                    enabled = enabled,
                )
            }
        }
        if (bands.isEmpty()) return null
        return AutoEqProfile(
            name = profileName.trim().ifBlank { "AutoEQ" },
            preampDb = preampDb,
            bands = bands,
        )
    }
}
