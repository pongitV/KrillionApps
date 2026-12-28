package com.krillion.camera.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para presets editáveis e estado de configuração do Krillion Camera.
 */
object CameraJsonCodec {
    fun encode(db: CameraDatabase): String {
        val s = db.settings
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"presets\": "); KrillionFilterJson.appendFilterList(sb, db.presets)
        sb.append(",\n  \"settings\": {")
        sb.append("\"mode\": "); KrillionJson.appendQuoted(sb, s.mode.name)
        sb.append(", \"photoMode\": "); KrillionJson.appendQuoted(sb, s.photoMode.name)
        sb.append(", \"lensFacingBack\": ").append(s.lensFacingBack)
        sb.append(", \"flashMode\": "); KrillionJson.appendQuoted(sb, s.flashMode.name)
        sb.append(", \"gridMode\": "); KrillionJson.appendQuoted(sb, s.gridMode.name)
        sb.append(", \"timerSeconds\": ").append(s.timerSeconds)
        sb.append(", \"burstCount\": ").append(s.burstCount)
        sb.append(", \"stripExif\": ").append(s.stripExif)
        sb.append(", \"exifPolicy\": {")
        sb.append("\"keepDateTime\": ").append(s.exifPolicy.keepDateTime)
        sb.append(", \"keepDeviceModel\": ").append(s.exifPolicy.keepDeviceModel)
        sb.append(", \"keepExposureInfo\": ").append(s.exifPolicy.keepExposureInfo)
        sb.append(", \"keepGpsLocation\": ").append(s.exifPolicy.keepGpsLocation)
        sb.append(", \"keepSoftwareTag\": ").append(s.exifPolicy.keepSoftwareTag)
        sb.append('}')
        sb.append(", \"recordAudioInVideo\": ").append(s.recordAudioInVideo)
        sb.append(", \"showHistogram\": ").append(s.showHistogram)
        sb.append(", \"showLevel\": ").append(s.showLevel)
        sb.append(", \"evOffset\": ").append(s.evOffset)
        sb.append(", \"manualIso\": ").append(s.manualIso?.toString() ?: "null")
        sb.append(", \"manualShutterMs\": ").append(s.manualShutterMs?.toString() ?: "null")
        sb.append(", \"manualFocusPercent\": ").append(s.manualFocusPercent?.toString() ?: "null")
        sb.append(", \"videoProfile\": "); KrillionJson.appendQuoted(sb, s.videoProfile.name)
        sb.append(", \"wbMode\": "); KrillionJson.appendQuoted(sb, s.wbMode.name)
        sb.append(", \"zoomRatio\": ").append(s.zoomRatio)
        sb.append("}\n}")
        return sb.toString()
    }

    fun decode(raw: String): CameraDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val presets = KrillionFilterJson.parseFilterList(root["presets"]).ifEmpty { defaultCameraPresets() }
            val sMap = root["settings"] as? Map<*, *>
            val settings = if (sMap == null) CameraSettingsState() else {
                CameraSettingsState(
                    mode = runCatching { CameraCaptureMode.valueOf((sMap["mode"] as? String).orEmpty()) }.getOrDefault(CameraCaptureMode.PHOTO),
                    photoMode = runCatching { CameraPhotoMode.valueOf((sMap["photoMode"] as? String).orEmpty()) }.getOrDefault(CameraPhotoMode.UNPROCESSED),
                    lensFacingBack = (sMap["lensFacingBack"] as? Boolean) ?: true,
                    flashMode = runCatching { CameraFlashMode.valueOf((sMap["flashMode"] as? String).orEmpty()) }.getOrDefault(CameraFlashMode.AUTO),
                    gridMode = runCatching { CameraGridMode.valueOf((sMap["gridMode"] as? String).orEmpty()) }.getOrDefault(CameraGridMode.THIRDS),
                    timerSeconds = (sMap["timerSeconds"] as? Number)?.toInt() ?: 0,
                    burstCount = (sMap["burstCount"] as? Number)?.toInt() ?: 1,
                    stripExif = (sMap["stripExif"] as? Boolean) ?: true,
                    exifPolicy = (sMap["exifPolicy"] as? Map<*, *>)?.let { ep ->
                        CameraExifPolicy(
                            keepDateTime = ep["keepDateTime"] as? Boolean ?: false,
                            keepDeviceModel = ep["keepDeviceModel"] as? Boolean ?: false,
                            keepExposureInfo = ep["keepExposureInfo"] as? Boolean ?: false,
                            keepGpsLocation = ep["keepGpsLocation"] as? Boolean ?: false,
                            keepSoftwareTag = ep["keepSoftwareTag"] as? Boolean ?: false,
                        )
                    } ?: CameraExifPolicy(),
                    recordAudioInVideo = (sMap["recordAudioInVideo"] as? Boolean) ?: false,
                    showHistogram = (sMap["showHistogram"] as? Boolean) ?: true,
                    showLevel = (sMap["showLevel"] as? Boolean) ?: true,
                    evOffset = (sMap["evOffset"] as? Number)?.toInt() ?: 0,
                    manualIso = (sMap["manualIso"] as? Number)?.toInt(),
                    manualShutterMs = (sMap["manualShutterMs"] as? Number)?.toInt(),
                    manualFocusPercent = (sMap["manualFocusPercent"] as? Number)?.toInt(),
                    videoProfile = runCatching { VideoProfilePreset.valueOf((sMap["videoProfile"] as? String).orEmpty()) }.getOrDefault(VideoProfilePreset.FHD_30),
                    wbMode = runCatching { CameraWbMode.valueOf((sMap["wbMode"] as? String).orEmpty()) }.getOrDefault(CameraWbMode.AUTO),
                    zoomRatio = (sMap["zoomRatio"] as? Number)?.toFloat() ?: 1.0f,
                )
            }
            CameraDatabase(presets = presets, settings = settings)
        }.getOrNull()
    }
}
