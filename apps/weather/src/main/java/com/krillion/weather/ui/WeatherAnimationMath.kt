package com.krillion.weather.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Funções matemáticas periódicas e contínuas para loops de animação climática
 * sem saltos ou cortes secos na reinicialização de ciclo.
 */
internal object WeatherAnimationMath {
    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge0 == edge1) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /**
     * Envelope suave de opacidade para partículas que reiniciam de 0f a 1f.
     * Garante 0f e derivada nula tanto no início quanto no fim do ciclo.
     */
    fun particleEnvelope(
        phase: Float,
        fadeInEnd: Float = 0.14f,
        fadeOutStart: Float = 0.82f,
    ): Float {
        val p = phase.coerceIn(0f, 1f)
        return when {
            p < fadeInEnd -> smoothStep(0f, fadeInEnd, p)
            p > fadeOutStart -> smoothStep(1f, fadeOutStart, p)
            else -> 1f
        }
    }

    /**
     * Pulso duplo suave de relâmpago baseado em cosseno elevado.
     * Garante 0f em phase = 0f e phase = 1f, evitando piscar abrupto.
     */
    fun smoothDoubleFlash(phase: Float): Float {
        val p = phase.coerceIn(0f, 1f)
        val p1 = raisedCosinePulse(p, center = 0.74f, halfWidth = 0.06f, amplitude = 1.0f)
        val p2 = raisedCosinePulse(p, center = 0.86f, halfWidth = 0.05f, amplitude = 0.78f)
        return maxOf(p1, p2).coerceIn(0f, 1f)
    }

    private fun raisedCosinePulse(
        x: Float,
        center: Float,
        halfWidth: Float,
        amplitude: Float,
    ): Float {
        val dist = abs(x - center)
        if (dist >= halfWidth) return 0f
        return amplitude * (0.5f * (1f + cos(PI * dist / halfWidth).toFloat()))
    }

    fun harmonicOscillation(phaseRad: Float): Float = sin(phaseRad.toDouble()).toFloat()

    fun harmonicTwinkle(
        phaseRad: Float,
        minAlpha: Float = 0.25f,
        maxAlpha: Float = 1f,
    ): Float {
        val normalized = 0.5f + 0.5f * sin(phaseRad.toDouble()).toFloat()
        return (minAlpha + (maxAlpha - minAlpha) * normalized).coerceIn(0f, 1f)
    }

    fun waveSurfaceOffset(
        xFraction: Float,
        freq: Float,
        phaseRad: Float,
        amplitudePx: Float,
    ): Float = sin(xFraction * freq * 2.0 * PI + phaseRad).toFloat() * amplitudePx

    fun waveSurfaceSlopeCos(
        xFraction: Float,
        freq: Float,
        phaseRad: Float,
    ): Float = cos(xFraction * freq * 2.0 * PI + phaseRad).toFloat()
}
