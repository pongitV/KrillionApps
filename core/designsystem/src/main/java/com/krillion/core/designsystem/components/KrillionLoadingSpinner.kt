package com.krillion.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Standard Krillion loading spinner featuring the modern ocean shrimp mascot inside a
 * themed circular medallion with animated wave, rising bubbles, waving antennae, and
 * a sleek rounded progress arc synced with the active Material 3 theme color.
 */
@Composable
fun KrillionLoadingSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shrimpColor: Color = MaterialTheme.colorScheme.primary,
) {
    val isDark = LocalKrillionIsDark.current
    val reducedMotion = rememberReducedMotion()

    val bodyColor = shrimpColor
    val shadeColor = lerp(shrimpColor, if (isDark) Color.Black else Color(0xFF1A1C20), 0.24f)
    val seamColor = lerp(shrimpColor, Color.Black, if (isDark) 0.44f else 0.36f)
    val highlightColor = lerp(shrimpColor, Color.White, if (isDark) 0.42f else 0.34f)
    val eyeColor = if (isDark) Color(0xFF16110F) else Color(0xFF111317)
    val smileColor = if (isDark) Color(0xFF3E2723) else Color(0xFF1F2126)
    val medallionBg = lerp(MaterialTheme.colorScheme.surfaceContainerLow, shrimpColor, if (isDark) 0.10f else 0.06f)
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.65f)
    val waveColor = shrimpColor.copy(alpha = if (isDark) 0.22f else 0.15f)
    val bubbleColor = lerp(shrimpColor, Color.White, if (isDark) 0.62f else 0.35f)

    val clockMsState = rememberKrillionFrameClock(active = true)

    val clipPath = remember { Path() }
    val ant1Path = remember { Path() }
    val ant2Path = remember { Path() }
    val tailPath = remember { Path() }
    val wavePath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val elapsedMs = clockMsState.value
        val twoPi = (2.0 * PI).toFloat()
        val swimPhase = if (reducedMotion) 0f else ((elapsedMs % 2000L) / 2000f) * twoPi
        val arcAngle = if (reducedMotion) -90f else (((elapsedMs % 1350L) / 1350f) * 360f) - 90f
        val sweepAngle = if (reducedMotion) 95f else 75f + 50f * ((sin(swimPhase) + 1f) * 0.5f)
        val bubbleProgress = if (reducedMotion) 0.35f else (elapsedMs % 2400L) / 2400f
        val isBlinking = !reducedMotion && ((elapsedMs % 3600L) / 3600f) > 0.94f

        val minDim = this.size.minDimension
        if (minDim <= 0f) return@Canvas
        val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val arcStrokeW = (minDim * 0.056f).coerceAtLeast(1.8f)
        val ringRadius = (minDim * 0.5f) - arcStrokeW * 0.72f
        val medallionRadius = (ringRadius - arcStrokeW * 0.85f).coerceAtLeast(minDim * 0.2f)

        // 1. Clipped circular medallion with wave, bubbles, and modern Krillion shrimp
        clipPath.reset()
        clipPath.addOval(Rect(center = center, radius = medallionRadius))

        clipPath(clipPath) {
            // Soft themed backdrop
            drawCircle(
                color = medallionBg,
                radius = medallionRadius,
                center = center,
            )

            // Gentle animated ocean wave across the lower medallion
            val waveLeft = center.x - medallionRadius
            val waveRight = center.x + medallionRadius
            val waveWidth = medallionRadius * 2f
            val waveBaseY = center.y + medallionRadius * 0.44f
            val waveAmp = medallionRadius * 0.075f
            wavePath.reset()
            wavePath.moveTo(waveLeft, waveBaseY + sin(swimPhase) * waveAmp)
            val steps = 16
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                val wx = waveLeft + waveWidth * frac
                val wy = waveBaseY + sin(frac * twoPi + swimPhase) * waveAmp
                wavePath.lineTo(wx, wy)
            }
            wavePath.lineTo(waveRight, center.y + medallionRadius)
            wavePath.lineTo(waveLeft, center.y + medallionRadius)
            wavePath.close()
            drawPath(wavePath, color = waveColor)

            // Three delicate rising bubbles
            val bubbleSpecs = arrayOf(
                Triple(-0.52f, 0.0f, 0.085f),
                Triple(-0.34f, 0.36f, 0.058f),
                Triple(0.46f, 0.68f, 0.068f),
            )
            for ((xRatio, offsetPhase, rRatio) in bubbleSpecs) {
                val t = (bubbleProgress + offsetPhase) % 1f
                val bx = center.x + xRatio * medallionRadius + sin(t * twoPi + offsetPhase * 5f) * (medallionRadius * 0.045f)
                val by = center.y + medallionRadius * (0.68f - t * 1.48f)
                val fadeAlpha = (sin(t * PI).toFloat() * (if (isDark) 0.56f else 0.48f)).coerceIn(0f, 1f)
                drawCircle(
                    color = bubbleColor.copy(alpha = fadeAlpha),
                    radius = medallionRadius * rRatio,
                    center = Offset(bx, by),
                )
            }

            // Modern Krillion ocean shrimp mascot
            val u = medallionRadius * 0.42f
            val bobY = sin(swimPhase) * (u * 0.14f)
            val tiltDeg = sin(swimPhase) * 5.5f
            val antennaSway = sin(swimPhase * 1.5f) * (u * 0.22f)
            val tailWag = sin(swimPhase * 1.8f) * (u * 0.10f)
            val shrimpCenter = Offset(center.x - u * 0.06f, center.y + u * 0.24f + bobY)
            val seamStroke = Stroke(width = (u * 0.095f).coerceAtLeast(0.8f), cap = StrokeCap.Round)

            translate(left = shrimpCenter.x, top = shrimpCenter.y) {
                rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                    // Flowing antennae
                    ant1Path.reset()
                    ant1Path.moveTo(u * 0.38f, -u * 0.56f)
                    ant1Path.quadraticTo(
                        u * 0.88f,
                        -u * 1.12f + antennaSway,
                        u * 1.38f,
                        -u * 0.88f + antennaSway * 1.3f,
                    )
                    ant2Path.reset()
                    ant2Path.moveTo(u * 0.44f, -u * 0.44f)
                    ant2Path.quadraticTo(
                        u * 0.96f,
                        -u * 0.72f - antennaSway * 0.55f,
                        u * 1.36f,
                        -u * 0.40f + antennaSway * 0.85f,
                    )
                    drawPath(
                        ant1Path,
                        color = shadeColor,
                        style = Stroke(width = (u * 0.105f).coerceAtLeast(0.95f), cap = StrokeCap.Round),
                    )
                    drawPath(
                        ant2Path,
                        color = shadeColor,
                        style = Stroke(width = (u * 0.085f).coerceAtLeast(0.85f), cap = StrokeCap.Round),
                    )

                    // 3-lobe fanned tail on the left
                    tailPath.reset()
                    tailPath.moveTo(-u * 0.82f, u * 0.12f)
                    tailPath.quadraticTo(-u * 1.30f, -u * 0.20f + tailWag, -u * 1.24f, u * 0.22f + tailWag)
                    tailPath.quadraticTo(-u * 1.18f, u * 0.50f + tailWag * 0.6f, -u * 0.80f, u * 0.24f)
                    tailPath.close()
                    drawPath(tailPath, color = shadeColor)
                    drawPath(tailPath, color = seamColor.copy(alpha = 0.65f), style = seamStroke)

                    // Four curved abdominal segments + rounded cephalothorax
                    drawOval(bodyColor, Offset(-u * 1.00f, -u * 0.12f), Size(u * 0.48f, u * 0.44f))
                    drawOval(shadeColor, Offset(-u * 0.84f, -u * 0.24f), Size(u * 0.58f, u * 0.54f))
                    drawOval(bodyColor, Offset(-u * 0.56f, -u * 0.40f), Size(u * 0.66f, u * 0.64f))
                    drawOval(shadeColor, Offset(-u * 0.28f, -u * 0.56f), Size(u * 0.72f, u * 0.74f))
                    drawOval(bodyColor, Offset(-u * 0.04f, -u * 0.72f), Size(u * 0.84f, u * 0.76f))

                    // Krillion segment seam arcs
                    drawArc(
                        color = seamColor.copy(alpha = 0.62f),
                        startAngle = 115f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(-u * 0.56f, -u * 0.40f),
                        size = Size(u * 0.66f, u * 0.64f),
                        style = seamStroke,
                    )
                    drawArc(
                        color = seamColor.copy(alpha = 0.62f),
                        startAngle = 110f,
                        sweepAngle = 135f,
                        useCenter = false,
                        topLeft = Offset(-u * 0.28f, -u * 0.56f),
                        size = Size(u * 0.72f, u * 0.74f),
                        style = seamStroke,
                    )

                    // Dorsal specular highlight
                    drawOval(
                        color = highlightColor.copy(alpha = 0.55f),
                        topLeft = Offset(u * 0.06f, -u * 0.62f),
                        size = Size(u * 0.44f, u * 0.16f),
                    )

                    // Three little swimming legs fluttering softly
                    val legStrokeW = (u * 0.10f).coerceAtLeast(0.9f)
                    for (i in 0..2) {
                        val lx = (0.04f + i * 0.18f) * u
                        val legSwing = sin(swimPhase * 2f + i * 1.1f) * (u * 0.08f)
                        drawLine(
                            color = seamColor,
                            start = Offset(lx, u * 0.02f),
                            end = Offset(lx + u * 0.13f + legSwing, u * 0.25f),
                            strokeWidth = legStrokeW,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Glossy eye with occasional blink
                    if (isBlinking) {
                        drawLine(
                            color = eyeColor,
                            start = Offset(u * 0.39f, -u * 0.42f),
                            end = Offset(u * 0.57f, -u * 0.42f),
                            strokeWidth = (u * 0.11f).coerceAtLeast(1.0f),
                            cap = StrokeCap.Round,
                        )
                    } else {
                        val eyeCenter = Offset(u * 0.48f, -u * 0.42f)
                        drawCircle(color = eyeColor, radius = u * 0.095f, center = eyeCenter)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f),
                            radius = u * 0.036f,
                            center = Offset(eyeCenter.x + u * 0.026f, eyeCenter.y - u * 0.026f),
                        )
                    }

                    // Friendly subtle smile
                    drawArc(
                        color = smileColor,
                        startAngle = 15f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(u * 0.38f, -u * 0.24f),
                        size = Size(u * 0.22f, u * 0.12f),
                        style = Stroke(width = (u * 0.085f).coerceAtLeast(0.8f), cap = StrokeCap.Round),
                    )
                }
            }
        }

        // 2. Subtle outer track ring
        drawCircle(
            color = trackColor,
            radius = ringRadius,
            center = center,
            style = Stroke(width = (arcStrokeW * 0.65f).coerceAtLeast(1.0f)),
        )

        // 3. Sleek rotating progress arc + glowing leading dot
        val arcDiameter = ringRadius * 2f
        val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
        drawArc(
            color = shrimpColor,
            startAngle = arcAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = arcTopLeft,
            size = Size(arcDiameter, arcDiameter),
            style = Stroke(width = arcStrokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val headRad = (arcAngle + sweepAngle) * (PI.toFloat() / 180f)
        val headOffset = Offset(
            x = center.x + cos(headRad) * ringRadius,
            y = center.y + sin(headRad) * ringRadius,
        )
        drawCircle(
            color = highlightColor.copy(alpha = 0.85f),
            radius = (arcStrokeW * 0.62f).coerceAtLeast(1.4f),
            center = headOffset,
        )
    }
}
