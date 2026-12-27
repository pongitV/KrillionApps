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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R

/**
 * Notificação flutuante (não desloca ícones nem widgets) com mascote camarão animado dando oi.
 */
@Composable
internal fun DefaultLauncherShrimpBanner(
    visible: Boolean,
    accentColor: Color,
    onRequestDefaultHome: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            color = Color(0xFF0E1014).copy(alpha = 0.90f),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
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
                                accentColor.copy(alpha = 0.22f),
                                Color.Transparent,
                                accentColor.copy(alpha = 0.08f),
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
                        .background(accentColor.copy(alpha = 0.16f)),
                ) {
                    WavingShrimpMascot(
                        accentColor = accentColor,
                        modifier = Modifier.size(52.dp),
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
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = appString(R.string.shrimp_default_body),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                color = Color.White.copy(alpha = 0.86f),
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = appString(DesignR.string.krillion_btn_close),
                                tint = Color.White.copy(alpha = 0.78f),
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

@Composable
internal fun WavingShrimpMascot(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "shrimp_wave_transition")
    val waveAngle by transition.animateFloat(
        initialValue = -26f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shrimp_wave_angle",
    )
    val bobY by transition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(920, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shrimp_bob_y",
    )
    val antennaSway by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shrimp_antenna_sway",
    )
    val blinkCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_blink",
    )

    val isDark = LocalKrillionIsDark.current
    val bodyColor = if (isDark) Color(0xFFFF7A3D) else Color(0xFF5A5E66)
    val bodyShade = if (isDark) Color(0xFFD94F1E) else Color(0xFF3E4147)
    val bellyColor = if (isDark) Color(0xFFFFB285) else Color(0xFF8B909A)
    val stripeColor = (if (isDark) Color(0xFFFFC8A2) else Color(0xFFA8ADB7)).copy(alpha = 0.65f)
    val clawColor = if (isDark) Color(0xFFFF5E24) else Color(0xFF4A4E55)
    val smileColor = if (isDark) Color(0xFF5A1D08) else Color(0xFF1F2126)
    val highlight = if (isDark) accentColor.copy(alpha = 0.35f) else Color(0xFFA8ADB7).copy(alpha = 0.45f)
    val isBlinking = blinkCycle > 0.93f

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h) / 100f

        withTransform({
            translate(left = 0f, top = bobY * s)
        }) {
            // Bolhinhas discretas flutuando
            drawCircle(
                color = Color.White.copy(alpha = 0.50f),
                radius = 3.2f * s,
                center = Offset(18f * s, (20f + bobY * 0.6f) * s),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = 2.0f * s,
                center = Offset(26f * s, (12f - bobY * 0.5f) * s),
            )

            // Antenas balançando suavemente
            rotate(degrees = antennaSway, pivot = Offset(62f * s, 26f * s)) {
                val ant1 = Path().apply {
                    moveTo(62f * s, 26f * s)
                    cubicTo(74f * s, 10f * s, 88f * s, 10f * s, 94f * s, 22f * s)
                }
                drawPath(
                    path = ant1,
                    color = bodyShade,
                    style = Stroke(width = 2.4f * s, cap = StrokeCap.Round),
                )
                val ant2 = Path().apply {
                    moveTo(58f * s, 24f * s)
                    cubicTo(65f * s, 6f * s, 82f * s, 4f * s, 88f * s, 12f * s)
                }
                drawPath(
                    path = ant2,
                    color = bodyColor,
                    style = Stroke(width = 2.0f * s, cap = StrokeCap.Round),
                )
            }

            // Cauda em leque
            val tail = Path().apply {
                moveTo(30f * s, 72f * s)
                lineTo(14f * s, 64f * s)
                quadraticTo(10f * s, 76f * s, 18f * s, 84f * s)
                lineTo(30f * s, 76f * s)
                close()
            }
            drawPath(path = tail, color = bodyShade)
            val tail2 = Path().apply {
                moveTo(31f * s, 74f * s)
                lineTo(18f * s, 84f * s)
                quadraticTo(24f * s, 92f * s, 34f * s, 86f * s)
                close()
            }
            drawPath(path = tail2, color = bodyColor)

            // Corpo curvado do camarão
            val bodyPath = Path().apply {
                moveTo(29f * s, 73f * s)
                cubicTo(14f * s, 54f * s, 22f * s, 22f * s, 54f * s, 22f * s)
                cubicTo(72f * s, 22f * s, 76f * s, 38f * s, 64f * s, 46f * s)
                cubicTo(48f * s, 48f * s, 44f * s, 62f * s, 48f * s, 72f * s)
                cubicTo(44f * s, 80f * s, 34f * s, 80f * s, 29f * s, 73f * s)
                close()
            }
            drawPath(path = bodyPath, color = bodyColor)
            drawPath(
                path = bodyPath,
                color = bodyShade,
                style = Stroke(width = 2.4f * s, join = StrokeJoin.Round),
            )

            // Barriguinha clara
            drawRoundRect(
                color = bellyColor.copy(alpha = 0.72f),
                topLeft = Offset(38f * s, 42f * s),
                size = Size(18f * s, 26f * s),
                cornerRadius = CornerRadius(9f * s, 9f * s),
            )

            // Segmentos da casca
            drawArc(
                color = stripeColor,
                startAngle = 145f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(22f * s, 30f * s),
                size = Size(30f * s, 22f * s),
                style = Stroke(width = 2.5f * s, cap = StrokeCap.Round),
            )
            drawArc(
                color = stripeColor,
                startAngle = 155f,
                sweepAngle = 75f,
                useCenter = false,
                topLeft = Offset(22f * s, 44f * s),
                size = Size(28f * s, 22f * s),
                style = Stroke(width = 2.5f * s, cap = StrokeCap.Round),
            )

            // Perninhas fofas
            for (i in 0..2) {
                val py = (54f + i * 7.5f) * s
                drawLine(
                    color = bodyShade,
                    start = Offset(48f * s, py),
                    end = Offset((56f + i * 1.5f) * s, py + 4f * s),
                    strokeWidth = 2.3f * s,
                    cap = StrokeCap.Round,
                )
            }

            // Bracinho/pinça dando "OI!" animado
            rotate(degrees = waveAngle, pivot = Offset(60f * s, 46f * s)) {
                drawLine(
                    color = bodyShade,
                    start = Offset(60f * s, 46f * s),
                    end = Offset(78f * s, 34f * s),
                    strokeWidth = 4.2f * s,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = bodyColor,
                    start = Offset(60f * s, 46f * s),
                    end = Offset(78f * s, 34f * s),
                    strokeWidth = 2.6f * s,
                    cap = StrokeCap.Round,
                )
                // Pinça aberta acenando
                val claw = Path().apply {
                    moveTo(77f * s, 35f * s)
                    lineTo(86f * s, 26f * s)
                    quadraticTo(92f * s, 32f * s, 83f * s, 37f * s)
                    lineTo(90f * s, 41f * s)
                    quadraticTo(82f * s, 44f * s, 77f * s, 35f * s)
                    close()
                }
                drawPath(path = claw, color = clawColor)
                drawPath(
                    path = claw,
                    color = bodyShade,
                    style = Stroke(width = 1.6f * s, join = StrokeJoin.Round),
                )
            }

            // Olhinho expressivo + bochecha rosada
            if (isBlinking) {
                drawLine(
                    color = Color(0xFF1A120E),
                    start = Offset(55f * s, 32f * s),
                    end = Offset(64f * s, 32f * s),
                    strokeWidth = 2.6f * s,
                    cap = StrokeCap.Round,
                )
            } else {
                drawCircle(color = Color.White, radius = 5.4f * s, center = Offset(59.5f * s, 32f * s))
                drawCircle(color = Color(0xFF1A120E), radius = 3.2f * s, center = Offset(61f * s, 32f * s))
                drawCircle(color = Color.White, radius = 1.3f * s, center = Offset(62f * s, 30.6f * s))
            }
            // Bochechinha feliz
            drawCircle(color = highlight, radius = 3.6f * s, center = Offset(54f * s, 39f * s))
            // Sorriso
            drawArc(
                color = smileColor,
                startAngle = 15f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(58f * s, 35.5f * s),
                size = Size(10f * s, 6f * s),
                style = Stroke(width = 1.8f * s, cap = StrokeCap.Round),
            )
        }
    }
}
