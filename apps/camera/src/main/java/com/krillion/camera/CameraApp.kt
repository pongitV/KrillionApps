package com.krillion.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.Size
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.BurstMode
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Grid3x3
import androidx.compose.material.icons.outlined.GridGoldenratio
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.HdrStrong
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RawOn
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.camera.data.Camera2Controller
import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraDatabase
import com.krillion.camera.model.CameraExifPolicy
import com.krillion.camera.model.CameraFlashMode
import com.krillion.camera.model.CameraGridMode
import com.krillion.camera.model.CameraPhotoMode
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.VideoProfilePreset
import com.krillion.core.designsystem.app.KrillionAppState
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val RecordRed = Color(0xFFE53935)
private val ControlGlass = Color.Black.copy(alpha = 0.62f)
private val TopBarGlass = Color.Black.copy(alpha = 0.56f)

/**
 * Interface principal do Krillion Camera em tela cheia AMOLED, com modos Foto e Vídeo distintos,
 * grade alternável, seletor de modo de foto, zoom rápido/contínuo, foco por toque e zero histograma.
 */
@Composable
fun CameraApp(
    appState: KrillionAppState,
    database: CameraDatabase,
    controller: Camera2Controller,
    hasCameraPerm: Boolean,
    onCameraPermResult: (Boolean) -> Unit,
    selectedPresetId: String?,
    onSelectPreset: (String?) -> Unit,
    onCreatePreset: (String, String) -> Unit,
    onUpdatePreset: (String, String, String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onMovePreset: (String, Int) -> Unit,
    onResetPresets: () -> Unit,
    onUpdateSettings: ((CameraSettingsState) -> CameraSettingsState) -> Unit,
    isRecording: Boolean,
    onRecordingChange: (Boolean) -> Unit,
    countdownSec: Int,
    onCountdownChange: (Int) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    externalCaptureOutputUri: android.net.Uri? = null,
    isExternalCaptureRequest: Boolean = false,
    onExternalCaptureCompleted: ((Boolean, android.net.Uri?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current

    val zoomRange by controller.zoomRange.collectAsStateWithLifecycle()
    val lastCapturedUri by controller.lastCapturedUri.collectAsStateWithLifecycle()

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var rollDegrees by remember { mutableFloatStateOf(0f) }
    var viewfinderSize by remember { mutableStateOf(IntSize.Zero) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusPulseKey by remember { mutableIntStateOf(0) }
    var shutterFlashVisible by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    var showGridMenu by remember { mutableStateOf(false) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var showPhotoModeMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showZoomSlider by remember { mutableStateOf(false) }
    var showPresetsDialog by remember { mutableStateOf(false) }
    var scan by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    scan?.let { com.krillion.core.scanner.ScanDialog(it) { scan = null } }
    var showExifPolicyDialog by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var showCustomBurstDialog by remember { mutableStateOf(false) }

    var lastThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val currentSettingsState by rememberUpdatedState(database.settings)
    val currentZoomRange by rememberUpdatedState(zoomRange)

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> onCameraPermResult(granted) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdateSettings { it.copy(recordAudioInVideo = granted) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                onCameraPermResult(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var autoRequestedCameraPerm by remember { mutableStateOf(false) }
    LaunchedEffect(hasCameraPerm) {
        if (!hasCameraPerm && !autoRequestedCameraPerm) {
            autoRequestedCameraPerm = true
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(database.settings.showLevel) {
        if (!database.settings.showLevel) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val vals = event?.values ?: return
                if (vals.size >= 2) {
                    rollDegrees = CameraPresetEngine.computeRollAngleDegrees(vals[0], vals[1])
                }
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        if (sm != null && accel != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (true) {
                delay(1000L)
                recordingSeconds++
            }
        } else {
            recordingSeconds = 0
        }
    }

    LaunchedEffect(focusPulseKey) {
        if (focusPulseKey > 0) {
            delay(900L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(lastCapturedUri) {
        val uri = lastCapturedUri
        if (uri == null) {
            lastThumbBitmap = null
            return@LaunchedEffect
        }
        val bmp = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(96, 96), null)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                        BitmapFactory.decodeStream(input, null, opts)?.let { decoded ->
                            ThumbnailUtils.extractThumbnail(decoded, 96, 96)
                        }
                    }
                }
            }.getOrNull()
        }
        if (bmp != null) {
            lastThumbBitmap = bmp
        }
    }

    DisposableEffect(Unit) {
        onDispose { controller.closeCamera() }
    }

    fun executePhotoCapture(document: Boolean = false) {
        scope.launch {
            val s = currentSettingsState
            val timer = s.timerSeconds
            if (timer > 0) {
                for (rem in timer downTo 1) {
                    onCountdownChange(rem)
                    delay(1000L)
                }
                onCountdownChange(0)
            }
            val count = if (document) 1 else if (s.photoMode == CameraPhotoMode.BURST) maxOf(s.burstCount, 3) else s.burstCount
            repeat(count) { idx ->
                shutterFlashVisible = true
                launch {
                    delay(110L)
                    shutterFlashVisible = false
                }
                controller.capturePhoto(
                    stripExif = s.stripExif,
                    outputUriOverride = if (isExternalCaptureRequest) externalCaptureOutputUri else null,
                    onSavedWithUri = { ok, uri ->
                        if (document && ok && uri != null) scope.launch { scan = uri }
                        if (isExternalCaptureRequest && onExternalCaptureCompleted != null) {
                            onExternalCaptureCompleted(ok, uri)
                        }
                    },
                ) { ok ->
                    if (!isExternalCaptureRequest && idx == count - 1) {
                        showMessage(appResources.getString(if (ok) R.string.msg_photo_saved else R.string.msg_photo_failed))
                    }
                }
                if (idx + 1 < count) delay(280L)
            }
        }
    }

    fun openGallery() {
        val uri = lastCapturedUri
        val opened = if (uri != null) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW).apply {
                        data = uri
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                )
            }.isSuccess
        } else {
            false
        }
        if (!opened) {
            runCatching {
                val galleryIntent = context.packageManager.getLaunchIntentForPackage("com.krillion.gallery")
                    ?: Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                context.startActivity(galleryIntent)
            }
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }

    val s = database.settings
    val isVideoMode = s.mode == CameraCaptureMode.VIDEO
    val accentColor = MaterialTheme.colorScheme.primary

    if (showSettingsScreen) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(R.string.app_name),
                    showSettingsScreen = true,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = {},
                    onBackFromSettings = { onShowSettingsScreen(false) },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = appString(R.string.default_camera_title),
                    subtitle = appString(R.string.default_camera_sub),
                ),
                extraSections = {
                    KrillionSettingsGroupRows(title = appString(R.string.settings_section_camera)) {
                        KrillionPreferenceRow(
                            title = appString(R.string.toggle_level),
                            icon = Icons.Outlined.Straighten,
                            onClick = { onUpdateSettings { it.copy(showLevel = !it.showLevel) } },
                            trailingContent = {
                                KrillionSwitch(
                                    checked = s.showLevel,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showLevel = v) } },
                                )
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.exif_policy_title),
                            subtitle = if (!s.exifPolicy.anyEnabled()) {
                                appString(R.string.exif_badge_clean)
                            } else {
                                appResources.getString(R.string.exif_badge_count, s.exifPolicy.enabledCount())
                            },
                            icon = Icons.Outlined.Shield,
                            onClick = { showExifPolicyDialog = true },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.toggle_mic),
                            icon = Icons.Outlined.Mic,
                            onClick = {
                                val wantMic = !s.recordAudioInVideo
                                if (wantMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    onUpdateSettings { it.copy(recordAudioInVideo = wantMic) }
                                }
                            },
                            trailingContent = {
                                KrillionSwitch(
                                    checked = s.recordAudioInVideo,
                                    onCheckedChange = { wantMic ->
                                        if (wantMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onUpdateSettings { it.copy(recordAudioInVideo = wantMic) }
                                        }
                                    },
                                )
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.label_timer),
                            subtitle = appResources.getString(R.string.settings_timer_sub, s.timerSeconds),
                            icon = Icons.Outlined.Timer,
                            onClick = { showCustomTimerDialog = true },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.label_burst),
                            subtitle = appResources.getString(R.string.settings_burst_sub, s.burstCount),
                            icon = Icons.Outlined.BurstMode,
                            onClick = { showCustomBurstDialog = true },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.settings_reset_presets),
                            subtitle = appString(R.string.settings_reset_presets_sub),
                            icon = Icons.Outlined.Restore,
                            onClick = {
                                onResetPresets()
                                showMessage(appResources.getString(R.string.msg_presets_reset))
                            },
                        )
                    }
                },
            )
        }
    } else if (!hasCameraPerm) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(R.string.app_name),
                    showSettingsScreen = false,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onShowSettingsScreen(true) },
                    onBackFromSettings = {},
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.CameraAlt,
                        title = appString(R.string.perm_camera_title),
                        subtitle = appString(R.string.perm_camera_sub),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(R.string.btn_grant_camera))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(R.string.btn_open_settings))
                    }
                }
            }
        }
    } else {
        // Visor principal em tela cheia AMOLED
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Barra superior de controles rápidos adaptada ao modo Foto ou Vídeo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TopBarGlass)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isVideoMode) {
                        // Flash (ciclo em 1 toque)
                        val flashIcon = when (s.flashMode) {
                            CameraFlashMode.OFF -> Icons.Outlined.FlashOff
                            CameraFlashMode.AUTO -> Icons.Outlined.FlashAuto
                            CameraFlashMode.ON -> Icons.Outlined.FlashOn
                            CameraFlashMode.TORCH -> Icons.Outlined.Highlight
                        }
                        val flashActive = s.flashMode != CameraFlashMode.OFF
                        IconButton(
                            onClick = {
                                val order = CameraFlashMode.entries
                                onUpdateSettings { st ->
                                    st.copy(flashMode = order[(order.indexOf(st.flashMode) + 1) % order.size])
                                }
                            },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = flashIcon,
                                contentDescription = appString(R.string.cd_flash),
                                tint = if (flashActive) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        // Lanterna contínua no modo Vídeo
                        val torchOn = s.flashMode == CameraFlashMode.TORCH
                        IconButton(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(flashMode = if (it.flashMode == CameraFlashMode.TORCH) CameraFlashMode.OFF else CameraFlashMode.TORCH)
                                }
                            },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = if (torchOn) Icons.Outlined.Highlight else Icons.Outlined.FlashOff,
                                contentDescription = appString(R.string.cd_torch),
                                tint = if (torchOn) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Grade de enquadramento (menu vertical direto)
                    Box {
                        val gridActive = s.gridMode != CameraGridMode.OFF
                        val gridTint = if (gridActive) accentColor else Color.White.copy(alpha = 0.8f)
                        Surface(
                            color = if (gridActive) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .clickable(enabled = !isRecording) { showGridMenu = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = gridIcon(s.gridMode),
                                    contentDescription = appString(R.string.cd_grid),
                                    tint = gridTint,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = gridShortLabel(s.gridMode),
                                    color = gridTint,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        KrillionOriginMenu(
                            expanded = showGridMenu,
                            onDismissRequest = { showGridMenu = false },
                            transformOrigin = TransformOrigin(0.5f, 0f),
                        ) {
                            CameraGridMode.entries.forEach { gm ->
                                val selected = s.gridMode == gm
                                DropdownMenuItem(
                                    text = { Text(gridFullLabel(gm)) },
                                    leadingIcon = { Icon(gridIcon(gm), contentDescription = null) },
                                    trailingIcon = if (selected) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = accentColor) }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        onUpdateSettings { it.copy(gridMode = gm) }
                                        showGridMenu = false
                                    },
                                )
                            }
                        }
                    }

                    if (!isVideoMode) {
                        // Temporizador (menu vertical com opção personalizada)
                        Box {
                            val timerActive = s.timerSeconds > 0
                            val timerTint = if (timerActive) accentColor else Color.White.copy(alpha = 0.8f)
                            Surface(
                                color = if (timerActive) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clickable { showTimerMenu = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = if (timerActive) Icons.Outlined.Timer else Icons.Outlined.TimerOff,
                                        contentDescription = appString(R.string.cd_timer),
                                        tint = timerTint,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    if (timerActive) {
                                        Text(
                                            text = "${s.timerSeconds}s",
                                            color = timerTint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            KrillionOriginMenu(
                                expanded = showTimerMenu,
                                onDismissRequest = { showTimerMenu = false },
                                transformOrigin = TransformOrigin(0.5f, 0f),
                            ) {
                                listOf(0, 3, 5, 10).forEach { sec ->
                                    val label = if (sec == 0) appString(R.string.timer_off) else "${sec}s"
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        trailingIcon = if (s.timerSeconds == sec) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null, tint = accentColor) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            onUpdateSettings { it.copy(timerSeconds = sec) }
                                            showTimerMenu = false
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.timer_custom)) },
                                    leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                                    onClick = {
                                        showTimerMenu = false
                                        showCustomTimerDialog = true
                                    },
                                )
                            }
                        }

                        if (!isVideoMode && !isExternalCaptureRequest) {
                            com.krillion.core.scanner.ScanButton { executePhotoCapture(document = true) }
                        }
                        // Escudo de metadados EXIF (seleção granular de tags)
                        IconButton(
                            onClick = { showExifPolicyDialog = true },
                            modifier = Modifier.size(42.dp),
                        ) {
                            val allClean = !s.exifPolicy.anyEnabled() && s.stripExif
                            Icon(
                                imageVector = if (allClean) Icons.Outlined.VerifiedUser else Icons.Outlined.Shield,
                                contentDescription = appString(R.string.exif_policy_title),
                                tint = if (allClean) Color(0xFF81C784) else Color(0xFFFFD54F),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    } else {
                        // Perfil de resolução e FPS no modo Vídeo
                        Box {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable(enabled = !isRecording) { showQualityMenu = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = s.videoProfile.label,
                                        color = Color.White.copy(alpha = if (isRecording) 0.5f else 0.95f),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = appString(R.string.cd_video_quality),
                                        tint = Color.White.copy(alpha = if (isRecording) 0.4f else 0.85f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            KrillionOriginMenu(
                                expanded = showQualityMenu,
                                onDismissRequest = { showQualityMenu = false },
                                transformOrigin = TransformOrigin(0.5f, 0f),
                            ) {
                                VideoProfilePreset.entries.forEach { vp ->
                                    DropdownMenuItem(
                                        text = { Text("${vp.label} (${vp.width}x${vp.height})") },
                                        trailingIcon = if (s.videoProfile == vp) {
                                            { Icon(Icons.Outlined.Check, contentDescription = null, tint = accentColor) }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            onUpdateSettings { it.copy(videoProfile = vp) }
                                            showQualityMenu = false
                                        },
                                    )
                                }
                            }
                        }

                        // Alternância de microfone no modo Vídeo
                        IconButton(
                            enabled = !isRecording,
                            onClick = {
                                val wantMic = !s.recordAudioInVideo
                                if (wantMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    onUpdateSettings { it.copy(recordAudioInVideo = wantMic) }
                                }
                            },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = if (s.recordAudioInVideo) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                                contentDescription = appString(R.string.cd_mic),
                                tint = when {
                                    isRecording -> Color.White.copy(alpha = 0.35f)
                                    s.recordAudioInVideo -> Color(0xFF81C784)
                                    else -> RecordRed.copy(alpha = 0.88f)
                                },
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    // Presets salvos
                    IconButton(
                        enabled = !isRecording,
                        onClick = { showPresetsDialog = true },
                        modifier = Modifier.size(42.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bookmarks,
                            contentDescription = appString(R.string.cd_presets),
                            tint = when {
                                isRecording -> Color.White.copy(alpha = 0.35f)
                                selectedPresetId != null -> accentColor
                                else -> Color.White.copy(alpha = 0.8f)
                            },
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Configurações
                    IconButton(
                        enabled = !isRecording,
                        onClick = { onShowSettingsScreen(true) },
                        modifier = Modifier.size(42.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = appString(R.string.cd_settings),
                            tint = if (isRecording) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Área central do visor (sem histograma no topo direito)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black)
                        .onSizeChanged { viewfinderSize = it }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val startPos = firstDown.position
                                var maxPointers = 1
                                var totalDrag = 0f
                                var zoomAccum = 1f
                                val baseZoom = currentSettingsState.zoomRatio

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount > maxPointers) maxPointers = pressedCount

                                    if (pressedCount >= 2) {
                                        val zoomDelta = event.calculateZoom()
                                        if (abs(zoomDelta - 1f) > 0.005f) {
                                            zoomAccum *= zoomDelta
                                            val zr = currentZoomRange
                                            val nextZoom = (baseZoom * zoomAccum).coerceIn(zr.start, zr.endInclusive)
                                            val rounded = (nextZoom * 100f).roundToInt() / 100f
                                            onUpdateSettings { it.copy(zoomRatio = rounded) }
                                            event.changes.forEach { it.consume() }
                                        }
                                    } else if (pressedCount == 1) {
                                        val ch = event.changes.first()
                                        totalDrag += (ch.position - startPos).getDistance()
                                    }

                                    if (pressedCount == 0) {
                                        if (maxPointers == 1 && totalDrag < 24f && viewfinderSize.width > 0 && viewfinderSize.height > 0) {
                                            val nx = startPos.x / viewfinderSize.width.toFloat()
                                            val ny = startPos.y / viewfinderSize.height.toFloat()
                                            focusTapOffset = startPos
                                            focusPulseKey++
                                            controller.focusAt(nx, ny)
                                        }
                                        break
                                    }
                                }
                            }
                        },
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                textureViewRef = this
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                        controller.openCamera(this@apply)
                                    }
                                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                                        controller.applyPreviewTransform(this@apply, width, height)
                                    }
                                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                        controller.closeCamera()
                                        return true
                                    }
                                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                                }
                            }
                        },
                    )

                    // Grades de enquadramento e nível de horizonte
                    Canvas(modifier = Modifier.fillMaxSize().krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.camera.R.string.cd_camera_framing_grid))) {
                        val w = size.width
                        val h = size.height
                        val gridColor = Color.White.copy(alpha = 0.44f)
                        when (s.gridMode) {
                            CameraGridMode.THIRDS -> {
                                listOf(1f / 3f, 2f / 3f).forEach { f ->
                                    drawLine(gridColor, Offset(w * f, 0f), Offset(w * f, h), 1.dp.toPx())
                                    drawLine(gridColor, Offset(0f, h * f), Offset(w, h * f), 1.dp.toPx())
                                }
                            }
                            CameraGridMode.GOLDEN -> {
                                listOf(0.382f, 0.618f).forEach { f ->
                                    drawLine(gridColor, Offset(w * f, 0f), Offset(w * f, h), 1.dp.toPx())
                                    drawLine(gridColor, Offset(0f, h * f), Offset(w, h * f), 1.dp.toPx())
                                }
                            }
                            CameraGridMode.CROSSHAIR -> {
                                drawLine(gridColor, Offset(w * 0.5f, h * 0.35f), Offset(w * 0.5f, h * 0.65f), 1.5.dp.toPx())
                                drawLine(gridColor, Offset(w * 0.35f, h * 0.5f), Offset(w * 0.65f, h * 0.5f), 1.5.dp.toPx())
                            }
                            CameraGridMode.SQUARE -> {
                                val side = minOf(w, h)
                                val top = (h - side) / 2f
                                drawRect(Color.Black.copy(alpha = 0.48f), Offset.Zero, androidx.compose.ui.geometry.Size(w, top))
                                drawRect(Color.Black.copy(alpha = 0.48f), Offset(0f, top + side), androidx.compose.ui.geometry.Size(w, h - (top + side)))
                            }
                            CameraGridMode.OFF -> Unit
                        }

                        if (s.showLevel) {
                            val leveled = abs(rollDegrees) <= 1.5f
                            val levelColor = if (leveled) Color(0xFF81C784) else Color.White.copy(alpha = 0.72f)
                            rotate(degrees = -rollDegrees.coerceIn(-45f, 45f), pivot = center) {
                                drawLine(levelColor, Offset(center.x - 42.dp.toPx(), center.y), Offset(center.x + 42.dp.toPx(), center.y), 2.dp.toPx())
                            }
                        }
                    }

                    // Anel visual de foco por toque
                    val tapPos = focusTapOffset
                    if (tapPos != null) {
                        val ringSizePx = with(density) { 64.dp.toPx() }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (tapPos.x - ringSizePx / 2f).roundToInt(),
                                        (tapPos.y - ringSizePx / 2f).roundToInt(),
                                    )
                                }
                                .size(64.dp)
                                .border(2.dp, Color(0xFFFFD54F), CircleShape),
                        )
                    }

                    // Borda vermelha sutil no visor durante gravação de vídeo
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(2.5.dp, RecordRed),
                        )
                    }

                    // Flash branco rápido ao disparar foto
                    androidx.compose.animation.AnimatedVisibility(
                        visible = shutterFlashVisible,
                        enter = fadeIn(tween(40)),
                        exit = fadeOut(tween(110)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = 0.65f)),
                        )
                    }

                    // Pílula de status no topo central do visor
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        if (isRecording) {
                            val clockMsState = com.krillion.core.designsystem.components.rememberKrillionFrameClock(active = true)
                            Surface(
                                color = RecordRed.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .graphicsLayer {
                                                val p = (clockMsState.value % 1200L) / 1200f
                                                val wave = kotlin.math.abs(kotlin.math.sin(p * Math.PI)).toFloat()
                                                this.alpha = 0.25f + 0.75f * wave
                                            }
                                            .background(Color.White, CircleShape),
                                    )
                                    val formatted = formatElapsedSeconds(recordingSeconds)
                                    Text(
                                        text = "${appString(R.string.hud_rec)} $formatted • ${s.videoProfile.label}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        } else if (isVideoMode) {
                            Surface(
                                color = ControlGlass,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, RecordRed.copy(alpha = 0.65f)),
                            ) {
                                val micLabel = appString(if (s.recordAudioInVideo) R.string.hud_mic_on else R.string.hud_mic_off)
                                Text(
                                    text = "${appString(R.string.mode_video).uppercase(Locale.getDefault())} • ${s.videoProfile.label} • $micLabel",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        } else {
                            val badgeParts = mutableListOf<String>()
                            if (s.photoMode != CameraPhotoMode.UNPROCESSED) {
                                badgeParts.add(photoModeLabel(s.photoMode).uppercase(Locale.getDefault()))
                            }
                            if (s.photoMode == CameraPhotoMode.BURST || s.burstCount > 1) {
                                val effectiveBurst = if (s.photoMode == CameraPhotoMode.BURST) maxOf(s.burstCount, 3) else s.burstCount
                                badgeParts.add(appResources.getString(R.string.hud_burst, effectiveBurst))
                            }
                            if (s.timerSeconds > 0) {
                                badgeParts.add(appResources.getString(R.string.hud_timer, s.timerSeconds))
                            }
                            if (badgeParts.isNotEmpty()) {
                                Surface(
                                    color = ControlGlass,
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    Text(
                                        text = badgeParts.joinToString(" • "),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Contagem regressiva grande no centro
                    if (countdownSec > 0) {
                        Text(
                            text = countdownSec.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    // Controles flutuantes inferiores do visor: Painel Pro, Slider de Zoom, Zoom rápido e Modo de Foto
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Painel manual Pro (somente em Foto + modo Pro)
                        AnimatedVisibility(visible = !isVideoMode && s.photoMode == CameraPhotoMode.PRO) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    KrillionValueStepper(
                                        label = "EV",
                                        valueText = if (s.evOffset > 0) "+${s.evOffset}" else "${s.evOffset}",
                                        isHighlighted = s.evOffset != 0,
                                        onDecrement = {
                                            onUpdateSettings { it.copy(evOffset = (it.evOffset - 1).coerceIn(-6, 6), manualIso = null) }
                                        },
                                        onIncrement = {
                                            onUpdateSettings { it.copy(evOffset = (it.evOffset + 1).coerceIn(-6, 6), manualIso = null) }
                                        },
                                        onReset = { onUpdateSettings { it.copy(evOffset = 0, manualIso = null) } },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KrillionDropdownSelector(
                                            items = listOf<Int?>(null, 100, 200, 400, 800, 1600),
                                            selectedItem = s.manualIso,
                                            itemLabel = { isoVal -> isoVal?.let { "ISO $it" } ?: "ISO A" },
                                            onSelect = { isoVal -> onUpdateSettings { it.copy(manualIso = isoVal) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                        KrillionDropdownSelector(
                                            items = listOf<Int?>(null, 1, 4, 16, 33, 100, 250),
                                            selectedItem = s.manualShutterMs,
                                            itemLabel = { ms -> ms?.let { "${it}ms" } ?: "SS A" },
                                            onSelect = { ms -> onUpdateSettings { it.copy(manualShutterMs = ms) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                        KrillionDropdownSelector(
                                            items = listOf<Int?>(null, 0, 25, 50, 75, 100),
                                            selectedItem = s.manualFocusPercent,
                                            itemLabel = { pct -> pct?.let { "MF $it%" } ?: "AF A" },
                                            onSelect = { pct -> onUpdateSettings { it.copy(manualFocusPercent = pct) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                        KrillionDropdownSelector(
                                            items = CameraWbMode.entries,
                                            selectedItem = s.wbMode,
                                            itemLabel = { wb -> wb.name.take(4) },
                                            onSelect = { wb -> onUpdateSettings { it.copy(wbMode = wb) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = appString(R.string.toggle_level),
                                            color = Color.White.copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        KrillionSwitch(
                                            checked = s.showLevel,
                                            onCheckedChange = { v -> onUpdateSettings { it.copy(showLevel = v) } },
                                        )
                                    }
                                }
                            }
                        }

                        // Slider contínuo de zoom (expansível ao tocar no nível ativo)
                        AnimatedVisibility(visible = showZoomSlider && zoomRange.endInclusive > zoomRange.start) {
                            Surface(
                                color = ControlGlass,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth(0.9f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Slider(
                                        value = s.zoomRatio.coerceIn(zoomRange.start, zoomRange.endInclusive),
                                        onValueChange = { z ->
                                            val rounded = (z * 10f).roundToInt() / 10f
                                            onUpdateSettings { it.copy(zoomRatio = rounded) }
                                        },
                                        valueRange = zoomRange.start..zoomRange.endInclusive,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = if (isVideoMode) RecordRed else accentColor,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = CameraPresetEngine.formatZoomLabel(s.zoomRatio),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(38.dp),
                                    )
                                }
                            }
                        }

                        // Linha de controle rápido: Cápsula de Zoom + Seletor de Modo de Foto
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val zoomSteps = remember(zoomRange) {
                                CameraPresetEngine.buildZoomPresets(zoomRange.start, zoomRange.endInclusive)
                            }
                            val closestStep = zoomSteps.minByOrNull { abs(it - s.zoomRatio) } ?: 1f

                            Surface(
                                color = ControlGlass,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    zoomSteps.forEach { step ->
                                        val isActive = abs(step - closestStep) < 0.01f
                                        val label = if (isActive) {
                                            CameraPresetEngine.formatZoomLabel(s.zoomRatio)
                                        } else {
                                            CameraPresetEngine.formatZoomLabel(step)
                                        }
                                        val bgColor = when {
                                            isActive && isVideoMode -> RecordRed
                                            isActive -> Color.White
                                            else -> Color.Transparent
                                        }
                                        val txtColor = when {
                                            isActive && isVideoMode -> Color.White
                                            isActive -> Color.Black
                                            else -> Color.White.copy(alpha = 0.85f)
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(width = if (isActive) 40.dp else 34.dp, height = 32.dp)
                                                .clip(CircleShape)
                                                .background(bgColor)
                                                .clickable {
                                                    if (isActive && zoomRange.endInclusive > zoomRange.start) {
                                                        showZoomSlider = !showZoomSlider
                                                    } else {
                                                        onUpdateSettings { it.copy(zoomRatio = step) }
                                                    }
                                                },
                                        ) {
                                            Text(
                                                text = label,
                                                color = txtColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            if (!isVideoMode) {
                                Box {
                                    val isCustomMode = s.photoMode != CameraPhotoMode.UNPROCESSED
                                    Surface(
                                        color = ControlGlass,
                                        shape = RoundedCornerShape(24.dp),
                                        border = if (isCustomMode) BorderStroke(1.dp, accentColor.copy(alpha = 0.9f)) else null,
                                        modifier = Modifier
                                            .height(38.dp)
                                            .clickable { showPhotoModeMenu = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = photoModeIcon(s.photoMode),
                                                contentDescription = appString(R.string.cd_photo_mode),
                                                tint = if (isCustomMode) accentColor else Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = photoModeLabel(s.photoMode),
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.78f),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    KrillionOriginMenu(
                                        expanded = showPhotoModeMenu,
                                        onDismissRequest = { showPhotoModeMenu = false },
                                        transformOrigin = TransformOrigin(0.5f, 1f),
                                    ) {
                                        CameraPhotoMode.entries.forEach { pm ->
                                            val selected = s.photoMode == pm
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(photoModeLabel(pm), fontWeight = FontWeight.Medium)
                                                        Text(
                                                            photoModeSubtitle(pm),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                },
                                                leadingIcon = { Icon(photoModeIcon(pm), contentDescription = null) },
                                                trailingIcon = if (selected) {
                                                    { Icon(Icons.Outlined.Check, contentDescription = null, tint = accentColor) }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    onUpdateSettings { it.copy(photoMode = pm) }
                                                    showPhotoModeMenu = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Painel inferior de disparo (AMOLED preto puro com alternância clara entre Foto e Vídeo)
                Surface(
                    color = Color.Black,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Seletor segmentado Foto / Vídeo com cores e ícones bem distintos
                        Surface(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val photoBg by animateColorAsState(
                                    targetValue = if (!isVideoMode) Color.White else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "photo_tab_bg",
                                )
                                val photoFg by animateColorAsState(
                                    targetValue = if (!isVideoMode) Color.Black else Color.White.copy(alpha = 0.8f),
                                    animationSpec = tween(180),
                                    label = "photo_tab_fg",
                                )
                                val videoBg by animateColorAsState(
                                    targetValue = if (isVideoMode) RecordRed else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "video_tab_bg",
                                )
                                val videoFg by animateColorAsState(
                                    targetValue = if (isVideoMode) Color.White else Color.White.copy(alpha = 0.8f),
                                    animationSpec = tween(180),
                                    label = "video_tab_fg",
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(photoBg)
                                        .clickable(enabled = !isRecording) {
                                            showZoomSlider = false
                                            onUpdateSettings { it.copy(mode = CameraCaptureMode.PHOTO) }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = photoFg, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = appString(R.string.mode_photo),
                                        color = photoFg,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(videoBg)
                                        .clickable(enabled = !isRecording) {
                                            showZoomSlider = false
                                            showPhotoModeMenu = false
                                            onUpdateSettings { it.copy(mode = CameraCaptureMode.VIDEO) }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, tint = videoFg, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = appString(R.string.mode_video),
                                        color = videoFg,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Barra principal do obturador: Galeria | Obturador adaptativo | Trocar câmera
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Atalho da última captura / Galeria
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (isRecording) 0.06f else 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable(enabled = !isRecording) { openGallery() },
                            ) {
                                val thumb = lastThumbBitmap
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = appString(R.string.cd_gallery),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoLibrary,
                                        contentDescription = appString(R.string.cd_gallery),
                                        tint = Color.White.copy(alpha = if (isRecording) 0.35f else 0.9f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            // Botão de obturador adaptativo: círculo branco (Foto) vs círculo/quadrado vermelho (Vídeo)
                            val outerBorderColor by animateColorAsState(
                                targetValue = if (isRecording) RecordRed else Color.White,
                                animationSpec = tween(180),
                                label = "shutter_outer",
                            )
                            val innerColor by animateColorAsState(
                                targetValue = if (isVideoMode) RecordRed else Color.White,
                                animationSpec = tween(180),
                                label = "shutter_inner_color",
                            )
                            val innerSize by animateDpAsState(
                                targetValue = when {
                                    isRecording -> 30.dp
                                    isVideoMode -> 56.dp
                                    else -> 60.dp
                                },
                                animationSpec = tween(180),
                                label = "shutter_inner_size",
                            )
                            val innerRadius by animateDpAsState(
                                targetValue = if (isRecording) 8.dp else 30.dp,
                                animationSpec = tween(180),
                                label = "shutter_inner_radius",
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(76.dp)
                                    .krillionMagneticPress(maxPullDp = 4.dp)
                                    .border(3.dp, outerBorderColor, CircleShape)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (!isVideoMode) {
                                            executePhotoCapture()
                                        } else {
                                            val tv = textureViewRef ?: return@clickable
                                            if (isRecording) {
                                                scope.launch {
                                                    controller.stopVideoRecording(
                                                        outputUriOverride = if (isExternalCaptureRequest) externalCaptureOutputUri else null,
                                                        onDoneWithUri = { ok, uri ->
                                                            if (isExternalCaptureRequest && onExternalCaptureCompleted != null) {
                                                                onExternalCaptureCompleted(ok, uri)
                                                            }
                                                        },
                                                    ) { ok ->
                                                        onRecordingChange(false)
                                                        if (!isExternalCaptureRequest) {
                                                            showMessage(appResources.getString(if (ok) R.string.msg_video_saved else R.string.msg_video_failed))
                                                        }
                                                    }
                                                }
                                            } else {
                                                controller.startVideoRecording(tv, s.recordAudioInVideo, s.videoProfile) { started ->
                                                    onRecordingChange(started)
                                                }
                                            }
                                        }
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(innerSize)
                                        .background(innerColor, RoundedCornerShape(innerRadius)),
                                ) {
                                    if (!isVideoMode && s.photoMode == CameraPhotoMode.BURST) {
                                        Icon(
                                            imageVector = Icons.Outlined.BurstMode,
                                            contentDescription = appString(R.string.cd_capture_photo),
                                            tint = Color.Black.copy(alpha = 0.72f),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else if (!isVideoMode && s.timerSeconds > 0) {
                                        Text(
                                            text = "${s.timerSeconds}s",
                                            color = Color.Black.copy(alpha = 0.75f),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            // Botão de alternância de lente frontal / traseira
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (isRecording) 0.06f else 0.14f))
                                    .clickable(enabled = !isRecording) {
                                        onUpdateSettings { it.copy(lensFacingBack = !it.lensFacingBack) }
                                    },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Cameraswitch,
                                    contentDescription = appString(R.string.cd_switch_camera),
                                    tint = Color.White.copy(alpha = if (isRecording) 0.35f else 0.95f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Snackbar posicionado acima da barra de captura
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 148.dp, start = 16.dp, end = 16.dp),
            )
        }
    }

    // Diálogo de presets (lista direta sem botão de filtro interno)
    if (showPresetsDialog) {
        AlertDialog(
            onDismissRequest = { showPresetsDialog = false },
            title = { Text(appString(R.string.presets_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    database.presets.forEach { preset ->
                        val isSelected = preset.id == selectedPresetId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPreset(preset.id)
                                    showPresetsDialog = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bookmarks,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (preset.rule.isNotBlank()) {
                                        Text(
                                            text = preset.rule,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            onResetPresets()
                            showMessage(appResources.getString(R.string.msg_presets_reset))
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(appString(R.string.presets_reset_short))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresetsDialog = false }) {
                    Text(appString(R.string.btn_close))
                }
            },
        )
    }

    // Diálogo do Escudo de Metadados EXIF
    if (showExifPolicyDialog) {
        val policy = s.exifPolicy
        fun updatePolicy(next: CameraExifPolicy) {
            onUpdateSettings { it.copy(exifPolicy = next, stripExif = !next.anyEnabled()) }
        }
        AlertDialog(
            onDismissRequest = { showExifPolicyDialog = false },
            icon = {
                Icon(
                    imageVector = if (!policy.anyEnabled()) Icons.Outlined.VerifiedUser else Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(appString(R.string.exif_policy_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = appString(R.string.exif_policy_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    val rows = listOf(
                        Triple(R.string.exif_policy_datetime, policy.keepDateTime) { v: Boolean -> updatePolicy(policy.copy(keepDateTime = v)) },
                        Triple(R.string.exif_policy_device, policy.keepDeviceModel) { v: Boolean -> updatePolicy(policy.copy(keepDeviceModel = v)) },
                        Triple(R.string.exif_policy_exposure, policy.keepExposureInfo) { v: Boolean -> updatePolicy(policy.copy(keepExposureInfo = v)) },
                        Triple(R.string.exif_policy_gps, policy.keepGpsLocation) { v: Boolean -> updatePolicy(policy.copy(keepGpsLocation = v)) },
                        Triple(R.string.exif_policy_software, policy.keepSoftwareTag) { v: Boolean -> updatePolicy(policy.copy(keepSoftwareTag = v)) },
                    )
                    rows.forEach { (labelRes, checked, onChange) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onChange(!checked) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = onChange,
                            )
                            Text(
                                text = appString(labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { updatePolicy(CameraExifPolicy()) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(appString(R.string.exif_strip_all))
                        }
                        OutlinedButton(
                            onClick = {
                                updatePolicy(
                                    CameraExifPolicy(
                                        keepDateTime = true,
                                        keepDeviceModel = true,
                                        keepExposureInfo = true,
                                        keepGpsLocation = true,
                                        keepSoftwareTag = true,
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(appString(R.string.exif_keep_all))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showExifPolicyDialog = false }) {
                    Text(appString(R.string.btn_close))
                }
            },
        )
    }

    // Diálogo de temporizador personalizado
    if (showCustomTimerDialog) {
        var timerInput by remember { mutableStateOf(s.timerSeconds.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomTimerDialog = false },
            title = { Text(appString(R.string.timer_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = timerInput,
                    onValueChange = { timerInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text(appString(R.string.timer_dialog_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = (timerInput.toIntOrNull() ?: s.timerSeconds).coerceIn(0, 60)
                        onUpdateSettings { it.copy(timerSeconds = parsed) }
                        showCustomTimerDialog = false
                    },
                ) {
                    Text(appString(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimerDialog = false }) {
                    Text(appString(R.string.btn_cancel))
                }
            },
        )
    }

    // Diálogo de disparo em série personalizado
    if (showCustomBurstDialog) {
        var burstInput by remember { mutableStateOf(s.burstCount.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomBurstDialog = false },
            title = { Text(appString(R.string.burst_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = burstInput,
                    onValueChange = { burstInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text(appString(R.string.burst_dialog_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = (burstInput.toIntOrNull() ?: s.burstCount).coerceIn(1, 10)
                        onUpdateSettings { it.copy(burstCount = parsed) }
                        showCustomBurstDialog = false
                    },
                ) {
                    Text(appString(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomBurstDialog = false }) {
                    Text(appString(R.string.btn_cancel))
                }
            },
        )
    }
}

private fun formatElapsedSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun gridIcon(mode: CameraGridMode): ImageVector = when (mode) {
    CameraGridMode.OFF -> Icons.Outlined.GridOff
    CameraGridMode.THIRDS -> Icons.Outlined.Grid3x3
    CameraGridMode.GOLDEN -> Icons.Outlined.GridGoldenratio
    CameraGridMode.CROSSHAIR -> Icons.Outlined.CenterFocusWeak
    CameraGridMode.SQUARE -> Icons.Outlined.CropSquare
}

@Composable
private fun gridShortLabel(mode: CameraGridMode): String = when (mode) {
    CameraGridMode.OFF -> appString(R.string.grid_off_short)
    CameraGridMode.THIRDS -> appString(R.string.grid_thirds_short)
    CameraGridMode.GOLDEN -> appString(R.string.grid_golden_short)
    CameraGridMode.CROSSHAIR -> appString(R.string.grid_crosshair_short)
    CameraGridMode.SQUARE -> appString(R.string.grid_square_short)
}

@Composable
private fun gridFullLabel(mode: CameraGridMode): String = when (mode) {
    CameraGridMode.OFF -> appString(R.string.grid_off)
    CameraGridMode.THIRDS -> appString(R.string.grid_thirds)
    CameraGridMode.GOLDEN -> appString(R.string.grid_golden)
    CameraGridMode.CROSSHAIR -> appString(R.string.grid_crosshair)
    CameraGridMode.SQUARE -> appString(R.string.grid_square)
}

private fun photoModeIcon(mode: CameraPhotoMode): ImageVector = when (mode) {
    CameraPhotoMode.UNPROCESSED -> Icons.Outlined.RawOn
    CameraPhotoMode.AUTO -> Icons.Outlined.AutoAwesome
    CameraPhotoMode.PRO -> Icons.Outlined.Tune
    CameraPhotoMode.NIGHT -> Icons.Outlined.NightsStay
    CameraPhotoMode.HDR -> Icons.Outlined.HdrStrong
    CameraPhotoMode.PORTRAIT -> Icons.Outlined.FaceRetouchingNatural
    CameraPhotoMode.BURST -> Icons.Outlined.BurstMode
}

@Composable
private fun photoModeLabel(mode: CameraPhotoMode): String = when (mode) {
    CameraPhotoMode.UNPROCESSED -> appString(R.string.photo_mode_unprocessed)
    CameraPhotoMode.AUTO -> appString(R.string.photo_mode_auto)
    CameraPhotoMode.PRO -> appString(R.string.photo_mode_pro)
    CameraPhotoMode.NIGHT -> appString(R.string.photo_mode_night)
    CameraPhotoMode.HDR -> appString(R.string.photo_mode_hdr)
    CameraPhotoMode.PORTRAIT -> appString(R.string.photo_mode_portrait)
    CameraPhotoMode.BURST -> appString(R.string.photo_mode_burst)
}

@Composable
private fun photoModeSubtitle(mode: CameraPhotoMode): String = when (mode) {
    CameraPhotoMode.UNPROCESSED -> appString(R.string.photo_mode_unprocessed_sub)
    CameraPhotoMode.AUTO -> appString(R.string.photo_mode_auto_sub)
    CameraPhotoMode.PRO -> appString(R.string.photo_mode_pro_sub)
    CameraPhotoMode.NIGHT -> appString(R.string.photo_mode_night_sub)
    CameraPhotoMode.HDR -> appString(R.string.photo_mode_hdr_sub)
    CameraPhotoMode.PORTRAIT -> appString(R.string.photo_mode_portrait_sub)
    CameraPhotoMode.BURST -> appString(R.string.photo_mode_burst_sub)
}
