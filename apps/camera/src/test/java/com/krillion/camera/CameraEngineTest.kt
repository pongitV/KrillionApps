package com.krillion.camera

import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraDatabase
import com.krillion.camera.model.CameraGridMode
import com.krillion.camera.model.CameraJsonCodec
import com.krillion.camera.model.CameraPhotoMode
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.VideoProfilePreset
import com.krillion.camera.model.defaultCameraPresets
import com.krillion.core.common.KrillionFilterItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraEngineTest {
    @Test
    fun appliesEditablePresetsAndCalculatesHistogramAndLevel() {
        val presets = defaultCameraPresets()
        val pro = presets.first { it.id == "pro_manual" }
        val selfie = presets.first { it.id == "selfie_3s" }
        val silentVideo = presets.first { it.id == "silent_video" }

        val s1 = CameraPresetEngine.applyPreset(CameraSettingsState(), pro)
        assertEquals(CameraPhotoMode.PRO, s1.photoMode)
        assertEquals(CameraGridMode.GOLDEN, s1.gridMode)
        assertEquals(400, s1.manualIso)
        assertTrue(s1.showHistogram)
        assertTrue(s1.showLevel)

        val s2 = CameraPresetEngine.applyPreset(s1, selfie)
        assertFalse(s2.lensFacingBack)
        assertEquals(3, s2.timerSeconds)
        assertTrue(s2.stripExif)

        val s3 = CameraPresetEngine.applyPreset(s2, silentVideo)
        assertEquals(CameraCaptureMode.VIDEO, s3.mode)
        assertFalse(s3.recordAudioInVideo)

        val nightPreset = KrillionFilterItem(id = "night", label = "Night", rule = "mode:photo,photo_mode:night")
        val s4 = CameraPresetEngine.applyPreset(s3, nightPreset)
        assertEquals(CameraCaptureMode.PHOTO, s4.mode)
        assertEquals(CameraPhotoMode.NIGHT, s4.photoMode)

        val hist = CameraPresetEngine.computeLuminanceHistogram(byteArrayOf(0, 64, 128.toByte(), 255.toByte()), bins = 16)
        assertEquals(16, hist.size)
        assertTrue(hist.maxOrNull() == 1.0f)

        val roll = CameraPresetEngine.computeRollAngleDegrees(0f, 9.8f)
        assertEquals(0f, roll, 0.01f)
    }

    @Test
    fun roundTripsCameraDatabaseJsonCleanly() {
        val db = CameraDatabase(
            settings = CameraSettingsState(
                mode = CameraCaptureMode.VIDEO,
                photoMode = CameraPhotoMode.HDR,
                gridMode = CameraGridMode.CROSSHAIR,
                wbMode = CameraWbMode.DAYLIGHT,
                manualIso = 800,
                manualShutterMs = 16,
                manualFocusPercent = 40,
                videoProfile = VideoProfilePreset.FHD_60,
                evOffset = -2,
                stripExif = false,
            ),
        )
        val decoded = CameraJsonCodec.decode(CameraJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(CameraCaptureMode.VIDEO, decoded?.settings?.mode)
        assertEquals(CameraPhotoMode.HDR, decoded?.settings?.photoMode)
        assertEquals(CameraGridMode.CROSSHAIR, decoded?.settings?.gridMode)
        assertEquals(CameraWbMode.DAYLIGHT, decoded?.settings?.wbMode)
        assertEquals(800, decoded?.settings?.manualIso)
        assertEquals(16, decoded?.settings?.manualShutterMs)
        assertEquals(40, decoded?.settings?.manualFocusPercent)
        assertEquals(VideoProfilePreset.FHD_60, decoded?.settings?.videoProfile)
        assertEquals(-2, decoded?.settings?.evOffset)
        assertFalse(decoded?.settings?.stripExif == true)
    }

    @Test
    fun buildsZoomPresetsAndFormatsLabelsAcrossHardwareRanges() {
        val wideRange = CameraPresetEngine.buildZoomPresets(0.6f, 10f)
        assertEquals(listOf(0.6f, 1.0f, 2.0f, 5.0f), wideRange)

        val stdRange = CameraPresetEngine.buildZoomPresets(1f, 4f)
        assertEquals(listOf(1.0f, 2.0f, 4.0f), stdRange)

        val fixedRange = CameraPresetEngine.buildZoomPresets(1f, 1f)
        assertEquals(listOf(1.0f), fixedRange)

        assertEquals("0.6x", CameraPresetEngine.formatZoomLabel(0.6f))
        assertEquals("1x", CameraPresetEngine.formatZoomLabel(1.0f))
        assertEquals("1.5x", CameraPresetEngine.formatZoomLabel(1.5f))
        assertEquals("2x", CameraPresetEngine.formatZoomLabel(2.0f))
        assertEquals("5x", CameraPresetEngine.formatZoomLabel(5.0f))
    }
}
