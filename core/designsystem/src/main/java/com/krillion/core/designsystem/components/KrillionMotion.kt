package com.krillion.core.designsystem.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Detects whether the system reduced-motion setting (`ANIMATOR_DURATION_SCALE == 0`) is enabled.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Pure math helpers powering all Krillion fluid micro-interactions.
 */
object KrillionMotionMath {
    fun toggleKnobStretchFactor(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f + 0.42f * sin(p * PI).toFloat()
    }

    fun toggleKnobHeightFactor(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - 0.14f * sin(p * PI).toFloat()
    }

    fun magneticDisplacement(offsetPx: Float, maxPullPx: Float): Float {
        if (maxPullPx <= 0f) return 0f
        return maxPullPx * (offsetPx / (abs(offsetPx) + maxPullPx * 2.5f))
    }

    fun velocityTiltDegrees(velocityPxPerSec: Float, maxDegrees: Float = 3.5f): Float {
        val cap = abs(maxDegrees)
        val norm = velocityPxPerSec / 1800f
        return (norm * cap).coerceIn(-cap, cap)
    }

    fun liquidHeartScale(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p <= 0f || p >= 1f -> 1f
            p < 0.22f -> {
                val t = p / 0.22f
                1f - 0.22f * sin(t * PI * 0.5).toFloat()
            }
            p < 0.55f -> {
                val t = (p - 0.22f) / 0.33f
                val eased = t * t * (3f - 2f * t)
                0.78f + (1.28f - 0.78f) * eased
            }
            else -> {
                val t = (p - 0.55f) / 0.45f
                1f + 0.28f * (1f - t) * cos(t * PI * 1.5).toFloat()
            }
        }
    }

    fun liquidBurstRadiusFraction(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return 1f - (1f - p) * (1f - p)
    }

    fun liquidBurstAlpha(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return sin(p * PI).toFloat().coerceIn(0f, 1f)
    }
}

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
            spring(dampingRatio = 0.72f, stiffness = 460f)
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
 * #2 Hold to Confirm: destructive CTA that fills smoothly while held and drains
 * back if released early. Includes TalkBack direct-click fallback.
 */
@Composable
fun KrillionHoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMillis: Int = 850,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.errorContainer,
    fillColor: Color = MaterialTheme.colorScheme.error,
    contentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    filledContentColor: Color = MaterialTheme.colorScheme.onError,
    holdingLabel: String? = null,
    shape: Shape = RoundedCornerShape(12.dp),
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

    val gestureMod = if (enabled) {
        Modifier.pointerInput(enabled, holdDurationMillis, reducedMotion) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isHolding = true
                val fillJob = scope.launch {
                    val dur = if (reducedMotion) 120 else holdDurationMillis
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = dur, easing = LinearEasing),
                    )
                    if (progress.value >= 0.999f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirmed()
                        progress.snapTo(0f)
                        isHolding = false
                    }
                }
                waitForUpOrCancellation()
                if (fillJob.isActive) {
                    fillJob.cancel()
                    isHolding = false
                    scope.launch {
                        progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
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
            .semantics(mergeDescendants = true) {
                contentDescription = label
                onClick(label = label) {
                    if (enabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirmed()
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides activeInk) {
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
 * Item model for [KrillionGlideNavigationBar].
 */
data class KrillionNavItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badgeCount: Int = 0,
    val contentDescription: String? = null,
)

/**
 * #4 Tap Pill Glide (Navigation Bar): elastic active-tab indicator where the leading
 * edge moves first (`stiffness = 620f`) and the trailing edge catches up (`stiffness = 320f`).
 */
@Composable
fun KrillionGlideNavigationBar(
    items: List<KrillionNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (items.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    var lastIndex by remember { mutableIntStateOf(safeIndex) }
    val movingRight = safeIndex >= lastIndex
    LaunchedEffect(safeIndex) { lastIndex = safeIndex }

    val fastSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.80f, stiffness = 620f)
    val slowSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.82f, stiffness = 320f)

    val leftEdgeState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "nav_pill_left",
    )
    val rightEdgeState = animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat(),
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "nav_pill_right",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        contentColor = unselectedContentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 68.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .selectableGroup()
                .drawBehind {
                    val slotW = size.width / items.size.toFloat()
                    val rawLeft = leftEdgeState.value * slotW
                    val rawRight = rightEdgeState.value * slotW
                    val pillH = 32.dp.toPx().coerceAtMost(size.height - 20.dp.toPx())
                    val pillW = (rawRight - rawLeft - 12.dp.toPx()).coerceAtLeast(pillH)
                    val cx = (rawLeft + rawRight) * 0.5f
                    val topY = 4.dp.toPx()
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(cx - pillW / 2f, topY),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { idx, item ->
                val isSelected = idx == safeIndex
                val tint = if (isSelected) selectedContentColor else unselectedContentColor
                val labelColor = if (isSelected) MaterialTheme.colorScheme.onSurface else unselectedContentColor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(idx) },
                        )
                        .semantics {
                            if (item.contentDescription != null) {
                                contentDescription = item.contentDescription
                            }
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier = Modifier.height(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val iconVec = if (isSelected) item.selectedIcon else item.icon
                        if (item.badgeCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text(
                                            text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                            maxLines = 1,
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        } else {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * #4 Tap Pill Glide (Segmented Tab Row): compact segmented selector with elastic leading/trailing pill.
 */
@Composable
fun KrillionGlideTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (tabs.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    var lastIndex by remember { mutableIntStateOf(safeIndex) }
    val movingRight = safeIndex >= lastIndex
    LaunchedEffect(safeIndex) { lastIndex = safeIndex }

    val fastSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.80f, stiffness = 620f)
    val slowSpec = if (reducedMotion) snap<Float>() else spring(dampingRatio = 0.82f, stiffness = 320f)

    val leftEdgeState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (movingRight) slowSpec else fastSpec,
        label = "tab_pill_left",
    )
    val rightEdgeState = animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat(),
        animationSpec = if (movingRight) fastSpec else slowSpec,
        label = "tab_pill_right",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = unselectedContentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup()
                .drawBehind {
                    val slotW = size.width / tabs.size.toFloat()
                    val leftPx = leftEdgeState.value * slotW
                    val rightPx = rightEdgeState.value * slotW
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(leftPx, 0f),
                        size = Size((rightPx - leftPx).coerceAtLeast(16f), size.height),
                        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { idx, title ->
                val isSelected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = tween(150),
                    label = "tab_label_color",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(idx) },
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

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
    val connection = remember(maxDegrees) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val target = KrillionMotionMath.velocityTiltDegrees(consumed.y * 12f, maxDegrees)
                scope.launch { tilt.snapTo(target) }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                tilt.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 360f))
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(90L)
            if (abs(tilt.value) > 0.05f && !tilt.isRunning) {
                tilt.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 320f))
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
