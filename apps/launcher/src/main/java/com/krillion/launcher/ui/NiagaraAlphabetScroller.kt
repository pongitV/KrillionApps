package com.krillion.launcher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.components.rememberReducedMotion
import com.krillion.launcher.model.LauncherCategoryEngine
import kotlin.math.roundToInt

/**
 * Alfabeto lateral ergonômico estilo Niagara Launcher:
 * cápsula compacta centralizada na zona do polegar, afastada das bordas e cantos,
 * com exclusão do gesto Voltar do Android e suporte a TalkBack / movimento reduzido.
 */
@Composable
fun NiagaraAlphabetScroller(
    alphabet: List<Char>,
    populatedLetters: Set<Char>,
    onSelectLetter: (Char) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChange: (Boolean) -> Unit = {},
    accentColor: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    if (alphabet.isEmpty()) return
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    var touchIndex by remember { mutableStateOf<Float?>(null) }
    var lastSelectedLetter by remember { mutableStateOf<Char?>(null) }
    val waveAmplitude by animateFloatAsState(
        targetValue = if (touchIndex != null && !reducedMotion) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "niagara_wave_amp",
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (touchIndex != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "niagara_shadow_alpha",
    )

    val maxWaveOffsetPx = with(density) { 40.dp.toPx() }
    val verticalPadDp = 10.dp
    val verticalPadPx = with(density) { verticalPadDp.toPx() }
    val bubbleSizeDp = 56.dp
    val bubbleOffsetXPx = with(density) { -82.dp.toPx() }
    val bubbleHalfPx = with(density) { (bubbleSizeDp / 2).toPx() }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(42.dp)
            .fillMaxHeight()
            .heightIn(min = 260.dp, max = 600.dp)
            .systemGestureExclusion()
            .drawBehind {
                if (shadowAlpha > 0.01f) {
                    val leftSpread = 68.dp.toPx()
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.56f * shadowAlpha),
                                Color.Black.copy(alpha = 0.68f * shadowAlpha),
                            ),
                            startX = -leftSpread,
                            endX = size.width + 6.dp.toPx(),
                        ),
                        topLeft = Offset(-leftSpread, 0f),
                        size = Size(size.width + leftSpread + 6.dp.toPx(), size.height),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    )
                }
            }
            .pointerInput(alphabet, verticalPadPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val innerH = (size.height.toFloat() - verticalPadPx * 2f).coerceAtLeast(1f)
                    val slotH = innerH / alphabet.size.coerceAtLeast(1).toFloat()
                    fun updateAt(y: Float) {
                        val localY = (y - verticalPadPx).coerceIn(0f, innerH - 0.001f)
                        val snapped = (localY / slotH).toInt().coerceIn(0, alphabet.lastIndex)
                        val exactCenterIdx = (localY / slotH - 0.5f).coerceIn(0f, alphabet.lastIndex.toFloat())
                        touchIndex = exactCenterIdx
                        val letter = alphabet[snapped]
                        if (letter != lastSelectedLetter) {
                            lastSelectedLetter = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectLetter(letter)
                        }
                    }

                    down.consume()
                    onScrubbingChange(true)
                    try {
                        updateAt(down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            updateAt(change.position.y)
                        }
                    } finally {
                        touchIndex = null
                        lastSelectedLetter = null
                        onScrubbingChange(false)
                    }
                }
            },
    ) {
        val heightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val innerHeightPx = (heightPx - verticalPadPx * 2f).coerceAtLeast(1f)
        val slotHPx = innerHeightPx / alphabet.size.coerceAtLeast(1).toFloat()
        val innerHeightDp = (maxHeight.value - verticalPadDp.value * 2f).coerceAtLeast(140f)
        val perItemDp = innerHeightDp / alphabet.size.coerceAtLeast(1)
        val letterFontSize = (perItemDp * 0.72f).coerceIn(10f, 14.5f).sp
        val letterLineHeight = perItemDp.coerceAtLeast(10f).sp
        val activeIdx = touchIndex
        val snappedActiveIdx = activeIdx?.roundToInt()?.coerceIn(0, alphabet.lastIndex)
        val activeLetter = snappedActiveIdx?.let { alphabet[it] }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(vertical = verticalPadDp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            alphabet.forEachIndexed { index, letter ->
                val intensity = if (activeIdx != null) {
                    LauncherCategoryEngine.niagaraWaveIntensity(index, activeIdx)
                } else {
                    0f
                }
                val isActive = activeLetter == letter
                val isPopulated = letter in populatedLetters
                val color = when {
                    isActive -> accentColor
                    isPopulated -> textColor.copy(alpha = 0.92f)
                    else -> textColor.copy(alpha = 0.36f)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = letter.toString(),
                        style = TextStyle(
                            fontSize = letterFontSize,
                            lineHeight = letterLineHeight,
                            fontWeight = if (isActive || isPopulated) FontWeight.SemiBold else FontWeight.Normal,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            shadow = if (shadowAlpha > 0.05f) {
                                Shadow(
                                    color = Color.Black.copy(alpha = 0.80f * shadowAlpha),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 8f,
                                )
                            } else {
                                null
                            },
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = color,
                        modifier = Modifier
                            .semantics { contentDescription = letter.toString() }
                            .graphicsLayer {
                                clip = false
                                if (!reducedMotion) {
                                    translationX = -maxWaveOffsetPx * intensity * waveAmplitude
                                    val scale = 1f + 0.55f * intensity * waveAmplitude
                                    scaleX = scale
                                    scaleY = scale
                                }
                            },
                    )
                }
            }
        }

        if (snappedActiveIdx != null) {
            val bubbleLetter = alphabet[snappedActiveIdx]
            val rawCenterY = verticalPadPx + (snappedActiveIdx + 0.5f) * slotHPx
            val bubbleY = (rawCenterY - bubbleHalfPx).coerceIn(0f, (heightPx - bubbleHalfPx * 2f).coerceAtLeast(0f))
            Surface(
                shape = CircleShape,
                color = accentColor,
                contentColor = resolveAutoContentColor(accentColor),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(bubbleSizeDp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = bubbleLetter.toString()
                    }
                    .offset { IntOffset(bubbleOffsetXPx.roundToInt(), bubbleY.roundToInt()) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = bubbleLetter.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = resolveAutoContentColor(accentColor),
                    )
                }
            }
        }
    }
}
