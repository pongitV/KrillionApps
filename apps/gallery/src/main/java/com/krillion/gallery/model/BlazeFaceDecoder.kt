package com.krillion.gallery.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

data class BlazeFaceAnchor(
    val xCenter: Float,
    val yCenter: Float,
)

data class BlazeFaceDetection(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val score: Float,
    val rightEyeX: Float,
    val rightEyeY: Float,
    val leftEyeX: Float,
    val leftEyeY: Float,
    val noseX: Float,
    val noseY: Float,
)

/**
 * Pure Kotlin anchor generator, box/keypoint decoder, NMS, and yaw estimator
 * for MediaPipe BlazeFace short-range TFLite (`128x128`, 896 anchors).
 */
object BlazeFaceDecoder {
    const val INPUT_SIZE = 128
    const val NUM_ANCHORS = 896

    fun generateShortRangeAnchors(): List<BlazeFaceAnchor> {
        val anchors = ArrayList<BlazeFaceAnchor>(NUM_ANCHORS)
        // Stride 8 -> 16x16 grid, 2 anchors per cell (512 anchors)
        for (y in 0 until 16) {
            val cy = (y + 0.5f) / 16f
            for (x in 0 until 16) {
                val cx = (x + 0.5f) / 16f
                anchors += BlazeFaceAnchor(cx, cy)
                anchors += BlazeFaceAnchor(cx, cy)
            }
        }
        // Stride 16 -> 8x8 grid, 6 anchors per cell (384 anchors)
        for (y in 0 until 8) {
            val cy = (y + 0.5f) / 8f
            for (x in 0 until 8) {
                val cx = (x + 0.5f) / 8f
                repeat(6) {
                    anchors += BlazeFaceAnchor(cx, cy)
                }
            }
        }
        return anchors
    }

    fun sigmoid(x: Float): Float {
        val clamped = x.coerceIn(-100f, 100f)
        return 1f / (1f + exp(-clamped))
    }

    fun decodeDetections(
        regressors: Array<FloatArray>,
        scores: Array<FloatArray>,
        anchors: List<BlazeFaceAnchor>,
        scoreThreshold: Float = 0.65f,
        iouThreshold: Float = 0.30f,
    ): List<BlazeFaceDetection> {
        val count = minOf(regressors.size, scores.size, anchors.size)
        val candidates = ArrayList<BlazeFaceDetection>()
        val scale = INPUT_SIZE.toFloat()

        for (i in 0 until count) {
            val sArr = scores[i]
            if (sArr.isEmpty()) continue
            val score = sigmoid(sArr[0])
            if (score < scoreThreshold) continue

            val reg = regressors[i]
            if (reg.size < 10) continue
            val anchor = anchors[i]

            val xCenter = reg[0] / scale + anchor.xCenter
            val yCenter = reg[1] / scale + anchor.yCenter
            val w = abs(reg[2]) / scale
            val h = abs(reg[3]) / scale
            if (w <= 0f || h <= 0f) continue

            val left = (xCenter - w * 0.5f).coerceIn(0f, 1f)
            val top = (yCenter - h * 0.5f).coerceIn(0f, 1f)
            val right = (xCenter + w * 0.5f).coerceIn(0f, 1f)
            val bottom = (yCenter + h * 0.5f).coerceIn(0f, 1f)
            if (right <= left || bottom <= top) continue

            candidates += BlazeFaceDetection(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                score = score,
                rightEyeX = (reg[4] / scale + anchor.xCenter).coerceIn(0f, 1f),
                rightEyeY = (reg[5] / scale + anchor.yCenter).coerceIn(0f, 1f),
                leftEyeX = (reg[6] / scale + anchor.xCenter).coerceIn(0f, 1f),
                leftEyeY = (reg[7] / scale + anchor.yCenter).coerceIn(0f, 1f),
                noseX = (reg[8] / scale + anchor.xCenter).coerceIn(0f, 1f),
                noseY = (reg[9] / scale + anchor.yCenter).coerceIn(0f, 1f),
            )
        }

        return nonMaxSuppression(candidates, iouThreshold)
    }

    fun nonMaxSuppression(
        detections: List<BlazeFaceDetection>,
        iouThreshold: Float = 0.30f,
    ): List<BlazeFaceDetection> {
        if (detections.size <= 1) return detections
        val sorted = detections.sortedByDescending { it.score }
        val kept = ArrayList<BlazeFaceDetection>()
        for (candidate in sorted) {
            if (kept.none { iou(it, candidate) > iouThreshold }) {
                kept += candidate
            }
        }
        return kept
    }

    fun iou(a: BlazeFaceDetection, b: BlazeFaceDetection): Float {
        val ix1 = max(a.left, b.left)
        val iy1 = max(a.top, b.top)
        val ix2 = min(a.right, b.right)
        val iy2 = min(a.bottom, b.bottom)
        val interW = (ix2 - ix1).coerceAtLeast(0f)
        val interH = (iy2 - iy1).coerceAtLeast(0f)
        val interArea = interW * interH
        if (interArea <= 0f) return 0f
        val areaA = (a.right - a.left).coerceAtLeast(0f) * (a.bottom - a.top).coerceAtLeast(0f)
        val areaB = (b.right - b.left).coerceAtLeast(0f) * (b.bottom - b.top).coerceAtLeast(0f)
        val union = areaA + areaB - interArea
        return if (union <= 1e-6f) 0f else interArea / union
    }

    /**
     * Estimates head yaw degrees from nose offset relative to the eye midpoint.
     * Returns ~0 for frontal faces and higher angles toward profile views.
     */
    fun estimateYawDegrees(det: BlazeFaceDetection): Float {
        val eyeMidX = (det.leftEyeX + det.rightEyeX) * 0.5f
        val halfEyeDist = (abs(det.leftEyeX - det.rightEyeX) * 0.5f).coerceAtLeast(1e-4f)
        val asymmetry = (det.noseX - eyeMidX) / halfEyeDist
        return (asymmetry * 45f).coerceIn(-90f, 90f)
    }
}
