package com.krillion.video.model

// Ajusta proporção do Picture-in-Picture dentro dos limites aceitos pelo Android (0.42 a 2.39)
object PipAspectHelper {
    private const val MIN_RATIO = 0.42
    private const val MAX_RATIO = 2.39

    fun clampPipAspectRatio(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 16 to 9
        val ratio = width.toDouble() / height.toDouble()
        return when {
            ratio < MIN_RATIO -> 42 to 100
            ratio > MAX_RATIO -> 239 to 100
            else -> width to height
        }
    }

    /**
     * Ajusta dimensões de exibição para caber integralmente em [maxWidth] x [maxHeight] mantendo [aspectRatio].
     */
    fun fitAspectInBounds(maxWidth: Float, maxHeight: Float, aspectRatio: Float): Pair<Float, Float> {
        if (maxWidth <= 0f || maxHeight <= 0f) return 0f to 0f
        val safeRatio = if (aspectRatio.isFinite() && aspectRatio > 0f) {
            aspectRatio.coerceIn(0.25f, 4.0f)
        } else {
            16f / 9f
        }
        return if (maxWidth / maxHeight > safeRatio) {
            (maxHeight * safeRatio) to maxHeight
        } else {
            maxWidth to (maxWidth / safeRatio)
        }
    }
}
