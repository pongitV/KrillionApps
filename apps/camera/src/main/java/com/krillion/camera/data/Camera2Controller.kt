package com.krillion.camera.data

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.MeteringRectangle
import android.media.ExifInterface
import android.media.ImageReader
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraExifPolicy
import com.krillion.camera.model.CameraFlashMode
import com.krillion.camera.model.CameraPhotoMode
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.VideoProfilePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Controlador Camera2 local sem dependências externas, suportando foto limpa (sem EXIF/GPS),
 * modos de cena/pro, zoom real (API 30+ e crop legado), toque para focar e vídeo opcional sem microfone.
 */
class Camera2Controller(private val context: Context) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var mediaRecorder: MediaRecorder? = null
    private var pendingVideoFile: File? = null
    private var activeTexture: TextureView? = null
    private var activePreviewSurface: Surface? = null
    private var activeRecorderSurface: Surface? = null
    private var currentSettings = CameraSettingsState()
    private var isRecordingVideo = false

    private var activeCameraId: String? = null
    private var sensorOrientation: Int = 90
    private var activeArraySize: Rect? = null
    private var availableSceneModes: IntArray = IntArray(0)
    private var maxAfRegions: Int = 0
    private var maxAeRegions: Int = 0
    private var selectedPreviewSize: Size = Size(1280, 720)

    private val _zoomRange = MutableStateFlow(1f..4f)
    val zoomRange: StateFlow<ClosedFloatingPointRange<Float>> = _zoomRange.asStateFlow()

    private val _lastCapturedUri = MutableStateFlow<Uri?>(null)
    val lastCapturedUri: StateFlow<Uri?> = _lastCapturedUri.asStateFlow()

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
        activeCameraId = cameraId

        val characteristics = runCatching { cameraManager.getCameraCharacteristics(cameraId) }.getOrNull()
        sensorOrientation = characteristics?.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        activeArraySize = characteristics?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
        availableSceneModes = characteristics?.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES) ?: IntArray(0)
        maxAfRegions = characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
        maxAeRegions = characteristics?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0

        updateZoomRange(characteristics)

        val streamMap = characteristics?.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        selectedPreviewSize = choosePreviewSize(
            streamMap?.getOutputSizes(SurfaceTexture::class.java),
            textureView.width,
            textureView.height,
        )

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

    private fun updateZoomRange(characteristics: CameraCharacteristics?) {
        if (characteristics == null) {
            _zoomRange.value = 1f..4f
            return
        }
        val range = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val zRange = characteristics.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
            if (zRange != null) {
                val minZ = zRange.lower.coerceIn(0.5f, 1f)
                val maxZ = zRange.upper.coerceIn(1f, 10f)
                minZ..maxZ
            } else {
                val maxDigital = (characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f)
                    .coerceIn(1f, 10f)
                1f..maxDigital
            }
        } else {
            val maxDigital = (characteristics.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f)
                .coerceIn(1f, 10f)
            1f..maxDigital
        }
        _zoomRange.value = range
    }

    private fun choosePreviewSize(sizes: Array<Size>?, viewWidth: Int, viewHeight: Int): Size {
        val fallback = Size(1280, 720)
        if (sizes.isNullOrEmpty()) return fallback
        val candidates = sizes.filter { it.width <= 1920 && it.height <= 1080 }
            .ifEmpty { sizes.toList() }
        val targetRatio = if (viewWidth > 0 && viewHeight > 0) {
            val longSide = maxOf(viewWidth, viewHeight).toFloat()
            val shortSide = minOf(viewWidth, viewHeight).toFloat()
            longSide / shortSide
        } else {
            16f / 9f
        }
        return candidates.minByOrNull { size ->
            val ratio = size.width.toFloat() / size.height.coerceAtLeast(1).toFloat()
            val ratioDiff = abs(ratio - targetRatio)
            ratioDiff * 10f - (size.width * size.height) / 10_000_000f
        } ?: fallback
    }

    /**
     * Ajusta a matriz de transformação do TextureView para evitar imagem esticada.
     */
    fun applyPreviewTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val previewW = selectedPreviewSize.width
        val previewH = selectedPreviewSize.height
        if (previewW <= 0 || previewH <= 0) return

        mainHandler.post {
            runCatching {
                val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
                // Em retrato a câmera normalmente entrega dimensões rotacionadas (largura > altura)
                val isPortrait = viewHeight >= viewWidth
                val bufferW = if (isPortrait) minOf(previewW, previewH).toFloat() else maxOf(previewW, previewH).toFloat()
                val bufferH = if (isPortrait) maxOf(previewW, previewH).toFloat() else minOf(previewW, previewH).toFloat()
                val bufferRatio = bufferW / bufferH

                val scaleX: Float
                val scaleY: Float
                if (bufferRatio > viewRatio) {
                    scaleX = bufferRatio / viewRatio
                    scaleY = 1f
                } else {
                    scaleX = 1f
                    scaleY = viewRatio / bufferRatio
                }
                val matrix = Matrix()
                matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
                textureView.setTransform(matrix)
            }
        }
    }

    private fun startPreviewSession(textureView: TextureView) {
        val device = cameraDevice ?: return
        val reader = imageReader ?: return
        val st: SurfaceTexture = textureView.surfaceTexture ?: return
        st.setDefaultBufferSize(selectedPreviewSize.width, selectedPreviewSize.height)
        applyPreviewTransform(textureView, textureView.width, textureView.height)

        val previewSurface = Surface(st)
        activePreviewSurface = previewSurface
        activeRecorderSurface = null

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
        val surface = surfaceOverride
            ?: activePreviewSurface
            ?: activeTexture?.surfaceTexture?.let { Surface(it).also { s -> activePreviewSurface = s } }
            ?: return

        runCatching {
            val recSurface = activeRecorderSurface
            val builder = if (isRecordingVideo && recSurface != null) {
                device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                    addTarget(surface)
                    addTarget(recSurface)
                    applyRequestTuning(this, forCapture = false)
                }
            } else {
                device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    addTarget(surface)
                    applyRequestTuning(this, forCapture = false)
                }
            }
            session.setRepeatingRequest(builder.build(), null, bgHandler)
        }
    }

    private fun applyRequestTuning(builder: CaptureRequest.Builder, forCapture: Boolean) {
        val isPhoto = currentSettings.mode == CameraCaptureMode.PHOTO
        val isProPhoto = isPhoto && currentSettings.photoMode == CameraPhotoMode.PRO
        val manualIso = if (isProPhoto) currentSettings.manualIso else null
        val manualShutterMs = if (isProPhoto) currentSettings.manualShutterMs else null

        if (manualIso != null || manualShutterMs != null) {
            builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            builder.set(CaptureRequest.SENSOR_SENSITIVITY, manualIso ?: 200)
            val expNs = ((manualShutterMs ?: 16).coerceIn(1, 500)).toLong() * 1_000_000L
            builder.set(CaptureRequest.SENSOR_EXPOSURE_TIME, expNs)
        } else {
            val targetScene = if (isPhoto) {
                when (currentSettings.photoMode) {
                    CameraPhotoMode.NIGHT -> CaptureRequest.CONTROL_SCENE_MODE_NIGHT
                    CameraPhotoMode.HDR -> CaptureRequest.CONTROL_SCENE_MODE_HDR
                    CameraPhotoMode.PORTRAIT -> CaptureRequest.CONTROL_SCENE_MODE_PORTRAIT
                    CameraPhotoMode.UNPROCESSED, CameraPhotoMode.AUTO, CameraPhotoMode.PRO, CameraPhotoMode.BURST -> null
                }
            } else {
                null
            }

            if (targetScene != null && availableSceneModes.contains(targetScene)) {
                builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_USE_SCENE_MODE)
                builder.set(CaptureRequest.CONTROL_SCENE_MODE, targetScene)
            } else {
                builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            }

            if (isPhoto && currentSettings.photoMode == CameraPhotoMode.UNPROCESSED) {
                runCatching { builder.set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_OFF) }
                runCatching { builder.set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_OFF) }
                runCatching { builder.set(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_FAST) }
                runCatching { builder.set(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE, CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_OFF) }
                runCatching { builder.set(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_FAST) }
            }

            val aeMode = if (!isPhoto) {
                CaptureRequest.CONTROL_AE_MODE_ON
            } else {
                when (currentSettings.flashMode) {
                    CameraFlashMode.OFF -> CaptureRequest.CONTROL_AE_MODE_ON
                    CameraFlashMode.AUTO -> CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                    CameraFlashMode.ON -> CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH
                    CameraFlashMode.TORCH -> CaptureRequest.CONTROL_AE_MODE_ON
                }
            }
            builder.set(CaptureRequest.CONTROL_AE_MODE, aeMode)
            val nightBoostEv = if (isPhoto && currentSettings.photoMode == CameraPhotoMode.NIGHT && currentSettings.evOffset == 0 && !availableSceneModes.contains(CaptureRequest.CONTROL_SCENE_MODE_NIGHT)) 1 else 0
            builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, (currentSettings.evOffset + nightBoostEv).coerceIn(-6, 6))
        }

        val useTorch = currentSettings.flashMode == CameraFlashMode.TORCH
        val useSingleFlash = isPhoto && forCapture && currentSettings.flashMode == CameraFlashMode.ON
        builder.set(
            CaptureRequest.FLASH_MODE,
            when {
                useTorch -> CaptureRequest.FLASH_MODE_TORCH
                useSingleFlash -> CaptureRequest.FLASH_MODE_SINGLE
                else -> CaptureRequest.FLASH_MODE_OFF
            },
        )

        val awb = when (currentSettings.wbMode) {
            CameraWbMode.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
            CameraWbMode.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
            CameraWbMode.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            CameraWbMode.TUNGSTEN -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
            CameraWbMode.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
        }
        builder.set(CaptureRequest.CONTROL_AWB_MODE, awb)

        val manualFocusPct = if (isProPhoto) currentSettings.manualFocusPercent else null
        if (manualFocusPct != null) {
            val minFocusDist = runCatching {
                val id = activeCameraId ?: cameraDevice?.id ?: return@runCatching 0f
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
            }.getOrDefault(0f)
            if (minFocusDist > 0f) {
                builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                val diopter = (1f - (manualFocusPct.coerceIn(0, 100) / 100f)) * minFocusDist
                builder.set(CaptureRequest.LENS_FOCUS_DISTANCE, diopter)
            }
        } else {
            val afMode = if (isPhoto) {
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            } else {
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
            }
            builder.set(CaptureRequest.CONTROL_AF_MODE, afMode)
        }

        val zRange = _zoomRange.value
        val clampedZoom = currentSettings.zoomRatio.coerceIn(zRange.start, zRange.endInclusive)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { builder.set(CaptureRequest.CONTROL_ZOOM_RATIO, clampedZoom) }
        } else {
            val array = activeArraySize
            if (array != null && clampedZoom > 1.0f) {
                val cropW = (array.width() / clampedZoom).toInt().coerceAtLeast(1)
                val cropH = (array.height() / clampedZoom).toInt().coerceAtLeast(1)
                val left = array.left + (array.width() - cropW) / 2
                val top = array.top + (array.height() - cropH) / 2
                builder.set(CaptureRequest.SCALER_CROP_REGION, Rect(left, top, left + cropW, top + cropH))
            } else if (array != null) {
                builder.set(CaptureRequest.SCALER_CROP_REGION, array)
            }
        }
    }

    /**
     * Dispara foco/exposição por toque em coordenadas normalizadas (0..1) do visor.
     */
    fun focusAt(normalizedX: Float, normalizedY: Float) {
        val device = cameraDevice ?: return
        val session = captureSession ?: return
        val surface = activePreviewSurface ?: return
        val array = activeArraySize ?: return
        if (maxAfRegions <= 0 && maxAeRegions <= 0) return

        runCatching {
            val nx = normalizedX.coerceIn(0f, 1f)
            val ny = normalizedY.coerceIn(0f, 1f)
            val mappedX = if (currentSettings.lensFacingBack) nx else 1f - nx
            val cx = (mappedX * array.width()).toInt() + array.left
            val cy = (ny * array.height()).toInt() + array.top
            val halfW = (array.width() / 16).coerceAtLeast(16)
            val halfH = (array.height() / 16).coerceAtLeast(16)
            val left = (cx - halfW).coerceIn(array.left, array.right - 1)
            val top = (cy - halfH).coerceIn(array.top, array.bottom - 1)
            val right = (cx + halfW).coerceIn(left + 1, array.right)
            val bottom = (cy + halfH).coerceIn(top + 1, array.bottom)
            val region = arrayOf(MeteringRectangle(Rect(left, top, right, bottom), MeteringRectangle.METERING_WEIGHT_MAX))

            val recSurface = activeRecorderSurface
            val builder = device.createCaptureRequest(
                if (isRecordingVideo && recSurface != null) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW,
            ).apply {
                addTarget(surface)
                if (isRecordingVideo && recSurface != null) addTarget(recSurface)
                applyRequestTuning(this, forCapture = false)
                if (maxAfRegions > 0) {
                    set(CaptureRequest.CONTROL_AF_REGIONS, region)
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                    set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
                }
                if (maxAeRegions > 0) {
                    set(CaptureRequest.CONTROL_AE_REGIONS, region)
                }
            }
            session.capture(builder.build(), null, bgHandler)
            bgHandler?.postDelayed({ refreshRepeatingPreview() }, 180L)
        }
    }

    private fun computeJpegOrientation(): Int {
        val rotation = runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION")
            wm.defaultDisplay.rotation
        }.getOrDefault(Surface.ROTATION_0)
        val deviceDegrees = when (rotation) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (currentSettings.lensFacingBack) {
            (sensorOrientation - deviceDegrees + 360) % 360
        } else {
            (sensorOrientation + deviceDegrees) % 360
        }
    }

    fun capturePhoto(
        stripExif: Boolean,
        outputUriOverride: Uri? = null,
        onSavedWithUri: ((Boolean, Uri?) -> Unit)? = null,
        onSaved: (Boolean) -> Unit,
    ) {
        val device = cameraDevice ?: run {
            onSavedWithUri?.invoke(false, null)
            onSaved(false)
            return
        }
        val session = captureSession ?: run {
            onSavedWithUri?.invoke(false, null)
            onSaved(false)
            return
        }
        val reader = imageReader ?: run {
            onSavedWithUri?.invoke(false, null)
            onSaved(false)
            return
        }

        reader.setOnImageAvailableListener({ r ->
            val image = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val buf = image.planes[0].buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                val uri = if (outputUriOverride != null) {
                    writeJpegToUri(outputUriOverride, bytes, stripExif, currentSettings.exifPolicy)
                } else {
                    saveJpegToMediaStore(bytes, stripExif, currentSettings.exifPolicy)
                }
                if (uri != null) {
                    _lastCapturedUri.value = uri
                }
                onSavedWithUri?.invoke(uri != null, uri)
                onSaved(uri != null)
            } finally {
                image.close()
            }
        }, bgHandler)

        runCatching {
            val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                applyRequestTuning(this, forCapture = true)
                val jpegQuality = if (currentSettings.photoMode == CameraPhotoMode.UNPROCESSED) 98 else 94
                set(CaptureRequest.JPEG_QUALITY, jpegQuality.toByte())
                set(CaptureRequest.JPEG_ORIENTATION, computeJpegOrientation())
            }
            session.capture(builder.build(), null, bgHandler)
        }.onFailure {
            onSavedWithUri?.invoke(false, null)
            onSaved(false)
        }
    }

    private fun encodeJpegWithExifPolicy(
        rawBytes: ByteArray,
        stripExif: Boolean,
        policy: CameraExifPolicy,
        quality: Int,
    ): ByteArray {
        val anySelected = policy.anyEnabled()
        if (!anySelected && !stripExif) {
            return rawBytes
        }
        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return rawBytes
        val cleanBytes = runCatching {
            java.io.ByteArrayOutputStream().use { bos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                bos.toByteArray()
            }
        }.getOrDefault(rawBytes)
        bmp.recycle()

        if (!anySelected) {
            return cleanBytes
        }

        return runCatching {
            val srcFile = File.createTempFile("krillion_src_", ".jpg", context.cacheDir)
            val dstFile = File.createTempFile("krillion_dst_", ".jpg", context.cacheDir)
            try {
                srcFile.writeBytes(rawBytes)
                dstFile.writeBytes(cleanBytes)
                val srcExif = ExifInterface(srcFile.absolutePath)
                val dstExif = ExifInterface(dstFile.absolutePath)
                val tagsToCopy = buildList {
                    if (policy.keepDateTime) {
                        add(ExifInterface.TAG_DATETIME)
                        add(ExifInterface.TAG_DATETIME_ORIGINAL)
                        add(ExifInterface.TAG_DATETIME_DIGITIZED)
                        add(ExifInterface.TAG_SUBSEC_TIME)
                    }
                    if (policy.keepDeviceModel) {
                        add(ExifInterface.TAG_MAKE)
                        add(ExifInterface.TAG_MODEL)
                    }
                    if (policy.keepExposureInfo) {
                        add(ExifInterface.TAG_EXPOSURE_TIME)
                        add(ExifInterface.TAG_F_NUMBER)
                        add("ISOSpeedRatings")
                        add(ExifInterface.TAG_FOCAL_LENGTH)
                        add(ExifInterface.TAG_FLASH)
                        add(ExifInterface.TAG_WHITE_BALANCE)
                        add(ExifInterface.TAG_EXPOSURE_BIAS_VALUE)
                    }
                    if (policy.keepGpsLocation) {
                        add(ExifInterface.TAG_GPS_LATITUDE)
                        add(ExifInterface.TAG_GPS_LATITUDE_REF)
                        add(ExifInterface.TAG_GPS_LONGITUDE)
                        add(ExifInterface.TAG_GPS_LONGITUDE_REF)
                        add(ExifInterface.TAG_GPS_ALTITUDE)
                        add(ExifInterface.TAG_GPS_ALTITUDE_REF)
                        add(ExifInterface.TAG_GPS_DATESTAMP)
                        add(ExifInterface.TAG_GPS_TIMESTAMP)
                    }
                    if (policy.keepSoftwareTag) {
                        add(ExifInterface.TAG_SOFTWARE)
                    }
                }
                tagsToCopy.forEach { tag ->
                    val value = srcExif.getAttribute(tag)
                    if (value != null) dstExif.setAttribute(tag, value)
                }
                dstExif.saveAttributes()
                dstFile.readBytes()
            } finally {
                srcFile.delete()
                dstFile.delete()
            }
        }.getOrDefault(cleanBytes)
    }

    private fun writeJpegToUri(
        uri: Uri,
        rawBytes: ByteArray,
        stripExif: Boolean,
        policy: CameraExifPolicy,
    ): Uri? = runCatching {
        val quality = if (currentSettings.photoMode == CameraPhotoMode.UNPROCESSED) 98 else 94
        val finalBytes = encodeJpegWithExifPolicy(rawBytes, stripExif, policy, quality)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(finalBytes)
        } ?: return@runCatching null
        uri
    }.getOrNull()

    private fun saveJpegToMediaStore(
        rawBytes: ByteArray,
        stripExif: Boolean,
        policy: CameraExifPolicy,
    ): Uri? = runCatching {
        val filename = String.format(Locale.US, "KRILLION_%d.jpg", System.currentTimeMillis())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KrillionCamera")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@runCatching null
        val quality = if (currentSettings.photoMode == CameraPhotoMode.UNPROCESSED) 98 else 94
        val finalBytes = encodeJpegWithExifPolicy(rawBytes, stripExif, policy, quality)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(finalBytes)
        } ?: return@runCatching null
        uri
    }.getOrNull()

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
        activePreviewSurface = previewSurface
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
            recorder.setOrientationHint(computeJpegOrientation())
            if (recordAudio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            }
            recorder.prepare()
            val recSurface = recorder.surface
            activeRecorderSurface = recSurface

            @Suppress("DEPRECATION")
            device.createCaptureSession(
                listOf(previewSurface, recSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        runCatching {
                            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                addTarget(previewSurface)
                                addTarget(recSurface)
                                applyRequestTuning(this, forCapture = false)
                            }
                            session.setRepeatingRequest(req.build(), null, bgHandler)
                            recorder.start()
                            isRecordingVideo = true
                            onStarted(true)
                        }.onFailure {
                            activeRecorderSurface = null
                            onStarted(false)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        activeRecorderSurface = null
                        onStarted(false)
                    }
                },
                bgHandler,
            )
        }.onFailure {
            activeRecorderSurface = null
            onStarted(false)
        }
    }

    suspend fun stopVideoRecording(
        outputUriOverride: Uri? = null,
        onDoneWithUri: ((Boolean, Uri?) -> Unit)? = null,
        onDone: (Boolean) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val file = pendingVideoFile
        isRecordingVideo = false
        activeRecorderSurface = null
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        pendingVideoFile = null
        val savedUri = if (file != null && file.exists() && file.length() > 0L) {
            runCatching {
                val uri = outputUriOverride ?: run {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, "KRILLION_${System.currentTimeMillis()}.mp4")
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KrillionCamera")
                        }
                    }
                    context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                } ?: return@runCatching null
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                file.delete()
                uri
            }.getOrNull()
        } else {
            null
        }
        if (savedUri != null) {
            _lastCapturedUri.value = savedUri
        }
        withContext(Dispatchers.Main) {
            activeTexture?.let { startPreviewSession(it) }
            onDoneWithUri?.invoke(savedUri != null, savedUri)
            onDone(savedUri != null)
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
            val thread = HandlerThread("KrillionCamera2").apply { start() }
            bgThread = thread
            bgHandler = Handler(thread.looper)
        }
    }

    fun closeCamera() {
        isRecordingVideo = false
        activeRecorderSurface = null
        activePreviewSurface = null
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
