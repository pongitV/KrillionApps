package com.krillion.camera.model

import com.krillion.core.common.KrillionFilterItem

enum class CameraCaptureMode {
    PHOTO,
    VIDEO,
}

enum class CameraPhotoMode {
    UNPROCESSED,
    AUTO,
    PRO,
    NIGHT,
    HDR,
    PORTRAIT,
    BURST,
}

data class CameraExifPolicy(
    val keepDateTime: Boolean = false,
    val keepDeviceModel: Boolean = false,
    val keepExposureInfo: Boolean = false,
    val keepGpsLocation: Boolean = false,
    val keepSoftwareTag: Boolean = false,
) {
    fun anyEnabled(): Boolean =
        keepDateTime || keepDeviceModel || keepExposureInfo || keepGpsLocation || keepSoftwareTag

    fun enabledCount(): Int = listOf(
        keepDateTime,
        keepDeviceModel,
        keepExposureInfo,
        keepGpsLocation,
        keepSoftwareTag,
    ).count { it }
}

enum class CameraGridMode {
    OFF,
    THIRDS,
    GOLDEN,
    CROSSHAIR,
    SQUARE,
}

enum class CameraFlashMode {
    OFF,
    AUTO,
    ON,
    TORCH,
}

enum class CameraWbMode {
    AUTO,
    DAYLIGHT,
    CLOUDY,
    TUNGSTEN,
    FLUORESCENT,
}

data class CameraSettingsState(
    val mode: CameraCaptureMode = CameraCaptureMode.PHOTO,
    val photoMode: CameraPhotoMode = CameraPhotoMode.UNPROCESSED,
    val lensFacingBack: Boolean = true,
    val flashMode: CameraFlashMode = CameraFlashMode.AUTO,
    val gridMode: CameraGridMode = CameraGridMode.THIRDS,
    val timerSeconds: Int = 0,
    val burstCount: Int = 1,
    val stripExif: Boolean = true,
    val exifPolicy: CameraExifPolicy = CameraExifPolicy(),
    val recordAudioInVideo: Boolean = false,
    val showHistogram: Boolean = true,
    val showLevel: Boolean = true,
    val evOffset: Int = 0,
    val manualIso: Int? = null,
    val manualShutterMs: Int? = null,
    val manualFocusPercent: Int? = null,
    val videoProfile: VideoProfilePreset = VideoProfilePreset.FHD_30,
    val wbMode: CameraWbMode = CameraWbMode.AUTO,
    val zoomRatio: Float = 1.0f,
)

data class CameraDatabase(
    val presets: List<KrillionFilterItem> = defaultCameraPresets(),
    val settings: CameraSettingsState = CameraSettingsState(),
)

/**
 * Presets editáveis padrão de captura (estilo Open Camera + GrapheneOS Camera).
 */
fun defaultCameraPresets(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(
        id = "clean_auto",
        label = "Clean Auto",
        rule = "mode:photo,grid:thirds,strip_exif:true,timer:0",
    ),
    KrillionFilterItem(
        id = "pro_manual",
        label = "Pro Manual",
        rule = "mode:photo,photo_mode:pro,grid:golden,histogram:true,level:true,iso:400",
    ),
    KrillionFilterItem(
        id = "selfie_3s",
        label = "Selfie 3s",
        rule = "mode:photo,lens:front,timer:3,strip_exif:true",
    ),
    KrillionFilterItem(
        id = "silent_video",
        label = "Silent Video",
        rule = "mode:video,mic:false,grid:thirds",
    ),
)
