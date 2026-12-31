package com.krillion.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.krillion.core.common.KrillionFormatters

/** A posição exibida durante o arraste não é sobrescrita pelo relógio do player. */
@Composable
fun KrillionPlaybackSlider(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    interpolateMs: Int = 0,
    onPreview: (Long?) -> Unit = {},
) {
    val total = durationMs.coerceAtLeast(1L)
    var preview by remember { mutableStateOf<Float?>(null) }
    val fraction = (positionMs.toFloat() / total).coerceIn(0f, 1f)
    val shown = if (interpolateMs > 0 && !rememberReducedMotion()) {
        val smooth by animateFloatAsState(
            fraction, animationSpec = if (preview != null) snap() else tween(interpolateMs, easing = LinearEasing),
            label = "playback",
        )
        smooth
    } else fraction
    val seconds = (preview?.let { (it * total).toLong() } ?: positionMs) / 1000
    val description = remember(seconds, total) {
        KrillionFormatters.formatDurationMs(seconds * 1000) + " / " + KrillionFormatters.formatDurationMs(total)
    }
    Slider(
        value = preview ?: shown,
        onValueChange = {
            preview = it
            onPreview((it * total).toLong())
        },
        onValueChangeFinished = {
            preview?.let { onSeek((it * total).toLong()) }
            preview = null
            onPreview(null)
        },
        modifier = modifier.semantics { stateDescription = description },
    )
}
