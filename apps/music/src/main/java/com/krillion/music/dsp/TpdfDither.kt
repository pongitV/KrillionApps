package com.krillion.music.dsp

import kotlin.math.pow

/**
 * Dithering TPDF (Triangular Probability Density Function) com noise shaping de 1ª ordem
 * opcional para preservar detalhes sutis ao quantizar Float32 para 16/24-bit.
 */
class TpdfDither(
    targetBits: Int = 16,
    private val noiseShaping: Boolean = true,
) {
    private val safeBits = targetBits.coerceIn(8, 24)
    private val scale = 2.0.pow((safeBits - 1).toDouble()).toFloat()
    private val lsb = 1f / scale

    private var seedL = 0x13579BDF
    private var seedR = 0x2468ACE1
    private var errL = 0f
    private var errR = 0f

    fun reset() {
        errL = 0f
        errR = 0f
    }

    fun processSample(sample: Float, channel: Int): Float {
        if (!sample.isFinite()) return 0f
        val prevErr = if (channel == 0) errL else errR
        val shaped = if (noiseShaping) sample + prevErr * 0.5f else sample
        val r1 = nextUnitFloat(channel)
        val r2 = nextUnitFloat(channel)
        val dither = (r1 - r2) * lsb
        val quantized = ((shaped + dither) * scale).toInt().toFloat() * lsb
        val newErr = shaped - quantized
        if (channel == 0) {
            errL = newErr
        } else {
            errR = newErr
        }
        return quantized.coerceIn(-1f, 1f)
    }

    private fun nextUnitFloat(channel: Int): Float {
        var x = if (channel == 0) seedL else seedR
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        if (channel == 0) seedL = x else seedR = x
        return (x ushr 8).toFloat() / (1 shl 24).toFloat()
    }
}
