package com.krillion.core.designsystem.components

import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.disabled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.krillion.core.designsystem.R
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * #2 Hold to Confirm: destructive CTA that fills smoothly while held and drains
 * back if released early. Includes TalkBack confirmation dialog.
 */
@Composable
fun KrillionHoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMillis: Int = 450,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.errorContainer,
    fillColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    filledContentColor: Color = MaterialTheme.colorScheme.onError,
    holdingLabel: String? = null,
    insideConfirmationDialog: Boolean = false,
    shape: Shape = RoundedCornerShape(12.dp),
    compact: Boolean = false,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val useFilledInk by remember {
        derivedStateOf { progress.value > 0.45f }
    }
    val activeInk by animateColorAsState(
        targetValue = if (useFilledInk) filledContentColor else contentColor,
        animationSpec = tween(120),
        label = "hold_confirm_ink",
    )

    val confirm by rememberUpdatedState(onConfirmed)
    var confirmAccessible by remember(label, enabled) { mutableStateOf(false) }
    val activate = {
        if (insideConfirmationDialog) confirm() else confirmAccessible = true
    }
    if (confirmAccessible && enabled) {
        AlertDialog(
            onDismissRequest = { confirmAccessible = false },
            title = { Text(label) },
            confirmButton = {
                TextButton(onClick = { confirmAccessible = false; confirm() }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.krillion_btn_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAccessible = false }) {
                    Text(androidx.compose.ui.res.stringResource(R.string.krillion_btn_cancel))
                }
            },
        )
    }
    val gestureMod = if (enabled) {
        Modifier.pointerInput(enabled, holdDurationMillis, reducedMotion) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isHolding = true
                val fillJob = scope.launch {
                    val duration = holdDurationMillis.coerceAtLeast(1)
                    val started = android.os.SystemClock.elapsedRealtime()
                    if (!reducedMotion) {
                        progress.animateTo(1f, tween(duration, easing = LinearEasing))
                    }
                    // A escala das animações nunca deve encurtar a proteção.
                    delay((duration - (android.os.SystemClock.elapsedRealtime() - started)).coerceAtLeast(0L))
                    if (isHolding) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        confirm()
                        progress.snapTo(0f)
                        isHolding = false
                    }
                }
                try {
                    waitForUpOrCancellation()
                } finally {
                    fillJob.cancel()
                    isHolding = false
                    scope.launch {
                        progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        )
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .onKeyEvent { event ->
                if (!enabled || (event.key != Key.Enter && event.key != Key.Spacebar && event.key != Key.DirectionCenter)) {
                    false
                } else {
                    if (event.type == KeyEventType.KeyUp) activate()
                    true
                }
            }
            .focusable(enabled)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
                if (!enabled) disabled()
                onClick(label = label) {
                    if (enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        activate()
                        true
                    } else {
                        false
                    }
                }
            }
            .then(gestureMod)
            .drawWithContent {
                drawRect(color = containerColor)
                val p = progress.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    drawRect(
                        color = fillColor,
                        size = Size(size.width * p, size.height),
                    )
                }
                drawContent()
            }
            .padding(horizontal = if (compact) 2.dp else 16.dp, vertical = if (compact) 7.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides activeInk) {
            if (compact) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (icon != null) Icon(icon, null, Modifier.size(20.dp))
                    Text(
                        text = if (isHolding && !holdingLabel.isNullOrBlank()) holdingLabel else label,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = if (isHolding && !holdingLabel.isNullOrBlank()) holdingLabel else label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * #3 Magnetic Press-Follow modifier: observes pointer input on `PointerEventPass.Initial`
 * without consuming events so click handlers continue working normally.
 */
fun Modifier.krillionMagneticPress(
    maxPullDp: Dp = 5.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    if (!enabled || reducedMotion) return@composed this

    val density = LocalDensity.current
    val maxPullPx = with(density) { maxPullDp.toPx() }
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    this
        .onSizeChanged { boxSize = it }
        .pointerInput(enabled, maxPullPx) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.firstOrNull { it.pressed }
                    if (pressed != null && boxSize.width > 0 && boxSize.height > 0) {
                        val dx = pressed.position.x - boxSize.width / 2f
                        val dy = pressed.position.y - boxSize.height / 2f
                        val tx = KrillionMotionMath.magneticDisplacement(dx, maxPullPx)
                        val ty = KrillionMotionMath.magneticDisplacement(dy, maxPullPx)
                        scope.launch {
                            offsetX.snapTo(tx)
                            offsetY.snapTo(ty)
                        }
                    } else if (offsetX.value != 0f || offsetY.value != 0f) {
                        val springSpec = spring<Float>(
                            dampingRatio = 0.62f,
                            stiffness = 420f,
                        )
                        scope.launch { offsetX.animateTo(0f, springSpec) }
                        scope.launch { offsetY.animateTo(0f, springSpec) }
                    }
                }
            }
        }
        .graphicsLayer {
            translationX = offsetX.value
            translationY = offsetY.value
        }
}

/**
 * #3 Magnetic Surface with parallax depth: container pulls up to [containerPullDp]
 * while the inner content pulls slightly further ([contentPullDp]).
 */
@Composable
fun KrillionMagneticSurface(
    modifier: Modifier = Modifier,
    containerPullDp: Dp = 5.dp,
    contentPullDp: Dp = 8.dp,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    if (!enabled || reducedMotion) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) { content() }
        return
    }
    val density = LocalDensity.current
    val outerPullPx = with(density) { containerPullDp.toPx() }
    val innerExtraPx = with(density) { (contentPullDp - containerPullDp).coerceAtLeast(0.dp).toPx() }
    val scope = rememberCoroutineScope()
    val ox = remember { Animatable(0f) }
    val oy = remember { Animatable(0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .pointerInput(enabled, outerPullPx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.firstOrNull { it.pressed }
                        if (pressed != null && boxSize.width > 0 && boxSize.height > 0) {
                            val dx = pressed.position.x - boxSize.width / 2f
                            val dy = pressed.position.y - boxSize.height / 2f
                            val normX = KrillionMotionMath.magneticDisplacement(dx, outerPullPx) / outerPullPx.coerceAtLeast(1f)
                            val normY = KrillionMotionMath.magneticDisplacement(dy, outerPullPx) / outerPullPx.coerceAtLeast(1f)
                            scope.launch {
                                ox.snapTo(normX)
                                oy.snapTo(normY)
                            }
                        } else if (ox.value != 0f || oy.value != 0f) {
                            val spec = spring<Float>(dampingRatio = 0.62f, stiffness = 420f)
                            scope.launch { ox.animateTo(0f, spec) }
                            scope.launch { oy.animateTo(0f, spec) }
                        }
                    }
                }
            }
            .graphicsLayer {
                translationX = ox.value * outerPullPx
                translationY = oy.value * outerPullPx
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationX = ox.value * innerExtraPx
                translationY = oy.value * innerExtraPx
            },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

/**
 * #6 Button to Progress: CTA that morphs in place into a pill/circular progress indicator.
 */
@Composable
fun KrillionProgressButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    loadingText: String? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val cornerRadius by animateDpAsState(
        targetValue = if (loading) 24.dp else 12.dp,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "progress_btn_corner",
    )
    val spinInfinite = rememberInfiniteTransition(label = "progress_btn_spin")
    val spinAngleState = if (loading && progress == null && !reducedMotion) {
        spinInfinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "progress_btn_angle",
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val detProgressState = animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "progress_btn_det",
    )

    Surface(
        onClick = { if (!loading && enabled) onClick() },
        enabled = enabled && !loading,
        shape = RoundedCornerShape(cornerRadius),
        color = if (enabled || loading) containerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (enabled || loading) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .heightIn(min = 48.dp)
            .animateContentSize(
                animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f),
            ),
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = if (loading && loadingText.isNullOrBlank()) 14.dp else 18.dp,
                vertical = 10.dp,
            ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = loading,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "progress_btn_content",
            ) { isBusy ->
                if (isBusy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val strokeW = 2.4.dp.toPx()
                            drawCircle(
                                color = contentColor.copy(alpha = 0.25f),
                                style = Stroke(width = strokeW),
                            )
                            if (progress != null) {
                                val sweep = (detProgressState.value * 360f).coerceIn(4f, 360f)
                                drawArc(
                                    color = contentColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            } else {
                                drawArc(
                                    color = contentColor,
                                    startAngle = spinAngleState.value - 90f,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            }
                        }
                        if (!loadingText.isNullOrBlank()) {
                            Text(
                                text = loadingText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else if (progress != null) {
                            Text(
                                text = "${(progress.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
