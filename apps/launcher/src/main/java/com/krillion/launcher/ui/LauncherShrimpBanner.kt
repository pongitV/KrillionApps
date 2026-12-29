package com.krillion.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import com.krillion.core.designsystem.components.rememberReducedMotion
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * Notificação flutuante que segue o tema claro/escuro atual e usa o mesmo camarão
 * do widget animado de Clima (sem deslocar ícones nem widgets da tela inicial).
 */
@Composable
internal fun DefaultLauncherShrimpBanner(
    visible: Boolean,
    accentColor: Color,
    onRequestDefaultHome: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val cardBg = if (isDark) Color(0xFF101319).copy(alpha = 0.93f) else Color(0xFFF6FAFF).copy(alpha = 0.96f)
    val borderColor = accentColor.copy(alpha = if (isDark) 0.65f else 0.55f)
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val bodyColor = if (isDark) Color.White.copy(alpha = 0.84f) else Color(0xFF334155)
    val closeColor = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF475569)
    val avatarGradient = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF0B284E), Color(0xFF061833)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFCFEFFF), Color(0xFF74CAFF)))
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(320, easing = FastOutSlowInEasing),
            initialOffsetY = { -it - 40 },
        ) + fadeIn(tween(240)),
        exit = slideOutVertically(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            targetOffsetY = { -it - 40 },
        ) + fadeOut(tween(180)),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardBg,
            border = BorderStroke(1.2.dp, borderColor),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                                Color.Transparent,
                                accentColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                            ),
                        ),
                    )
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(avatarGradient),
                ) {
                    WavingShrimpMascot(
                        accentColor = accentColor,
                        modifier = Modifier.size(54.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(R.string.shrimp_default_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = appString(R.string.shrimp_default_body),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                color = bodyColor,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = appString(DesignR.string.krillion_btn_close),
                                tint = closeColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accentColor,
                            modifier = Modifier.clickable(onClick = onRequestDefaultHome),
                        ) {
                            Text(
                                text = appString(R.string.shrimp_default_cta),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = resolveAutoContentColor(accentColor),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mascote camarão idêntico ao `drawOceanShrimp` do widget animado de Clima,
 * adaptado automaticamente ao tema claro/escuro atual.
 */
@Composable
internal fun WavingShrimpMascot(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDarkTheme = LocalKrillionIsDark.current
    val reducedMotion = rememberReducedMotion()
    val a11yTitle = appString(R.string.shrimp_default_title)

    val transition = rememberInfiniteTransition(label = "shrimp_banner_mascot")
    val phaseRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_banner_phase",
    )
    val blinkCycleRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_banner_blink",
    )

    val phase = if (reducedMotion) 0f else phaseRaw
    val isBlinking = !reducedMotion && blinkCycleRaw > 0.93f

    val bodyColor = if (isDarkTheme) Color(0xFFFF7043) else Color(0xFF5A5E66)
    val shadeColor = if (isDarkTheme) Color(0xFFE64A19) else Color(0xFF3E4147)
    val highlightColor = if (isDarkTheme) Color(0xFFFFAB91) else Color(0xFF8B909A)
    val seamColor = if (isDarkTheme) Color(0xFFBF360C) else Color(0xFF2B2E33)
    val smileColor = if (isDarkTheme) Color(0xFF3E2723) else Color(0xFF1F2126)

    val ant1Path = remember { Path() }
    val ant2Path = remember { Path() }
    val tailPath = remember { Path() }
    val wavePath = remember { Path() }

    Canvas(modifier = modifier.krillionCanvasSemantics(a11yTitle)) {
        val w = size.width
        val h = size.height
        val u = minOf(w, h) * 0.30f
        val bobY = sin(phase) * (u * 0.12f)
        val tiltDeg = sin(phase) * 5f
        val antennaSway = sin(phase * 1.5f) * 2.2f
        val center = Offset(w * 0.48f, h * 0.62f + bobY)

        // Bolhinhas discretas no topo
        val bubbleColor = (if (isDarkTheme) Color(0xFF9AC5FF) else Color.White).copy(alpha = 0.55f)
        drawCircle(bubbleColor, radius = u * 0.10f, center = Offset(w * 0.22f, h * 0.24f - bobY * 0.5f))
        drawCircle(bubbleColor.copy(alpha = 0.38f), radius = u * 0.065f, center = Offset(w * 0.30f, h * 0.16f + bobY * 0.3f))

        translate(left = center.x, top = center.y) {
            rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                // Antenas balançando
                val swayPx = antennaSway.dp.toPx() * 0.35f
                ant1Path.reset()
                ant1Path.moveTo(u * 0.36f, -u * 0.56f)
                ant1Path.quadraticTo(u * 0.85f, -u * 1.10f + swayPx, u * 1.35f, -u * 0.90f + swayPx * 1.3f)
                ant2Path.reset()
                ant2Path.moveTo(u * 0.42f, -u * 0.44f)
                ant2Path.quadraticTo(u * 0.95f, -u * 0.72f - swayPx * 0.5f, u * 1.38f, -u * 0.42f + swayPx)
                drawPath(ant1Path, color = shadeColor, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                drawPath(ant2Path, color = shadeColor, style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))

                // Leque da cauda à esquerda
                tailPath.reset()
                tailPath.moveTo(-u * 0.82f, u * 0.14f)
                tailPath.quadraticTo(-u * 1.32f, -u * 0.18f, -u * 1.24f, u * 0.24f)
                tailPath.quadraticTo(-u * 1.18f, u * 0.48f, -u * 0.82f, u * 0.24f)
                tailPath.close()
                drawPath(tailPath, color = shadeColor)
                drawPath(tailPath, color = seamColor, style = Stroke(width = 1.dp.toPx()))

                // Segmentos abdominais curvos
                drawOval(bodyColor, Offset(-u * 0.92f, -u * 0.20f), Size(u * 0.62f, u * 0.56f))
                drawOval(shadeColor, Offset(-u * 0.62f, -u * 0.36f), Size(u * 0.66f, u * 0.66f))
                drawOval(bodyColor, Offset(-u * 0.30f, -u * 0.54f), Size(u * 0.72f, u * 0.76f))
                // Cabeça / cefalotórax
                drawOval(bodyColor, Offset(-u * 0.04f, -u * 0.72f), Size(u * 0.82f, u * 0.74f))

                // Contornos dos segmentos (estética Krillion / Clima)
                drawArc(
                    color = seamColor.copy(alpha = 0.65f),
                    startAngle = 115f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(-u * 0.62f, -u * 0.36f),
                    size = Size(u * 0.66f, u * 0.66f),
                    style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = seamColor.copy(alpha = 0.65f),
                    startAngle = 110f,
                    sweepAngle = 135f,
                    useCenter = false,
                    topLeft = Offset(-u * 0.30f, -u * 0.54f),
                    size = Size(u * 0.72f, u * 0.76f),
                    style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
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
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Olho brilhante (com piscadinha ocasional)
                if (isBlinking) {
                    drawLine(
                        color = Color(0xFF16110F),
                        start = Offset(u * 0.39f, -u * 0.42f),
                        end = Offset(u * 0.56f, -u * 0.42f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                } else {
                    val eyeCenter = Offset(u * 0.48f, -u * 0.42f)
                    drawCircle(color = Color(0xFF16110F), radius = u * 0.088f, center = eyeCenter)
                    drawCircle(
                        color = Color.White,
                        radius = u * 0.034f,
                        center = Offset(eyeCenter.x + u * 0.025f, eyeCenter.y - u * 0.025f),
                    )
                }

                // Sorriso simpático
                drawArc(
                    color = smileColor,
                    startAngle = 15f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(u * 0.38f, -u * 0.24f),
                    size = Size(u * 0.22f, u * 0.12f),
                    style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Onda suave na base do avatar
        val baseY = h * 0.78f
        wavePath.reset()
        wavePath.moveTo(0f, baseY + sin(phase) * 2.dp.toPx())
        var x = 0f
        while (x <= w + 6f) {
            val t = (x / w) * (2.0 * PI).toFloat()
            wavePath.lineTo(x, baseY + sin(t + phase) * 2.dp.toPx())
            x += 6f
        }
        wavePath.lineTo(w, h)
        wavePath.lineTo(0f, h)
        wavePath.close()
        drawPath(
            path = wavePath,
            color = if (isDarkTheme) Color(0xFF144278).copy(alpha = 0.65f) else accentColor.copy(alpha = 0.28f),
        )
    }
}
