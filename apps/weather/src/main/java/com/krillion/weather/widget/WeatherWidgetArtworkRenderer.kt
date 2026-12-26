package com.krillion.weather.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.krillion.weather.model.ShrimpWeatherScene
import com.krillion.weather.model.WeatherAstronomyEngine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renderiza fundos leves em Bitmap para os RemoteViews dos widgets de Clima:
 * - cor sólida com transparência exata
 * - 4 quadros em RGB_565 (~312 KB total) do camarão Krillion no mar para animação via ViewFlipper
 */
object WeatherWidgetArtworkRenderer {
    fun renderSolidBackgroundBitmap(
        colorHex: String,
        opacityPct: Int,
        widthPx: Int = 240,
        heightPx: Int = 140,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val (r, g, b) = WeatherWidgetConfigStore.parseRgb(colorHex)
        val alpha = (opacityPct.coerceIn(0, 100) * 255 / 100).coerceIn(0, 255)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, r, g, b)
            style = Paint.Style.FILL
        }
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        canvas.drawRoundRect(rect, 28f, 28f, paint)

        val borderAlpha = if (alpha < 25) 45 else 65
        val borderColor = if (WeatherWidgetConfigStore.isLightColorHex(colorHex)) {
            Color.argb(borderAlpha, 0, 0, 0)
        } else {
            Color.argb(borderAlpha, 255, 255, 255)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(RectF(1f, 1f, widthPx - 1f, heightPx - 1f), 28f, 28f, strokePaint)
        return bmp
    }

    fun renderShrimpSceneFrames(
        weatherCode: Int,
        isDay: Boolean,
        scrimAlphaPct: Int = 34,
        widthPx: Int = 280,
        heightPx: Int = 140,
        frameCount: Int = 4,
    ): List<Bitmap> {
        val scene = WeatherAstronomyEngine.resolveShrimpScene(weatherCode, isDay)
        val isThunder = weatherCode in 95..99
        return (0 until frameCount).map { frameIdx ->
            val phase = (frameIdx.toFloat() / frameCount.toFloat()) * (2f * PI.toFloat())
            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            drawShrimpFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), scene, phase, frameIdx, isThunder)
            // Scrim sutil para manter contraste nítido no texto do widget
            val scrimAlpha = (scrimAlphaPct.coerceIn(0, 80) * 255 / 100)
            val scrimPaint = Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    heightPx.toFloat(),
                    Color.argb((scrimAlpha * 0.72f).toInt(), 8, 12, 20),
                    Color.argb(scrimAlpha, 8, 12, 20),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), scrimPaint)
            bmp
        }
    }

    private fun drawShrimpFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        scene: ShrimpWeatherScene,
        phase: Float,
        frameIdx: Int,
        isThunder: Boolean,
    ) {
        val bob = sin(phase) * (h * 0.032f)
        val waterY = h * 0.60f

        when (scene) {
            ShrimpWeatherScene.SUNNY_FLOAT -> {
                drawSky(canvas, w, h, Color.rgb(21, 101, 192), Color.rgb(129, 212, 250))
                drawSun(canvas, w * 0.84f, h * 0.28f, h * 0.14f, phase)
                drawCloud(canvas, w * 0.24f + sin(phase) * 8f, h * 0.24f, w * 0.18f, Color.WHITE)
                drawWaves(canvas, w, h, waterY, 5f, phase, Color.rgb(2, 136, 209), Color.rgb(0, 96, 100))
                drawMiniSwimRingShrimp(canvas, w * 0.72f, waterY + bob, h * 0.0085f, sunglasses = true, winterHat = false)
            }

            ShrimpWeatherScene.RAIN_STORM -> {
                val flash = isThunder && frameIdx == 2
                val top = if (flash) Color.rgb(71, 85, 105) else Color.rgb(15, 23, 42)
                val bot = if (flash) Color.rgb(100, 116, 139) else Color.rgb(51, 65, 85)
                drawSky(canvas, w, h, top, bot)
                drawCloud(canvas, w * 0.30f, h * 0.18f, w * 0.22f, Color.rgb(71, 85, 105))
                drawCloud(canvas, w * 0.74f, h * 0.20f, w * 0.24f, Color.rgb(51, 65, 85))
                if (flash) {
                    val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(255, 241, 118)
                        strokeWidth = 3f
                        style = Paint.Style.STROKE
                    }
                    val bolt = Path().apply {
                        moveTo(w * 0.62f, h * 0.14f)
                        lineTo(w * 0.58f, h * 0.34f)
                        lineTo(w * 0.64f, h * 0.34f)
                        lineTo(w * 0.59f, h * 0.56f)
                    }
                    canvas.drawPath(bolt, boltPaint)
                }
                drawRain(canvas, w, h, frameIdx)
                drawWaves(canvas, w, h, waterY, 9f, phase, Color.rgb(30, 58, 95), Color.rgb(15, 23, 42))
                drawMiniSwimRingShrimp(canvas, w * 0.76f, waterY + bob * 1.4f, h * 0.0080f, sunglasses = false, winterHat = false)
            }

            ShrimpWeatherScene.NIGHT_SLEEP -> {
                drawSky(canvas, w, h, Color.rgb(9, 13, 30), Color.rgb(24, 34, 64))
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val stars = listOf(0.14f to 0.18f, 0.28f to 0.12f, 0.44f to 0.22f, 0.64f to 0.14f, 0.90f to 0.24f)
                stars.forEachIndexed { idx, (sx, sy) ->
                    starPaint.alpha = if ((idx + frameIdx) % 2 == 0) 220 else 120
                    canvas.drawCircle(w * sx, h * sy, 2f, starPaint)
                }
                // Lua
                val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 248, 214) }
                canvas.drawCircle(w * 0.84f, h * 0.26f, h * 0.13f, moonPaint)
                val seaBottom = h * 0.58f
                drawWaves(canvas, w, h, seaBottom, 3f, phase, Color.rgb(17, 36, 68), Color.rgb(10, 19, 41))
                // Camarão dormindo + bolhas + Z
                drawSleepingShrimp(canvas, w * 0.76f, h * 0.78f + bob * 0.4f, h * 0.008f, frameIdx)
            }

            ShrimpWeatherScene.SNOW_OCEAN -> {
                drawSky(canvas, w, h, Color.rgb(69, 90, 100), Color.rgb(207, 216, 220))
                drawCloud(canvas, w * 0.35f + sin(phase) * 5f, h * 0.22f, w * 0.22f, Color.rgb(236, 239, 241))
                val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                for (i in 0..11) {
                    val fx = ((i * 29 + frameIdx * 11) % w.toInt()).toFloat()
                    val fy = ((i * 37 + frameIdx * 28) % h.toInt()).toFloat()
                    canvas.drawCircle(fx, fy, 2.2f, flakePaint)
                }
                drawWaves(canvas, w, h, waterY, 4f, phase, Color.rgb(96, 125, 139), Color.rgb(55, 71, 79))
                drawMiniSwimRingShrimp(canvas, w * 0.74f, waterY + bob, h * 0.0084f, sunglasses = false, winterHat = true)
            }

            ShrimpWeatherScene.CLOUDY_DRIFT -> {
                drawSky(canvas, w, h, Color.rgb(55, 71, 79), Color.rgb(144, 164, 174))
                drawCloud(canvas, w * 0.28f + sin(phase) * 7f, h * 0.24f, w * 0.22f, Color.rgb(236, 239, 241))
                drawCloud(canvas, w * 0.72f - cos(phase) * 6f, h * 0.22f, w * 0.20f, Color.rgb(207, 216, 220))
                drawWaves(canvas, w, h, waterY, 4.5f, phase, Color.rgb(69, 90, 100), Color.rgb(38, 50, 56))
                drawMiniSwimRingShrimp(canvas, w * 0.73f, waterY + bob, h * 0.0084f, sunglasses = false, winterHat = false)
            }
        }
    }

    private fun drawSky(canvas: Canvas, w: Float, h: Float, top: Int, bot: Int) {
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h * 0.7f, top, bot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float, phase: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(80, 255, 241, 118) }
        canvas.drawCircle(cx, cy, r * 1.45f, glow)
        val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 213, 79) }
        canvas.drawCircle(cx, cy, r, disc)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 224, 130)
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0..7) {
            val a = phase * 0.25f + i * (PI.toFloat() / 4f)
            canvas.drawLine(
                cx + cos(a) * r * 1.2f,
                cy + sin(a) * r * 1.2f,
                cx + cos(a) * r * 1.65f,
                cy + sin(a) * r * 1.65f,
                rayPaint,
            )
        }
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, w: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawCircle(cx - w * 0.28f, cy + w * 0.08f, w * 0.22f, paint)
        canvas.drawCircle(cx, cy - w * 0.06f, w * 0.28f, paint)
        canvas.drawCircle(cx + w * 0.28f, cy + w * 0.08f, w * 0.20f, paint)
        canvas.drawRect(cx - w * 0.30f, cy + w * 0.06f, cx + w * 0.28f, cy + w * 0.28f, paint)
    }

    private fun drawRain(canvas: Canvas, w: Float, h: Float, frameIdx: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 186, 230, 253)
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0..15) {
            val rx = ((i * 23 + frameIdx * 15) % w.toInt()).toFloat()
            val ry = ((i * 19 + frameIdx * 34) % h.toInt()).toFloat()
            canvas.drawLine(rx, ry, rx - 7f, ry + 14f, paint)
        }
    }

    private fun drawWaves(
        canvas: Canvas,
        w: Float,
        h: Float,
        surfaceY: Float,
        amp: Float,
        phase: Float,
        backColor: Int,
        frontColor: Int,
    ) {
        val backPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w + 10f) {
                val y = surfaceY - 4f + sin((x / w) * 2.2f * PI.toFloat() * 2f + phase) * amp
                lineTo(x, y)
                x += 10f
            }
            lineTo(w, h)
            close()
        }
        canvas.drawPath(backPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = backColor })

        val frontPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w + 10f) {
                val y = surfaceY + 8f + cos((x / w) * 2.0f * PI.toFloat() * 2f + phase * 1.2f) * (amp * 0.85f)
                lineTo(x, y)
                x += 10f
            }
            lineTo(w, h)
            close()
        }
        canvas.drawPath(frontPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frontColor })
    }

    private fun drawMiniSwimRingShrimp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        sunglasses: Boolean,
        winterHat: Boolean,
    ) {
        // Boia coral e branca
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 112, 67) }
        val ringRect = RectF(cx - 22f * s, cy - 6f * s, cx + 22f * s, cy + 10f * s)
        canvas.drawOval(ringRect, ring)
        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRect(cx - 6f * s, cy - 5f * s, cx + 2f * s, cy + 9f * s, stripe)

        // Camarão laranja acima da boia
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 122, 61) }
        canvas.drawCircle(cx, cy - 11f * s, 10f * s, body)
        canvas.drawCircle(cx - 8f * s, cy - 5f * s, 7f * s, body)

        if (sunglasses) {
            val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 23, 42) }
            canvas.drawRect(cx - 5f * s, cy - 15f * s, cx + 2f * s, cy - 10f * s, shade)
            canvas.drawRect(cx + 3f * s, cy - 15f * s, cx + 10f * s, cy - 10f * s, shade)
        } else {
            val eye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 18, 14) }
            canvas.drawCircle(cx + 4f * s, cy - 13f * s, 2.4f * s, eye)
        }
        if (winterHat) {
            val hat = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 83, 80) }
            canvas.drawArc(
                RectF(cx - 10f * s, cy - 26f * s, cx + 10f * s, cy - 12f * s),
                180f,
                180f,
                true,
                hat,
            )
            canvas.drawCircle(cx, cy - 27f * s, 3f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }
    }

    private fun drawSleepingShrimp(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        s: Float,
        frameIdx: Int,
    ) {
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 122, 61) }
        canvas.drawOval(RectF(cx - 18f * s, cy - 10f * s, cx + 16f * s, cy + 10f * s), body)
        val eyeLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 18, 14)
            strokeWidth = 2f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx + 4f * s, cy - 2f * s, cx + 10f * s, cy - 2f * s, eyeLine)
        // "z Z" subindo entre frames
        val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 224, 242, 254)
            textSize = 14f * s
        }
        val lift = frameIdx * 4f * s
        canvas.drawText("z", cx + 14f * s, cy - 12f * s - lift * 0.6f, zPaint)
        zPaint.textSize = 18f * s
        canvas.drawText("Z", cx + 22f * s, cy - 24f * s - lift, zPaint)
    }
}
