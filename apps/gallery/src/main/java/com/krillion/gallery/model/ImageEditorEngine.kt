package com.krillion.gallery.model

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import java.util.Locale
import kotlin.math.roundToInt

enum class CropAspect(val label: String) {
    FREE("Free"),
    SQUARE_1_1("1:1"),
    PHOTO_4_3("4:3"),
    PHOTO_3_2("3:2"),
    WIDE_16_9("16:9"),
    PORTRAIT_9_16("9:16"),
}

enum class PhotoFilterPreset(val label: String) {
    NONE("Original"),
    VIVID("Vivid"),
    BW("B&W"),
    NOIR("Noir"),
    WARM("Warm"),
    COOL("Cool"),
    SEPIA("Sepia"),
    FADE("Fade"),
    CINEMA("Cinema"),
    VINTAGE("Vintage"),
    INVERT("Invert"),
}

data class EditParams(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: CropAspect = CropAspect.FREE,
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.NONE,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val vignette: Float = 0f,
)

data class GpsCluster(
    val label: String,
    val lat: Double,
    val lon: Double,
    val count: Int,
    val itemUris: List<String>,
)

/**
 * Motor puro para corte, rotação, espelhamento, filtros e ajustes de cor não destrutivos.
 */
object ImageEditorEngine {
    fun computeCropRect(width: Int, height: Int, aspect: CropAspect): IntArray {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val targetRatio = when (aspect) {
            CropAspect.FREE -> return intArrayOf(0, 0, safeW, safeH)
            CropAspect.SQUARE_1_1 -> 1f
            CropAspect.PHOTO_4_3 -> 4f / 3f
            CropAspect.PHOTO_3_2 -> 3f / 2f
            CropAspect.WIDE_16_9 -> 16f / 9f
            CropAspect.PORTRAIT_9_16 -> 9f / 16f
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
        val matrix = Matrix().apply {
            if (normRot != 0) postRotate(normRot.toFloat())
            if (params.flipHorizontal || params.flipVertical) {
                postScale(
                    if (params.flipHorizontal) -1f else 1f,
                    if (params.flipVertical) -1f else 1f,
                )
            }
        }
        val transformed = if (normRot == 0 && !params.flipHorizontal && !params.flipVertical) {
            cropped
        } else {
            Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, matrix, true)
        }

        val out = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val combined = ColorMatrix()
        when (params.filterPreset) {
            PhotoFilterPreset.NONE -> Unit
            PhotoFilterPreset.VIVID -> combined.postConcat(ColorMatrix().apply { setSaturation(1.45f) })
            PhotoFilterPreset.BW -> combined.postConcat(ColorMatrix().apply { setSaturation(0f) })
            PhotoFilterPreset.NOIR -> {
                combined.postConcat(ColorMatrix().apply { setSaturation(0f) })
                combined.postConcat(ColorMatrix(floatArrayOf(1.35f, 0f, 0f, 0f, -45f, 0f, 1.35f, 0f, 0f, -45f, 0f, 0f, 1.35f, 0f, -45f, 0f, 0f, 0f, 1f, 0f)))
            }
            PhotoFilterPreset.WARM -> combined.postConcat(ColorMatrix(floatArrayOf(1.1f, 0f, 0f, 0f, 12f, 0f, 1.03f, 0f, 0f, 4f, 0f, 0f, 0.9f, 0f, -10f, 0f, 0f, 0f, 1f, 0f)))
            PhotoFilterPreset.COOL -> combined.postConcat(ColorMatrix(floatArrayOf(0.92f, 0f, 0f, 0f, -8f, 0f, 1.02f, 0f, 0f, 4f, 0f, 0f, 1.12f, 0f, 14f, 0f, 0f, 0f, 1f, 0f)))
            PhotoFilterPreset.SEPIA -> combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            PhotoFilterPreset.FADE -> combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.85f, 0f, 0f, 0f, 24f,
                        0f, 0.85f, 0f, 0f, 22f,
                        0f, 0f, 0.85f, 0f, 26f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            PhotoFilterPreset.CINEMA -> {
                combined.postConcat(ColorMatrix().apply { setSaturation(0.88f) })
                combined.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.18f, 0f, 0f, 0f, -18f,
                            0f, 1.15f, 0f, 0f, -10f,
                            0f, 0f, 1.25f, 0f, -8f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
            PhotoFilterPreset.VINTAGE -> {
                combined.postConcat(ColorMatrix().apply { setSaturation(0.65f) })
                combined.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, 14f,
                            0f, 0.98f, 0f, 0f, 8f,
                            0f, 0f, 0.82f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
            PhotoFilterPreset.INVERT -> combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

        combined.postConcat(ColorMatrix().apply { setSaturation(params.saturation.coerceIn(0f, 2f)) })
        val c = params.contrast.coerceIn(0.2f, 2.0f)
        val b = params.brightness.coerceIn(-100f, 100f)
        val t = (1f - c) * 128f + b
        val w = params.warmth.coerceIn(-50f, 50f)
        val tint = params.tint.coerceIn(-50f, 50f)
        combined.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t + w,
                    0f, c, 0f, 0f, t + tint,
                    0f, 0f, c, 0f, t - w,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(combined)
        }
        canvas.drawBitmap(transformed, 0f, 0f, paint)

        val vig = params.vignette.coerceIn(0f, 1f)
        if (vig > 0.02f) {
            val radius = (maxOf(out.width, out.height) * 0.72f).coerceAtLeast(1f)
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    out.width / 2f,
                    out.height / 2f,
                    radius,
                    intArrayOf(0x00000000, ((vig * 190f).toInt() shl 24)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), vigPaint)
        }

        if (transformed !== cropped && transformed !== source) transformed.recycle()
        if (cropped !== source) cropped.recycle()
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
