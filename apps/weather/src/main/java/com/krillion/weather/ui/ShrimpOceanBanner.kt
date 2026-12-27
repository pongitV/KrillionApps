package com.krillion.weather.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.weather.model.ShrimpWeatherScene
import com.krillion.weather.model.WeatherAstronomyEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cena animada do camarão Krillion no mar no topo do app de clima:
 * - Sol: boiando em uma boia com óculos escuros e mar calmo
 * - Chuva/Tempestade: tempestade com relâmpago, chuva diagonal e ondas agitadas
 * - Noite: camarão enroladinho dormindo no fundo do mar sob o luar com bolhas e "z Z"
 * - Nublado/Neblina: boiando tranquilo olhando as nuvens
 * - Neve: boiando no mar gelado com gorrinho de inverno
 */
@Composable
fun ShrimpOceanBanner(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
) {
    val scene = WeatherAstronomyEngine.resolveShrimpScene(weatherCode, isDay)
    val isThunderstorm = weatherCode in 95..99
    val isFog = weatherCode in setOf(45, 48)

    Crossfade(
        targetState = scene,
        animationSpec = tween(durationMillis = 420),
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp),
        label = "shrimp_scene_fade",
    ) { activeScene ->
        ShrimpOceanSceneCanvas(
            activeScene = activeScene,
            isThunderstorm = isThunderstorm,
            isFog = isFog,
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .clipToBounds(),
        )
    }
}

@Composable
private fun ShrimpOceanSceneCanvas(
    activeScene: ShrimpWeatherScene,
    isThunderstorm: Boolean,
    isFog: Boolean,
    modifier: Modifier = Modifier,
) {
    val isStorm = activeScene == ShrimpWeatherScene.RAIN_STORM
    val isDarkTheme = LocalKrillionIsDark.current
    val twoPi = (2.0 * PI).toFloat()

    val infinite = rememberInfiniteTransition(label = "shrimp_ocean_banner")
    val wavePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isStorm) 1800 else 3800, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val backWavePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isStorm) 2700 else 5600, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "back_wave_phase",
    )
    val bobPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isStorm) 1900 else 4200, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "bob_phase",
    )
    val driftPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 12_000, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "drift_phase",
    )
    val sunSpinState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 24_000, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "sun_spin",
    )
    val fallState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isStorm) 780 else 2600, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "fall",
    )
    val flashState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 3000, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "flash",
    )
    val zzzPhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 2800, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "zzz",
    )

    Canvas(modifier = modifier) {
        val wavePhase = wavePhaseState.value
        val backWavePhase = backWavePhaseState.value
        val bob = WeatherAnimationMath.harmonicOscillation(bobPhaseState.value)
        val drift = WeatherAnimationMath.harmonicOscillation(driftPhaseState.value)
        val sunSpin = sunSpinState.value
        val fall = fallState.value
        val flash = flashState.value
        val zzzPhase = zzzPhaseState.value

        val w = size.width
        val h = size.height
        val d = minOf(w, h)

        when (activeScene) {
            ShrimpWeatherScene.SUNNY_FLOAT -> {
                // Céu tropical ensolarado
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1565C0), Color(0xFF29B6F6), Color(0xFF81D4FA)),
                        startY = 0f,
                        endY = h * 0.62f,
                    ),
                )
                // Sol rotacionando no canto superior direito
                val sunCenter = Offset(w * 0.80f, h * 0.25f)
                drawSunDisc(sunCenter, d * 0.14f, sunSpin)
                // Nuvens fofas
                drawBannerCloud(w * 0.20f + drift * 10.dp.toPx(), h * 0.24f, 64.dp.toPx(), 26.dp.toPx(), Color(0xFFFFFFFF), Color(0xFFE3F2FD))
                drawBannerCloud(w * 0.56f - drift * 8.dp.toPx(), h * 0.19f, 48.dp.toPx(), 20.dp.toPx(), Color(0xFFFFFFFF), Color(0xFFE1F5FE))

                val waterY = h * 0.58f
                // Mar calmo em camadas
                drawOceanWaves(
                    surfaceY = waterY,
                    amplitude = 4.5.dp.toPx(),
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color(0xFF0288D1),
                    midColor = Color(0xFF0097A7),
                    frontColor = Color(0xFF006064),
                    foamAlpha = 0.35f,
                )
                // Reflexo brilhante do sol na água
                for (i in 0..4) {
                    val ry = waterY + (10 + i * 11).dp.toPx()
                    val rw = (46 - i * 6).dp.toPx()
                    val sway = sin(wavePhase + i * 0.9f) * 6.dp.toPx()
                    drawLine(
                        color = Color(0xFFFFF59D).copy(alpha = 0.45f - i * 0.07f),
                        start = Offset(sunCenter.x - rw / 2f + sway, ry),
                        end = Offset(sunCenter.x + rw / 2f + sway, ry),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Boia listrada + camarão com óculos escuros
                val floatCenter = Offset(w * 0.42f, waterY + 2.dp.toPx() + bob * 3.5.dp.toPx())
                val tilt = bob * 4.5f
                drawSwimRingAndShrimp(
                    center = floatCenter,
                    scale = 1.05f,
                    tiltDeg = tilt,
                    wearingSunglasses = true,
                    knitCap = false,
                    antennaSway = bob * 5f,
                    isDarkTheme = isDarkTheme,
                )
                // Crista frontal sobre a base da boia para dar sensação de imersão na água
                drawSingleWaveBand(
                    surfaceY = waterY + 12.dp.toPx(),
                    amplitude = 4.dp.toPx(),
                    freq = 2.8f,
                    phase = wavePhase + 1.4f,
                    fillColor = Color(0xFF00838F).copy(alpha = 0.72f),
                    foamColor = Color.White.copy(alpha = 0.32f),
                )
            }

            ShrimpWeatherScene.RAIN_STORM -> {
                val pulse = WeatherAnimationMath.smoothDoubleFlash(flash)
                val skyFlashAlpha = pulse * (if (isThunderstorm) 0.42f else 0.22f)
                // Céu escuro de tempestade
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155)),
                        startY = 0f,
                        endY = h * 0.65f,
                    ),
                )
                if (skyFlashAlpha > 0.005f) {
                    drawRect(color = Color(0xFFE0F2FE).copy(alpha = skyFlashAlpha))
                }

                // Nuvens pesadas de tempestade
                drawBannerCloud(w * 0.20f + drift * 8.dp.toPx(), h * 0.20f, 118.dp.toPx(), 42.dp.toPx(), Color(0xFF475569), Color(0xFF1E293B))
                drawBannerCloud(w * 0.56f - drift * 6.dp.toPx(), h * 0.16f, 128.dp.toPx(), 44.dp.toPx(), Color(0xFF64748B), Color(0xFF1E293B))
                drawBannerCloud(w * 0.86f + drift * 7.dp.toPx(), h * 0.22f, 102.dp.toPx(), 38.dp.toPx(), Color(0xFF475569), Color(0xFF0F172A))

                // Raio ramificado durante tempestades / chuvas fortes
                if (pulse > 0.02f) {
                    val boltAlpha = pulse * (if (isThunderstorm) 0.96f else 0.70f)
                    val bx = w * 0.74f
                    val bolt = Path().apply {
                        moveTo(bx, h * 0.18f)
                        lineTo(bx - 16.dp.toPx(), h * 0.36f)
                        lineTo(bx - 2.dp.toPx(), h * 0.36f)
                        lineTo(bx - 14.dp.toPx(), h * 0.56f)
                    }
                    drawPath(
                        bolt,
                        color = Color(0xFFFFF176).copy(alpha = boltAlpha),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        bolt,
                        color = Color.White.copy(alpha = boltAlpha * 0.85f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                val waterY = h * 0.60f
                // Chuva diagonal intensa com fade-in/fade-out contínuos
                val rainCount = 26
                for (i in 0 until rainCount) {
                    val xSeed = ((i * 37) % 100) / 100f
                    val phase = (fall + i * 0.13f) % 1f
                    val alpha = 0.56f * WeatherAnimationMath.particleEnvelope(phase, 0.14f, 0.80f)
                    val startX = w * xSeed - phase * 22.dp.toPx()
                    val startY = -22.dp.toPx() + phase * (waterY + 34.dp.toPx())
                    drawLine(
                        color = Color(0xFF93C5FD).copy(alpha = alpha),
                        start = Offset(startX, startY),
                        end = Offset(startX - 9.dp.toPx(), startY + 20.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                drawOceanWaves(
                    surfaceY = waterY,
                    amplitude = 10.5.dp.toPx(),
                    freq = 3.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color(0xFF0F2942),
                    midColor = Color(0xFF163A59),
                    frontColor = Color(0xFF0B1F33),
                    foamAlpha = 0.72f,
                )

                // Camarão acompanhando exatamente a superfície e a inclinação da onda
                val rideX = w * 0.38f + WeatherAnimationMath.harmonicOscillation(backWavePhase) * 8.dp.toPx()
                val rideWaveY = waterY +
                    WeatherAnimationMath.waveSurfaceOffset(rideX / w, 3.6f, wavePhase, 9.5.dp.toPx()) +
                    bob * 2.dp.toPx()
                val rideTilt = -8f + WeatherAnimationMath.waveSurfaceSlopeCos(rideX / w, 3.6f, wavePhase) * 14f
                drawOceanShrimp(
                    center = Offset(rideX, rideWaveY - 2.dp.toPx()),
                    scale = 1.0f,
                    tiltDeg = rideTilt,
                    wearingSunglasses = false,
                    sleeping = false,
                    knitCap = false,
                    antennaSway = bob * 10f,
                    isDarkTheme = isDarkTheme,
                )
                // Respingos de água perto do camarão
                for (i in 0..4) {
                    val p = (fall + i * 0.2f) % 1f
                    val dx = (i - 2) * 9.dp.toPx() + sin(p * PI).toFloat() * (i - 2) * 5.dp.toPx()
                    val dy = -sin(p * PI).toFloat() * (14 + (i % 2) * 8).dp.toPx()
                    val splashAlpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = splashAlpha),
                        radius = 2.2.dp.toPx(),
                        center = Offset(rideX + dx, rideWaveY + dy),
                    )
                }
                // Crista frontal sobrepondo parcialmente as ondas
                drawSingleWaveBand(
                    surfaceY = waterY + 13.dp.toPx(),
                    amplitude = 10.dp.toPx(),
                    freq = 3.9f,
                    phase = wavePhase + 1.9f,
                    fillColor = Color(0xFF102A43).copy(alpha = 0.82f),
                    foamColor = Color(0xFFE2E8F0).copy(alpha = 0.65f),
                )
            }

            ShrimpWeatherScene.NIGHT_SLEEP -> {
                val surfaceY = h * 0.42f
                // Céu noturno estrelado
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF040712), Color(0xFF0B142C), Color(0xFF122346)),
                        startY = 0f,
                        endY = surfaceY,
                    ),
                )
                // Estrelas cintilando
                val nightStars = listOf(
                    Triple(0.10f, 0.14f, 1.5f),
                    Triple(0.24f, 0.26f, 1.1f),
                    Triple(0.38f, 0.12f, 1.6f),
                    Triple(0.52f, 0.22f, 1.2f),
                    Triple(0.64f, 0.10f, 1.0f),
                    Triple(0.90f, 0.16f, 1.4f),
                    Triple(0.18f, 0.34f, 0.9f),
                )
                nightStars.forEachIndexed { idx, (fx, fy, sr) ->
                    val a = WeatherAnimationMath.harmonicTwinkle(backWavePhase + idx * 1.4f, 0.32f, 1.0f)
                    drawCircle(
                        color = Color(0xFFFFF8E1).copy(alpha = a),
                        radius = sr.dp.toPx(),
                        center = Offset(w * fx, h * fy),
                    )
                }
                // Lua crescente no canto superior direito
                val moonCenter = Offset(w * 0.80f, h * 0.20f)
                drawNightCrescent(moonCenter, 17.dp.toPx())

                // Profundidade do oceano noturno até o fundo arenoso
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A223A), Color(0xFF071A2F), Color(0xFF04111F)),
                        startY = surfaceY,
                        endY = h,
                    ),
                    topLeft = Offset(0f, surfaceY),
                    size = Size(w, h - surfaceY),
                )
                // Reflexo suave do luar descendo na água
                val beamBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE3ECFF).copy(alpha = 0.18f), Color.Transparent),
                    startY = surfaceY,
                    endY = h * 0.82f,
                )
                val beamPath = Path().apply {
                    moveTo(moonCenter.x - 16.dp.toPx(), surfaceY)
                    lineTo(moonCenter.x + 16.dp.toPx(), surfaceY)
                    lineTo(moonCenter.x + 38.dp.toPx(), h * 0.84f)
                    lineTo(moonCenter.x - 38.dp.toPx(), h * 0.84f)
                    close()
                }
                drawPath(beamPath, brush = beamBrush)

                // Ondas calmas na superfície noturna
                drawSingleWaveBand(
                    surfaceY = surfaceY,
                    amplitude = 3.2.dp.toPx(),
                    freq = 2.4f,
                    phase = wavePhase,
                    fillColor = Color(0xFF0E2C47).copy(alpha = 0.85f),
                    foamColor = Color(0xFFB0C4DE).copy(alpha = 0.28f),
                )

                // Fundo do mar arenoso
                val sandPath = Path().apply {
                    moveTo(0f, h * 0.86f)
                    quadraticTo(w * 0.28f, h * 0.80f, w * 0.56f, h * 0.85f)
                    quadraticTo(w * 0.82f, h * 0.89f, w, h * 0.82f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    sandPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF28313D), Color(0xFF19202B)),
                        startY = h * 0.80f,
                        endY = h,
                    ),
                )

                // Algas balançando suavemente no fundo
                listOf(0.14f, 0.20f, 0.78f, 0.86f).forEachIndexed { idx, xFrac ->
                    val sway = sin(backWavePhase + idx * 1.1f) * 6.dp.toPx()
                    val bx = w * xFrac
                    val by = h * 0.88f
                    val frondH = (28 + (idx % 2) * 14).dp.toPx()
                    val frond = Path().apply {
                        moveTo(bx, by)
                        quadraticTo(bx + sway, by - frondH * 0.5f, bx - sway * 0.7f, by - frondH)
                    }
                    drawPath(
                        frond,
                        color = if (idx % 2 == 0) Color(0xFF1B5E5A) else Color(0xFF2E7D6F),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Seixos no fundo
                drawOval(Color(0xFF3E4A59), Offset(w * 0.28f, h * 0.90f), Size(18.dp.toPx(), 7.dp.toPx()))
                drawOval(Color(0xFF323D4B), Offset(w * 0.64f, h * 0.91f), Size(14.dp.toPx(), 6.dp.toPx()))

                // Camarão enroladinho dormindo no fundo do mar com respiração suave
                val sleepCenter = Offset(w * 0.46f, h * 0.82f + bob * 1.2.dp.toPx())
                drawOceanShrimp(
                    center = sleepCenter,
                    scale = 1.0f + bob * 0.025f,
                    tiltDeg = 8f,
                    wearingSunglasses = false,
                    sleeping = true,
                    knitCap = false,
                    antennaSway = bob * 2f,
                    isDarkTheme = isDarkTheme,
                )

                // Bolhas subindo devagar
                for (i in 0..3) {
                    val p = (zzzPhase + i * 0.26f) % 1f
                    val bx = sleepCenter.x + (18 + i * 6).dp.toPx() + sin(p * 2 * PI + i).toFloat() * 4.dp.toPx()
                    val by = sleepCenter.y - 10.dp.toPx() - p * (h * 0.34f)
                    val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = Color(0xFFB3E5FC).copy(alpha = alpha),
                        radius = (2.4f + (i % 2) * 1.2f).dp.toPx(),
                        center = Offset(bx, by),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                // Letras "z" subindo suavemente sobre o camarão adormecido
                for (i in 0..2) {
                    val p = (zzzPhase + i * 0.33f) % 1f
                    val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    val zx = sleepCenter.x - 16.dp.toPx() - p * 18.dp.toPx() + i * 8.dp.toPx()
                    val zy = sleepCenter.y - 18.dp.toPx() - p * 42.dp.toPx()
                    drawSleepZ(Offset(zx, zy), (7f + p * 4f).dp.toPx(), Color(0xFFE3ECFF).copy(alpha = alpha))
                }
            }

            ShrimpWeatherScene.CLOUDY_DRIFT -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF455A64), Color(0xFF78909C), Color(0xFFB0BEC5)),
                        startY = 0f,
                        endY = h * 0.62f,
                    ),
                )
                drawBannerCloud(w * 0.24f + drift * 10.dp.toPx(), h * 0.24f, 88.dp.toPx(), 32.dp.toPx(), Color(0xFFECEFF1), Color(0xFFB0BEC5))
                drawBannerCloud(w * 0.72f - drift * 9.dp.toPx(), h * 0.20f, 96.dp.toPx(), 34.dp.toPx(), Color(0xFFE0E7EC), Color(0xFF90A4AE))
                if (isFog) {
                    listOf(0.40f, 0.49f).forEachIndexed { idx, fy ->
                        val dx = if (idx == 0) drift * 12.dp.toPx() else -drift * 10.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.22f),
                            topLeft = Offset(dx + w * 0.08f, h * fy),
                            size = Size(w * 0.84f, 8.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }
                val waterY = h * 0.58f
                drawOceanWaves(
                    surfaceY = waterY,
                    amplitude = 5.dp.toPx(),
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color(0xFF37474F),
                    midColor = Color(0xFF455A64),
                    frontColor = Color(0xFF263238),
                    foamAlpha = 0.32f,
                )
                drawSwimRingAndShrimp(
                    center = Offset(w * 0.46f, waterY + 2.dp.toPx() + bob * 3.dp.toPx()),
                    scale = 1.0f,
                    tiltDeg = bob * 4f,
                    wearingSunglasses = false,
                    knitCap = false,
                    antennaSway = bob * 4f,
                    isDarkTheme = isDarkTheme,
                )
                drawSingleWaveBand(
                    surfaceY = waterY + 12.dp.toPx(),
                    amplitude = 4.5.dp.toPx(),
                    freq = 2.8f,
                    phase = wavePhase + 1.3f,
                    fillColor = Color(0xFF37474F).copy(alpha = 0.72f),
                    foamColor = Color.White.copy(alpha = 0.28f),
                )
            }

            ShrimpWeatherScene.SNOW_OCEAN -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF334155), Color(0xFF64748B), Color(0xFFCBD5E1)),
                        startY = 0f,
                        endY = h * 0.62f,
                    ),
                )
                drawBannerCloud(w * 0.28f + drift * 8.dp.toPx(), h * 0.21f, 86.dp.toPx(), 30.dp.toPx(), Color(0xFFF1F5F9), Color(0xFFCBD5E1))
                drawBannerCloud(w * 0.74f - drift * 6.dp.toPx(), h * 0.24f, 78.dp.toPx(), 28.dp.toPx(), Color(0xFFE2E8F0), Color(0xFF94A3B8))

                // Flocos de neve com fade-in/fade-out contínuos
                for (i in 0 until 20) {
                    val xSeed = ((i * 29) % 100) / 100f
                    val phase = (fall + i * 0.17f) % 1f
                    val alpha = 0.85f * WeatherAnimationMath.particleEnvelope(phase, 0.12f, 0.78f)
                    val fx = w * xSeed + sin(phase * 2 * PI + i).toFloat() * 8.dp.toPx()
                    val fy = -6.dp.toPx() + phase * (h * 0.86f + 6.dp.toPx())
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = (1.6f + (i % 3) * 0.7f).dp.toPx(),
                        center = Offset(fx, fy),
                    )
                }

                val waterY = h * 0.58f
                drawOceanWaves(
                    surfaceY = waterY,
                    amplitude = 5.dp.toPx(),
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color(0xFF1E3A5F),
                    midColor = Color(0xFF2B547E),
                    frontColor = Color(0xFF152A45),
                    foamAlpha = 0.55f,
                )
                drawSwimRingAndShrimp(
                    center = Offset(w * 0.44f, waterY + 2.dp.toPx() + bob * 3.dp.toPx()),
                    scale = 1.0f,
                    tiltDeg = bob * 4f,
                    wearingSunglasses = false,
                    knitCap = true,
                    antennaSway = bob * 4f,
                    isDarkTheme = isDarkTheme,
                )
                drawSingleWaveBand(
                    surfaceY = waterY + 12.dp.toPx(),
                    amplitude = 4.5.dp.toPx(),
                    freq = 2.8f,
                    phase = wavePhase + 1.5f,
                    fillColor = Color(0xFF1E3A5F).copy(alpha = 0.75f),
                    foamColor = Color(0xFFE0F2FE).copy(alpha = 0.45f),
                )
            }
        }
    }
}

private fun DrawScope.drawOceanWaves(
    surfaceY: Float,
    amplitude: Float,
    freq: Float,
    phase: Float,
    backPhase: Float,
    backColor: Color,
    midColor: Color,
    frontColor: Color,
    foamAlpha: Float,
) {
    drawSingleWaveBand(surfaceY - 4.dp.toPx(), amplitude * 0.75f, freq * 0.9f, backPhase + 0.8f, backColor, Color.White.copy(alpha = foamAlpha * 0.35f))
    drawSingleWaveBand(surfaceY + 5.dp.toPx(), amplitude, freq, phase, midColor, Color.White.copy(alpha = foamAlpha * 0.65f))
    drawSingleWaveBand(surfaceY + 18.dp.toPx(), amplitude * 0.9f, freq * 1.15f, phase + 2.2f, frontColor, Color.White.copy(alpha = foamAlpha * 0.45f))
}

private fun DrawScope.drawSingleWaveBand(
    surfaceY: Float,
    amplitude: Float,
    freq: Float,
    phase: Float,
    fillColor: Color,
    foamColor: Color,
) {
    val w = size.width
    val h = size.height
    val steps = 40
    val crest = Path()
    val body = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val x = t * w
        val y = surfaceY + sin(t * freq * 2.0 * PI + phase).toFloat() * amplitude
        if (i == 0) {
            crest.moveTo(x, y)
            body.moveTo(x, y)
        } else {
            crest.lineTo(x, y)
            body.lineTo(x, y)
        }
    }
    body.lineTo(w, h)
    body.lineTo(0f, h)
    body.close()
    drawPath(body, color = fillColor)
    drawPath(crest, color = foamColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawSunDisc(center: Offset, radius: Float, spinDeg: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF59D).copy(alpha = 0.62f), Color.Transparent),
            center = center,
            radius = radius * 2.2f,
        ),
        radius = radius * 2.2f,
        center = center,
    )
    rotate(degrees = spinDeg, pivot = center) {
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(center.x + radius * 1.18f * cos(a).toFloat(), center.y + radius * 1.18f * sin(a).toFloat()),
                end = Offset(center.x + radius * 1.62f * cos(a).toFloat(), center.y + radius * 1.62f * sin(a).toFloat()),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(color = Color(0xFFFFCA28), radius = radius, center = center)
}

private fun DrawScope.drawNightCrescent(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFC5D8FF).copy(alpha = 0.34f), Color.Transparent),
            center = center,
            radius = radius * 2.0f,
        ),
        radius = radius * 2.0f,
        center = center,
    )
    val disc = Path().apply { addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)) }
    val bite = Path().apply { addOval(Rect(center.x - radius * 0.20f, center.y - radius * 1.25f, center.x + radius * 1.35f, center.y + radius * 0.45f)) }
    val crescent = Path().apply { op(disc, bite, PathOperation.Difference) }
    drawPath(crescent, color = Color(0xFFEAF0FF))
}

private fun DrawScope.drawBannerCloud(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    topColor: Color,
    bottomColor: Color,
) {
    val pillH = height * 0.62f
    val left = centerX - width / 2f
    val pillTop = centerY - pillH * 0.35f
    val path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = left,
                top = pillTop,
                right = left + width,
                bottom = pillTop + pillH,
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
            ),
        )
        addOval(Rect(center = Offset(centerX - width * 0.14f, pillTop), radius = height * 0.56f))
        addOval(Rect(center = Offset(centerX + width * 0.18f, pillTop + pillH * 0.14f), radius = height * 0.42f))
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = centerY - height * 0.7f,
            endY = pillTop + pillH,
        ),
    )
}

private fun DrawScope.drawSwimRingAndShrimp(
    center: Offset,
    scale: Float,
    tiltDeg: Float,
    wearingSunglasses: Boolean,
    knitCap: Boolean,
    antennaSway: Float,
    isDarkTheme: Boolean = true,
) {
    translate(left = center.x, top = center.y) {
        rotate(degrees = tiltDeg, pivot = Offset.Zero) {
            val u = 22.dp.toPx() * scale
            // Parte traseira da boia
            drawOval(
                color = Color(0xFFFFD54F),
                topLeft = Offset(-u * 1.45f, -u * 0.30f),
                size = Size(u * 2.90f, u * 0.90f),
            )
            drawOval(
                color = Color(0xFF00838F).copy(alpha = 0.45f),
                topLeft = Offset(-u * 0.76f, -u * 0.08f),
                size = Size(u * 1.52f, u * 0.42f),
            )
            // Camarão sentado dentro da boia
            drawOceanShrimp(
                center = Offset(0f, -u * 0.28f),
                scale = scale * 0.96f,
                tiltDeg = -6f,
                wearingSunglasses = wearingSunglasses,
                sleeping = false,
                knitCap = knitCap,
                antennaSway = antennaSway,
                isDarkTheme = isDarkTheme,
            )
            // Frente da boia com listras brancas
            val ringRect = Rect(-u * 1.45f, -u * 0.30f, u * 1.45f, u * 0.60f)
            drawArc(
                color = Color(0xFFFFCA28),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = u * 0.42f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFFFF5252),
                startAngle = 16f,
                sweepAngle = 24f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = u * 0.42f),
            )
            drawArc(
                color = Color.White,
                startAngle = 76f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = u * 0.42f),
            )
            drawArc(
                color = Color(0xFFFF5252),
                startAngle = 138f,
                sweepAngle = 24f,
                useCenter = false,
                topLeft = ringRect.topLeft,
                size = ringRect.size,
                style = Stroke(width = u * 0.42f),
            )
        }
    }
}

private fun DrawScope.drawOceanShrimp(
    center: Offset,
    scale: Float,
    tiltDeg: Float,
    wearingSunglasses: Boolean,
    sleeping: Boolean,
    knitCap: Boolean,
    antennaSway: Float,
    isDarkTheme: Boolean = true,
) {
    val bodyColor = if (isDarkTheme) Color(0xFFFF7043) else Color(0xFF5A5E66)
    val shadeColor = if (isDarkTheme) Color(0xFFE64A19) else Color(0xFF3E4147)
    val highlightColor = if (isDarkTheme) Color(0xFFFFAB91) else Color(0xFF8B909A)
    val seamColor = if (isDarkTheme) Color(0xFFBF360C) else Color(0xFF2B2E33)
    val smileColor = if (isDarkTheme) Color(0xFF3E2723) else Color(0xFF1F2126)

    translate(left = center.x, top = center.y) {
        rotate(degrees = tiltDeg, pivot = Offset.Zero) {
            val u = 22.dp.toPx() * scale

            // Antenas balançando
            val swayPx = antennaSway.dp.toPx() * 0.4f
            val ant1 = Path().apply {
                moveTo(u * 0.36f, -u * 0.56f)
                quadraticTo(u * 0.85f, -u * 1.10f + swayPx, u * 1.35f, -u * 0.90f + swayPx * 1.3f)
            }
            val ant2 = Path().apply {
                moveTo(u * 0.42f, -u * 0.44f)
                quadraticTo(u * 0.95f, -u * 0.72f - swayPx * 0.5f, u * 1.38f, -u * 0.42f + swayPx)
            }
            drawPath(ant1, color = shadeColor, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(ant2, color = shadeColor, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))

            // Leque da cauda à esquerda
            val tail = Path().apply {
                moveTo(-u * 0.82f, u * 0.14f)
                quadraticTo(-u * 1.32f, -u * 0.18f, -u * 1.24f, u * 0.24f)
                quadraticTo(-u * 1.18f, u * 0.48f, -u * 0.82f, u * 0.24f)
                close()
            }
            drawPath(tail, color = shadeColor)
            drawPath(tail, color = seamColor, style = Stroke(width = 1.dp.toPx()))

            // Segmentos abdominais curvos
            drawOval(bodyColor, Offset(-u * 0.92f, -u * 0.20f), Size(u * 0.62f, u * 0.56f))
            drawOval(shadeColor, Offset(-u * 0.62f, -u * 0.36f), Size(u * 0.66f, u * 0.66f))
            drawOval(bodyColor, Offset(-u * 0.30f, -u * 0.54f), Size(u * 0.72f, u * 0.76f))
            // Cabeça / cefalotórax
            drawOval(bodyColor, Offset(-u * 0.04f, -u * 0.72f), Size(u * 0.82f, u * 0.74f))

            // Contornos dos segmentos (estética Krillion)
            drawArc(
                color = seamColor.copy(alpha = 0.65f),
                startAngle = 115f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(-u * 0.62f, -u * 0.36f),
                size = Size(u * 0.66f, u * 0.66f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = seamColor.copy(alpha = 0.65f),
                startAngle = 110f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(-u * 0.30f, -u * 0.54f),
                size = Size(u * 0.72f, u * 0.76f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Brilho dorsal suave
            drawOval(
                color = highlightColor.copy(alpha = 0.52f),
                topLeft = Offset(u * 0.06f, -u * 0.62f),
                size = Size(u * 0.42f, u * 0.16f),
            )

            // Perninhas discretas
            for (i in 0..2) {
                val lx = (0.04f + i * 0.18f) * u
                drawLine(
                    color = seamColor,
                    start = Offset(lx, u * 0.02f),
                    end = Offset(lx + u * 0.14f, u * 0.24f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Rosto: óculos escuros / dormindo / normal
            if (wearingSunglasses) {
                // Ponte e hastes
                drawLine(Color(0xFF111827), Offset(u * 0.16f, -u * 0.40f), Offset(u * 0.76f, -u * 0.40f), strokeWidth = 2.dp.toPx())
                // Lente esquerda
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(u * 0.20f, -u * 0.47f),
                    size = Size(u * 0.24f, u * 0.17f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                // Lente direita
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(u * 0.49f, -u * 0.47f),
                    size = Size(u * 0.24f, u * 0.17f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                // Reflexo nas lentes
                drawLine(Color.White.copy(alpha = 0.72f), Offset(u * 0.24f, -u * 0.43f), Offset(u * 0.30f, -u * 0.34f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.72f), Offset(u * 0.53f, -u * 0.43f), Offset(u * 0.59f, -u * 0.34f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                // Sorrisinho relaxado
                drawArc(
                    color = smileColor,
                    startAngle = 15f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(u * 0.38f, -u * 0.24f),
                    size = Size(u * 0.22f, u * 0.12f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                )
            } else if (sleeping) {
                // Olho fechado dormindo em paz
                drawArc(
                    color = Color(0xFF261815),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(u * 0.36f, -u * 0.44f),
                    size = Size(u * 0.22f, u * 0.14f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                // Olho brilhante normal
                val eyeCenter = Offset(u * 0.48f, -u * 0.42f)
                drawCircle(color = Color(0xFF16110F), radius = u * 0.085f, center = eyeCenter)
                drawCircle(color = Color.White, radius = u * 0.032f, center = Offset(eyeCenter.x + u * 0.025f, eyeCenter.y - u * 0.025f))
            }

            // Gorrinho de inverno na neve
            if (knitCap) {
                val capPath = Path().apply {
                    moveTo(u * 0.04f, -u * 0.62f)
                    quadraticTo(u * 0.34f, -u * 1.15f, u * 0.68f, -u * 0.62f)
                    close()
                }
                drawPath(capPath, color = Color(0xFFD32F2F))
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(u * 0.02f, -u * 0.68f),
                    size = Size(u * 0.68f, u * 0.14f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawCircle(Color.White, radius = u * 0.11f, center = Offset(u * 0.36f, -u * 0.98f))
            }
        }
    }
}

private fun DrawScope.drawSleepZ(origin: Offset, sz: Float, color: Color) {
    val p = Path().apply {
        moveTo(origin.x, origin.y)
        lineTo(origin.x + sz, origin.y)
        lineTo(origin.x, origin.y + sz)
        lineTo(origin.x + sz, origin.y + sz)
    }
    drawPath(p, color = color, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
