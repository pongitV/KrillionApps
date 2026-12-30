package com.krillion.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * #7 Origin Aware Menu: Popup that stays mounted during exit so it visibly expands from
 * and collapses back toward the triggering control's [transformOrigin].
 */
@Composable
fun KrillionOriginMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    transformOrigin: TransformOrigin = TransformOrigin(0.08f, 0f),
    alignment: Alignment = Alignment.TopStart,
    offset: IntOffset = IntOffset.Zero,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = expanded

    if (transitionState.currentState || transitionState.targetState) {
        Popup(
            alignment = alignment,
            offset = offset,
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true),
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = if (reducedMotion) {
                    fadeIn(tween(100))
                } else {
                    scaleIn(
                        animationSpec = tween(190, easing = FastOutSlowInEasing),
                        initialScale = 0.78f,
                        transformOrigin = transformOrigin,
                    ) + fadeIn(tween(150))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(90))
                } else {
                    scaleOut(
                        animationSpec = tween(140, easing = FastOutSlowInEasing),
                        targetScale = 0.84f,
                        transformOrigin = transformOrigin,
                    ) + fadeOut(tween(120))
                },
            ) {
                Surface(
                    modifier = modifier,
                    shape = shape,
                    color = containerColor,
                    contentColor = contentColor,
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .padding(vertical = 4.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

/**
 * #9 Scroll Velocity Tilt: tilts content slightly along X axis based on scroll velocity.
 */
fun Modifier.krillionScrollVelocityTilt(maxDegrees: Float = 2.8f): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) return@composed this

    val scope = rememberCoroutineScope()
    val tilt = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val connection = remember(maxDegrees) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val target = KrillionMotionMath.velocityTiltDegrees(consumed.y * 12f, maxDegrees)
                settleJob?.cancel()
                scope.launch { tilt.snapTo(target) }
                settleJob = scope.launch {
                    delay(90L)
                    tilt.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 320f))
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                settleJob?.cancel()
                tilt.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 360f))
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            rotationX = tilt.value
            cameraDistance = 14f * density
        }
}

/**
 * #9 Drag Velocity Tilt: rotates content slightly around Z axis based on horizontal drag velocity.
 */
fun Modifier.krillionDragVelocityTilt(
    velocityX: () -> Float,
    maxDegrees: Float = 3.8f,
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) return@composed this

    this.graphicsLayer {
        rotationZ = KrillionMotionMath.velocityTiltDegrees(velocityX(), maxDegrees)
    }
}
