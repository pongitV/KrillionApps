package com.krillion.weather.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.krillion.weather.model.MoonPhaseInfo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Painel lunar detalhado com mares basálticos, crateras sombreadas (incluindo raios de Tycho),
 * brilho cósmico, estrelas piscando e sombra do terminador astronomicamente precisa.
 */
@Composable
fun DetailedMoonCanvas(
    moon: MoonPhaseInfo,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "moon_stars")
    val twinklePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4400, easing = LinearEasing), RepeatMode.Restart),
        label = "twinkle_phase",
    )

    Canvas(modifier = modifier.clip(RoundedCornerShape(18.dp)).krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.weather.R.string.cd_moon_phase_illustration))) {
        val twinklePhase = twinklePhaseState.value
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val moonR = minOf(w, h) * 0.36f
        val illumFrac = (moon.illuminationPercent / 100f).coerceIn(0f, 1f)

        // Fundo cósmico profundo
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF151C2E), Color(0xFF070A12)),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.72f,
            ),
        )

        // Estrelas ao fundo
        val stars = listOf(
            Triple(0.14f, 0.18f, 1.3f),
            Triple(0.84f, 0.16f, 1.5f),
            Triple(0.18f, 0.80f, 1.1f),
            Triple(0.86f, 0.76f, 1.4f),
            Triple(0.10f, 0.48f, 0.9f),
            Triple(0.90f, 0.44f, 1.0f),
        )
        stars.forEachIndexed { idx, (fx, fy, sr) ->
            val a = WeatherAnimationMath.harmonicTwinkle(twinklePhase + idx * 1.1f, 0.22f, 0.95f)
            drawCircle(
                color = Color(0xFFEAF2FF).copy(alpha = a),
                radius = sr.dp.toPx(),
                center = Offset(w * fx, h * fy),
            )
        }

        // Halo externo proporcional à iluminação
        if (illumFrac > 0.04f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE9E2CE).copy(alpha = 0.24f * illumFrac),
                        Color(0xFF8AA4D6).copy(alpha = 0.09f * illumFrac),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = moonR * 1.45f,
                ),
                radius = moonR * 1.45f,
                center = Offset(cx, cy),
            )
        }

        val discPath = Path().apply {
            addOval(Rect(cx - moonR, cy - moonR, cx + moonR, cy + moonR))
        }

        clipPath(discPath) {
            // Superfície base prata-marfim
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFAF6EC),
                        Color(0xFFDDD6C7),
                        Color(0xFFB4AC9C),
                    ),
                    center = Offset(cx - moonR * 0.22f, cy - moonR * 0.22f),
                    radius = moonR * 1.25f,
                ),
                radius = moonR,
                center = Offset(cx, cy),
            )

            // Mares basálticos lunares (planícies escuras orgânicas)
            val mariaColor = Color(0xFF8C8577)
            drawOval(
                color = mariaColor.copy(alpha = 0.42f),
                topLeft = Offset(cx - moonR * 0.72f, cy - moonR * 0.56f),
                size = androidx.compose.ui.geometry.Size(moonR * 0.68f, moonR * 0.56f),
            )
            drawOval(
                color = mariaColor.copy(alpha = 0.38f),
                topLeft = Offset(cx - moonR * 0.14f, cy - moonR * 0.50f),
                size = androidx.compose.ui.geometry.Size(moonR * 0.58f, moonR * 0.46f),
            )
            drawOval(
                color = mariaColor.copy(alpha = 0.45f),
                topLeft = Offset(cx + moonR * 0.08f, cy - moonR * 0.18f),
                size = androidx.compose.ui.geometry.Size(moonR * 0.52f, moonR * 0.36f),
            )
            drawOval(
                color = mariaColor.copy(alpha = 0.40f),
                topLeft = Offset(cx - moonR * 0.56f, cy - moonR * 0.02f),
                size = androidx.compose.ui.geometry.Size(moonR * 0.46f, moonR * 0.34f),
            )
            drawOval(
                color = mariaColor.copy(alpha = 0.34f),
                topLeft = Offset(cx + moonR * 0.26f, cy + moonR * 0.08f),
                size = androidx.compose.ui.geometry.Size(moonR * 0.42f, moonR * 0.36f),
            )

            // Raios de ejeção sutis de Tycho no hemisfério sul
            val tycho = Offset(cx - moonR * 0.10f, cy + moonR * 0.56f)
            listOf(-2.5, -2.0, -1.5, -1.1, -0.7).forEach { ang ->
                val len = moonR * 0.42f
                drawLine(
                    color = Color(0xFFFFFCF5).copy(alpha = 0.26f),
                    start = tycho,
                    end = Offset(tycho.x + cos(ang).toFloat() * len, tycho.y + sin(ang).toFloat() * len),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Crateras de tamanhos variados (sombra interna + borda iluminada)
            val craters = listOf(
                Triple(Offset(cx - moonR * 0.10f, cy + moonR * 0.56f), moonR * 0.11f, 0.52f), // Tycho
                Triple(Offset(cx - moonR * 0.26f, cy - moonR * 0.14f), moonR * 0.12f, 0.46f), // Copernicus
                Triple(Offset(cx - moonR * 0.08f, cy - moonR * 0.62f), moonR * 0.09f, 0.44f), // Plato
                Triple(Offset(cx - moonR * 0.54f, cy - moonR * 0.10f), moonR * 0.08f, 0.40f), // Kepler
                Triple(Offset(cx + moonR * 0.34f, cy - moonR * 0.24f), moonR * 0.10f, 0.38f),
                Triple(Offset(cx + moonR * 0.22f, cy + moonR * 0.24f), moonR * 0.085f, 0.40f),
                Triple(Offset(cx - moonR * 0.38f, cy + moonR * 0.30f), moonR * 0.075f, 0.36f),
                Triple(Offset(cx + moonR * 0.08f, cy + moonR * 0.12f), moonR * 0.055f, 0.34f),
                Triple(Offset(cx + moonR * 0.46f, cy + moonR * 0.06f), moonR * 0.06f, 0.34f),
                Triple(Offset(cx - moonR * 0.18f, cy - moonR * 0.38f), moonR * 0.06f, 0.32f),
                Triple(Offset(cx - moonR * 0.62f, cy + moonR * 0.18f), moonR * 0.055f, 0.32f),
            )
            craters.forEach { (pos, cr, alpha) ->
                drawCrater(pos, cr, alpha)
            }

            // Sombra do terminador lunar astronomicamente proporcional à phaseRatio
            val shadowColor = Color(0xFF0A0D16)
            when {
                moon.illuminationPercent <= 2 -> {
                    drawCircle(color = shadowColor.copy(alpha = 0.88f), radius = moonR, center = Offset(cx, cy))
                }

                moon.illuminationPercent < 98 -> {
                    val theta = 2.0 * PI * moon.phaseRatio.toDouble()
                    val rx = abs(cos(theta)).toFloat() * moonR
                    val shadowRect = Rect(cx - moonR, cy - moonR, cx + moonR, cy + moonR)
                    val termRect = Rect(cx - rx, cy - moonR, cx + rx, cy + moonR)
                    val shadowPath = Path().apply {
                        if (moon.isWaxing) {
                            // Crescente: sombra no lado esquerdo
                            arcTo(shadowRect, 90f, 180f, false)
                            if (moon.phaseRatio < 0.25f) {
                                // Crescente fina: elipse curva para a direita
                                arcTo(termRect, 270f, 180f, false)
                            } else {
                                // Gibosa crescente: elipse curva para a esquerda
                                arcTo(termRect, 270f, -180f, false)
                            }
                        } else {
                            // Minguante: sombra no lado direito
                            arcTo(shadowRect, -90f, 180f, false)
                            if (moon.phaseRatio < 0.75f) {
                                // Gibosa minguante: elipse curva para a direita
                                arcTo(termRect, 90f, -180f, false)
                            } else {
                                // Minguante fina: elipse curva para a esquerda
                                arcTo(termRect, 90f, 180f, false)
                            }
                        }
                        close()
                    }
                    drawPath(shadowPath, color = shadowColor.copy(alpha = 0.84f))
                }
            }

            // Leve escurecimento de borda (limb darkening)
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.72f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.34f),
                    ),
                    center = Offset(cx, cy),
                    radius = moonR,
                ),
                radius = moonR,
                center = Offset(cx, cy),
            )
        }

        // Borda prateada fina
        drawCircle(
            color = Color(0xFFD5DCE8).copy(alpha = 0.35f + illumFrac * 0.35f),
            radius = moonR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawCrater(center: Offset, radius: Float, alpha: Float) {
    drawCircle(
        color = Color(0xFF7D7669).copy(alpha = alpha * 0.65f),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = Color(0xFF5D574D).copy(alpha = alpha * 0.72f),
        radius = radius * 0.82f,
        center = Offset(center.x + radius * 0.14f, center.y + radius * 0.14f),
    )
    drawArc(
        color = Color(0xFFFFFCF3).copy(alpha = alpha * 0.62f),
        startAngle = 125f,
        sweepAngle = 135f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(0.8f), cap = StrokeCap.Round),
    )
}
