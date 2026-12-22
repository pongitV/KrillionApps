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
}
