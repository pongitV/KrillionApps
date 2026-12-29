package com.krillion.launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import com.krillion.core.designsystem.components.rememberReducedMotion
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Matemática pura do nível de água reativo ao scroll no fundo do Feed de Widgets.
 */
object ShrimpSeaMath {
    fun computeWaterSurfaceFraction(scrollFraction: Float): Float {
        val clamped = scrollFraction.coerceIn(0f, 1f)
        return (0.68f - 0.54f * clamped).coerceIn(0.14f, 0.68f)
    }
}

private data class ShrimpSpec(
    val depthRatio: Float,
    val speed: Float,
    val phaseOffset: Float,
    val scale: Float,
    val facingRight: Boolean,
    val bobAmp: Float,
    val layer: Int,
)

private data class BubbleSpec(
    val xRatio: Float,
    val speed: Float,
    val phaseOffset: Float,
    val radiusDp: Float,
    val driftAmp: Float,
)

private data class StarSpec(
    val xRatio: Float,
    val yRatio: Float,
    val radiusDp: Float,
    val twinkleOffset: Float,
)

private data class CloudSpec(
    val xOffset: Float,
    val yRatio: Float,
    val widthRatio: Float,
    val speed: Float,
)

private data class ShrimpPalette(
    val shell: Color,
    val shade: Color,
    val belly: Color,
    val eye: Color,
    val antenna: Color,
)

/**
 * Fundo animado de mar com camarõezinhos detalhados que seguem o tema claro/escuro
 * e nível da água reativo ao scroll vertical do Feed de Widgets.
 */
@Composable
internal fun LauncherShrimpSeaCanvas(
    scrollFraction: Float,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val reducedMotion = rememberReducedMotion()
    val a11yDesc = appString(R.string.cd_shrimp_sea_bg)

    val targetWaterSurface = ShrimpSeaMath.computeWaterSurfaceFraction(scrollFraction)
    val waterSurfaceFraction by animateFloatAsState(
        targetValue = targetWaterSurface,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 220f),
        label = "shrimp_sea_water_level",
    )

    val transition = rememberInfiniteTransition(label = "shrimp_sea_anim")
    val slowPhaseRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_sea_slow_phase",
    )
    val swimPhaseRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_sea_swim_phase",
    )
    val slowPhase = if (reducedMotion) 0f else slowPhaseRaw
    val swimPhase = if (reducedMotion) 0f else swimPhaseRaw

    val shrimps = remember {
        listOf(
            ShrimpSpec(depthRatio = 0.18f, speed = 0.10f, phaseOffset = 0.08f, scale = 0.62f, facingRight = true, bobAmp = 6f, layer = 0),
            ShrimpSpec(depthRatio = 0.42f, speed = 0.08f, phaseOffset = 0.62f, scale = 0.56f, facingRight = false, bobAmp = 5f, layer = 0),
            ShrimpSpec(depthRatio = 0.72f, speed = 0.07f, phaseOffset = 0.34f, scale = 0.54f, facingRight = true, bobAmp = 4f, layer = 0),
            ShrimpSpec(depthRatio = 0.26f, speed = 0.14f, phaseOffset = 0.48f, scale = 0.86f, facingRight = false, bobAmp = 8f, layer = 1),
            ShrimpSpec(depthRatio = 0.55f, speed = 0.12f, phaseOffset = 0.15f, scale = 0.90f, facingRight = true, bobAmp = 7f, layer = 1),
            ShrimpSpec(depthRatio = 0.84f, speed = 0.11f, phaseOffset = 0.80f, scale = 0.80f, facingRight = false, bobAmp = 6f, layer = 1),
            ShrimpSpec(depthRatio = 0.34f, speed = 0.18f, phaseOffset = 0.78f, scale = 1.12f, facingRight = true, bobAmp = 10f, layer = 2),
            ShrimpSpec(depthRatio = 0.64f, speed = 0.16f, phaseOffset = 0.24f, scale = 1.06f, facingRight = false, bobAmp = 9f, layer = 2),
            ShrimpSpec(depthRatio = 0.90f, speed = 0.15f, phaseOffset = 0.54f, scale = 0.96f, facingRight = true, bobAmp = 8f, layer = 2),
        )
    }
    val bubbles = remember {
        listOf(
            BubbleSpec(0.08f, 0.22f, 0.10f, 3.0f, 8f),
            BubbleSpec(0.15f, 0.17f, 0.55f, 2.2f, 6f),
            BubbleSpec(0.22f, 0.26f, 0.30f, 4.0f, 10f),
            BubbleSpec(0.29f, 0.19f, 0.82f, 2.6f, 7f),
            BubbleSpec(0.36f, 0.24f, 0.42f, 3.4f, 9f),
            BubbleSpec(0.43f, 0.16f, 0.68f, 2.0f, 5f),
            BubbleSpec(0.50f, 0.28f, 0.18f, 3.8f, 11f),
            BubbleSpec(0.57f, 0.21f, 0.92f, 2.4f, 6f),
            BubbleSpec(0.64f, 0.25f, 0.36f, 3.2f, 8f),
            BubbleSpec(0.71f, 0.18f, 0.74f, 2.8f, 7f),
            BubbleSpec(0.78f, 0.27f, 0.04f, 4.2f, 10f),
            BubbleSpec(0.85f, 0.20f, 0.49f, 2.3f, 6f),
            BubbleSpec(0.92f, 0.23f, 0.63f, 3.1f, 8f),
            BubbleSpec(0.12f, 0.15f, 0.88f, 1.8f, 4f),
            BubbleSpec(0.33f, 0.29f, 0.14f, 2.5f, 9f),
            BubbleSpec(0.47f, 0.19f, 0.57f, 3.5f, 7f),
            BubbleSpec(0.68f, 0.22f, 0.26f, 2.1f, 5f),
            BubbleSpec(0.88f, 0.24f, 0.79f, 3.0f, 8f),
        )
    }
    val stars = remember {
        listOf(
            StarSpec(0.06f, 0.08f, 1.4f, 0.2f), StarSpec(0.13f, 0.19f, 1.0f, 1.1f),
            StarSpec(0.20f, 0.05f, 1.6f, 2.3f), StarSpec(0.26f, 0.14f, 1.1f, 3.1f),
            StarSpec(0.32f, 0.24f, 1.3f, 0.7f), StarSpec(0.39f, 0.09f, 1.7f, 4.0f),
            StarSpec(0.46f, 0.18f, 1.0f, 2.6f), StarSpec(0.52f, 0.06f, 1.5f, 1.5f),
            StarSpec(0.58f, 0.22f, 1.2f, 3.7f), StarSpec(0.64f, 0.11f, 1.0f, 0.4f),
            StarSpec(0.71f, 0.28f, 1.4f, 2.9f), StarSpec(0.77f, 0.07f, 1.1f, 4.8f),
            StarSpec(0.84f, 0.17f, 1.3f, 1.9f), StarSpec(0.91f, 0.10f, 1.5f, 3.4f),
            StarSpec(0.95f, 0.25f, 1.0f, 0.9f), StarSpec(0.10f, 0.34f, 1.1f, 2.1f),
            StarSpec(0.18f, 0.40f, 1.3f, 4.2f), StarSpec(0.29f, 0.36f, 1.0f, 1.3f),
            StarSpec(0.41f, 0.31f, 1.2f, 3.0f), StarSpec(0.54f, 0.37f, 1.1f, 0.6f),
            StarSpec(0.67f, 0.35f, 1.4f, 2.5f), StarSpec(0.79f, 0.39f, 1.0f, 4.5f),
            StarSpec(0.89f, 0.33f, 1.2f, 1.7f), StarSpec(0.24f, 0.48f, 1.1f, 3.3f),
            StarSpec(0.49f, 0.46f, 1.0f, 0.3f), StarSpec(0.74f, 0.50f, 1.3f, 2.8f),
        )
    }
    val clouds = remember {
        listOf(
            CloudSpec(0.18f, 0.14f, 0.26f, 0.05f),
            CloudSpec(0.66f, 0.24f, 0.30f, 0.035f),
            CloudSpec(0.40f, 0.36f, 0.20f, 0.06f),
        )
    }

    val wavePath = remember { Path() }
    val bodyPath = remember { Path() }
    val tailPath = remember { Path() }
    val antennaPath = remember { Path() }
    val moonPath = remember { Path() }

    val basePalette = if (isDark) {
        ShrimpPalette(
            shell = Color(0xFFFF7A3D),
            shade = Color(0xFFD94F1E),
            belly = Color(0xFFFFB285),
            eye = Color(0xFF160C08),
            antenna = Color(0xFFFFA575),
        )
    } else {
        ShrimpPalette(
            shell = Color(0xFF7B828E),
            shade = Color(0xFF505660),
            belly = Color(0xFFB8BEC9),
            eye = Color(0xFF1B1E24),
            antenna = Color(0xFF666D78),
        )
    }

    Canvas(
        modifier = modifier.krillionCanvasSemantics(a11yDesc),
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val surfaceY = h * waterSurfaceFraction
        val waterDepth = (h - surfaceY).coerceAtLeast(1f)
        val normSlow = (slowPhase / (2.0 * PI)).toFloat()

        // 1. Céu conforme tema
        if (isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF030814), Color(0xFF09162D), Color(0xFF112548)),
                    startY = 0f,
                    endY = surfaceY + 40f,
                ),
                size = size,
            )
            // Estrelas cintilantes
            stars.forEach { st ->
                val sy = st.yRatio * h
                if (sy < surfaceY - 12f) {
                    val twinkle = 0.45f + 0.55f * ((sin(slowPhase * 2f + st.twinkleOffset) + 1f) * 0.5f)
                    drawCircle(
                        color = Color(0xFFE6F1FF).copy(alpha = twinkle * 0.9f),
                        radius = st.radiusDp.dp.toPx(),
                        center = Offset(st.xRatio * w, sy),
                    )
                }
            }
            // Lua crescente + halo
            val moonCenter = Offset(w * 0.78f, h * 0.14f)
            val moonR = 26.dp.toPx()
            if (moonCenter.y < surfaceY + moonR) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF9AC5FF).copy(alpha = 0.28f), Color.Transparent),
                        center = moonCenter,
                        radius = moonR * 3.1f,
                    ),
                    radius = moonR * 3.1f,
                    center = moonCenter,
                )
                drawCircle(
                    color = Color(0xFFF2F6FF),
                    radius = moonR,
                    center = moonCenter,
                )
                moonPath.reset()
                moonPath.addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = moonCenter.x - moonR * 0.55f,
                        top = moonCenter.y - moonR * 1.15f,
                        right = moonCenter.x + moonR * 1.25f,
                        bottom = moonCenter.y + moonR * 0.75f,
                    ),
                )
                drawPath(path = moonPath, color = Color(0xFF0A1933))
            }
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF8FD3FF), Color(0xFFCDEEFF), Color(0xFFF6FCFF)),
                    startY = 0f,
                    endY = surfaceY + 40f,
                ),
                size = size,
            )
            // Sol + halo quente
            val sunCenter = Offset(w * 0.76f, h * 0.13f)
            val sunR = 28.dp.toPx()
            if (sunCenter.y < surfaceY + sunR) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF3B0).copy(alpha = 0.65f), Color.Transparent),
                        center = sunCenter,
                        radius = sunR * 3.2f,
                    ),
                    radius = sunR * 3.2f,
                    center = sunCenter,
                )
                drawCircle(
                    color = Color(0xFFFFE066),
                    radius = sunR,
                    center = sunCenter,
                )
            }
            // Nuvens deslizando suavemente
            clouds.forEach { cl ->
                val cy = cl.yRatio * h
                if (cy < surfaceY - 10f) {
                    val cx = (((cl.xOffset + normSlow * cl.speed) % 1.4f) - 0.2f) * w
                    val cw = cl.widthRatio * w
                    val ch = cw * 0.30f
                    val cloudColor = Color.White.copy(alpha = 0.72f)
                    drawRoundRect(
                        color = cloudColor,
                        topLeft = Offset(cx - cw * 0.5f, cy),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(ch * 0.5f, ch * 0.5f),
                    )
                    drawCircle(color = cloudColor, radius = ch * 0.68f, center = Offset(cx - cw * 0.18f, cy))
                    drawCircle(color = cloudColor, radius = ch * 0.85f, center = Offset(cx + cw * 0.08f, cy - ch * 0.15f))
                }
            }
        }

        // 2. Camada de onda traseira
        drawOceanWave(
            path = wavePath,
            width = w,
            height = h,
            baseY = surfaceY - 10.dp.toPx(),
            amplitude = 10.dp.toPx(),
            frequency = 1.6f,
            phase = slowPhase * 1.4f + 0.9f,
            fillColor = if (isDark) Color(0xFF0A2A52).copy(alpha = 0.72f) else Color(0xFF6BC4FF).copy(alpha = 0.68f),
            foamColor = Color.Transparent,
            foamWidthPx = 0f,
        )

        // 3. Corpo principal do mar com gradiente de profundidade
        drawOceanWaveGradient(
            path = wavePath,
            width = w,
            height = h,
            baseY = surfaceY,
            amplitude = 12.dp.toPx(),
            frequency = 2.0f,
            phase = slowPhase * 2.0f,
            brush = if (isDark) {
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B2C54), Color(0xFF061A38), Color(0xFF020B1A)),
                    startY = surfaceY,
                    endY = h,
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF6EC6FF), Color(0xFF3EA0E8), Color(0xFF1B6FB8)),
                    startY = surfaceY,
                    endY = h,
                )
            },
            foamColor = if (isDark) Color(0xFF56A8E8).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.82f),
            foamWidthPx = 2.5.dp.toPx(),
        )

        // 4. Reflexo lunar / solar e raios subaquáticos (cáusticas)
        val rayColor = if (isDark) Color(0xFF66B2FF).copy(alpha = 0.06f) else Color.White.copy(alpha = 0.14f)
        for (i in 0..3) {
            val topX = w * (0.18f + i * 0.22f) + sin(slowPhase + i) * 24f
            val rayW = 34.dp.toPx() + i * 8f
            wavePath.reset()
            wavePath.moveTo(topX, surfaceY + 8f)
            wavePath.lineTo(topX + rayW, surfaceY + 8f)
            wavePath.lineTo(topX + rayW * 1.9f + 48f, h)
            wavePath.lineTo(topX - rayW * 0.4f + 36f, h)
            wavePath.close()
            drawPath(path = wavePath, color = rayColor)
        }

        // Reflexo cintilante próximo à superfície
        val shimmerX = w * 0.76f
        val shimmerColor = if (isDark) Color(0xFFAAD2FF) else Color(0xFFFFF6C2)
        for (i in 0..4) {
            val ry = surfaceY + (12 + i * 11).dp.toPx()
            val rw = (58 - i * 8).dp.toPx()
            val offsetX = sin(swimPhase + i * 1.3f) * 8.dp.toPx()
            drawRoundRect(
                color = shimmerColor.copy(alpha = (0.30f - i * 0.045f).coerceAtLeast(0.05f)),
                topLeft = Offset(shimmerX - rw * 0.5f + offsetX, ry),
                size = Size(rw, 3.dp.toPx()),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // 5. Camarõezinhos por camadas de profundidade + bolhas
        val unitPx = 24.dp.toPx()
        for (layer in 0..2) {
            val alphaMult = when (layer) {
                0 -> 0.62f
                1 -> 0.85f
                else -> 1.0f
            }
            val layerPalette = basePalette.copy(
                shell = basePalette.shell.copy(alpha = alphaMult),
                shade = basePalette.shade.copy(alpha = alphaMult),
                belly = basePalette.belly.copy(alpha = alphaMult),
                eye = basePalette.eye.copy(alpha = alphaMult),
                antenna = basePalette.antenna.copy(alpha = alphaMult * 0.85f),
            )
            shrimps.forEach { sp ->
                if (sp.layer != layer) return@forEach
                val progress = (sp.phaseOffset + normSlow * (sp.speed * 10f)) % 1.3f
                val rawX = (progress - 0.15f) * w
                val x = if (sp.facingRight) rawX else w - rawX
                val bob = sin(swimPhase * 1.15f + sp.phaseOffset * 9f) * sp.bobAmp.dp.toPx()
                val y = (surfaceY + 26.dp.toPx() + sp.depthRatio * (waterDepth - 48.dp.toPx()).coerceAtLeast(24f) + bob)
                    .coerceIn(surfaceY + 20.dp.toPx(), h - 18.dp.toPx())
                val tiltDeg = cos(swimPhase * 1.15f + sp.phaseOffset * 9f) * 6f * (if (sp.facingRight) 1f else -1f)
                val flap = sin(swimPhase * 3.0f + sp.phaseOffset * 12f)
                drawDetailedShrimp(
                    center = Offset(x, y),
                    unitPx = unitPx * sp.scale,
                    facingRight = sp.facingRight,
                    tiltDeg = tiltDeg,
                    swimFlap = flap,
                    palette = layerPalette,
                    bodyPath = bodyPath,
                    tailPath = tailPath,
                    antennaPath = antennaPath,
                )
            }

            if (layer == 1) {
                // Bolhas subindo no meio da água
                val bubbleStroke = (if (isDark) Color(0xFFB5DCFF) else Color.White).copy(alpha = 0.55f)
                val bubbleFill = (if (isDark) Color(0xFF8CC8FF) else Color.White).copy(alpha = 0.16f)
                bubbles.forEach { b ->
                    val rise = (b.phaseOffset + normSlow * (b.speed * 6f)) % 1f
                    val by = h - rise * (waterDepth - 6f).coerceAtLeast(10f)
                    if (by > surfaceY + 8f) {
                        val bx = b.xRatio * w + sin(slowPhase * 3f + b.phaseOffset * 14f) * b.driftAmp.dp.toPx()
                        val br = b.radiusDp.dp.toPx()
                        drawCircle(color = bubbleFill, radius = br, center = Offset(bx, by))
                        drawCircle(color = bubbleStroke, radius = br, center = Offset(bx, by), style = Stroke(width = 1.dp.toPx()))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = br * 0.28f,
                            center = Offset(bx - br * 0.30f, by - br * 0.30f),
                        )
                    }
                }
            }
        }

        // 6. Crista de onda translúcida em primeiro plano
        drawOceanWave(
            path = wavePath,
            width = w,
            height = h,
            baseY = surfaceY + 14.dp.toPx(),
            amplitude = 8.dp.toPx(),
            frequency = 2.6f,
            phase = -slowPhase * 2.4f + 1.5f,
            fillColor = if (isDark) Color(0xFF144278).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.16f),
            foamColor = if (isDark) Color(0xFF77C1FA).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.48f),
            foamWidthPx = 1.5.dp.toPx(),
        )
    }
}

private fun DrawScope.drawOceanWave(
    path: Path,
    width: Float,
    height: Float,
    baseY: Float,
    amplitude: Float,
    frequency: Float,
    phase: Float,
    fillColor: Color,
    foamColor: Color,
    foamWidthPx: Float,
) {
    val step = 18f
    path.reset()
    path.moveTo(0f, baseY + sin(phase) * amplitude)
    var x = step
    while (x <= width + step) {
        val t = (x / width) * (2.0 * PI).toFloat() * frequency
        val y = baseY + sin(t + phase) * amplitude
        path.lineTo(x, y)
        x += step
    }
    if (foamWidthPx > 0f && foamColor.alpha > 0f) {
        drawPath(
            path = path,
            color = foamColor,
            style = Stroke(width = foamWidthPx, cap = StrokeCap.Round),
        )
    }
    path.lineTo(width, height)
    path.lineTo(0f, height)
    path.close()
    drawPath(path = path, color = fillColor)
}

private fun DrawScope.drawOceanWaveGradient(
    path: Path,
    width: Float,
    height: Float,
    baseY: Float,
    amplitude: Float,
    frequency: Float,
    phase: Float,
    brush: Brush,
    foamColor: Color,
    foamWidthPx: Float,
) {
    val step = 16f
    path.reset()
    path.moveTo(0f, baseY + sin(phase) * amplitude)
    var x = step
    while (x <= width + step) {
        val t = (x / width) * (2.0 * PI).toFloat() * frequency
        val y = baseY + sin(t + phase) * amplitude
        path.lineTo(x, y)
        x += step
    }
    if (foamWidthPx > 0f) {
        drawPath(
            path = path,
            color = foamColor,
            style = Stroke(width = foamWidthPx, cap = StrokeCap.Round),
        )
    }
    path.lineTo(width, height)
    path.lineTo(0f, height)
    path.close()
    drawPath(path = path, brush = brush)
}

private fun DrawScope.drawDetailedShrimp(
    center: Offset,
    unitPx: Float,
    facingRight: Boolean,
    tiltDeg: Float,
    swimFlap: Float,
    palette: ShrimpPalette,
    bodyPath: Path,
    tailPath: Path,
    antennaPath: Path,
) {
    withTransform({
        translate(left = center.x, top = center.y)
        rotate(degrees = tiltDeg, pivot = Offset.Zero)
        scale(scaleX = if (facingRight) 1f else -1f, scaleY = 1f, pivot = Offset.Zero)
    }) {
        val u = unitPx
        val strokeW = (u * 0.08f).coerceAtLeast(1.2f)

        // Pernas nadadeiras (pleópodes) balançando sob o abdômen
        for (i in 0..3) {
            val lx = -u * (0.05f + i * 0.22f)
            val ly = u * (0.20f + i * 0.03f)
            val swing = swimFlap * u * (if (i % 2 == 0) 0.14f else -0.14f)
            drawLine(
                color = palette.shade,
                start = Offset(lx, ly),
                end = Offset(lx - u * 0.08f + swing, ly + u * 0.30f),
                strokeWidth = strokeW * 0.9f,
                cap = StrokeCap.Round,
            )
        }

        // Leque da cauda (urópodes) em 3 lâminas
        val tailBase = Offset(-u * 1.05f, u * 0.22f)
        val tailSwing = swimFlap * u * 0.12f
        for (blade in -1..1) {
            val angleOffset = blade * u * 0.18f + tailSwing * 0.45f
            tailPath.reset()
            tailPath.moveTo(tailBase.x, tailBase.y)
            tailPath.quadraticTo(
                tailBase.x - u * 0.28f,
                tailBase.y + angleOffset * 0.6f,
                tailBase.x - u * 0.44f,
                tailBase.y + angleOffset + tailSwing * 0.3f,
            )
            tailPath.quadraticTo(
                tailBase.x - u * 0.24f,
                tailBase.y + angleOffset + u * 0.12f,
                tailBase.x,
                tailBase.y + u * 0.05f,
            )
            tailPath.close()
            drawPath(path = tailPath, color = if (blade == 0) palette.shell else palette.shade)
        }

        // Segmentos curvados do abdômen (4 anéis articulados)
        for (seg in 3 downTo 0) {
            val sx = -u * (0.12f + seg * 0.26f)
            val sy = u * (0.01f + seg * seg * 0.025f)
            val rx = u * (0.30f - seg * 0.03f)
            val ry = u * (0.28f - seg * 0.04f)
            drawOval(
                color = if (seg % 2 == 0) palette.shell else palette.shade,
                topLeft = Offset(sx - rx, sy - ry),
                size = Size(rx * 2f, ry * 2f),
            )
            // Brilho dorsal suave
            drawOval(
                color = palette.belly.copy(alpha = palette.belly.alpha * 0.45f),
                topLeft = Offset(sx - rx * 0.65f, sy - ry * 0.85f),
                size = Size(rx * 1.25f, ry * 0.55f),
            )
        }

        // Carapaça frontal (cabeça) + rostro pontudo
        bodyPath.reset()
        bodyPath.moveTo(u * 0.02f, -u * 0.28f)
        bodyPath.quadraticTo(u * 0.52f, -u * 0.38f, u * 0.96f, -u * 0.18f) // rostro
        bodyPath.quadraticTo(u * 0.72f, -u * 0.02f, u * 0.64f, u * 0.20f)
        bodyPath.quadraticTo(u * 0.26f, u * 0.36f, -u * 0.08f, u * 0.26f)
        bodyPath.close()
        drawPath(path = bodyPath, color = palette.shell)

        // Faixa clara na barriga/carapaça
        drawArc(
            color = palette.belly.copy(alpha = palette.belly.alpha * 0.65f),
            startAngle = 195f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(u * 0.02f, -u * 0.22f),
            size = Size(u * 0.68f, u * 0.42f),
            style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round),
        )

        // Duas antenas longas ondulantes
        val antWave = swimFlap * u * 0.18f
        antennaPath.reset()
        antennaPath.moveTo(u * 0.72f, -u * 0.16f)
        antennaPath.cubicTo(
            u * 1.18f, -u * 0.52f + antWave,
            u * 1.56f, -u * 0.22f - antWave,
            u * 1.88f, -u * 0.46f + antWave * 0.8f,
        )
        drawPath(
            path = antennaPath,
            color = palette.antenna,
            style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        antennaPath.reset()
        antennaPath.moveTo(u * 0.68f, -u * 0.06f)
        antennaPath.cubicTo(
            u * 1.14f, -u * 0.18f - antWave * 0.7f,
            u * 1.48f, u * 0.18f + antWave * 0.6f,
            u * 1.72f, u * 0.04f - antWave * 0.5f,
        )
        drawPath(
            path = antennaPath,
            color = palette.antenna.copy(alpha = palette.antenna.alpha * 0.72f),
            style = Stroke(width = strokeW * 0.58f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Olho brilhante pedunculado
        val eyeCenter = Offset(u * 0.56f, -u * 0.14f)
        drawLine(
            color = palette.shade,
            start = Offset(u * 0.46f, -u * 0.06f),
            end = eyeCenter,
            strokeWidth = strokeW * 0.9f,
        )
        drawCircle(color = palette.eye, radius = u * 0.095f, center = eyeCenter)
        drawCircle(
            color = Color.White.copy(alpha = palette.eye.alpha),
            radius = u * 0.036f,
            center = Offset(eyeCenter.x + u * 0.025f, eyeCenter.y - u * 0.03f),
        )
    }
}
