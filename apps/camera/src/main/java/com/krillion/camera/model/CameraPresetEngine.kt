package com.krillion.camera.model

import com.krillion.core.common.KrillionFilterItem
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Motor puro para aplicar presets editáveis, calcular histograma de luminância e nível de horizonte.
 */
object CameraPresetEngine {
    fun applyPreset(current: CameraSettingsState, preset: KrillionFilterItem): CameraSettingsState {
        var next = current
        val tokens = preset.rule.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        for (token in tokens) {
            val key = token.substringBefore(':').trim()
            val value = token.substringAfter(':', "").trim()
            if (value.isEmpty()) continue
            next = when (key) {
                "mode" -> next.copy(mode = if (value == "video") CameraCaptureMode.VIDEO else CameraCaptureMode.PHOTO)
                "photo_mode" -> next.copy(
                    photoMode = when (value) {
                        "unprocessed", "natural", "raw" -> CameraPhotoMode.UNPROCESSED
                        "pro" -> CameraPhotoMode.PRO
                        "night" -> CameraPhotoMode.NIGHT
                        "hdr" -> CameraPhotoMode.HDR
                        "portrait" -> CameraPhotoMode.PORTRAIT
                        "burst" -> CameraPhotoMode.BURST
                        else -> CameraPhotoMode.AUTO
                    },
                )
                "lens" -> next.copy(lensFacingBack = value != "front")
                "grid" -> next.copy(
                    gridMode = when (value) {
                        "off" -> CameraGridMode.OFF
                        "golden" -> CameraGridMode.GOLDEN
                        "crosshair" -> CameraGridMode.CROSSHAIR
                        "square" -> CameraGridMode.SQUARE
                        else -> CameraGridMode.THIRDS
                    },
                )
                "flash" -> next.copy(
                    flashMode = when (value) {
                        "off" -> CameraFlashMode.OFF
                        "on" -> CameraFlashMode.ON
                        "torch" -> CameraFlashMode.TORCH
                        else -> CameraFlashMode.AUTO
                    },
                )
                "timer" -> next.copy(timerSeconds = (value.toIntOrNull() ?: 0).coerceIn(0, 30))
                "burst" -> next.copy(burstCount = (value.toIntOrNull() ?: 1).coerceIn(1, 5))
                "strip_exif" -> next.copy(stripExif = value != "false")
                "mic" -> next.copy(recordAudioInVideo = value == "true")
                "histogram" -> next.copy(showHistogram = value == "true")
                "level" -> next.copy(showLevel = value == "true")
                "ev" -> next.copy(evOffset = (value.toIntOrNull() ?: 0).coerceIn(-6, 6))
                "iso" -> next.copy(manualIso = if (value == "auto") null else value.toIntOrNull()?.coerceIn(50, 6400))
                "wb" -> next.copy(
                    wbMode = when (value) {
                        "daylight" -> CameraWbMode.DAYLIGHT
                        "cloudy" -> CameraWbMode.CLOUDY
                        "tungsten" -> CameraWbMode.TUNGSTEN
                        "fluorescent" -> CameraWbMode.FLUORESCENT
                        else -> CameraWbMode.AUTO
                    },
                )
                else -> next
            }
        }
        return next
    }

    fun computeLuminanceHistogram(lumaSamples: ByteArray, bins: Int = 32): List<Float> {
        val safeBins = bins.coerceIn(8, 64)
        if (lumaSamples.isEmpty()) return List(safeBins) { 0f }
        val counts = IntArray(safeBins)
        for (b in lumaSamples) {
            val unsigned = b.toInt() and 0xFF
            val binIdx = ((unsigned * safeBins) / 256).coerceIn(0, safeBins - 1)
            counts[binIdx]++
        }
        val peak = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
        return counts.map { it.toFloat() / peak.toFloat() }
    }

    fun computeRollAngleDegrees(ax: Float, ay: Float): Float {
        if (ax == 0f && ay == 0f) return 0f
        return ((atan2(ax.toDouble(), ay.toDouble()) * 180.0) / PI).toFloat()
    }

    /**
     * Gera de 2 a 4 passos rápidos de zoom adaptados ao intervalo real do sensor.
     */
    fun buildZoomPresets(minZoom: Float, maxZoom: Float): List<Float> {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        val roundedMin = (safeMin * 10f).roundToInt() / 10f
        val roundedMax = (safeMax * 10f).roundToInt() / 10f
        val steps = mutableListOf<Float>()

        if (roundedMin < 0.95f) {
            steps.add(roundedMin)
        }
        val base = 1.0f.coerceIn(safeMin, safeMax)
        steps.add((base * 10f).roundToInt() / 10f)

        if (safeMax >= 2.0f) {
            steps.add(2.0f)
        }
        when {
            safeMax >= 5.0f -> steps.add(5.0f)
            safeMax >= 4.0f -> steps.add(4.0f)
            safeMax >= 3.0f -> steps.add(3.0f)
            safeMax >= 1.5f -> {
                if (steps.none { abs(it - roundedMax) < 0.1f }) {
                    steps.add(roundedMax)
                }
            }
        }
        return steps.map { it.coerceIn(roundedMin, roundedMax) }.distinct().sorted()
    }

    /**
     * Formata o nível de zoom em formato curto ("1x", "2x", "0.6x", "1.5x").
     */
    fun formatZoomLabel(zoom: Float): String {
        val rounded = (zoom.coerceAtLeast(0.1f) * 10f).roundToInt() / 10f
        val intVal = rounded.roundToInt()
        return if (abs(rounded - intVal) < 0.05f) {
            "${intVal}x"
        } else {
            String.format(Locale.US, "%.1fx", rounded)
        }
    }
}
