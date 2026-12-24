package com.krillion.gallery.model

import kotlin.math.roundToInt

/**
 * Retângulo de corte normalizado (0f..1f) independente da resolução da imagem.
 */
data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val isFullFrame: Boolean
        get() = left <= 0.002f && top <= 0.002f && right >= 0.998f && bottom >= 0.998f

    fun clamped(minSpan: Float = 0.08f): NormalizedCropRect {
        val l = left.coerceIn(0f, 1f - minSpan)
        val t = top.coerceIn(0f, 1f - minSpan)
        val r = right.coerceIn(l + minSpan, 1f)
        val b = bottom.coerceIn(t + minSpan, 1f)
        return NormalizedCropRect(l, t, r, b)
    }

    /**
     * Converte para `[x, y, width, height]` em pixels dentro de uma imagem `[imageWidth] x [imageHeight]`.
     */
    fun toPixelRect(imageWidth: Int, imageHeight: Int): IntArray {
        val safeW = imageWidth.coerceAtLeast(1)
        val safeH = imageHeight.coerceAtLeast(1)
        val c = clamped()
        val x = (c.left * safeW).roundToInt().coerceIn(0, safeW - 1)
        val y = (c.top * safeH).roundToInt().coerceIn(0, safeH - 1)
        val r = (c.right * safeW).roundToInt().coerceIn(x + 1, safeW)
        val b = (c.bottom * safeH).roundToInt().coerceIn(y + 1, safeH)
        return intArrayOf(x, y, (r - x).coerceAtLeast(1), (b - y).coerceAtLeast(1))
    }
}

enum class OverlayShape {
    RECTANGLE,
    ROUNDED,
    CIRCLE,
}

enum class OverlayBlendMode {
    NORMAL,
    MULTIPLY,
    SCREEN,
    OVERLAY,
}

enum class BackgroundFillMode {
    TRANSPARENT,
    SOLID_COLOR,
    IMAGE,
}

data class PhotoImageLayer(
    val id: String,
    val uriString: String,
    val label: String,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 0.45f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val shape: OverlayShape = OverlayShape.RECTANGLE,
    val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
)

data class PhotoTextLayer(
    val id: String,
    val text: String,
    val posX: Float = 0.5f,
    val posY: Float = 0.8f,
    val fontSizeSp: Float = 28f,
    val colorArgb: Long = 0xFFFFFFFFL,
    val bold: Boolean = true,
    val hasBackground: Boolean = true,
    val opacity: Float = 1f,
    val rotationDeg: Float = 0f,
)

data class DrawStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Long,
    val widthNorm: Float,
    val opacity: Float = 1f,
    val isMosaic: Boolean = false,
)

sealed interface EraseOp {
    data class MagicTap(val normX: Float, val normY: Float, val tolerance: Int) : EraseOp
    data class AutoCorners(val tolerance: Int) : EraseOp
    data class BrushStroke(
        val points: List<Pair<Float, Float>>,
        val radiusNorm: Float,
        val isRestore: Boolean,
    ) : EraseOp
    data object InvertMask : EraseOp
}

data class PhotoStudioState(
    val editParams: EditParams = EditParams(),
    val straightenDeg: Float = 0f,
    val exposure: Float = 0f,
    val cropRect: NormalizedCropRect = NormalizedCropRect(),
    val eraseOps: List<EraseOp> = emptyList(),
    val bgFillMode: BackgroundFillMode = BackgroundFillMode.TRANSPARENT,
    val bgSolidColorArgb: Long = 0xFF000000L,
    val bgImageUri: String? = null,
    val imageLayers: List<PhotoImageLayer> = emptyList(),
    val textLayers: List<PhotoTextLayer> = emptyList(),
    val drawStrokes: List<DrawStroke> = emptyList(),
)

/**
 * Pilha de Desfazer/Refazer para o estúdio completo de edição de fotos.
 */
class PhotoStudioUndoStack(
    initial: PhotoStudioState,
    private val maxDepth: Int = 35,
) {
    private val history = ArrayDeque<PhotoStudioState>().apply { addLast(initial) }
    private var cursor = 0

    val current: PhotoStudioState
        get() = history[cursor]

    val canUndo: Boolean
        get() = cursor > 0

    val canRedo: Boolean
        get() = cursor < history.lastIndex

    fun push(next: PhotoStudioState) {
        if (next == current) return
        while (history.lastIndex > cursor) {
            history.removeLast()
        }
        history.addLast(next)
        if (history.size > maxDepth) {
            history.removeFirst()
        }
        cursor = history.lastIndex
    }

    fun undo(): PhotoStudioState {
        if (canUndo) cursor--
        return current
    }

    fun redo(): PhotoStudioState {
        if (canRedo) cursor++
        return current
    }
}
