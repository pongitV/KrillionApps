package com.krillion.camera

import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraDatabase
import com.krillion.camera.model.CameraGridMode
import com.krillion.camera.model.CameraJsonCodec
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.defaultCameraPresets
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
                gridMode = CameraGridMode.CROSSHAIR,
                wbMode = CameraWbMode.DAYLIGHT,
                manualIso = 800,
                evOffset = -2,
                stripExif = false,
            ),
        )
        val decoded = CameraJsonCodec.decode(CameraJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(CameraCaptureMode.VIDEO, decoded?.settings?.mode)
        assertEquals(CameraGridMode.CROSSHAIR, decoded?.settings?.gridMode)
        assertEquals(CameraWbMode.DAYLIGHT, decoded?.settings?.wbMode)
        assertEquals(800, decoded?.settings?.manualIso)
        assertEquals(-2, decoded?.settings?.evOffset)
        assertFalse(decoded?.settings?.stripExif == true)
    }
}
