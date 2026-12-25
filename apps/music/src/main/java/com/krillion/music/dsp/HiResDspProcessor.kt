package com.krillion.music.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Configuração completa da cadeia DSP em ponto flutuante (Float32) do motor Hi-Res.
 */
data class DspConfig(
    val enabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val bands10Db: List<Float> = List(10) { 0f },
    val parametricBands: List<ParametricBand> = emptyList(),
    val preampDb: Float = 0f,
    val replayGainDb: Float = 0f,
    val replayGainEnabled: Boolean = true,
    val balance: Float = 0f,
    val crossfeedEnabled: Boolean = false,
    val limiterEnabled: Boolean = true,
    val ditherEnabled: Boolean = false,
    val irEnabled: Boolean = false,
    val irTaps: List<Float> = emptyList(),
    val bypassForBitPerfect: Boolean = false,
)

/**
 * Processador DSP audiófilo em Kotlin puro:
 * - EQ paramétrico dinâmico (Peaking, Low-Shelf e High-Shelf em Double precision) ou 10 bandas ISO
 * - Pré-amp e ReplayGain
 * - Crossfeed estéreo suave para fones de ouvido (estilo Bauer ~700 Hz)
 * - Balanço L/R
 * - Limiter suave anti-clipping (soft-knee tanh)
 */
class HiResDspProcessor(
    sampleRateHz: Int,
    private val channelCount: Int,
) {
    private val safeSampleRate = sampleRateHz.coerceAtLeast(8_000).toDouble()
    private val safeChannels = channelCount.coerceIn(1, 2)

    @Volatile
    private var pendingConfig: DspConfig = DspConfig()
    private var activeConfig: DspConfig = DspConfig()
    private var configDirty: Boolean = true

    private var filters: Array<BiquadCoeffs> = Array(ISO_10_BAND_FREQS_HZ.size) { BiquadCoeffs() }
    private var states: Array<Array<BiquadState>> = Array(ISO_10_BAND_FREQS_HZ.size) { Array(safeChannels) { BiquadState() } }
    private var bandActive: BooleanArray = BooleanArray(ISO_10_BAND_FREQS_HZ.size)

    private val crossfeedAlpha: Double = run {
        val rc = 1.0 / (2.0 * PI * CROSSFEED_CUTOFF_HZ)
        val dt = 1.0 / safeSampleRate
        dt / (rc + dt)
    }
    private var cfLowLeft = 0.0
    private var cfLowRight = 0.0
    private val dither = TpdfDither(targetBits = 16, noiseShaping = true)
    private var convolver: FirConvolver? = null
    private var activeIrTapsRef: List<Float> = emptyList()

    fun updateConfig(config: DspConfig) {
        pendingConfig = config
        configDirty = true
    }

    fun resetState() {
        for (bandStates in states) {
            for (chState in bandStates) {
                chState.z1 = 0.0
                chState.z2 = 0.0
            }
        }
        cfLowLeft = 0.0
        cfLowRight = 0.0
        dither.reset()
        convolver?.reset()
    }

    fun processInterleaved(samples: FloatArray, sampleCount: Int) {
        if (configDirty) {
            activeConfig = pendingConfig
            recomputeCoefficients(activeConfig)
            configDirty = false
        }

        val cfg = activeConfig
        if (cfg.bypassForBitPerfect || !cfg.enabled) return

        val totalGainDb = cfg.preampDb + if (cfg.replayGainEnabled) cfg.replayGainDb else 0f
        val linearGain = if (abs(totalGainDb) > 0.01f) {
            10.0.pow(totalGainDb.toDouble() / 20.0).toFloat()
        } else {
            1f
        }

        val clampedBalance = cfg.balance.coerceIn(-1f, 1f)
        val leftBal = min(1f, 1f - clampedBalance)
        val rightBal = min(1f, 1f + clampedBalance)

        val applyEq = cfg.eqEnabled && bandActive.any { it }
        val applyCrossfeed = cfg.crossfeedEnabled && safeChannels == 2
        val applyLimiter = cfg.limiterEnabled
        val applyIr = cfg.irEnabled && convolver != null
        val applyDither = cfg.ditherEnabled

        val limitCount = min(sampleCount, samples.size)
        val frames = limitCount / safeChannels

        for (f in 0 until frames) {
            val base = f * safeChannels
            if (safeChannels == 1) {
                val raw0 = if (samples[base].isFinite()) samples[base] else 0f
                var s = (raw0 * linearGain).toDouble()
                if (applyEq) {
                    s = applyEqSample(s, 0)
                }
                var out = s.toFloat()
                val conv = convolver
                if (applyIr && conv != null) {
                    out = conv.processSample(out, 0)
                }
                if (applyLimiter) {
                    out = softLimit(out)
                }
                if (applyDither) {
                    out = dither.processSample(out, 0)
                }
                samples[base] = if (out.isFinite()) out else 0f
            } else {
                val rawL = if (samples[base].isFinite()) samples[base] else 0f
                val rawR = if (samples[base + 1].isFinite()) samples[base + 1] else 0f
                var l = (rawL * linearGain).toDouble()
                var r = (rawR * linearGain).toDouble()
                if (applyEq) {
                    l = applyEqSample(l, 0)
                    r = applyEqSample(r, 1)
                }
                if (applyCrossfeed) {
                    cfLowLeft += crossfeedAlpha * (l - cfLowLeft)
                    cfLowRight += crossfeedAlpha * (r - cfLowRight)
                    val outL = l * CROSSFEED_DIRECT_GAIN + cfLowRight * CROSSFEED_CROSS_GAIN
                    val outR = r * CROSSFEED_DIRECT_GAIN + cfLowLeft * CROSSFEED_CROSS_GAIN
                    l = outL
                    r = outR
                }
                var finalL = l.toFloat() * leftBal
                var finalR = r.toFloat() * rightBal
                val conv = convolver
                if (applyIr && conv != null) {
                    finalL = conv.processSample(finalL, 0)
                    finalR = conv.processSample(finalR, 1)
                }
                if (applyLimiter) {
                    finalL = softLimit(finalL)
                    finalR = softLimit(finalR)
                }
                if (applyDither) {
                    finalL = dither.processSample(finalL, 0)
                    finalR = dither.processSample(finalR, 1)
                }
                samples[base] = finalL
                samples[base + 1] = finalR
            }
        }
    }

    private fun applyEqSample(input: Double, channel: Int): Double {
        var x = input
        for (b in filters.indices) {
            if (!bandActive[b]) continue
            val c = filters[b]
            val st = states[b][channel]
            val y = c.b0 * x + st.z1
            st.z1 = c.b1 * x - c.a1 * y + st.z2
            st.z2 = c.b2 * x - c.a2 * y
            x = y
        }
        return x
    }

    private fun recomputeCoefficients(cfg: DspConfig) {
        if (cfg.irTaps !== activeIrTapsRef && cfg.irTaps != activeIrTapsRef) {
            activeIrTapsRef = cfg.irTaps
            convolver = if (cfg.irTaps.isNotEmpty()) {
                FirConvolver(cfg.irTaps.toFloatArray(), safeChannels)
            } else {
                null
            }
        }
        val targetBands = if (cfg.parametricBands.isNotEmpty()) {
            cfg.parametricBands
        } else {
            ISO_10_BAND_FREQS_HZ.mapIndexed { idx, freq ->
                ParametricBand(
                    frequencyHz = freq,
                    gainDb = cfg.bands10Db.getOrElse(idx) { 0f },
                    q = PEAKING_Q.toFloat(),
                    type = ParametricFilterType.PEAKING,
                    enabled = true,
                )
            }
        }

        if (filters.size != targetBands.size) {
            filters = Array(targetBands.size) { BiquadCoeffs() }
            states = Array(targetBands.size) { Array(safeChannels) { BiquadState() } }
            bandActive = BooleanArray(targetBands.size)
        }

        val nyquistLimit = safeSampleRate * 0.45
        for (b in targetBands.indices) {
            val band = targetBands[b]
            val gainDb = band.gainDb.coerceIn(-20f, 20f)
            if (!cfg.eqEnabled || !band.enabled || abs(gainDb) < 0.05f) {
                bandActive[b] = false
                continue
            }
            bandActive[b] = true
            val freq = band.frequencyHz.toDouble().coerceIn(15.0, nyquistLimit)
            val q = band.q.toDouble().coerceIn(0.1, 16.0)
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val omega = 2.0 * PI * freq / safeSampleRate
            val sinW = sin(omega)
            val cosW = cos(omega)
            val alpha = sinW / (2.0 * q)

            val b0: Double
            val b1: Double
            val b2: Double
            val a0: Double
            val a1: Double
            val a2: Double

            when (band.type) {
                ParametricFilterType.PEAKING -> {
                    b0 = 1.0 + alpha * a
                    b1 = -2.0 * cosW
                    b2 = 1.0 - alpha * a
                    a0 = 1.0 + alpha / a
                    a1 = -2.0 * cosW
                    a2 = 1.0 - alpha / a
                }
                ParametricFilterType.LOW_SHELF -> {
                    val sqrtA2Alpha = 2.0 * sqrt(a) * alpha
                    b0 = a * ((a + 1.0) - (a - 1.0) * cosW + sqrtA2Alpha)
                    b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)
                    b2 = a * ((a + 1.0) - (a - 1.0) * cosW - sqrtA2Alpha)
                    a0 = (a + 1.0) + (a - 1.0) * cosW + sqrtA2Alpha
                    a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW)
                    a2 = (a + 1.0) + (a - 1.0) * cosW - sqrtA2Alpha
                }
                ParametricFilterType.HIGH_SHELF -> {
                    val sqrtA2Alpha = 2.0 * sqrt(a) * alpha
                    b0 = a * ((a + 1.0) + (a - 1.0) * cosW + sqrtA2Alpha)
                    b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW)
                    b2 = a * ((a + 1.0) + (a - 1.0) * cosW - sqrtA2Alpha)
                    a0 = (a + 1.0) - (a - 1.0) * cosW + sqrtA2Alpha
                    a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW)
                    a2 = (a + 1.0) - (a - 1.0) * cosW - sqrtA2Alpha
                }
            }

            filters[b].b0 = b0 / a0
            filters[b].b1 = b1 / a0
            filters[b].b2 = b2 / a0
            filters[b].a1 = a1 / a0
            filters[b].a2 = a2 / a0
        }
    }

    private fun softLimit(x: Float): Float {
        if (!x.isFinite()) return 0f
        val ax = abs(x)
        if (ax <= LIMITER_THRESHOLD) return x
        val sign = if (x >= 0f) 1f else -1f
        val excess = (ax - LIMITER_THRESHOLD) / LIMITER_HEADROOM
        val compressed = LIMITER_THRESHOLD + LIMITER_HEADROOM * tanh(excess.toDouble()).toFloat()
        return (sign * compressed).coerceIn(-1f, 1f)
    }

    private class BiquadCoeffs(
        var b0: Double = 1.0,
        var b1: Double = 0.0,
        var b2: Double = 0.0,
        var a1: Double = 0.0,
        var a2: Double = 0.0,
    )

    private class BiquadState(
        var z1: Double = 0.0,
        var z2: Double = 0.0,
    )

    companion object {
        val ISO_10_BAND_FREQS_HZ: FloatArray = floatArrayOf(
            31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f,
        )
        private val PEAKING_Q: Double = sqrt(2.0)
        private const val CROSSFEED_CUTOFF_HZ = 700.0
        private const val CROSSFEED_CROSS_GAIN = 0.354813389
        private const val CROSSFEED_DIRECT_GAIN = 0.891250938
        private const val LIMITER_THRESHOLD = 0.92f
        private const val LIMITER_HEADROOM = 1f - LIMITER_THRESHOLD
    }
}
