package com.krillion.reader.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.krillion.reader.ui.ViewOption.*
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.*

internal fun tapDirection(x: Float, y: Float, rtl: Boolean, vertical: Boolean, zones: Int, invert: Int, small: Boolean): Int {
    val edge = if (small) 0.20f else 0.30f
    val u = if (rtl.xor(invert == 1 || invert == 3)) 1f - x else x
    val v = if (invert >= 2) 1f - y else y
    fun direction(p: Float) = if (p < edge) -1 else if (p > 1f - edge) 1 else 0
    return when (zones) {
        1 -> direction(v).takeIf { it != 0 } ?: direction(u)
        2 -> if (v < edge) 0 else if (u < edge) -1 else 1
        3 -> if (direction(u) != 0 || v < edge) 1 else if (v > 1f - edge) -1 else 0
        4 -> 0
        5 -> direction(u)
        else -> direction(if (vertical) v else u)
    }
}

internal fun trimBorders(bitmap: Bitmap): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (min(w, h) < 16) return bitmap
    val line = IntArray(max(w, h))
    fun blank(x: Int, y: Int, width: Int, height: Int): Boolean {
        bitmap.getPixels(line, 0, width, x, y, width, height)
        val light = line[0] and 255 > 128
        for (i in 0 until width * height) {
            val c = line[i]
            if (c ushr 24 < 12) continue
            val red = c shr 16 and 255
            val green = c shr 8 and 255
            val blue = c and 255
            if (if (light) minOf(red, green, blue) < 241 else maxOf(red, green, blue) > 14) return false
        }
        return true
    }
    var l = 0; var t = 0; var r = w; var b = h
    while (t < h / 4 && blank(0, t, w, 1)) t++
    while (b > h * 3 / 4 && blank(0, b - 1, w, 1)) b--
    while (l < w / 4 && blank(l, t, 1, b - t)) l++
    while (r > w * 3 / 4 && blank(r - 1, t, 1, b - t)) r--
    if (t == h / 4 || b == h * 3 / 4) { t = 0; b = h }
    if (l == w / 4 || r == w * 3 / 4) { l = 0; r = w }
    return Bitmap.createBitmap(bitmap, l, t, r - l, b - t)
}

internal fun ViewerOptions.filter(): ColorFilter? {
    if (!enabled(GRAY) && !enabled(NEGATIVE) && !enabled(TINT)) return null
    val matrix = ColorMatrix()
    if (enabled(GRAY)) matrix.setToSaturation(0f)
    for ((i, channel) in listOf(RED, GREEN, BLUE).withIndex()) {
        val alpha = if (enabled(TINT) && this[BLEND] < 3) this[ALPHA] / 100f else 0f
        val value = this[channel] / 255f
        val gain = when (this[BLEND]) {
            1 -> 1f - alpha * (1 - value)
            2 -> 1f - alpha * value
            else -> 1f - alpha
        }
        val bias = if (this[BLEND] == 1) 0f else 255f * value * alpha
        for (k in 0..2) matrix[i, k] = matrix[i, k] * if (enabled(NEGATIVE)) -gain else gain
        matrix[i, 4] = bias + if (enabled(NEGATIVE)) 255f * gain else 0f
    }
    return ColorFilter.colorMatrix(matrix)
}

@Composable
internal fun ReaderPicture(
    original: Bitmap, options: ViewerOptions, crop: Boolean, strip: Boolean, rtl: Boolean, vertical: Boolean,
    onTap: (Int) -> Unit, onHold: () -> Unit,
) {
    val split = options.enabled(if (strip) STRIP_SPLIT else SPLIT) && original.width > original.height
    val rotate = !split && options.enabled(if (strip) STRIP_ROTATE else ROTATE) && original.width > original.height
    val angle = if (options.enabled(if (strip) STRIP_REVERSE_ROTATE else REVERSE_ROTATE)) -90f else 90f
    val image by produceState(original, original, crop, rotate to angle) {
        value = withContext(Dispatchers.Default) {
            val trimmed = if (crop) trimBorders(original) else original
            if (rotate) Bitmap.createBitmap(trimmed, 0, 0, trimmed.width, trimmed.height, Matrix().apply { postRotate(angle) }, true)
            else trimmed
        }
    }
    val reverse = rtl.xor(options.enabled(if (strip) STRIP_REVERSE_SPLIT else REVERSE_SPLIT))
    if (!split) {
        PageCanvas(image, options, strip, rtl, vertical, -1, onTap, onHold)
    } else if (strip) {
        Column {
            for (i in 0..1) PageCanvas(image, options, true, false, true, if (reverse) 1-i else i, onTap, onHold)
        }
    } else {
        val pager = rememberPagerState { 2 }
        val scope = rememberCoroutineScope()
        HorizontalPager(pager, reverseLayout = rtl, modifier = Modifier.fillMaxSize()) { i ->
            PageCanvas(image, options, false, rtl, vertical, if (reverse) 1-i else i, { delta ->
                val next = i + delta
                if (delta != 0 && next in 0..1) scope.launch {
                    if (options.enabled(ANIMATE)) pager.animateScrollToPage(next) else pager.scrollToPage(next)
                } else onTap(delta)
            }, onHold)
        }
    }
}

@Composable
private fun PageCanvas(
    bmp: Bitmap, opts: ViewerOptions, strip: Boolean, rtl: Boolean, vertical: Boolean, half: Int,
    onTap: (Int) -> Unit, onHold: () -> Unit,
) {
    val image = remember(bmp) { bmp.asImageBitmap() }
    val width = if (half < 0) bmp.width else (bmp.width + 1) / 2
    val height = bmp.height
    val source = IntOffset(if (half == 1) bmp.width - width else 0, 0)
    var bounds by remember { mutableStateOf(IntSize(1, 1)) }
    val w = bounds.width.coerceAtLeast(1).toFloat()
    val h = bounds.height.coerceAtLeast(1).toFloat()
    val sx = w / width
    val sy = h / height
    val canZoom = strip || !opts.enabled(NOZOOM)
    val pinch = opts.enabled(if (strip) STRIP_PINCH else PINCH)
    val stretch = !strip && opts[SCALE] == 5
    val scale = when {
        strip -> if (opts[STRIP_SCALE] == 1) min(sx, 1f) else sx
        stretch -> sx
        w > h && opts.enabled(LAND_ZOOM) && opts[SCALE] in listOf(0, 3) -> sx
        opts[SCALE] == 6 -> if ((width > height) == (w > h)) min(sx, sy) else if (width > height) sy else sx
        opts[SCALE] == 1 -> sx
        opts[SCALE] == 2 -> sy
        opts[SCALE] == 3 -> 1f
        opts[SCALE] == 4 -> max(sx, sy)
        else -> min(sx, sy)
    }
    val base = if (canZoom) scale else min(scale, 1f)
    val baseY = if (!stretch) base else if (canZoom) sy else min(sy, 1f)
    var zoom by remember(bmp, canZoom) { mutableFloatStateOf(1f) }
    val maxX = max(0f, (width * base * zoom - w) / 2)
    val maxY = max(0f, (height * baseY * zoom - h) / 2)
    val origin = opts[ORIGIN]
    var pan by remember(bounds, bmp, base, baseY, origin) {
        mutableStateOf(Offset(when (origin) {
            1 -> maxX
            2 -> 0f
            3 -> -maxX
            else -> if (rtl) -maxX else maxX
        }, maxY))
    }
    val transform = rememberTransformableState { factor, delta, _ ->
        val z = if (canZoom && pinch) (zoom * factor).coerceIn(if (strip && !opts.enabled(NOOUT)) .65f else 1f, 5f) else zoom
        val mx = max(0f, (width * base * z - w) / 2)
        val my = max(0f, (height * baseY * z - h) / 2)
        val pos = pan * (z / zoom) + delta
        pan = Offset(pos.x.coerceIn(-mx, mx), pos.y.coerceIn(-my, my))
        zoom = z
    }
    val tap by rememberUpdatedState(onTap)
    val hold by rememberUpdatedState(onHold)
    var visibleTop by remember { mutableFloatStateOf(0f) }
    var visibleHeight by remember { mutableFloatStateOf(0f) }
    val handle by rememberUpdatedState<(Offset) -> Unit> { at ->
        val y = if (strip && visibleHeight > 0f) (at.y - visibleTop) / visibleHeight else at.y / h
        val direction = tapDirection(at.x / w, y, rtl, vertical, opts[if (strip) STRIP_ZONES else ZONES],
            opts[if (strip) STRIP_INVERT else INVERT], opts.enabled(SMALL))
        val dx = if (rtl) direction else -direction
        if (!strip && direction != 0 && opts.enabled(WIDE) && maxX > 0 && pan.x * dx < maxX - 1f) {
            pan = pan.copy(x = (pan.x + dx * w * .85f).coerceIn(-maxX, maxX))
        } else tap(direction)
    }
    val longPress = opts.enabled(LONGPRESS)
    val doubleTap = canZoom && opts.enabled(if (strip) STRIP_DOUBLETAP else DOUBLETAP)
    val filter = opts.filter()
    val blend = when (opts[BLEND]) {
        3 -> BlendMode.Overlay
        4 -> BlendMode.Lighten
        5 -> BlendMode.Darken
        else -> null
    }
    val tint = if (opts.enabled(TINT) && blend != null)
        Color(opts[RED], opts[GREEN], opts[BLUE], opts[ALPHA] * 255 / 100) else null
    val dims = if (strip) Modifier.fillMaxWidth().aspectRatio(width.toFloat() / height) else Modifier.fillMaxSize()
    Canvas(dims.onSizeChanged { bounds = it }.clipToBounds()
        .onGloballyPositioned { layout ->
            if (strip) {
                val visible = layout.boundsInWindow()
                visibleTop = visible.top - layout.positionInWindow().y
                visibleHeight = visible.height
            }
        }
        .pointerInput(doubleTap, longPress, bmp, bounds) {
            detectTapGestures(
                onTap = { handle(it) },
                onLongPress = if (longPress) ({ _ -> hold() }) else null,
                onDoubleTap = if (doubleTap) ({ at ->
                    zoom = if (zoom > 1f) 1f else 2.25f
                    pan = if (zoom == 1f) Offset.Zero else (Offset(w/2, h/2) - at) * (zoom - 1f)
                }) else null,
            )
        }
        .transformable(transform, canPan = { d ->
            if (abs(d.x) > abs(d.y)) maxX > 0f && (d.x * pan.x.sign < 0f || abs(pan.x) < maxX)
            else maxY > 0f && (d.y * pan.y.sign < 0f || abs(pan.y) < maxY)
        }, enabled = (canZoom && pinch) || maxX > 0 || maxY > 0)
    ) {
        val dw = (width * base * zoom).roundToInt().coerceAtLeast(1)
        val dh = (height * baseY * zoom).roundToInt().coerceAtLeast(1)
        val offset = IntOffset(((size.width - dw) / 2 + pan.x.coerceIn(-maxX, maxX)).roundToInt(),
                ((size.height - dh) / 2 + pan.y.coerceIn(-maxY, maxY)).roundToInt())
        drawImage(image, srcOffset = source, srcSize = IntSize(width, height), dstOffset = offset,
            dstSize = IntSize(dw, dh), colorFilter = filter)
        if (tint != null && blend != null) {
            drawRect(tint, Offset(offset.x.toFloat(), offset.y.toFloat()), Size(dw.toFloat(), dh.toFloat()), blendMode = blend)
        }
    }
}
