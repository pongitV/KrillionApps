package com.krillion.gallery.model

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import java.util.Locale
import kotlin.math.roundToInt

enum class CropAspect(val label: String) {
    FREE("Free"),
    SQUARE_1_1("1:1"),
    PHOTO_4_3("4:3"),
    WIDE_16_9("16:9"),
}

data class EditParams(
    val rotationDegrees: Int = 0,
    val cropAspect: CropAspect = CropAspect.FREE,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
)

data class GpsCluster(
    val label: String,
    val lat: Double,
    val lon: Double,
    val count: Int,
    val itemUris: List<String>,
)

/**
 * Motor puro para corte, rotação, ajustes de cor não destrutivos e agrupamento GPS local.
 */
object ImageEditorEngine {
    fun computeCropRect(width: Int, height: Int, aspect: CropAspect): IntArray {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val targetRatio = when (aspect) {
            CropAspect.FREE -> return intArrayOf(0, 0, safeW, safeH)
            CropAspect.SQUARE_1_1 -> 1f
            CropAspect.PHOTO_4_3 -> 4f / 3f
            CropAspect.WIDE_16_9 -> 16f / 9f
        }
        val currentRatio = safeW.toFloat() / safeH.toFloat()
        return if (currentRatio > targetRatio) {
            val cropW = (safeH * targetRatio).roundToInt().coerceIn(1, safeW)
            val left = (safeW - cropW) / 2
            intArrayOf(left, 0, cropW, safeH)
        } else {
            val cropH = (safeW / targetRatio).roundToInt().coerceIn(1, safeH)
            val top = (safeH - cropH) / 2
            intArrayOf(0, top, safeW, cropH)
        }
    }

    fun applyEdits(source: Bitmap, params: EditParams): Bitmap {
        val rect = computeCropRect(source.width, source.height, params.cropAspect)
        val cropped = if (rect[0] == 0 && rect[1] == 0 && rect[2] == source.width && rect[3] == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, rect[0], rect[1], rect[2], rect[3])
        }

        val normRot = ((params.rotationDegrees % 360) + 360) % 360
        val rotated = if (normRot == 0) {
            cropped
        } else {
            val matrix = Matrix().apply { postRotate(normRot.toFloat()) }
            Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
        }

        val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val satMatrix = ColorMatrix().apply { setSaturation(params.saturation.coerceIn(0f, 2f)) }
        val c = params.contrast.coerceIn(0.2f, 2.0f)
        val b = params.brightness.coerceIn(-100f, 100f)
        val t = (1f - c) * 128f + b
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        satMatrix.postConcat(bcMatrix)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(satMatrix)
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)
        return out
    }

    fun clusterByGps(
        points: List<Triple<String, Double, Double>>,
        precisionDecimals: Int = 1,
    ): List<GpsCluster> {
        if (points.isEmpty()) return emptyList()
        val fmt = "%.${precisionDecimals.coerceIn(0, 4)}f"
        val groups = LinkedHashMap<String, MutableList<Triple<String, Double, Double>>>()
        points.forEach { pt ->
            val key = "${String.format(Locale.US, fmt, pt.second)}, ${String.format(Locale.US, fmt, pt.third)}"
            groups.getOrPut(key) { mutableListOf() }.add(pt)
        }
        return groups.entries
            .map { (key, list) ->
                val avgLat = list.map { it.second }.average()
                val avgLon = list.map { it.third }.average()
                GpsCluster(
                    label = key,
                    lat = avgLat,
                    lon = avgLon,
                    count = list.size,
                    itemUris = list.map { it.first },
                )
            }
            .sortedByDescending { it.count }
    }
}
