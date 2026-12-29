package com.krillion.launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import com.krillion.core.designsystem.components.rememberReducedMotion
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Acessórios divertidos que aparecem aleatoriamente (de forma determinística) em alguns camarões.
 */
enum class ShrimpAccessory {
    NONE,
    TOP_HAT,
    SUN_HAT,
    LOLLIPOP,
    HAT_AND_LOLLIPOP,
}

/**
 * Matemática pura do mergulho infinito no fundo do mar no Feed de Widgets.
 */
object ShrimpSeaMath {
    const val SURFACE_VIEWPORT_RATIO = 0.64f

    fun computeSurfaceScreenY(viewportHeightPx: Float, scrollOffsetPx: Float): Float =
        viewportHeightPx * SURFACE_VIEWPORT_RATIO - scrollOffsetPx.coerceAtLeast(0f)

    fun computeDepthTintFactor(scrollOffsetPx: Float, viewportHeightPx: Float): Float {
        val safeViewport = viewportHeightPx.coerceAtLeast(1f)
        val screens = scrollOffsetPx.coerceAtLeast(0f) / safeViewport
        return (screens / (screens + 2.6f)).coerceIn(0f, 0.92f)
    }

    fun computeVisibleBandRange(
        cameraY: Float,
        viewportHeightPx: Float,
        surfaceWorldY: Float,
        bandHeightPx: Float,
    ): IntRange {
        if (bandHeightPx <= 0f || viewportHeightPx <= 0f) return IntRange.EMPTY
        val oceanStartY = surfaceWorldY + 32f
        val viewTopWorld = cameraY - bandHeightPx * 0.5f
        val viewBottomWorld = cameraY + viewportHeightPx + bandHeightPx * 0.5f
        if (viewBottomWorld < oceanStartY) return IntRange.EMPTY
        val first = floor((viewTopWorld - oceanStartY) / bandHeightPx).toInt().coerceAtLeast(0)
        val last = floor((viewBottomWorld - oceanStartY) / bandHeightPx).toInt().coerceAtLeast(first)
        return first..last
    }

    fun hash01(seedA: Int, seedB: Int, salt: Int): Float {
        var h = seedA * 374761393 + seedB * 668265263 + salt * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0x7FFFFFFF).toFloat() / 0x80000000.toFloat()
    }

    fun accessoryFor(bandIndex: Int, slotIndex: Int): ShrimpAccessory {
        if (bandIndex <= 0) return ShrimpAccessory.NONE
        val r = hash01(bandIndex, slotIndex, 919)
        return when {
            r < 0.64f -> ShrimpAccessory.NONE
            r < 0.76f -> ShrimpAccessory.TOP_HAT
            r < 0.85f -> ShrimpAccessory.SUN_HAT
            r < 0.96f -> ShrimpAccessory.LOLLIPOP
            else -> ShrimpAccessory.HAT_AND_LOLLIPOP
        }
    }
}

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

private val LOLLIPOP_COLORS = listOf(
    Color(0xFFFF5C8A),
    Color(0xFF4FD1C5),
    Color(0xFFFFD166),
    Color(0xFFA78BFA),
    Color(0xFFFF8C42),
)

/**
 * Fundo animado de mar com camarõezinhos detalhados que seguem o tema claro/escuro.
 * O scroll funciona como um mergulho contínuo para o fundo do mar (sem limite), revelando
 * infinitos camarões com variações divertidas (chapéu, pirulito).
 */
@Composable
internal fun LauncherShrimpSeaCanvas(
    scrollOffsetPx: Float,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val reducedMotion = rememberReducedMotion()
    val a11yDesc = appString(R.string.cd_shrimp_sea_bg)

    val cameraY = scrollOffsetPx.coerceAtLeast(0f)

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
    val hatPath = remember { Path() }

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
        val worldSurfaceY = h * ShrimpSeaMath.SURFACE_VIEWPORT_RATIO
        val surfaceY = ShrimpSeaMath.computeSurfaceScreenY(h, cameraY)
        val depthTint = ShrimpSeaMath.computeDepthTintFactor(cameraY, h)
        val normSlow = (slowPhase / (2.0 * PI)).toFloat()
        val skyOffsetY = -cameraY * 0.75f

        val topWaterColor = if (isDark) {
            lerp(Color(0xFF0B2C54), Color(0xFF041329), depthTint)
        } else {
            lerp(Color(0xFF6EC6FF), Color(0xFF267CC4), depthTint)
        }
        val midWaterColor = if (isDark) {
            lerp(Color(0xFF061A38), Color(0xFF020A18), depthTint)
        } else {
            lerp(Color(0xFF3EA0E8), Color(0xFF145694), depthTint)
        }
        val deepWaterColor = if (isDark) {
            lerp(Color(0xFF020B1A), Color(0xFF01050D), depthTint)
        } else {
            lerp(Color(0xFF1B6FB8), Color(0xFF0B3969), depthTint)
        }
        val oceanBrush = Brush.verticalGradient(
            colors = listOf(topWaterColor, midWaterColor, deepWaterColor),
            startY = maxOf(0f, surfaceY),
            endY = h,
        )

        // 1. Céu conforme tema (desaparece naturalmente ao mergulhar)
        if (surfaceY > -60.dp.toPx()) {
            if (isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF030814), Color(0xFF09162D), Color(0xFF112548)),
                        startY = 0f,
                        endY = (surfaceY + 40f).coerceAtLeast(40f),
                    ),
                    size = size,
                )
                // Estrelas cintilantes
                stars.forEach { st ->
                    val sy = st.yRatio * h + skyOffsetY
                    if (sy > -12f && sy < surfaceY - 12f) {
                        val twinkle = 0.45f + 0.55f * ((sin(slowPhase * 2f + st.twinkleOffset) + 1f) * 0.5f)
                        drawCircle(
                            color = Color(0xFFE6F1FF).copy(alpha = twinkle * 0.9f),
                            radius = st.radiusDp.dp.toPx(),
                            center = Offset(st.xRatio * w, sy),
                        )
                    }
                }
                // Lua crescente + halo
                val moonCenter = Offset(w * 0.78f, h * 0.14f + skyOffsetY)
                val moonR = 26.dp.toPx()
                if (moonCenter.y > -moonR * 3f && moonCenter.y < surfaceY + moonR) {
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
                        Rect(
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
                        endY = (surfaceY + 40f).coerceAtLeast(40f),
                    ),
                    size = size,
                )
                // Sol + halo quente
                val sunCenter = Offset(w * 0.76f, h * 0.13f + skyOffsetY)
                val sunR = 28.dp.toPx()
                if (sunCenter.y > -sunR * 3f && sunCenter.y < surfaceY + sunR) {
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
                    val cy = cl.yRatio * h + skyOffsetY
                    if (cy > -80f && cy < surfaceY - 10f) {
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
        }

        // 2. Onda traseira e corpo principal do mar
        if (surfaceY > -28.dp.toPx()) {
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
            drawOceanWaveGradient(
                path = wavePath,
                width = w,
                height = h,
                baseY = surfaceY,
                amplitude = 12.dp.toPx(),
                frequency = 2.0f,
                phase = slowPhase * 2.0f,
                brush = oceanBrush,
                foamColor = if (isDark) Color(0xFF56A8E8).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.82f),
                foamWidthPx = 2.5.dp.toPx(),
            )
        } else {
            drawRect(brush = oceanBrush, size = size)
        }

        // 3. Raios subaquáticos (cáusticas) e reflexo da superfície que somem suavemente no fundo
        val rayAlphaScale = (1f - depthTint * 0.82f).coerceIn(0.10f, 1f)
        val rayColor = (if (isDark) Color(0xFF66B2FF) else Color.White)
            .copy(alpha = (if (isDark) 0.06f else 0.14f) * rayAlphaScale)
        val rayStartY = maxOf(0f, surfaceY + 8f)
        for (i in 0..3) {
            val topX = w * (0.18f + i * 0.22f) + sin(slowPhase + i) * 24f
            val rayW = 34.dp.toPx() + i * 8f
            wavePath.reset()
            wavePath.moveTo(topX, rayStartY)
            wavePath.lineTo(topX + rayW, rayStartY)
            wavePath.lineTo(topX + rayW * 1.9f + 48f, h)
            wavePath.lineTo(topX - rayW * 0.4f + 36f, h)
            wavePath.close()
            drawPath(path = wavePath, color = rayColor)
        }

        if (surfaceY > -80.dp.toPx()) {
            val shimmerX = w * 0.76f
            val shimmerColor = if (isDark) Color(0xFFAAD2FF) else Color(0xFFFFF6C2)
            for (i in 0..4) {
                val ry = surfaceY + (12 + i * 11).dp.toPx()
                if (ry > -10f && ry < h) {
                    val rw = (58 - i * 8).dp.toPx()
                    val offsetX = sin(swimPhase + i * 1.3f) * 8.dp.toPx()
                    drawRoundRect(
                        color = shimmerColor.copy(alpha = (0.30f - i * 0.045f).coerceAtLeast(0.05f)),
                        topLeft = Offset(shimmerX - rw * 0.5f + offsetX, ry),
                        size = Size(rw, 3.dp.toPx()),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }
        }

        // 4. Camarõezinhos procedurais infinitos com paralaxe de profundidade + bolhas contínuas
        val unitPx = 24.dp.toPx()
        val bandHeightPx = 240.dp.toPx()
        val oceanStartY = worldSurfaceY + 32.dp.toPx()
        val bubbleSpan = h + 80.dp.toPx()

        for (layer in 0..2) {
            val (alphaMult, layerParallax, baseScale) = when (layer) {
                0 -> Triple(0.62f, 0.82f, 0.56f)
                1 -> Triple(0.85f, 0.92f, 0.85f)
                else -> Triple(1.0f, 1.00f, 1.06f)
            }
            val layerPalette = basePalette.copy(
                shell = basePalette.shell.copy(alpha = alphaMult),
                shade = basePalette.shade.copy(alpha = alphaMult),
                belly = basePalette.belly.copy(alpha = alphaMult),
                eye = basePalette.eye.copy(alpha = alphaMult),
                antenna = basePalette.antenna.copy(alpha = alphaMult * 0.85f),
            )
            val layerCameraY = cameraY * layerParallax
            val visibleBands = ShrimpSeaMath.computeVisibleBandRange(
                cameraY = layerCameraY,
                viewportHeightPx = h,
                surfaceWorldY = worldSurfaceY,
                bandHeightPx = bandHeightPx,
            )

            for (band in visibleBands) {
                for (sub in 0..1) {
                    val slotId = layer * 10 + sub
                    val yFrac = 0.14f + ShrimpSeaMath.hash01(band, slotId, 11) * 0.72f
                    val speed = 0.08f + layer * 0.03f + ShrimpSeaMath.hash01(band, slotId, 23) * 0.07f
                    val phaseOffset = ShrimpSeaMath.hash01(band, slotId, 37)
                    val facingRight = ShrimpSeaMath.hash01(band, slotId, 53) >= 0.5f
                    val scaleJitter = 0.88f + ShrimpSeaMath.hash01(band, slotId, 71) * 0.24f
                    val bobAmp = 5f + layer * 2f + ShrimpSeaMath.hash01(band, slotId, 89) * 3f
                    val accessory = ShrimpSeaMath.accessoryFor(band, slotId)
                    val candyColor = LOLLIPOP_COLORS[
                        (ShrimpSeaMath.hash01(band, slotId, 107) * LOLLIPOP_COLORS.size)
                            .toInt()
                            .coerceIn(0, LOLLIPOP_COLORS.lastIndex),
                    ]

                    val worldY = oceanStartY + band * bandHeightPx + yFrac * bandHeightPx
                    val progress = (phaseOffset + normSlow * (speed * 10f)) % 1.3f
                    val rawX = (progress - 0.15f) * w
                    val x = if (facingRight) rawX else w - rawX
                    val bob = sin(swimPhase * 1.15f + phaseOffset * 9f) * bobAmp.dp.toPx()
                    val screenY = worldY - layerCameraY + bob

                    if (screenY < -60.dp.toPx() || screenY > h + 60.dp.toPx()) continue
                    if (screenY < surfaceY + 18.dp.toPx()) continue

                    val tiltDeg = cos(swimPhase * 1.15f + phaseOffset * 9f) * 6f * (if (facingRight) 1f else -1f)
                    val flap = sin(swimPhase * 3.0f + phaseOffset * 12f)
                    drawDetailedShrimp(
                        center = Offset(x, screenY),
                        unitPx = unitPx * baseScale * scaleJitter,
                        facingRight = facingRight,
                        tiltDeg = tiltDeg,
                        swimFlap = flap,
                        swimPhase = swimPhase,
                        palette = layerPalette,
                        accessory = accessory,
                        candyColor = candyColor.copy(alpha = alphaMult),
                        bodyPath = bodyPath,
                        tailPath = tailPath,
                        antennaPath = antennaPath,
                        hatPath = hatPath,
                    )
                }
            }

            if (layer == 1) {
                // Bolhas contínuas subindo em qualquer profundidade
                val bubbleStroke = (if (isDark) Color(0xFFB5DCFF) else Color.White).copy(alpha = 0.55f)
                val bubbleFill = (if (isDark) Color(0xFF8CC8FF) else Color.White).copy(alpha = 0.16f)
                bubbles.forEach { b ->
                    val rise = (b.phaseOffset + normSlow * (b.speed * 6f)) % 1f
                    val rawY = (1f - rise) * bubbleSpan - cameraY * 0.90f
                    val by = ((rawY % bubbleSpan) + bubbleSpan) % bubbleSpan - 40.dp.toPx()
                    if (by > surfaceY + 8f && by < h + 20.dp.toPx()) {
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

        // 5. Crista de onda translúcida em primeiro plano (próximo à superfície)
        if (surfaceY > -36.dp.toPx()) {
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
    swimPhase: Float,
    palette: ShrimpPalette,
    accessory: ShrimpAccessory,
    candyColor: Color,
    bodyPath: Path,
    tailPath: Path,
    antennaPath: Path,
    hatPath: Path,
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

        // Acessórios divertidos (camarões com pirulito usam sempre o chapéu de hélice colorido)
        val alpha = palette.shell.alpha
        when (accessory) {
            ShrimpAccessory.TOP_HAT -> drawTopHat(u, alpha)
            ShrimpAccessory.SUN_HAT -> drawSunHat(u, alpha, hatPath)
            ShrimpAccessory.LOLLIPOP,
            ShrimpAccessory.HAT_AND_LOLLIPOP,
            -> {
                drawPropellerHat(u, alpha, swimPhase, hatPath)
                drawLollipop(u, candyColor, alpha, swimFlap)
            }
            ShrimpAccessory.NONE -> Unit
        }
    }
}

private fun DrawScope.drawPropellerHat(
    u: Float,
    alpha: Float,
    swimPhase: Float,
    hatPath: Path,
) {
    withTransform({
        translate(left = u * 0.25f, top = -u * 0.29f)
        rotate(degrees = -10f, pivot = Offset.Zero)
    }) {
        val red = Color(0xFFFF4D6D).copy(alpha = alpha)
        val yellow = Color(0xFFFFD166).copy(alpha = alpha)
        val blue = Color(0xFF3A86FF).copy(alpha = alpha)
        val green = Color(0xFF2EC4B6).copy(alpha = alpha)
        val darkVisor = Color(0xFF2563EB).copy(alpha = alpha)

        val domeLeft = -u * 0.28f
        val domeTop = -u * 0.26f
        val domeW = u * 0.56f
        val domeH = u * 0.48f

        // Cúpula colorida em 4 gomos
        drawArc(
            color = red,
            startAngle = 180f,
            sweepAngle = 45f,
            useCenter = true,
            topLeft = Offset(domeLeft, domeTop),
            size = Size(domeW, domeH),
        )
        drawArc(
            color = yellow,
            startAngle = 225f,
            sweepAngle = 45f,
            useCenter = true,
            topLeft = Offset(domeLeft, domeTop),
            size = Size(domeW, domeH),
        )
        drawArc(
            color = green,
            startAngle = 270f,
            sweepAngle = 45f,
            useCenter = true,
            topLeft = Offset(domeLeft, domeTop),
            size = Size(domeW, domeH),
        )
        drawArc(
            color = blue,
            startAngle = 315f,
            sweepAngle = 45f,
            useCenter = true,
            topLeft = Offset(domeLeft, domeTop),
            size = Size(domeW, domeH),
        )

        // Faixa/aba frontal do bonezinho
        drawRoundRect(
            color = darkVisor,
            topLeft = Offset(-u * 0.28f, -u * 0.05f),
            size = Size(u * 0.68f, u * 0.09f),
            cornerRadius = CornerRadius(u * 0.045f, u * 0.045f),
        )

        // Haste e hélice girando no topo
        val stemTopY = -u * 0.36f
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(0f, -u * 0.25f),
            end = Offset(0f, stemTopY),
            strokeWidth = (u * 0.045f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
        val spinSpan = (cos(swimPhase * 5f) * u * 0.24f)
        val bladeThickness = (u * 0.055f).coerceAtLeast(1.2f)
        hatPath.reset()
        drawLine(
            color = yellow,
            start = Offset(-spinSpan, stemTopY),
            end = Offset(0f, stemTopY),
            strokeWidth = bladeThickness,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = red,
            start = Offset(0f, stemTopY),
            end = Offset(spinSpan, stemTopY),
            strokeWidth = bladeThickness,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = blue,
            radius = u * 0.055f,
            center = Offset(0f, stemTopY),
        )
    }
}

private fun DrawScope.drawTopHat(u: Float, alpha: Float) {
    withTransform({
        translate(left = u * 0.24f, top = -u * 0.30f)
        rotate(degrees = -12f, pivot = Offset.Zero)
    }) {
        val hatDark = Color(0xFF1F232A).copy(alpha = alpha)
        val bandColor = Color(0xFFE84855).copy(alpha = alpha)
        // Aba
        drawOval(
            color = hatDark,
            topLeft = Offset(-u * 0.34f, -u * 0.06f),
            size = Size(u * 0.68f, u * 0.15f),
        )
        // Copa
        drawRoundRect(
            color = hatDark,
            topLeft = Offset(-u * 0.20f, -u * 0.44f),
            size = Size(u * 0.40f, u * 0.42f),
            cornerRadius = CornerRadius(u * 0.05f, u * 0.05f),
        )
        // Fita
        drawRect(
            color = bandColor,
            topLeft = Offset(-u * 0.20f, -u * 0.14f),
            size = Size(u * 0.40f, u * 0.09f),
        )
    }
}

private fun DrawScope.drawSunHat(u: Float, alpha: Float, hatPath: Path) {
    withTransform({
        translate(left = u * 0.24f, top = -u * 0.30f)
        rotate(degrees = -10f, pivot = Offset.Zero)
    }) {
        val straw = Color(0xFFF2C97D).copy(alpha = alpha)
        val strawShade = Color(0xFFD1A252).copy(alpha = alpha)
        val ribbon = Color(0xFF3A86FF).copy(alpha = alpha)
        // Aba larga de palha
        drawOval(
            color = strawShade,
            topLeft = Offset(-u * 0.44f, -u * 0.06f),
            size = Size(u * 0.88f, u * 0.18f),
        )
        drawOval(
            color = straw,
            topLeft = Offset(-u * 0.44f, -u * 0.09f),
            size = Size(u * 0.88f, u * 0.15f),
        )
        // Cúpula arredondada
        hatPath.reset()
        hatPath.moveTo(-u * 0.22f, -u * 0.02f)
        hatPath.quadraticTo(-u * 0.22f, -u * 0.34f, 0f, -u * 0.34f)
        hatPath.quadraticTo(u * 0.22f, -u * 0.34f, u * 0.22f, -u * 0.02f)
        hatPath.close()
        drawPath(path = hatPath, color = straw)
        // Fita colorida
        drawRect(
            color = ribbon,
            topLeft = Offset(-u * 0.22f, -u * 0.11f),
            size = Size(u * 0.44f, u * 0.07f),
        )
    }
}

private fun DrawScope.drawLollipop(
    u: Float,
    candyColor: Color,
    alpha: Float,
    swimFlap: Float,
) {
    val sway = swimFlap * u * 0.04f
    val hand = Offset(u * 0.48f, u * 0.22f)
    val candyCenter = Offset(u * 1.12f, u * 0.02f + sway)
    val r = u * 0.23f
    // Palito branco
    drawLine(
        color = Color.White.copy(alpha = alpha),
        start = hand,
        end = candyCenter,
        strokeWidth = (u * 0.065f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )
    // Disco colorido do pirulito
    drawCircle(
        color = candyColor,
        radius = r,
        center = candyCenter,
    )
    // Espiral branca decorativa
    val swirlStroke = Stroke(width = (u * 0.045f).coerceAtLeast(1f), cap = StrokeCap.Round)
    drawArc(
        color = Color.White.copy(alpha = alpha * 0.90f),
        startAngle = 0f,
        sweepAngle = 210f,
        useCenter = false,
        topLeft = Offset(candyCenter.x - r * 0.68f, candyCenter.y - r * 0.68f),
        size = Size(r * 1.36f, r * 1.36f),
        style = swirlStroke,
    )
    drawArc(
        color = Color.White.copy(alpha = alpha * 0.90f),
        startAngle = 180f,
        sweepAngle = 200f,
        useCenter = false,
        topLeft = Offset(candyCenter.x - r * 0.34f, candyCenter.y - r * 0.34f),
        size = Size(r * 0.68f, r * 0.68f),
        style = swirlStroke,
    )
    // Brilho
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.85f),
        radius = r * 0.16f,
        center = Offset(candyCenter.x - r * 0.26f, candyCenter.y - r * 0.28f),
    )
}
