package com.krillion.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * #5 Skeleton Shimmer block drawn entirely in draw phase for smooth 60fps performance.
 */
@Composable
fun KrillionSkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    baseColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    highlightColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
) {
    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "krillion_skeleton")
    val shimmerState = if (reducedMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "skeleton_sweep",
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = baseColor)
                if (!reducedMotion) {
                    val p = shimmerState.value
                    val widthPx = size.width.coerceAtLeast(1f)
                    val bandW = widthPx * 0.65f
                    val startX = -bandW + p * (widthPx + bandW * 2f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(baseColor, highlightColor, baseColor),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandW, size.height * 0.35f),
                        ),
                    )
                }
            },
    )
}

/**
 * #5 Skeleton Handoff: transitions shimmer placeholders smoothly into real content.
 */
@Composable
fun KrillionSkeletonHandoff(
    isLoading: Boolean,
    skeleton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    AnimatedContent(
        targetState = isLoading,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
            } else {
                (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                    scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                    fadeOut(tween(200))
            }
        },
        modifier = modifier,
        label = "krillion_skeleton_handoff",
    ) { loading ->
        if (loading) skeleton() else content()
    }
}
