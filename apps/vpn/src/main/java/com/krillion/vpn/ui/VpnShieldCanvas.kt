package com.krillion.vpn.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.vpn.model.VpnConnectionState

/**
 * Interactive pulsing protection shield button adapted to the active theme
 * (orange accent in dark mode, neutral slate/theme primary in light mode, emerald when protected).
 */
@Composable
internal fun VpnProtectionButton(
    state: VpnConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emerald = Color(0xFF2ECC71)
    val errorRed = MaterialTheme.colorScheme.error
    val accent by animateColorAsState(
        targetValue = when (state) {
            VpnConnectionState.CONNECTED -> emerald
            VpnConnectionState.CONNECTING -> MaterialTheme.colorScheme.primary
            VpnConnectionState.ERROR -> errorRed
            VpnConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(260),
        label = "vpn_accent",
    )

    val isAnimating = state == VpnConnectionState.CONNECTED || state == VpnConnectionState.CONNECTING
    val periodMs = if (state == VpnConnectionState.CONNECTING) 1050f else 2200f
    val clockMsState = com.krillion.core.designsystem.components.rememberKrillionFrameClock(active = isAnimating)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(196.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.vpn.R.string.cd_vpn_shield_status), state.name)) {
            val pulse = if (isAnimating) (clockMsState.value % periodMs.toLong()) / periodMs else 0f
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f
            if (state == VpnConnectionState.CONNECTED || state == VpnConnectionState.CONNECTING) {
                val r1 = baseRadius + (size.minDimension * 0.16f) * pulse
                val a1 = (1f - pulse) * 0.32f
                drawCircle(
                    color = accent.copy(alpha = a1),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 3.dp.toPx()),
                )
                val p2 = (pulse + 0.5f) % 1f
                val r2 = baseRadius + (size.minDimension * 0.16f) * p2
                val a2 = (1f - p2) * 0.24f
                drawCircle(
                    color = accent.copy(alpha = a2),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            drawCircle(
                color = accent.copy(alpha = if (state == VpnConnectionState.CONNECTED) 0.16f else 0.08f),
                radius = baseRadius * 1.12f,
                center = center,
            )
            drawCircle(
                color = accent.copy(alpha = 0.55f),
                radius = baseRadius * 1.12f,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .size(124.dp)
                .krillionPressScale()
                .clip(CircleShape)
                .clickable(onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = when (state) {
                            VpnConnectionState.CONNECTED -> Icons.Rounded.VerifiedUser
                            VpnConnectionState.CONNECTING -> Icons.Outlined.Shield
                            VpnConnectionState.DISCONNECTED, VpnConnectionState.ERROR -> Icons.Outlined.PowerSettingsNew
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
    }
}

/**
 * Compact live throughput sparkline drawn on Canvas for active WireGuard sessions.
 */
@Composable
internal fun VpnThroughputSparkline(
    samplesKbps: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.vpn.R.string.cd_vpn_throughput_graph)),
    ) {
        val gridColor = lineColor.copy(alpha = 0.14f)
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = gridColor,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 1.dp.toPx(),
        )
        if (samplesKbps.size < 2) return@Canvas
        val maxVal = (samplesKbps.maxOrNull() ?: 1f).coerceAtLeast(10f)
        val stepX = size.width / (samplesKbps.size - 1).coerceAtLeast(1)
        val path = Path()
        samplesKbps.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height - ((value / maxVal).coerceIn(0f, 1f) * (size.height - 6.dp.toPx())) - 3.dp.toPx()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
