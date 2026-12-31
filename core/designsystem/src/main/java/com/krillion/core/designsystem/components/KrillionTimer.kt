package com.krillion.core.designsystem.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** Usa o relógio monotônico para recuperar segundos transcorridos durante pausas da UI. */
@Composable
fun KrillionTimer(key: String, running: Boolean, onElapsed: (Int) -> Unit) {
    val tick by rememberUpdatedState(onElapsed)
    var anchor by rememberSaveable(key) { mutableLongStateOf(0L) }
    var fraction by rememberSaveable(key) { mutableLongStateOf(0L) }
    LaunchedEffect(key, running) {
        val now = SystemClock.elapsedRealtime()
        if (!running) {
            if (anchor > 0L) fraction = (now - anchor).coerceIn(0L, 999L)
            anchor = 0L
            return@LaunchedEffect
        }
        if (anchor <= 0L || anchor > now) anchor = now - fraction
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - anchor
            val seconds = elapsed / 1000
            if (seconds > 0) {
                anchor += seconds * 1000
                tick(seconds.toInt())
            }
            delay((1000 - (SystemClock.elapsedRealtime() - anchor)).coerceAtLeast(1))
        }
    }
}
