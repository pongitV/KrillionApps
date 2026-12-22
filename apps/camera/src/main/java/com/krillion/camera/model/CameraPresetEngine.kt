package com.krillion.camera.model

import com.krillion.core.common.KrillionFilterItem
import kotlin.math.PI
import kotlin.math.atan2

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
}
