package com.krillion.camera.model

data class HistogramStats(
    val bins: List<Float>,
    val highlightClipPercent: Float,
    val shadowClipPercent: Float,
)

enum class VideoProfilePreset(
    val label: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrateBps: Int,
) {
    HD_30("HD 30", 1280, 720, 30, 8_000_000),
    FHD_30("FHD 30", 1920, 1080, 30, 16_000_000),
    FHD_60("FHD 60", 1920, 1080, 60, 28_000_000),
    UHD_30("4K 30", 3840, 2160, 30, 48_000_000),
}

/**
 * Analisador rápido de histograma de luminância e detecção de estouro de altas luzes / sombras.
 */
object HistogramAnalyzer {
    private const val BIN_COUNT = 32

    fun computeFromLumaBytes(yBytes: ByteArray, step: Int = 16): HistogramStats {
        if (yBytes.isEmpty()) {
            return HistogramStats(List(BIN_COUNT) { 0f }, 0f, 0f)
        }
        val stride = step.coerceAtLeast(1)
        val counts = IntArray(BIN_COUNT)
        var total = 0
        var highs = 0
        var shadows = 0
        var i = 0
        while (i < yBytes.size) {
            val luma = yBytes[i].toInt() and 0xFF
            val bin = (luma * BIN_COUNT) / 256
            counts[bin.coerceIn(0, BIN_COUNT - 1)]++
            if (luma >= 250) highs++
            if (luma <= 5) shadows++
            total++
            i += stride
        }
        if (total == 0) {
            return HistogramStats(List(BIN_COUNT) { 0f }, 0f, 0f)
        }
        val maxBin = (counts.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
        return HistogramStats(
            bins = counts.map { it / maxBin },
            highlightClipPercent = (highs * 100f) / total,
            shadowClipPercent = (shadows * 100f) / total,
        )
    }

    fun computeFromArgbPixels(pixels: IntArray, step: Int = 4): HistogramStats {
        if (pixels.isEmpty()) {
            return HistogramStats(List(BIN_COUNT) { 0f }, 0f, 0f)
        }
        val stride = step.coerceAtLeast(1)
        val sampleCount = (pixels.size + stride - 1) / stride
        val lumaBytes = ByteArray(sampleCount)
        var dst = 0
        var i = 0
        while (i < pixels.size && dst < lumaBytes.size) {
            val px = pixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            val y = ((r * 77 + g * 150 + b * 29) shr 8).coerceIn(0, 255)
            lumaBytes[dst++] = y.toByte()
            i += stride
        }
        return computeFromLumaBytes(lumaBytes, step = 1)
    }
}
