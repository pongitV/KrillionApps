package com.krillion.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * #1 Toggle Squash: pill switch whose knob stretches horizontally as it slides
 * and snaps back into a round shape on arrival, drawn purely inside `Canvas`.
 */
@Composable
fun KrillionSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    checkedThumbColor: Color = MaterialTheme.colorScheme.onPrimary,
    uncheckedThumbColor: Color = MaterialTheme.colorScheme.outline,
    borderColor: Color = MaterialTheme.colorScheme.outline,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val progressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            krillionSpring(dampingRatio = 0.72f, stiffness = 460f, fallbackDurationMillis = 200)
        },
        label = "krillion_switch_progress",
    )

    val interactionModifier = if (onCheckedChange != null) {
        modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                },
            )
    } else {
        modifier
    }

    val alpha = if (enabled) 1f else 0.45f

    Box(
        modifier = interactionModifier.graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 52.dp, height = 30.dp)) {
            val p = progressState.value
            val trackRadius = CornerRadius(size.height / 2f, size.height / 2f)
            val trackColor = lerp(uncheckedTrackColor, checkedTrackColor, p)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = trackRadius,
            )
            if (p < 0.99f) {
                val strokePx = 1.6.dp.toPx()
                drawRoundRect(
                    color = borderColor.copy(alpha = (1f - p) * 0.75f),
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius((size.height - strokePx) / 2f, (size.height - strokePx) / 2f),
                    style = Stroke(width = strokePx),
                )
            }

            val stretch = if (reducedMotion) 1f else KrillionMotionMath.toggleKnobStretchFactor(p)
            val hFactor = if (reducedMotion) 1f else KrillionMotionMath.toggleKnobHeightFactor(p)
            val baseSize = (18.dp.toPx() + (22.dp.toPx() - 18.dp.toPx()) * p)
            val maxKnobW = (size.width - 8.dp.toPx()).coerceAtLeast(baseSize)
            val knobW = (baseSize * stretch).coerceAtMost(maxKnobW)
            val knobH = baseSize * hFactor
            val minCenterX = size.height / 2f
            val maxCenterX = size.width - size.height / 2f
            val centerX = minCenterX + (maxCenterX - minCenterX) * p
            val knobColor = lerp(uncheckedThumbColor, checkedThumbColor, p)

            drawRoundRect(
                color = knobColor,
                topLeft = Offset(centerX - knobW / 2f, (size.height - knobH) / 2f),
                size = Size(knobW, knobH),
                cornerRadius = CornerRadius(knobH / 2f, knobH / 2f),
            )
        }
    }
}

/**
 * #10 Liquid Heart / Pin / Check: elastic squash-and-pop icon toggle with 6 radial
 * droplets bursting out in the active theme color.
 */
@Composable
fun KrillionLiquidToggleIcon(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    checkedIcon: ImageVector,
    uncheckedIcon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    checkedTint: Color = MaterialTheme.colorScheme.primary,
    uncheckedTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 24.dp,
    buttonSize: Dp = 44.dp,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val burst = remember { Animatable(0f) }
    var wasChecked by remember { mutableStateOf(checked) }

    LaunchedEffect(checked) {
        if (checked && !wasChecked && !reducedMotion) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            burst.snapTo(0f)
        }
        wasChecked = checked
    }

    val iconTint by animateColorAsState(
        targetValue = if (checked) checkedTint else uncheckedTint,
        animationSpec = tween(160),
        label = "liquid_icon_tint",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(buttonSize)
            .clip(CircleShape)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { next ->
                    haptic.performHapticFeedback(
                        if (next) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                    )
                    if (next && !reducedMotion) {
                        scope.launch {
                            burst.snapTo(0f)
                            burst.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                            burst.snapTo(0f)
                        }
                    }
                    onCheckedChange(next)
                },
            )
            .semantics { this.contentDescription = contentDescription }
            .drawBehind {
                val p = burst.value
                if (p > 0.01f && p < 0.99f && !reducedMotion) {
                    val alpha = KrillionMotionMath.liquidBurstAlpha(p)
                    val radiusFrac = KrillionMotionMath.liquidBurstRadiusFraction(p)
                    val maxR = size.minDimension * 0.48f
                    val dist = iconSize.toPx() * 0.40f + maxR * 0.55f * radiusFrac
                    val dotR = (3.2.dp.toPx() * (1f - p * 0.55f)).coerceAtLeast(1.dp.toPx())
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    for (i in 0 until 6) {
                        val angle = (i * 60.0 - 90.0) * PI / 180.0
                        val x = cx + cos(angle).toFloat() * dist
                        val y = cy + sin(angle).toFloat() * dist
                        drawCircle(
                            color = checkedTint.copy(alpha = alpha * 0.85f),
                            radius = dotR,
                            center = Offset(x, y),
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (checked) checkedIcon else uncheckedIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    if (!reducedMotion) {
                        val s = KrillionMotionMath.liquidHeartScale(burst.value)
                        scaleX = s
                        scaleY = s
                    }
                },
        )
    }
}
