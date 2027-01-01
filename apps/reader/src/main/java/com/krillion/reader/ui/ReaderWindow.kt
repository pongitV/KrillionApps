package com.krillion.reader.ui

import androidx.compose.runtime.*
import com.krillion.reader.ui.ViewOption.*
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager.LayoutParams
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.krillion.reader.MainActivity

@Composable
internal fun ReaderVolumeKeys(volume: Boolean, turn: (Int) -> Unit) {
    val activity = LocalActivity.current ?: return
    val action by rememberUpdatedState(turn)
    DisposableEffect(activity, volume) {
        val host = activity as? MainActivity
        if (volume) host?.onVolumePage = { action(it) }
        onDispose { host?.onVolumePage = null }
    }
}

@Composable
internal fun ReaderWindow(o: ViewerOptions) {
    val activity = LocalActivity.current ?: return
    val window = activity.window
    DisposableEffect(activity, o[ROTATION]) {
        val old = activity.requestedOrientation
        val next = when (o[ROTATION]) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            3 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            4 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            5 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            6 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
            else -> old
        }
        if (old != next) activity.requestedOrientation = next
        onDispose { if (old != next) activity.requestedOrientation = old }
    }
    DisposableEffect(window, o[AWAKE]) {
        val old = window.attributes.flags and LayoutParams.FLAG_KEEP_SCREEN_ON != 0
        if (o.enabled(AWAKE)) window.addFlags(LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { if (!old) window.clearFlags(LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    val originalLight = remember(window) { window.attributes.screenBrightness }
    val value = if (o.enabled(BRIGHTNESS)) o[LIGHT] / 100f else originalLight
    SideEffect {
        if (window.attributes.screenBrightness != value) window.attributes = window.attributes.apply { screenBrightness = value }
    }
    DisposableEffect(window) {
        onDispose { window.attributes = window.attributes.apply { screenBrightness = originalLight } }
    }
    DisposableEffect(window, o[FULLSCREEN], o[CUTOUT]) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val previous = controller.systemBarsBehavior
        val hide = o.enabled(FULLSCREEN)
        val old = if (Build.VERSION.SDK_INT >= 28) window.attributes.layoutInDisplayCutoutMode else 0
        if (Build.VERSION.SDK_INT >= 28 && o.enabled(CUTOUT)) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (hide) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (hide) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior = previous
            }
            if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = old }
        }
    }
}
