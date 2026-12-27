package com.krillion.weather.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.krillion.weather.model.ShrimpWeatherScene
import com.krillion.weather.model.WeatherAstronomyEngine
import com.krillion.weather.ui.WeatherAnimationMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renderiza fundos de alta resolução em ARGB_8888 para os widgets nativos de Clima,
 * reproduzindo 1:1 a cena animada e as cores do `ShrimpOceanBanner.kt`.
 */
object WeatherWidgetArtworkRenderer {
    fun resolveTargetBitmapSize(
        kind: WeatherWidgetKind,
        maxWidthDp: Int,
        maxHeightDp: Int,
        density: Float,
    ): Pair<Int, Int> {
        val safeDensity = if (density > 0f) density else 2.625f
        val (rawW, rawH) = if (maxWidthDp > 0 && maxHeightDp > 0) {
            (maxWidthDp * safeDensity).roundToInt() to (maxHeightDp * safeDensity).roundToInt()
        } else {
            when (kind) {
                WeatherWidgetKind.SIMPLE -> 680 to 440
                WeatherWidgetKind.DETAILED,
                WeatherWidgetKind.DAY_HOURLY,
                WeatherWidgetKind.WEEK_DAILY,
                -> 880 to 440
            }
        }
        val clampedW = (rawW.coerceIn(520, 960) / 2) * 2
        val clampedH = (rawH.coerceIn(300, 540) / 2) * 2
        return clampedW to clampedH
    }

    fun renderSolidBackgroundBitmap(
        colorHex: String,
        opacityPct: Int,
        widthPx: Int = 720,
        heightPx: Int = 420,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val (r, g, b) = WeatherWidgetConfigStore.parseRgb(colorHex)
        val alpha = (opacityPct.coerceIn(0, 100) * 255 / 100).coerceIn(0, 255)
        val dp = heightPx / 186f
        val radius = 20f * dp
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, r, g, b)
            style = Paint.Style.FILL
        }
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)

        val borderAlpha = if (WeatherWidgetConfigStore.isLightColorHex(colorHex)) 36 else 52
        val borderColor = if (WeatherWidgetConfigStore.isLightColorHex(colorHex)) {
            Color.argb(borderAlpha, 0, 0, 0)
        } else {
            Color.argb(borderAlpha, 255, 255, 255)
        }
        val strokeWidth = (1f * dp).coerceAtLeast(1f)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }
        val half = strokeWidth / 2f
        canvas.drawRoundRect(RectF(half, half, widthPx - half, heightPx - half), radius, radius, strokePaint)
        return bmp
    }

    fun renderShrimpSceneBitmap(
        weatherCode: Int,
        isDay: Boolean,
        scrimAlphaPct: Int = 34,
        widthPx: Int = 880,
        heightPx: Int = 440,
        bitmapConfig: Bitmap.Config = Bitmap.Config.ARGB_8888,
        isDarkTheme: Boolean = true,
    ): Bitmap {
        val scene = WeatherAstronomyEngine.resolveShrimpScene(weatherCode, isDay)
        val isThunderstorm = weatherCode in 95..99
        val isFog = weatherCode in setOf(45, 48)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, bitmapConfig)
        val canvas = Canvas(bmp)
        drawScene(
            canvas = canvas,
            w = widthPx.toFloat(),
            h = heightPx.toFloat(),
            scene = scene,
            isThunderstorm = isThunderstorm,
            isFog = isFog,
            wavePhase = 0f,
            backWavePhase = 0f,
            bob = 0f,
            drift = 0f,
            sunSpinDeg = 0f,
            fall = 0.28f,
            flash = 0f,
            zzzPhase = 0.35f,
            isDarkTheme = isDarkTheme,
        )
        drawScrim(canvas, widthPx, heightPx, scrimAlphaPct)
        return bmp
    }

    private fun drawScrim(canvas: Canvas, widthPx: Int, heightPx: Int, scrimAlphaPct: Int) {
        val scrimAlpha = (scrimAlphaPct.coerceIn(0, 75) * 255 / 100)
        if (scrimAlpha > 0) {
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    heightPx.toFloat(),
                    Color.argb((scrimAlpha * 0.78f).roundToInt(), 8, 12, 20),
                    Color.argb(scrimAlpha, 8, 12, 20),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), scrimPaint)
        }
    }

    fun renderShrimpSceneFrames(
        weatherCode: Int,
        isDay: Boolean,
        scrimAlphaPct: Int = 34,
        widthPx: Int = 880,
        heightPx: Int = 440,
        frameCount: Int = 6,
        bitmapConfig: Bitmap.Config = Bitmap.Config.ARGB_8888,
        isDarkTheme: Boolean = true,
    ): List<Bitmap> {
        val scene = WeatherAstronomyEngine.resolveShrimpScene(weatherCode, isDay)
        val isThunderstorm = weatherCode in 95..99
        val isFog = weatherCode in setOf(45, 48)
        val safeFrames = frameCount.coerceAtLeast(1)
        val twoPi = (2.0 * PI).toFloat()

        return (0 until safeFrames).map { frameIdx ->
            val t = frameIdx.toFloat() / safeFrames.toFloat()
            val harmonic = WeatherAnimationMath.harmonicOscillation(t * twoPi)
            val wavePhase = harmonic * 0.45f
            val backWavePhase = -harmonic * 0.35f
            val bob = harmonic * 0.65f
            val drift = harmonic * 0.35f
            val sunSpinDeg = harmonic * 10f
            val fall = t
            val flash = if (isThunderstorm && frameIdx == 3) 0.74f else 0f
            val zzzPhase = t

            val bmp = Bitmap.createBitmap(widthPx, heightPx, bitmapConfig)
            val canvas = Canvas(bmp)
            drawScene(
                canvas = canvas,
                w = widthPx.toFloat(),
                h = heightPx.toFloat(),
                scene = scene,
                isThunderstorm = isThunderstorm,
                isFog = isFog,
                wavePhase = wavePhase,
                backWavePhase = backWavePhase,
                bob = bob,
                drift = drift,
                sunSpinDeg = sunSpinDeg,
                fall = fall,
                flash = flash,
                zzzPhase = zzzPhase,
                isDarkTheme = isDarkTheme,
            )

            // Scrim sutil alinhado ao WeatherWidgetLivePreview
            val scrimAlpha = (scrimAlphaPct.coerceIn(0, 75) * 255 / 100)
            if (scrimAlpha > 0) {
                val scrimPaint = Paint().apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        heightPx.toFloat(),
                        Color.argb((scrimAlpha * 0.78f).roundToInt(), 8, 12, 20),
                        Color.argb(scrimAlpha, 8, 12, 20),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), scrimPaint)
            }
            bmp
        }
    }

    private fun drawScene(
        canvas: Canvas,
        w: Float,
        h: Float,
        scene: ShrimpWeatherScene,
        isThunderstorm: Boolean,
        isFog: Boolean,
        wavePhase: Float,
        backWavePhase: Float,
        bob: Float,
        drift: Float,
        sunSpinDeg: Float,
        fall: Float,
        flash: Float,
        zzzPhase: Float,
        isDarkTheme: Boolean = true,
    ) {
        val dp = h / 186f
        val d = minOf(w, h)

        when (scene) {
            ShrimpWeatherScene.SUNNY_FLOAT -> {
                drawVerticalGradient(
                    canvas,
                    w,
                    h,
                    0f,
                    h * 0.62f,
                    intArrayOf(
                        Color.rgb(0x15, 0x65, 0xC0),
                        Color.rgb(0x29, 0xB6, 0xF6),
                        Color.rgb(0x81, 0xD4, 0xFA),
                    ),
                )
                val sunCx = w * 0.80f
                val sunCy = h * 0.25f
                drawSunDisc(canvas, sunCx, sunCy, d * 0.14f, sunSpinDeg, dp)

                drawBannerCloud(
                    canvas,
                    w * 0.20f + drift * 10f * dp,
                    h * 0.24f,
                    64f * dp,
                    26f * dp,
                    Color.rgb(0xFF, 0xFF, 0xFF),
                    Color.rgb(0xE3, 0xF2, 0xFD),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.56f - drift * 8f * dp,
                    h * 0.19f,
                    48f * dp,
                    20f * dp,
                    Color.rgb(0xFF, 0xFF, 0xFF),
                    Color.rgb(0xE1, 0xF5, 0xFE),
                )

                val waterY = h * 0.58f
                drawOceanWaves(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY,
                    amplitude = 4.5f * dp,
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color.rgb(0x02, 0x88, 0xD1),
                    midColor = Color.rgb(0x00, 0x97, 0xA7),
                    frontColor = Color.rgb(0x00, 0x60, 0x64),
                    foamAlpha = 0.35f,
                    dp = dp,
                )

                // Reflexo brilhante do sol na água
                val reflPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = 2.4f * dp
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0..4) {
                    val ry = waterY + (10 + i * 11) * dp
                    val rw = (46 - i * 6) * dp
                    val sway = sin(wavePhase + i * 0.9f) * 6f * dp
                    reflPaint.color = withAlpha(0xFF, 0xF5, 0x9D, (0.45f - i * 0.07f).coerceAtLeast(0f))
                    canvas.drawLine(sunCx - rw / 2f + sway, ry, sunCx + rw / 2f + sway, ry, reflPaint)
                }

                // Boia listrada + camarão com óculos escuros
                drawSwimRingAndShrimp(
                    canvas = canvas,
                    cx = w * 0.42f,
                    cy = waterY + 2f * dp + bob * 3.5f * dp,
                    scale = 1.05f,
                    tiltDeg = bob * 4.5f,
                    wearingSunglasses = true,
                    knitCap = false,
                    antennaSway = bob * 5f,
                    dp = dp,
                    isDarkTheme = isDarkTheme,
                )
                drawSingleWaveBand(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY + 12f * dp,
                    amplitude = 4f * dp,
                    freq = 2.8f,
                    phase = wavePhase + 1.4f,
                    fillColor = withAlpha(0x00, 0x83, 0x8F, 0.72f),
                    foamColor = withAlpha(0xFF, 0xFF, 0xFF, 0.32f),
                    dp = dp,
                )
            }

            ShrimpWeatherScene.RAIN_STORM -> {
                val pulse = WeatherAnimationMath.smoothDoubleFlash(flash)
                val skyFlashAlpha = pulse * (if (isThunderstorm) 0.42f else 0.22f)
                drawVerticalGradient(
                    canvas,
                    w,
                    h,
                    0f,
                    h * 0.65f,
                    intArrayOf(
                        Color.rgb(0x0F, 0x17, 0x2A),
                        Color.rgb(0x1E, 0x29, 0x3B),
                        Color.rgb(0x33, 0x41, 0x55),
                    ),
                )
                if (skyFlashAlpha > 0.005f) {
                    canvas.drawRect(
                        0f,
                        0f,
                        w,
                        h,
                        Paint().apply { color = withAlpha(0xE0, 0xF2, 0xFE, skyFlashAlpha) },
                    )
                }

                drawBannerCloud(
                    canvas,
                    w * 0.20f + drift * 8f * dp,
                    h * 0.20f,
                    118f * dp,
                    42f * dp,
                    Color.rgb(0x47, 0x55, 0x69),
                    Color.rgb(0x1E, 0x29, 0x3B),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.56f - drift * 6f * dp,
                    h * 0.16f,
                    128f * dp,
                    44f * dp,
                    Color.rgb(0x64, 0x74, 0x8B),
                    Color.rgb(0x1E, 0x29, 0x3B),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.86f + drift * 7f * dp,
                    h * 0.22f,
                    102f * dp,
                    38f * dp,
                    Color.rgb(0x47, 0x55, 0x69),
                    Color.rgb(0x0F, 0x17, 0x2A),
                )

                if (pulse > 0.02f) {
                    val boltAlpha = pulse * (if (isThunderstorm) 0.96f else 0.70f)
                    val bx = w * 0.74f
                    val bolt = Path().apply {
                        moveTo(bx, h * 0.18f)
                        lineTo(bx - 16f * dp, h * 0.36f)
                        lineTo(bx - 2f * dp, h * 0.36f)
                        lineTo(bx - 14f * dp, h * 0.56f)
                    }
                    canvas.drawPath(
                        bolt,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = withAlpha(0xFF, 0xF1, 0x76, boltAlpha)
                            style = Paint.Style.STROKE
                            strokeWidth = 3.2f * dp
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                        },
                    )
                    canvas.drawPath(
                        bolt,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = withAlpha(0xFF, 0xFF, 0xFF, boltAlpha * 0.85f)
                            style = Paint.Style.STROKE
                            strokeWidth = 1.4f * dp
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                        },
                    )
                }

                val waterY = h * 0.60f
                val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = 1.5f * dp
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0 until 26) {
                    val xSeed = ((i * 37) % 100) / 100f
                    val p = (fall + i * 0.13f) % 1f
                    val alpha = 0.38f * WeatherAnimationMath.particleEnvelope(p, 0.14f, 0.80f)
                    val sx = w * xSeed - p * 22f * dp
                    val sy = -22f * dp + p * (waterY + 34f * dp)
                    rainPaint.color = withAlpha(0x93, 0xC5, 0xFD, alpha)
                    canvas.drawLine(sx, sy, sx - 9f * dp, sy + 20f * dp, rainPaint)
                }

                drawOceanWaves(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY,
                    amplitude = 10.5f * dp,
                    freq = 3.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color.rgb(0x0F, 0x29, 0x42),
                    midColor = Color.rgb(0x16, 0x3A, 0x59),
                    frontColor = Color.rgb(0x0B, 0x1F, 0x33),
                    foamAlpha = 0.72f,
                    dp = dp,
                )

                // Camarão surfando diretamente a onda agitada (sem boia, idêntico ao app)
                val rideX = w * 0.38f + WeatherAnimationMath.harmonicOscillation(backWavePhase) * 8f * dp
                val rideWaveY = waterY +
                    WeatherAnimationMath.waveSurfaceOffset(rideX / w, 3.6f, wavePhase, 9.5f * dp) +
                    bob * 2f * dp
                val rideTilt = -8f + WeatherAnimationMath.waveSurfaceSlopeCos(rideX / w, 3.6f, wavePhase) * 14f
                drawOceanShrimp(
                    canvas = canvas,
                    cx = rideX,
                    cy = rideWaveY - 2f * dp,
                    scale = 1.0f,
                    tiltDeg = rideTilt,
                    wearingSunglasses = false,
                    sleeping = false,
                    knitCap = false,
                    antennaSway = bob * 10f,
                    dp = dp,
                    isDarkTheme = isDarkTheme,
                )

                val splashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0..4) {
                    val p = (fall + i * 0.2f) % 1f
                    val dx = (i - 2) * 9f * dp + sin(p * PI).toFloat() * (i - 2) * 5f * dp
                    val dy = -sin(p * PI).toFloat() * (14 + (i % 2) * 8) * dp
                    val splashAlpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.85f
                    splashPaint.color = withAlpha(0xE0, 0xF2, 0xFE, splashAlpha)
                    canvas.drawCircle(rideX + dx, rideWaveY + dy, 2.2f * dp, splashPaint)
                }

                drawSingleWaveBand(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY + 13f * dp,
                    amplitude = 10f * dp,
                    freq = 3.9f,
                    phase = wavePhase + 1.9f,
                    fillColor = withAlpha(0x10, 0x2A, 0x43, 0.82f),
                    foamColor = withAlpha(0xE2, 0xE8, 0xF0, 0.65f),
                    dp = dp,
                )
            }

            ShrimpWeatherScene.NIGHT_SLEEP -> {
                val surfaceY = h * 0.42f
                drawVerticalGradient(
                    canvas,
                    w,
                    surfaceY,
                    0f,
                    surfaceY,
                    intArrayOf(
                        Color.rgb(0x04, 0x07, 0x12),
                        Color.rgb(0x0B, 0x14, 0x2C),
                        Color.rgb(0x12, 0x23, 0x46),
                    ),
                )
                val nightStars = listOf(
                    Triple(0.10f, 0.14f, 1.5f),
                    Triple(0.24f, 0.26f, 1.1f),
                    Triple(0.38f, 0.12f, 1.6f),
                    Triple(0.52f, 0.22f, 1.2f),
                    Triple(0.64f, 0.10f, 1.0f),
                    Triple(0.90f, 0.16f, 1.4f),
                    Triple(0.18f, 0.34f, 0.9f),
                )
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                nightStars.forEachIndexed { idx, (fx, fy, sr) ->
                    val a = WeatherAnimationMath.harmonicTwinkle(backWavePhase + idx * 1.4f, 0.55f, 1.0f)
                    starPaint.color = withAlpha(0xFF, 0xF8, 0xE1, a)
                    canvas.drawCircle(w * fx, h * fy, sr * dp, starPaint)
                }

                val moonCx = w * 0.80f
                val moonCy = h * 0.20f
                drawNightCrescent(canvas, moonCx, moonCy, 17f * dp)

                val oceanPaint = Paint().apply {
                    shader = LinearGradient(
                        0f,
                        surfaceY,
                        0f,
                        h,
                        intArrayOf(
                            Color.rgb(0x0A, 0x22, 0x3A),
                            Color.rgb(0x07, 0x1A, 0x2F),
                            Color.rgb(0x04, 0x11, 0x1F),
                        ),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, surfaceY, w, h, oceanPaint)

                val beamPath = Path().apply {
                    moveTo(moonCx - 16f * dp, surfaceY)
                    lineTo(moonCx + 16f * dp, surfaceY)
                    lineTo(moonCx + 38f * dp, h * 0.84f)
                    lineTo(moonCx - 38f * dp, h * 0.84f)
                    close()
                }
                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        surfaceY,
                        0f,
                        h * 0.82f,
                        withAlpha(0xE3, 0xEC, 0xFF, 0.18f),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawPath(beamPath, beamPaint)

                drawSingleWaveBand(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = surfaceY,
                    amplitude = 3.2f * dp,
                    freq = 2.4f,
                    phase = wavePhase,
                    fillColor = withAlpha(0x0E, 0x2C, 0x47, 0.85f),
                    foamColor = withAlpha(0xB0, 0xC4, 0xDE, 0.28f),
                    dp = dp,
                )

                val sandPath = Path().apply {
                    moveTo(0f, h * 0.86f)
                    quadTo(w * 0.28f, h * 0.80f, w * 0.56f, h * 0.85f)
                    quadTo(w * 0.82f, h * 0.89f, w, h * 0.82f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                canvas.drawPath(
                    sandPath,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f,
                            h * 0.80f,
                            0f,
                            h,
                            Color.rgb(0x28, 0x31, 0x3D),
                            Color.rgb(0x19, 0x20, 0x2B),
                            Shader.TileMode.CLAMP,
                        )
                    },
                )

                // Algas balançando
                val frondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3.5f * dp
                    strokeCap = Paint.Cap.ROUND
                }
                listOf(0.14f, 0.20f, 0.78f, 0.86f).forEachIndexed { idx, xFrac ->
                    val sway = sin(backWavePhase + idx * 1.1f) * 6f * dp
                    val bx = w * xFrac
                    val by = h * 0.88f
                    val frondH = (28 + (idx % 2) * 14) * dp
                    val frond = Path().apply {
                        moveTo(bx, by)
                        quadTo(bx + sway, by - frondH * 0.5f, bx - sway * 0.7f, by - frondH)
                    }
                    frondPaint.color = if (idx % 2 == 0) Color.rgb(0x1B, 0x5E, 0x5A) else Color.rgb(0x2E, 0x7D, 0x6F)
                    canvas.drawPath(frond, frondPaint)
                }

                // Seixos
                canvas.drawOval(
                    RectF(w * 0.28f, h * 0.90f, w * 0.28f + 18f * dp, h * 0.90f + 7f * dp),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x3E, 0x4A, 0x59) },
                )
                canvas.drawOval(
                    RectF(w * 0.64f, h * 0.91f, w * 0.64f + 14f * dp, h * 0.91f + 6f * dp),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x32, 0x3D, 0x4B) },
                )

                val sleepCx = w * 0.46f
                val sleepCy = h * 0.82f + bob * 1.2f * dp
                drawOceanShrimp(
                    canvas = canvas,
                    cx = sleepCx,
                    cy = sleepCy,
                    scale = 1.0f + bob * 0.025f,
                    tiltDeg = 8f,
                    wearingSunglasses = false,
                    sleeping = true,
                    knitCap = false,
                    antennaSway = bob * 2f,
                    dp = dp,
                    isDarkTheme = isDarkTheme,
                )

                val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1f * dp
                }
                for (i in 0..3) {
                    val p = (zzzPhase + i * 0.26f) % 1f
                    val bx = sleepCx + (18 + i * 6) * dp + sin(p * 2 * PI + i).toFloat() * 4f * dp
                    val by = sleepCy - 10f * dp - p * (h * 0.34f)
                    val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.55f
                    bubblePaint.color = withAlpha(0xB3, 0xE5, 0xFC, alpha)
                    canvas.drawCircle(bx, by, (2.4f + (i % 2) * 1.2f) * dp, bubblePaint)
                }

                for (i in 0..2) {
                    val p = (zzzPhase + i * 0.33f) % 1f
                    val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    val zx = sleepCx - 16f * dp - p * 18f * dp + i * 8f * dp
                    val zy = sleepCy - 18f * dp - p * 42f * dp
                    drawSleepZ(canvas, zx, zy, (7f + p * 4f) * dp, withAlpha(0xE3, 0xEC, 0xFF, alpha), dp)
                }
            }

            ShrimpWeatherScene.CLOUDY_DRIFT -> {
                drawVerticalGradient(
                    canvas,
                    w,
                    h,
                    0f,
                    h * 0.62f,
                    intArrayOf(
                        Color.rgb(0x45, 0x5A, 0x64),
                        Color.rgb(0x78, 0x90, 0x9C),
                        Color.rgb(0xB0, 0xBE, 0xC5),
                    ),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.24f + drift * 10f * dp,
                    h * 0.24f,
                    88f * dp,
                    32f * dp,
                    Color.rgb(0xEC, 0xEF, 0xF1),
                    Color.rgb(0xB0, 0xBE, 0xC5),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.72f - drift * 9f * dp,
                    h * 0.20f,
                    96f * dp,
                    34f * dp,
                    Color.rgb(0xE0, 0xE7, 0xEC),
                    Color.rgb(0x90, 0xA4, 0xAE),
                )
                if (isFog) {
                    val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(0xFF, 0xFF, 0xFF, 0.22f) }
                    listOf(0.40f, 0.49f).forEachIndexed { idx, fy ->
                        val dx = if (idx == 0) drift * 12f * dp else -drift * 10f * dp
                        canvas.drawRoundRect(
                            RectF(dx + w * 0.08f, h * fy, dx + w * 0.92f, h * fy + 8f * dp),
                            4f * dp,
                            4f * dp,
                            fogPaint,
                        )
                    }
                }
                val waterY = h * 0.58f
                drawOceanWaves(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY,
                    amplitude = 5f * dp,
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color.rgb(0x37, 0x47, 0x4F),
                    midColor = Color.rgb(0x45, 0x5A, 0x64),
                    frontColor = Color.rgb(0x26, 0x32, 0x38),
                    foamAlpha = 0.32f,
                    dp = dp,
                )
                drawSwimRingAndShrimp(
                    canvas = canvas,
                    cx = w * 0.46f,
                    cy = waterY + 2f * dp + bob * 3f * dp,
                    scale = 1.0f,
                    tiltDeg = bob * 4f,
                    wearingSunglasses = false,
                    knitCap = false,
                    antennaSway = bob * 4f,
                    dp = dp,
                    isDarkTheme = isDarkTheme,
                )
                drawSingleWaveBand(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY + 12f * dp,
                    amplitude = 4.5f * dp,
                    freq = 2.8f,
                    phase = wavePhase + 1.3f,
                    fillColor = withAlpha(0x37, 0x47, 0x4F, 0.72f),
                    foamColor = withAlpha(0xFF, 0xFF, 0xFF, 0.28f),
                    dp = dp,
                )
            }

            ShrimpWeatherScene.SNOW_OCEAN -> {
                drawVerticalGradient(
                    canvas,
                    w,
                    h,
                    0f,
                    h * 0.62f,
                    intArrayOf(
                        Color.rgb(0x33, 0x41, 0x55),
                        Color.rgb(0x64, 0x74, 0x8B),
                        Color.rgb(0xCB, 0xD5, 0xE1),
                    ),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.28f + drift * 8f * dp,
                    h * 0.21f,
                    86f * dp,
                    30f * dp,
                    Color.rgb(0xF1, 0xF5, 0xF9),
                    Color.rgb(0xCB, 0xD5, 0xE1),
                )
                drawBannerCloud(
                    canvas,
                    w * 0.74f - drift * 6f * dp,
                    h * 0.24f,
                    78f * dp,
                    28f * dp,
                    Color.rgb(0xE2, 0xE8, 0xF0),
                    Color.rgb(0x94, 0xA3, 0xB8),
                )

                val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0 until 20) {
                    val xSeed = ((i * 29) % 100) / 100f
                    val p = (fall + i * 0.17f) % 1f
                    val alpha = 0.68f * WeatherAnimationMath.particleEnvelope(p, 0.12f, 0.78f)
                    val fx = w * xSeed + sin(p * 2 * PI + i).toFloat() * 8f * dp
                    val fy = -6f * dp + p * (h * 0.86f + 6f * dp)
                    flakePaint.color = withAlpha(0xFF, 0xFF, 0xFF, alpha)
                    canvas.drawCircle(fx, fy, (1.6f + (i % 3) * 0.7f) * dp, flakePaint)
                }

                val waterY = h * 0.58f
                drawOceanWaves(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY,
                    amplitude = 5f * dp,
                    freq = 2.6f,
                    phase = wavePhase,
                    backPhase = backWavePhase,
                    backColor = Color.rgb(0x1E, 0x3A, 0x5F),
                    midColor = Color.rgb(0x2B, 0x54, 0x7E),
                    frontColor = Color.rgb(0x15, 0x2A, 0x45),
                    foamAlpha = 0.55f,
                    dp = dp,
                )
                drawSwimRingAndShrimp(
                    canvas = canvas,
                    cx = w * 0.44f,
                    cy = waterY + 2f * dp + bob * 3f * dp,
                    scale = 1.0f,
                    tiltDeg = bob * 4f,
                    wearingSunglasses = false,
                    knitCap = true,
                    antennaSway = bob * 4f,
                    dp = dp,
                    isDarkTheme = isDarkTheme,
                )
                drawSingleWaveBand(
                    canvas = canvas,
                    w = w,
                    h = h,
                    surfaceY = waterY + 12f * dp,
                    amplitude = 4.5f * dp,
                    freq = 2.8f,
                    phase = wavePhase + 1.5f,
                    fillColor = withAlpha(0x1E, 0x3A, 0x5F, 0.75f),
                    foamColor = withAlpha(0xE0, 0xF2, 0xFE, 0.45f),
                    dp = dp,
                )
            }
        }
    }

    private fun drawVerticalGradient(
        canvas: Canvas,
        w: Float,
        rectH: Float,
        startY: Float,
        endY: Float,
        colors: IntArray,
    ) {
        val paint = Paint().apply {
            shader = LinearGradient(0f, startY, 0f, endY, colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, rectH, paint)
    }

    private fun drawOceanWaves(
        canvas: Canvas,
        w: Float,
        h: Float,
        surfaceY: Float,
        amplitude: Float,
        freq: Float,
        phase: Float,
        backPhase: Float,
        backColor: Int,
        midColor: Int,
        frontColor: Int,
        foamAlpha: Float,
        dp: Float,
    ) {
        drawSingleWaveBand(canvas, w, h, surfaceY - 4f * dp, amplitude * 0.75f, freq * 0.9f, backPhase + 0.8f, backColor, withAlpha(0xFF, 0xFF, 0xFF, foamAlpha * 0.35f), dp)
        drawSingleWaveBand(canvas, w, h, surfaceY + 5f * dp, amplitude, freq, phase, midColor, withAlpha(0xFF, 0xFF, 0xFF, foamAlpha * 0.65f), dp)
        drawSingleWaveBand(canvas, w, h, surfaceY + 18f * dp, amplitude * 0.9f, freq * 1.15f, phase + 2.2f, frontColor, withAlpha(0xFF, 0xFF, 0xFF, foamAlpha * 0.45f), dp)
    }

    private fun drawSingleWaveBand(
        canvas: Canvas,
        w: Float,
        h: Float,
        surfaceY: Float,
        amplitude: Float,
        freq: Float,
        phase: Float,
        fillColor: Int,
        foamColor: Int,
        dp: Float,
    ) {
        val steps = 48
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
        canvas.drawPath(body, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
        canvas.drawPath(
            crest,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = foamColor
                style = Paint.Style.STROKE
                strokeWidth = 2f * dp
                strokeCap = Paint.Cap.ROUND
            },
        )
    }

    private fun drawSunDisc(canvas: Canvas, cx: Float, cy: Float, radius: Float, spinDeg: Float, dp: Float) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius * 2.2f,
                withAlpha(0xFF, 0xF5, 0x9D, 0.62f),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius * 2.2f, glowPaint)
        canvas.save()
        canvas.rotate(spinDeg, cx, cy)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0xFF, 0xD5, 0x4F)
            strokeWidth = 2.6f * dp
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            canvas.drawLine(
                cx + radius * 1.18f * cos(a).toFloat(),
                cy + radius * 1.18f * sin(a).toFloat(),
                cx + radius * 1.62f * cos(a).toFloat(),
                cy + radius * 1.62f * sin(a).toFloat(),
                rayPaint,
            )
        }
        canvas.restore()
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xFF, 0xCA, 0x28) })
    }

    private fun drawNightCrescent(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius * 2.0f,
                withAlpha(0xC5, 0xD8, 0xFF, 0.34f),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius * 2.0f, glowPaint)
        val disc = Path().apply { addOval(RectF(cx - radius, cy - radius, cx + radius, cy + radius), Path.Direction.CW) }
        val bite = Path().apply {
            addOval(RectF(cx - radius * 0.20f, cy - radius * 1.25f, cx + radius * 1.35f, cy + radius * 0.45f), Path.Direction.CW)
        }
        val crescent = Path().apply { op(disc, bite, Path.Op.DIFFERENCE) }
        canvas.drawPath(crescent, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xEA, 0xF0, 0xFF) })
    }

    private fun drawBannerCloud(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        width: Float,
        height: Float,
        topColor: Int,
        bottomColor: Int,
    ) {
        val pillH = height * 0.62f
        val left = centerX - width / 2f
        val pillTop = centerY - pillH * 0.35f
        val path = Path().apply {
            addRoundRect(
                RectF(left, pillTop, left + width, pillTop + pillH),
                pillH / 2f,
                pillH / 2f,
                Path.Direction.CW,
            )
            val r1 = height * 0.56f
            addOval(RectF(centerX - width * 0.14f - r1, pillTop - r1, centerX - width * 0.14f + r1, pillTop + r1), Path.Direction.CW)
            val r2 = height * 0.42f
            val c2y = pillTop + pillH * 0.14f
            addOval(RectF(centerX + width * 0.18f - r2, c2y - r2, centerX + width * 0.18f + r2, c2y + r2), Path.Direction.CW)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                centerY - height * 0.7f,
                0f,
                pillTop + pillH,
                topColor,
                bottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(path, paint)
    }

    private fun drawSwimRingAndShrimp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        tiltDeg: Float,
        wearingSunglasses: Boolean,
        knitCap: Boolean,
        antennaSway: Float,
        dp: Float,
        isDarkTheme: Boolean = true,
    ) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(tiltDeg)
        val u = 22f * dp * scale

        // Parte traseira da boia amarela
        canvas.drawOval(
            RectF(-u * 1.45f, -u * 0.30f, u * 1.45f, u * 0.60f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xFF, 0xD5, 0x4F) },
        )
        canvas.drawOval(
            RectF(-u * 0.76f, -u * 0.08f, u * 0.76f, u * 0.34f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(0x00, 0x83, 0x8F, 0.45f) },
        )

        // Camarão sentado dentro da boia
        drawOceanShrimp(
            canvas = canvas,
            cx = 0f,
            cy = -u * 0.28f,
            scale = scale * 0.96f,
            tiltDeg = -6f,
            wearingSunglasses = wearingSunglasses,
            sleeping = false,
            knitCap = knitCap,
            antennaSway = antennaSway,
            dp = dp,
            isDarkTheme = isDarkTheme,
        )

        // Frente da boia com listras vermelhas e branca
        val ringRect = RectF(-u * 1.45f, -u * 0.30f, u * 1.45f, u * 0.60f)
        canvas.drawArc(
            ringRect,
            0f,
            180f,
            false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(0xFF, 0xCA, 0x28)
                style = Paint.Style.STROKE
                strokeWidth = u * 0.42f
                strokeCap = Paint.Cap.ROUND
            },
        )
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = u * 0.42f
        }
        stripePaint.color = Color.rgb(0xFF, 0x52, 0x52)
        canvas.drawArc(ringRect, 16f, 24f, false, stripePaint)
        stripePaint.color = Color.WHITE
        canvas.drawArc(ringRect, 76f, 28f, false, stripePaint)
        stripePaint.color = Color.rgb(0xFF, 0x52, 0x52)
        canvas.drawArc(ringRect, 138f, 24f, false, stripePaint)
        canvas.restore()
    }

    private fun drawOceanShrimp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        scale: Float,
        tiltDeg: Float,
        wearingSunglasses: Boolean,
        sleeping: Boolean,
        knitCap: Boolean,
        antennaSway: Float,
        dp: Float,
        isDarkTheme: Boolean = true,
    ) {
        val bodyColor = if (isDarkTheme) Color.rgb(0xFF, 0x70, 0x43) else Color.rgb(0x5A, 0x5E, 0x66)
        val shadeColor = if (isDarkTheme) Color.rgb(0xE6, 0x4A, 0x19) else Color.rgb(0x3E, 0x41, 0x47)
        val seamColor = if (isDarkTheme) Color.rgb(0xBF, 0x36, 0x0C) else Color.rgb(0x2B, 0x2E, 0x33)
        val seamStrokeColor = if (isDarkTheme) withAlpha(0xBF, 0x36, 0x0C, 0.65f) else withAlpha(0x2B, 0x2E, 0x33, 0.65f)
        val highlightFillColor = if (isDarkTheme) withAlpha(0xFF, 0xAB, 0x91, 0.52f) else withAlpha(0x8B, 0x90, 0x9A, 0.52f)
        val smileColor = if (isDarkTheme) Color.rgb(0x3E, 0x27, 0x23) else Color.rgb(0x1F, 0x21, 0x26)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(tiltDeg)
        val u = 22f * dp * scale

        // Antenas balançando
        val swayPx = antennaSway * dp * 0.4f
        val ant1 = Path().apply {
            moveTo(u * 0.36f, -u * 0.56f)
            quadTo(u * 0.85f, -u * 1.10f + swayPx, u * 1.35f, -u * 0.90f + swayPx * 1.3f)
        }
        val ant2 = Path().apply {
            moveTo(u * 0.42f, -u * 0.44f)
            quadTo(u * 0.95f, -u * 0.72f - swayPx * 0.5f, u * 1.38f, -u * 0.42f + swayPx)
        }
        canvas.drawPath(
            ant1,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shadeColor
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * dp
                strokeCap = Paint.Cap.ROUND
            },
        )
        canvas.drawPath(
            ant2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shadeColor
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * dp
                strokeCap = Paint.Cap.ROUND
            },
        )

        // Leque da cauda
        val tail = Path().apply {
            moveTo(-u * 0.82f, u * 0.14f)
            quadTo(-u * 1.32f, -u * 0.18f, -u * 1.24f, u * 0.24f)
            quadTo(-u * 1.18f, u * 0.48f, -u * 0.82f, u * 0.24f)
            close()
        }
        canvas.drawPath(tail, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor })
        canvas.drawPath(
            tail,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = seamColor
                style = Paint.Style.STROKE
                strokeWidth = 1f * dp
            },
        )

        // Segmentos abdominais curvos e cabeça
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor }
        val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadeColor }
        canvas.drawOval(RectF(-u * 0.92f, -u * 0.20f, -u * 0.30f, u * 0.36f), bodyPaint)
        canvas.drawOval(RectF(-u * 0.62f, -u * 0.36f, u * 0.04f, u * 0.30f), shadePaint)
        canvas.drawOval(RectF(-u * 0.30f, -u * 0.54f, u * 0.42f, u * 0.22f), bodyPaint)
        canvas.drawOval(RectF(-u * 0.04f, -u * 0.72f, u * 0.78f, u * 0.02f), bodyPaint)

        // Contornos dos segmentos
        val seamStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = seamStrokeColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * dp
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(-u * 0.62f, -u * 0.36f, u * 0.04f, u * 0.30f), 115f, 130f, false, seamStroke)
        canvas.drawArc(RectF(-u * 0.30f, -u * 0.54f, u * 0.42f, u * 0.22f), 110f, 135f, false, seamStroke)

        // Brilho dorsal suave
        canvas.drawOval(
            RectF(u * 0.06f, -u * 0.62f, u * 0.48f, -u * 0.46f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = highlightFillColor },
        )

        // Perninhas discretas
        val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = seamColor
            strokeWidth = 1.6f * dp
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0..2) {
            val lx = (0.04f + i * 0.18f) * u
            canvas.drawLine(lx, u * 0.02f, lx + u * 0.14f, u * 0.24f, legPaint)
        }

        // Rosto
        when {
            wearingSunglasses -> {
                canvas.drawLine(
                    u * 0.16f,
                    -u * 0.40f,
                    u * 0.76f,
                    -u * 0.40f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(0x11, 0x18, 0x27)
                        strokeWidth = 2f * dp
                    },
                )
                val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x0F, 0x17, 0x2A) }
                canvas.drawRoundRect(RectF(u * 0.20f, -u * 0.47f, u * 0.44f, -u * 0.30f), 3f * dp, 3f * dp, lensPaint)
                canvas.drawRoundRect(RectF(u * 0.49f, -u * 0.47f, u * 0.73f, -u * 0.30f), 3f * dp, 3f * dp, lensPaint)

                val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(0xFF, 0xFF, 0xFF, 0.72f)
                    strokeWidth = 1.2f * dp
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(u * 0.24f, -u * 0.43f, u * 0.30f, -u * 0.34f, glint)
                canvas.drawLine(u * 0.53f, -u * 0.43f, u * 0.59f, -u * 0.34f, glint)

                canvas.drawArc(
                    RectF(u * 0.38f, -u * 0.24f, u * 0.60f, -u * 0.12f),
                    15f,
                    140f,
                    false,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = smileColor
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f * dp
                        strokeCap = Paint.Cap.ROUND
                    },
                )
            }

            sleeping -> {
                canvas.drawArc(
                    RectF(u * 0.36f, -u * 0.44f, u * 0.58f, -u * 0.30f),
                    195f,
                    150f,
                    false,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(0x26, 0x18, 0x15)
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f * dp
                        strokeCap = Paint.Cap.ROUND
                    },
                )
            }

            else -> {
                val eyeX = u * 0.48f
                val eyeY = -u * 0.42f
                canvas.drawCircle(eyeX, eyeY, u * 0.085f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0x16, 0x11, 0x0F) })
                canvas.drawCircle(eyeX + u * 0.025f, eyeY - u * 0.025f, u * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            }
        }

        if (knitCap) {
            val capPath = Path().apply {
                moveTo(u * 0.04f, -u * 0.62f)
                quadTo(u * 0.34f, -u * 1.15f, u * 0.68f, -u * 0.62f)
                close()
            }
            canvas.drawPath(capPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xD3, 0x2F, 0x2F) })
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(RectF(u * 0.02f, -u * 0.68f, u * 0.70f, -u * 0.54f), 4f * dp, 4f * dp, whitePaint)
            canvas.drawCircle(u * 0.36f, -u * 0.98f, u * 0.11f, whitePaint)
        }
        canvas.restore()
    }

    private fun drawSleepZ(canvas: Canvas, ox: Float, oy: Float, sz: Float, color: Int, dp: Float) {
        val p = Path().apply {
            moveTo(ox, oy)
            lineTo(ox + sz, oy)
            lineTo(ox, oy + sz)
            lineTo(ox + sz, oy + sz)
        }
        canvas.drawPath(
            p,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * dp
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            },
        )
    }

    private fun withAlpha(r: Int, g: Int, b: Int, alpha: Float): Int =
        Color.argb((alpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255), r, g, b)
}
