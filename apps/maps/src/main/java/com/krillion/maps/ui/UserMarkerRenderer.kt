package com.krillion.maps.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.krillion.maps.model.UserMarkerStyle

/**
 * Renderizador vetorial puro Android Canvas dos 12 avatares do usuario (7 em 2D + 5 em 3D),
 * incluindo o camarao Krillion 2D e 3D. Produz Bitmaps nitidos para o MapLibre e para a tela de selecao.
 */
object UserMarkerRenderer {
    fun renderBitmap(
        style: UserMarkerStyle,
        accentHex: String = "#FF6D1A",
        sizePx: Int = 160,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val accent = runCatching { Color.parseColor(accentHex) }.getOrDefault(Color.parseColor("#FF6D1A"))
        val darkAccent = blend(accent, Color.BLACK, 0.35f)
        val lightAccent = blend(accent, Color.WHITE, 0.32f)

        val cx = sizePx * 0.5f
        val cy = sizePx * 0.5f
        val u = sizePx / 100f

        when (style) {
            UserMarkerStyle.NAV_ARROW_2D -> drawArrow2D(canvas, cx, cy, u, accent, darkAccent)
            UserMarkerStyle.DOT_PULSE_2D -> drawDotPulse2D(canvas, cx, cy, u, accent, lightAccent)
            UserMarkerStyle.CAR_2D -> drawCar2D(canvas, cx, cy, u, accent, darkAccent)
            UserMarkerStyle.MOTO_2D -> drawMoto2D(canvas, cx, cy, u, accent, darkAccent)
            UserMarkerStyle.BIKE_2D -> drawBike2D(canvas, cx, cy, u, accent, darkAccent)
            UserMarkerStyle.WALKER_2D -> drawWalker2D(canvas, cx, cy, u, accent)
            UserMarkerStyle.SHRIMP_2D -> drawShrimp(canvas, cx, cy, u, accent, darkAccent, lightAccent, is3d = false)
            UserMarkerStyle.ARROW_3D -> drawArrow3D(canvas, cx, cy, u, accent, darkAccent, lightAccent)
            UserMarkerStyle.CAR_3D -> drawCar3D(canvas, cx, cy, u, accent, darkAccent, lightAccent)
            UserMarkerStyle.MOTO_3D -> drawMoto3D(canvas, cx, cy, u, accent, darkAccent, lightAccent)
            UserMarkerStyle.PLANE_3D -> drawPlane3D(canvas, cx, cy, u, accent, darkAccent, lightAccent)
            UserMarkerStyle.SHRIMP_3D -> drawShrimp(canvas, cx, cy, u, accent, darkAccent, lightAccent, is3d = true)
        }
        return bmp
    }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private fun blend(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun drawGroundShadow(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float) {
        canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), fillPaint(Color.argb(85, 0, 0, 0)))
    }

    private fun drawArrow2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int) {
        c.drawCircle(cx, cy, 34 * u, fillPaint(Color.argb(42, Color.red(accent), Color.green(accent), Color.blue(accent))))
        val p = Path().apply {
            moveTo(cx, cy - 30 * u)
            lineTo(cx + 22 * u, cy + 24 * u)
            lineTo(cx, cy + 12 * u)
            lineTo(cx - 22 * u, cy + 24 * u)
            close()
        }
        c.drawPath(p, fillPaint(accent))
        c.drawPath(p, strokePaint(Color.WHITE, 4 * u))
        val crease = Path().apply {
            moveTo(cx, cy - 26 * u)
            lineTo(cx, cy + 11 * u)
        }
        c.drawPath(crease, strokePaint(dark, 1.8f * u))
    }

    private fun drawDotPulse2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, light: Int) {
        c.drawCircle(cx, cy, 38 * u, fillPaint(Color.argb(40, Color.red(accent), Color.green(accent), Color.blue(accent))))
        val cone = Path().apply {
            moveTo(cx, cy)
            lineTo(cx - 22 * u, cy - 38 * u)
            arcTo(RectF(cx - 28 * u, cy - 42 * u, cx + 28 * u, cy - 16 * u), 210f, 120f)
            close()
        }
        c.drawPath(cone, fillPaint(Color.argb(110, Color.red(light), Color.green(light), Color.blue(light))))
        c.drawCircle(cx, cy, 20 * u, fillPaint(Color.WHITE))
        c.drawCircle(cx, cy, 14 * u, fillPaint(accent))
    }

    private fun drawCar2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int) {
        drawGroundShadow(c, cx, cy + 2 * u, 20 * u, 33 * u)
        val body = RectF(cx - 17 * u, cy - 30 * u, cx + 17 * u, cy + 30 * u)
        c.drawRoundRect(body, 9 * u, 9 * u, fillPaint(accent))
        c.drawRoundRect(body, 9 * u, 9 * u, strokePaint(Color.WHITE, 2.8f * u))
        // Windshield & rear glass
        c.drawRoundRect(RectF(cx - 12 * u, cy - 17 * u, cx + 12 * u, cy - 4 * u), 4 * u, 4 * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawRoundRect(RectF(cx - 11 * u, cy + 12 * u, cx + 11 * u, cy + 21 * u), 3 * u, 3 * u, fillPaint(Color.parseColor("#1E293B")))
        // Headlights
        c.drawRoundRect(RectF(cx - 13 * u, cy - 29 * u, cx - 5 * u, cy - 25 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#FEF08A")))
        c.drawRoundRect(RectF(cx + 5 * u, cy - 29 * u, cx + 13 * u, cy - 25 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#FEF08A")))
        c.drawRoundRect(RectF(cx - 10 * u, cy - 4 * u, cx + 10 * u, cy + 11 * u), 3 * u, 3 * u, fillPaint(dark))
    }

    private fun drawMoto2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int) {
        drawGroundShadow(c, cx, cy + 2 * u, 13 * u, 30 * u)
        // Wheels
        c.drawRoundRect(RectF(cx - 4.5f * u, cy - 30 * u, cx + 4.5f * u, cy - 12 * u), 4 * u, 4 * u, fillPaint(Color.parseColor("#111827")))
        c.drawRoundRect(RectF(cx - 5 * u, cy + 12 * u, cx + 5 * u, cy + 30 * u), 4 * u, 4 * u, fillPaint(Color.parseColor("#111827")))
        // Handlebars
        c.drawLine(cx - 16 * u, cy - 12 * u, cx + 16 * u, cy - 12 * u, strokePaint(Color.WHITE, 4 * u))
        c.drawLine(cx - 16 * u, cy - 12 * u, cx + 16 * u, cy - 12 * u, strokePaint(dark, 2.2f * u))
        // Body
        val body = RectF(cx - 9 * u, cy - 16 * u, cx + 9 * u, cy + 18 * u)
        c.drawRoundRect(body, 7 * u, 7 * u, fillPaint(accent))
        c.drawRoundRect(body, 7 * u, 7 * u, strokePaint(Color.WHITE, 2.2f * u))
        // Helmet
        c.drawCircle(cx, cy - 2 * u, 8 * u, fillPaint(Color.WHITE))
        c.drawCircle(cx, cy - 4 * u, 4.5f * u, fillPaint(Color.parseColor("#0F172A")))
    }

    private fun drawBike2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int) {
        c.drawCircle(cx, cy, 26 * u, fillPaint(Color.argb(40, Color.red(accent), Color.green(accent), Color.blue(accent))))
        c.drawRoundRect(RectF(cx - 2.6f * u, cy - 28 * u, cx + 2.6f * u, cy + 28 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#1F2937")))
        c.drawLine(cx - 17 * u, cy - 14 * u, cx + 17 * u, cy - 14 * u, strokePaint(Color.WHITE, 4.5f * u))
        c.drawLine(cx - 17 * u, cy - 14 * u, cx + 17 * u, cy - 14 * u, strokePaint(dark, 2.4f * u))
        c.drawCircle(cx, cy + 1 * u, 11 * u, fillPaint(accent))
        c.drawCircle(cx, cy + 1 * u, 11 * u, strokePaint(Color.WHITE, 2.6f * u))
        c.drawLine(cx, cy - 8 * u, cx, cy + 8 * u, strokePaint(Color.WHITE, 2 * u))
    }

    private fun drawWalker2D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int) {
        c.drawCircle(cx, cy, 28 * u, fillPaint(Color.argb(45, Color.red(accent), Color.green(accent), Color.blue(accent))))
        val dir = Path().apply {
            moveTo(cx, cy - 29 * u)
            lineTo(cx + 11 * u, cy - 14 * u)
            lineTo(cx - 11 * u, cy - 14 * u)
            close()
        }
        c.drawPath(dir, fillPaint(accent))
        // Shoulders
        c.drawOval(RectF(cx - 16 * u, cy - 7 * u, cx + 16 * u, cy + 11 * u), fillPaint(accent))
        c.drawOval(RectF(cx - 16 * u, cy - 7 * u, cx + 16 * u, cy + 11 * u), strokePaint(Color.WHITE, 2.5f * u))
        // Head
        c.drawCircle(cx, cy, 9.5f * u, fillPaint(Color.WHITE))
        c.drawCircle(cx, cy, 6.2f * u, fillPaint(Color.parseColor("#0F172A")))
    }

    private fun drawArrow3D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int, light: Int) {
        drawGroundShadow(c, cx, cy + 14 * u, 28 * u, 18 * u)
        // Base extruded side wall
        val leftWall = Path().apply {
            moveTo(cx, cy - 30 * u)
            lineTo(cx - 26 * u, cy + 18 * u)
            lineTo(cx - 26 * u, cy + 28 * u)
            lineTo(cx, cy + 18 * u)
            lineTo(cx, cy + 8 * u)
            close()
        }
        val rightWall = Path().apply {
            moveTo(cx, cy - 30 * u)
            lineTo(cx + 26 * u, cy + 18 * u)
            lineTo(cx + 26 * u, cy + 28 * u)
            lineTo(cx, cy + 18 * u)
            lineTo(cx, cy + 8 * u)
            close()
        }
        c.drawPath(leftWall, fillPaint(dark))
        c.drawPath(rightWall, fillPaint(blend(dark, Color.BLACK, 0.3f)))
        // Top facets
        val leftTop = Path().apply {
            moveTo(cx, cy - 32 * u)
            lineTo(cx - 26 * u, cy + 18 * u)
            lineTo(cx, cy + 8 * u)
            close()
        }
        val rightTop = Path().apply {
            moveTo(cx, cy - 32 * u)
            lineTo(cx + 26 * u, cy + 18 * u)
            lineTo(cx, cy + 8 * u)
            close()
        }
        c.drawPath(leftTop, fillPaint(light))
        c.drawPath(rightTop, fillPaint(accent))
        c.drawPath(leftTop, strokePaint(Color.WHITE, 2.2f * u))
        c.drawPath(rightTop, strokePaint(Color.WHITE, 2.2f * u))
    }

    private fun drawCar3D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int, light: Int) {
        drawGroundShadow(c, cx, cy + 14 * u, 25 * u, 30 * u)
        // Wheels peeking slightly
        c.drawRoundRect(RectF(cx - 22 * u, cy - 16 * u, cx - 15 * u, cy - 2 * u), 3 * u, 3 * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawRoundRect(RectF(cx + 15 * u, cy - 16 * u, cx + 22 * u, cy - 2 * u), 3 * u, 3 * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawRoundRect(RectF(cx - 22 * u, cy + 8 * u, cx - 15 * u, cy + 22 * u), 3 * u, 3 * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawRoundRect(RectF(cx + 15 * u, cy + 8 * u, cx + 22 * u, cy + 22 * u), 3 * u, 3 * u, fillPaint(Color.parseColor("#0F172A")))
        // Lower chassis extrusion
        c.drawRoundRect(RectF(cx - 19 * u, cy - 24 * u, cx + 19 * u, cy + 28 * u), 9 * u, 11 * u, fillPaint(dark))
        // Upper painted deck
        val deck = RectF(cx - 19 * u, cy - 30 * u, cx + 19 * u, cy + 20 * u)
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - 19 * u, cy - 30 * u, cx + 19 * u, cy + 20 * u, light, accent, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(deck, 9 * u, 10 * u, bodyPaint)
        c.drawRoundRect(deck, 9 * u, 10 * u, strokePaint(Color.WHITE, 2 * u))
        // Cabin / glass
        c.drawRoundRect(RectF(cx - 13 * u, cy - 16 * u, cx + 13 * u, cy + 12 * u), 6 * u, 6 * u, fillPaint(Color.parseColor("#0F172A")))
        // Roof panel
        c.drawRoundRect(RectF(cx - 11 * u, cy - 6 * u, cx + 11 * u, cy + 8 * u), 4 * u, 4 * u, fillPaint(light))
        // Headlight beams
        c.drawRoundRect(RectF(cx - 14 * u, cy - 29 * u, cx - 6 * u, cy - 24 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#FEF08A")))
        c.drawRoundRect(RectF(cx + 6 * u, cy - 29 * u, cx + 14 * u, cy - 24 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#FEF08A")))
        // Taillights
        c.drawRoundRect(RectF(cx - 14 * u, cy + 21 * u, cx - 5 * u, cy + 25 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#EF4444")))
        c.drawRoundRect(RectF(cx + 5 * u, cy + 21 * u, cx + 14 * u, cy + 25 * u), 2 * u, 2 * u, fillPaint(Color.parseColor("#EF4444")))
    }

    private fun drawMoto3D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int, light: Int) {
        drawGroundShadow(c, cx, cy + 16 * u, 15 * u, 26 * u)
        // Rear & front tires
        c.drawRoundRect(RectF(cx - 5.5f * u, cy + 8 * u, cx + 5.5f * u, cy + 30 * u), 5 * u, 5 * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawRoundRect(RectF(cx - 4.5f * u, cy - 32 * u, cx + 4.5f * u, cy - 14 * u), 4 * u, 4 * u, fillPaint(Color.parseColor("#0F172A")))
        // Fairing
        c.drawRoundRect(RectF(cx - 11 * u, cy - 18 * u, cx + 11 * u, cy + 18 * u), 9 * u, 9 * u, fillPaint(dark))
        c.drawRoundRect(RectF(cx - 10 * u, cy - 22 * u, cx + 10 * u, cy + 12 * u), 8 * u, 8 * u, fillPaint(accent))
        c.drawLine(cx - 18 * u, cy - 14 * u, cx + 18 * u, cy - 14 * u, strokePaint(Color.WHITE, 4 * u))
        // Rider helmet 3D sphere
        c.drawCircle(cx, cy - 2 * u, 11 * u, fillPaint(light))
        c.drawCircle(cx, cy - 2 * u, 11 * u, strokePaint(Color.WHITE, 2 * u))
        c.drawArc(RectF(cx - 7 * u, cy - 11 * u, cx + 7 * u, cy - 1 * u), 180f, 180f, true, fillPaint(Color.parseColor("#0F172A")))
    }

    private fun drawPlane3D(c: Canvas, cx: Float, cy: Float, u: Float, accent: Int, dark: Int, light: Int) {
        drawGroundShadow(c, cx + 5 * u, cy + 14 * u, 32 * u, 18 * u)
        // Wings
        val wings = Path().apply {
            moveTo(cx, cy - 10 * u)
            lineTo(cx + 38 * u, cy + 8 * u)
            lineTo(cx + 38 * u, cy + 15 * u)
            lineTo(cx + 6 * u, cy + 6 * u)
            lineTo(cx - 6 * u, cy + 6 * u)
            lineTo(cx - 38 * u, cy + 15 * u)
            lineTo(cx - 38 * u, cy + 8 * u)
            close()
        }
        c.drawPath(wings, fillPaint(dark))
        c.drawPath(wings, strokePaint(Color.WHITE, 1.8f * u))
        // Tail wings
        val tail = Path().apply {
            moveTo(cx, cy + 18 * u)
            lineTo(cx + 16 * u, cy + 28 * u)
            lineTo(cx + 16 * u, cy + 32 * u)
            lineTo(cx, cy + 26 * u)
            lineTo(cx - 16 * u, cy + 32 * u)
            lineTo(cx - 16 * u, cy + 28 * u)
            close()
        }
        c.drawPath(tail, fillPaint(accent))
        // Fuselage
        val body = Path().apply {
            moveTo(cx, cy - 34 * u)
            cubicTo(cx + 7 * u, cy - 22 * u, cx + 7 * u, cy + 14 * u, cx, cy + 30 * u)
            cubicTo(cx - 7 * u, cy + 14 * u, cx - 7 * u, cy - 22 * u, cx, cy - 34 * u)
            close()
        }
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - 7 * u, cy - 30 * u, cx + 7 * u, cy + 20 * u, light, accent, Shader.TileMode.CLAMP)
        }
        c.drawPath(body, fp)
        c.drawPath(body, strokePaint(Color.WHITE, 2 * u))
        // Cockpit
        c.drawOval(RectF(cx - 3.6f * u, cy - 24 * u, cx + 3.6f * u, cy - 13 * u), fillPaint(Color.parseColor("#0F172A")))
    }

    private fun drawShrimp(
        c: Canvas,
        cx: Float,
        cy: Float,
        u: Float,
        accent: Int,
        dark: Int,
        light: Int,
        is3d: Boolean,
    ) {
        if (is3d) {
            drawGroundShadow(c, cx, cy + 15 * u, 22 * u, 24 * u)
        } else {
            c.drawCircle(cx, cy, 34 * u, fillPaint(Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))))
        }
        // Antennae
        c.drawPath(
            Path().apply {
                moveTo(cx - 5 * u, cy - 20 * u)
                quadTo(cx - 18 * u, cy - 36 * u, cx - 26 * u, cy - 38 * u)
                moveTo(cx + 5 * u, cy - 20 * u)
                quadTo(cx + 18 * u, cy - 36 * u, cx + 26 * u, cy - 38 * u)
            },
            strokePaint(Color.WHITE, 2.2f * u),
        )
        // Tail fan
        val tailFan = Path().apply {
            moveTo(cx, cy + 18 * u)
            lineTo(cx - 16 * u, cy + 32 * u)
            lineTo(cx, cy + 27 * u)
            lineTo(cx + 16 * u, cy + 32 * u)
            close()
        }
        c.drawPath(tailFan, fillPaint(dark))
        c.drawPath(tailFan, strokePaint(Color.WHITE, 1.8f * u))

        // Segmented shrimp carapace pointing forward (North)
        val segs = listOf(
            Triple(0f, 15f, 10f),
            Triple(0f, 7f, 13f),
            Triple(0f, -2f, 15.5f),
            Triple(0f, -12f, 15f),
        )
        segs.forEachIndexed { idx, (ox, oy, rx) ->
            val ry = if (idx == 3) 14f else 9f
            val rect = RectF(cx + (ox - rx) * u, cy + (oy - ry) * u, cx + (ox + rx) * u, cy + (oy + ry) * u)
            if (is3d) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, light, dark, Shader.TileMode.CLAMP)
                }
                c.drawOval(rect, p)
            } else {
                c.drawOval(rect, fillPaint(if (idx % 2 == 0) accent else light))
            }
            c.drawOval(rect, strokePaint(Color.WHITE, 1.8f * u))
        }
        // Cute eyes facing forward
        c.drawCircle(cx - 7 * u, cy - 22 * u, 3.6f * u, fillPaint(Color.WHITE))
        c.drawCircle(cx + 7 * u, cy - 22 * u, 3.6f * u, fillPaint(Color.WHITE))
        c.drawCircle(cx - 7 * u, cy - 23 * u, 2.0f * u, fillPaint(Color.parseColor("#0F172A")))
        c.drawCircle(cx + 7 * u, cy - 23 * u, 2.0f * u, fillPaint(Color.parseColor("#0F172A")))
    }
}
