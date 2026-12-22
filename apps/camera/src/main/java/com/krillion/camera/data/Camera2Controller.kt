package com.krillion.camera.data

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.view.Surface
import android.view.TextureView
import com.krillion.camera.model.CameraFlashMode
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.VideoProfilePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Controlador Camera2 local sem dependências externas, suportando foto limpa (sem EXIF/GPS),
 * controles manuais (ISO, EV, balanço de branco, zoom) e gravação de vídeo opcional sem microfone.
 */
class Camera2Controller(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var mediaRecorder: MediaRecorder? = null
    private var pendingVideoFile: File? = null
    private var activeTexture: TextureView? = null
    private var currentSettings = CameraSettingsState()
    private var isRecordingVideo = false

    fun updateSettings(settings: CameraSettingsState) {
        val lensChanged = settings.lensFacingBack != currentSettings.lensFacingBack
        currentSettings = settings
        if (lensChanged && activeTexture != null && !isRecordingVideo) {
            val tv = activeTexture
            closeCamera()
            if (tv != null && tv.isAvailable) openCamera(tv)
        } else {
            refreshRepeatingPreview()
        }
    }

    @SuppressLint("MissingPermission")
    fun openCamera(textureView: TextureView, onStatus: (String?) -> Unit = {}) {
        activeTexture = textureView
        ensureThread()
        val targetFacing = if (currentSettings.lensFacingBack) {
            CameraCharacteristics.LENS_FACING_BACK
        } else {
            CameraCharacteristics.LENS_FACING_FRONT
        }
        val cameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
            } ?: cameraManager.cameraIdList.firstOrNull()
        }.getOrNull()
        if (cameraId == null) {
            onStatus("No camera found")
            return
        }

        val streamMap = runCatching {
            cameraManager.getCameraCharacteristics(cameraId).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        }.getOrNull()
        val bestJpeg = streamMap?.getOutputSizes(ImageFormat.JPEG)
            ?.maxByOrNull { it.width * it.height }
        val imgW = (bestJpeg?.width ?: 1920).coerceAtMost(4032)
        val imgH = (bestJpeg?.height ?: 1080).coerceAtMost(3024)

        imageReader?.close()
        imageReader = ImageReader.newInstance(imgW, imgH, ImageFormat.JPEG, 2)

        runCatching {
            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        startPreviewSession(textureView)
                        onStatus(null)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        cameraDevice = null
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        cameraDevice = null
                        onStatus("Camera error $error")
                    }
                },
                bgHandler,
            )
        }.onFailure { err ->
            onStatus(err.localizedMessage)
        }
    }

    private fun startPreviewSession(textureView: TextureView) {
        val device = cameraDevice ?: return
        val reader = imageReader ?: return
        val st: SurfaceTexture = textureView.surfaceTexture ?: return
        st.setDefaultBufferSize(1280, 720)
        val previewSurface = Surface(st)
        @Suppress("DEPRECATION")
        runCatching {
            device.createCaptureSession(
                listOf(previewSurface, reader.surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        refreshRepeatingPreview(previewSurface)
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) = Unit
                },
                bgHandler,
            )
        }
    }

    private fun refreshRepeatingPreview(surfaceOverride: Surface? = null) {
        val device = cameraDevice ?: return
        val session = captureSession ?: return
        val surface = surfaceOverride ?: activeTexture?.surfaceTexture?.let { Surface(it) } ?: return
        runCatching {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                applyRequestTuning(this, forCapture = false)
            }
            session.setRepeatingRequest(builder.build(), null, bgHandler)
        }
    }

    private fun applyRequestTuning(builder: CaptureRequest.Builder, forCapture: Boolean) {
        val manualIso = currentSettings.manualIso
        val manualShutterMs = currentSettings.manualShutterMs
        if (manualIso != null || manualShutterMs != null) {
            builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            builder.set(CaptureRequest.SENSOR_SENSITIVITY, manualIso ?: 200)
            val expNs = ((manualShutterMs ?: 16).coerceIn(1, 500)).toLong() * 1_000_000L
            builder.set(CaptureRequest.SENSOR_EXPOSURE_TIME, expNs)
        } else {
            val aeMode = when (currentSettings.flashMode) {
                CameraFlashMode.OFF -> CaptureRequest.CONTROL_AE_MODE_ON
                CameraFlashMode.AUTO -> CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                CameraFlashMode.ON -> CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH
                CameraFlashMode.TORCH -> CaptureRequest.CONTROL_AE_MODE_ON
            }
            builder.set(CaptureRequest.CONTROL_AE_MODE, aeMode)
            builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, currentSettings.evOffset)
        }

        if (currentSettings.flashMode == CameraFlashMode.TORCH || (forCapture && currentSettings.flashMode == CameraFlashMode.ON)) {
            builder.set(CaptureRequest.FLASH_MODE, if (currentSettings.flashMode == CameraFlashMode.TORCH) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_SINGLE)
        } else {
            builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
        }

        val awb = when (currentSettings.wbMode) {
            CameraWbMode.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
            CameraWbMode.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
            CameraWbMode.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            CameraWbMode.TUNGSTEN -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
            CameraWbMode.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
        }
        builder.set(CaptureRequest.CONTROL_AWB_MODE, awb)

        val manualFocusPct = currentSettings.manualFocusPercent
        if (manualFocusPct != null) {
            val minFocusDist = runCatching {
                val id = cameraDevice?.id ?: return@runCatching 0f
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
            }.getOrDefault(0f)
            if (minFocusDist > 0f) {
                builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                val diopter = (1f - (manualFocusPct.coerceIn(0, 100) / 100f)) * minFocusDist
                builder.set(CaptureRequest.LENS_FOCUS_DISTANCE, diopter)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, currentSettings.zoomRatio.coerceIn(1f, 6f))
        }
    }

    fun capturePhoto(stripExif: Boolean, onSaved: (Boolean) -> Unit) {
        val device = cameraDevice ?: run { onSaved(false); return }
        val session = captureSession ?: run { onSaved(false); return }
        val reader = imageReader ?: run { onSaved(false); return }

        reader.setOnImageAvailableListener({ r ->
            val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val buf = image.planes[0].buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                val ok = saveJpegToMediaStore(bytes, stripExif)
                onSaved(ok)
            } finally {
                image.close()
            }
        }, bgHandler)

        runCatching {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                applyRequestTuning(this, forCapture = true)
                set(CaptureRequest.JPEG_QUALITY, 94)
            }
            session.capture(builder.build(), null, bgHandler)
        }.onFailure { onSaved(false) }
    }

    private fun saveJpegToMediaStore(rawBytes: ByteArray, stripExif: Boolean): Boolean = runCatching {
        val filename = String.format(Locale.US, "KRILLION_%d.jpg", System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KrillionCamera")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@runCatching false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            if (stripExif) {
                // Recodifica o JPEG em memória para remover totalmente quaisquer tags EXIF originais
                val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                if (bmp != null) {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 94, out)
                    bmp.recycle()
                } else {
                    out.write(rawBytes)
                }
            } else {
                out.write(rawBytes)
            }
        } ?: return@runCatching false
        true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        textureView: TextureView,
        recordAudio: Boolean,
        profile: VideoProfilePreset = VideoProfilePreset.FHD_30,
        onStarted: (Boolean) -> Unit,
    ) {
        val device = cameraDevice ?: run { onStarted(false); return }
        val st = textureView.surfaceTexture ?: run { onStarted(false); return }
        val previewSurface = Surface(st)
        val outFile = File(context.cacheDir, "krillion_rec_${System.currentTimeMillis()}.mp4")
        pendingVideoFile = outFile

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder = recorder

        runCatching {
            if (recordAudio) recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.setVideoEncodingBitRate(profile.bitrateBps)
            recorder.setVideoFrameRate(profile.fps)
            recorder.setVideoSize(profile.width, profile.height)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (recordAudio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            }
            recorder.prepare()

            @Suppress("DEPRECATION")
            device.createCaptureSession(
                listOf(previewSurface, recorder.surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        runCatching {
                            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                addTarget(previewSurface)
                                addTarget(recorder.surface)
                                applyRequestTuning(this, forCapture = false)
                            }
                            session.setRepeatingRequest(req.build(), null, bgHandler)
                            recorder.start()
                            isRecordingVideo = true
                            onStarted(true)
                        }.onFailure { onStarted(false) }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) = onStarted(false)
                },
                bgHandler,
            )
        }.onFailure {
            onStarted(false)
        }
    }

    suspend fun stopVideoRecording(onDone: (Boolean) -> Unit) = withContext(Dispatchers.IO) {
        val file = pendingVideoFile
        isRecordingVideo = false
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        pendingVideoFile = null
        val saved = if (file != null && file.exists() && file.length() > 0L) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "KRILLION_${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KrillionCamera")
                    }
                }
                val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                file.delete()
                true
            }.getOrDefault(false)
        } else {
            false
        }
        withContext(Dispatchers.Main) {
            activeTexture?.let { startPreviewSession(it) }
            onDone(saved)
        }
    }

    fun samplePreviewLuma(textureView: TextureView): ByteArray {
        val bmp = runCatching { textureView.getBitmap(48, 36) }.getOrNull() ?: return ByteArray(0)
        return try {
            val out = ByteArray(bmp.width * bmp.height)
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                out[i] = (((77 * r) + (150 * g) + (29 * b)) shr 8).toByte()
            }
            out
        } finally {
            bmp.recycle()
        }
    }

    private fun ensureThread() {
        if (bgThread == null) {
            bgThread = HandlerThread("KrillionCamera2").apply { start() }
            bgHandler = Handler(bgThread!!.looper)
        }
    }

    fun closeCamera() {
        isRecordingVideo = false
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { bgThread?.quitSafely() }
        bgThread = null
        bgHandler = null
    }
}
