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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.launcher.model.LauncherCategoryEngine
import kotlin.math.roundToInt

/**
 * Alfabeto lateral com efeito de onda gaussiana e bolha flutuante inspirado no Niagara Launcher.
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

    var touchIndex by remember { mutableStateOf<Float?>(null) }
    var lastSelectedLetter by remember { mutableStateOf<Char?>(null) }
    val waveAmplitude by animateFloatAsState(
        targetValue = if (touchIndex != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "niagara_wave_amp",
    )

    val maxWaveOffsetPx = with(density) { 44.dp.toPx() }
    val bubbleSizeDp = 58.dp
    val bubbleOffsetXPx = with(density) { -78.dp.toPx() }
    val bubbleHalfPx = with(density) { (bubbleSizeDp / 2).toPx() }

    BoxWithConstraints(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier
            .width(36.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .pointerInput(alphabet) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val h = size.height.coerceAtLeast(1).toFloat()
                    fun updateAt(y: Float) {
                        val frac = (y / h).coerceIn(0f, 1f)
                        val idxFloat = frac * alphabet.lastIndex.coerceAtLeast(0).toFloat()
                        touchIndex = idxFloat
                        val snapped = idxFloat.roundToInt().coerceIn(0, alphabet.lastIndex)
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
        val perItemDp = (maxHeight / alphabet.size.coerceAtLeast(1)).value
        val letterFontSize = (perItemDp * 0.68f).coerceIn(7.5f, 11.5f).sp
        val letterLineHeight = perItemDp.coerceAtLeast(8f).sp
        val activeIdx = touchIndex
        val activeLetter = activeIdx?.let {
            alphabet[it.roundToInt().coerceIn(0, alphabet.lastIndex)]
        }

        Column(
            modifier = Modifier.fillMaxHeight(),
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
                    isPopulated -> textColor.copy(alpha = 0.85f)
                    else -> textColor.copy(alpha = 0.30f)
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
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = color,
                        modifier = Modifier
                            .semantics { contentDescription = letter.toString() }
                            .graphicsLayer {
                                translationX = -maxWaveOffsetPx * intensity * waveAmplitude
                                val scale = 1f + 0.65f * intensity * waveAmplitude
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                }
            }
        }

        if (activeIdx != null) {
            val bubbleLetter = alphabet[activeIdx.roundToInt().coerceIn(0, alphabet.lastIndex)]
            val frac = if (alphabet.lastIndex > 0) activeIdx / alphabet.lastIndex.toFloat() else 0.5f
            val rawCenterY = frac * heightPx
            val bubbleY = (rawCenterY - bubbleHalfPx).coerceIn(0f, (heightPx - bubbleHalfPx * 2f).coerceAtLeast(0f))
            Surface(
                shape = CircleShape,
                color = accentColor,
                contentColor = resolveAutoContentColor(accentColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(bubbleSizeDp)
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
