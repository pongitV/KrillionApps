package com.krillion.camera

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.provider.Settings
import android.view.TextureView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.krillion.camera.data.Camera2Controller
import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraDatabase
import com.krillion.camera.model.CameraFlashMode
import com.krillion.camera.model.CameraGridMode
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.CameraWbMode
import com.krillion.camera.model.HistogramAnalyzer
import com.krillion.camera.model.VideoProfilePreset
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Interface principal do Krillion Camera com visor ao vivo, histograma, nível de horizonte, presets editáveis e remoção de EXIF.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    showProDrawer: Boolean,
    onShowProDrawer: (Boolean) -> Unit,
    isRecording: Boolean,
    onRecordingChange: (Boolean) -> Unit,
    countdownSec: Int,
    onCountdownChange: (Int) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var histogramBins by remember { mutableStateOf<List<Float>>(emptyList()) }
    var highlightClipPct by remember { mutableFloatStateOf(0f) }
    var rollDegrees by remember { mutableFloatStateOf(0f) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> onCameraPermResult(granted) }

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

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdateSettings { it.copy(recordAudioInVideo = granted) }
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

    LaunchedEffect(hasCameraPerm, database.settings.showHistogram, showSettingsScreen) {
        while (hasCameraPerm && database.settings.showHistogram && !showSettingsScreen) {
            delay(350L)
            val tv = textureViewRef ?: continue
            val luma = controller.samplePreviewLuma(tv)
            if (luma.isNotEmpty()) {
                val stats = HistogramAnalyzer.computeFromLumaBytes(luma, step = 4)
                histogramBins = stats.bins
                highlightClipPct = stats.highlightClipPercent
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { controller.closeCamera() }
    }

    fun executePhotoCapture() {
        scope.launch {
            val timer = database.settings.timerSeconds
            if (timer > 0) {
                for (rem in timer downTo 1) {
                    onCountdownChange(rem)
                    delay(1000L)
                }
                onCountdownChange(0)
            }
            val count = database.settings.burstCount
            repeat(count) { idx ->
                controller.capturePhoto(stripExif = database.settings.stripExif) { ok ->
                    if (idx == count - 1) {
                        showMessage(appResources.getString(if (ok) R.string.msg_photo_saved else R.string.msg_photo_failed))
                    }
                }
                if (idx + 1 < count) delay(280L)
            }
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(R.string.app_name),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    val s = database.settings
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (s.stripExif) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable { onUpdateSettings { it.copy(stripExif = !it.stripExif) } },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.PrivacyTip, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                appString(if (s.stripExif) R.string.exif_stripped_on else R.string.exif_stripped_off),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val order = CameraFlashMode.entries
                            onUpdateSettings { st ->
                                st.copy(flashMode = order[(order.indexOf(st.flashMode) + 1) % order.size])
                            }
                        },
                    ) {
                        val icon = when (s.flashMode) {
                            CameraFlashMode.OFF -> Icons.Outlined.FlashOff
                            CameraFlashMode.AUTO -> Icons.Outlined.FlashAuto
                            CameraFlashMode.ON -> Icons.Outlined.FlashOn
                            CameraFlashMode.TORCH -> Icons.Outlined.Highlight
                        }
                        Icon(icon, contentDescription = null)
                    }
                    IconButton(onClick = { onShowProDrawer(!showProDrawer) }) {
                        Icon(Icons.Outlined.Tune, contentDescription = appString(R.string.pro_controls))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                defaultAppConfig = com.krillion.core.designsystem.components.KrillionDefaultAppConfig(
                    title = "Default Camera",
                    subtitle = "Choose Krillion Camera as your camera app in system settings",
                ),
            )
        } else if (!hasCameraPerm) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.CameraAlt,
                        title = appString(R.string.perm_camera_title),
                        subtitle = appString(R.string.perm_camera_sub),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = { camPermLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text(appString(R.string.btn_grant_camera))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedButton(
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
                    ) {
                        Text(appString(R.string.btn_open_settings))
                    }
                }
            }
        } else {
            val s = database.settings
            val primaryColor = MaterialTheme.colorScheme.primary
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                KrillionEditableFilterBar(
                    filters = database.presets,
                    selectedFilterId = selectedPresetId,
                    onSelectFilter = onSelectPreset,
                    onCreateFilter = onCreatePreset,
                    onUpdateFilter = onUpdatePreset,
                    onDeleteFilter = onDeletePreset,
                    onMoveFilter = onMovePreset,
                    onResetDefaults = onResetPresets,
                    showRuleField = true,
                    ruleHint = appString(R.string.camera_preset_hint),
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                textureViewRef = this
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                        controller.openCamera(this@apply)
                                    }
                                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
                                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                        controller.closeCamera()
                                        return true
                                    }
                                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                                }
                            }
                        },
                    )

                    // Sobreposição: grades de enquadramento, nível de horizonte e histograma ao vivo
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val gridColor = Color.White.copy(alpha = 0.42f)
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
                                drawRect(Color.Black.copy(alpha = 0.45f), Offset.Zero, androidx.compose.ui.geometry.Size(w, top))
                                drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, top + side), androidx.compose.ui.geometry.Size(w, h - (top + side)))
                            }
                            CameraGridMode.OFF -> Unit
                        }

                        if (s.showLevel) {
                            val leveled = abs(rollDegrees) <= 1.5f
                            val levelColor = if (leveled) primaryColor else Color.White.copy(alpha = 0.78f)
                            rotate(degrees = -rollDegrees.coerceIn(-45f, 45f), pivot = center) {
                                drawLine(levelColor, Offset(center.x - 44.dp.toPx(), center.y), Offset(center.x + 44.dp.toPx(), center.y), 2.5.dp.toPx())
                            }
                        }
                    }

                    if (s.showHistogram && histogramBins.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Canvas(modifier = Modifier.size(width = 112.dp, height = 44.dp).padding(6.dp)) {
                                    val bw = size.width / histogramBins.size.toFloat()
                                    histogramBins.forEachIndexed { idx, v ->
                                        val barH = size.height * v.coerceIn(0f, 1f)
                                        drawRect(
                                            color = if (highlightClipPct > 5f && idx >= histogramBins.size - 2) Color(0xFFFF5252) else primaryColor.copy(alpha = 0.9f),
                                            topLeft = Offset(idx * bw, size.height - barH),
                                            size = androidx.compose.ui.geometry.Size((bw * 0.8f).coerceAtLeast(1f), barH),
                                        )
                                    }
                                }
                                if (highlightClipPct > 5f) {
                                    Text(
                                        text = appResources.getString(R.string.histogram_clip_warn, highlightClipPct.toInt()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFF8A80),
                                        modifier = Modifier.padding(end = 6.dp, bottom = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (countdownSec > 0) {
                        Text(
                            text = countdownSec.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }

                if (showProDrawer) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    itemLabel = { isoVal -> isoVal?.let { "ISO $it" } ?: "ISO Auto" },
                                    onSelect = { isoVal -> onUpdateSettings { it.copy(manualIso = isoVal) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = CameraGridMode.entries,
                                    selectedItem = s.gridMode,
                                    itemLabel = { gm -> gm.name },
                                    onSelect = { gm -> onUpdateSettings { it.copy(gridMode = gm) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = CameraWbMode.entries,
                                    selectedItem = s.wbMode,
                                    itemLabel = { wb -> wb.name.take(5) },
                                    onSelect = { wb -> onUpdateSettings { it.copy(wbMode = wb) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val zoomOptions = listOf(1f, 2f, 4f)
                                val selectedZoom = zoomOptions.minByOrNull { abs(it - s.zoomRatio) } ?: 1f
                                KrillionDropdownSelector(
                                    items = listOf(0, 3, 5, 10),
                                    selectedItem = s.timerSeconds,
                                    itemLabel = { t -> "${t}s" },
                                    onSelect = { t -> onUpdateSettings { it.copy(timerSeconds = t) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = listOf(1, 3),
                                    selectedItem = s.burstCount,
                                    itemLabel = { b -> "${b}x" },
                                    onSelect = { b -> onUpdateSettings { it.copy(burstCount = b) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = zoomOptions,
                                    selectedItem = selectedZoom,
                                    itemLabel = { z -> "${z.toInt()}x" },
                                    onSelect = { z -> onUpdateSettings { it.copy(zoomRatio = z) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KrillionDropdownSelector(
                                    items = listOf<Int?>(null, 1, 4, 16, 33, 100, 250),
                                    selectedItem = s.manualShutterMs,
                                    itemLabel = { ms -> ms?.let { "${it}ms" } ?: "SS Auto" },
                                    onSelect = { ms -> onUpdateSettings { it.copy(manualShutterMs = ms) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = listOf<Int?>(null, 0, 25, 50, 75, 100),
                                    selectedItem = s.manualFocusPercent,
                                    itemLabel = { pct -> pct?.let { "MF $it%" } ?: "AF Auto" },
                                    onSelect = { pct -> onUpdateSettings { it.copy(manualFocusPercent = pct) } },
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionDropdownSelector(
                                    items = VideoProfilePreset.entries,
                                    selectedItem = s.videoProfile,
                                    itemLabel = { vp -> vp.label },
                                    onSelect = { vp -> onUpdateSettings { it.copy(videoProfile = vp) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(appString(R.string.toggle_histogram), style = MaterialTheme.typography.bodySmall)
                                Switch(checked = s.showHistogram, onCheckedChange = { v -> onUpdateSettings { it.copy(showHistogram = v) } })
                                Text(appString(R.string.toggle_level), style = MaterialTheme.typography.bodySmall)
                                Switch(checked = s.showLevel, onCheckedChange = { v -> onUpdateSettings { it.copy(showLevel = v) } })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(appString(R.string.toggle_mic), style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = s.recordAudioInVideo,
                                    onCheckedChange = { wantMic ->
                                        if (wantMic && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onUpdateSettings { it.copy(recordAudioInVideo = wantMic) }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                // Barra inferior de disparo
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = s.mode == CameraCaptureMode.PHOTO,
                                enabled = !isRecording,
                                onClick = { onUpdateSettings { it.copy(mode = CameraCaptureMode.PHOTO) } },
                                label = { Text(appString(R.string.mode_photo)) },
                            )
                            FilterChip(
                                selected = s.mode == CameraCaptureMode.VIDEO,
                                enabled = !isRecording,
                                onClick = { onUpdateSettings { it.copy(mode = CameraCaptureMode.VIDEO) } },
                                label = { Text(appString(R.string.mode_video)) },
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(modifier = Modifier.size(48.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                border = androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.size(64.dp).clickable {
                                    if (s.mode == CameraCaptureMode.PHOTO) {
                                        executePhotoCapture()
                                    } else {
                                        val tv = textureViewRef ?: return@clickable
                                        if (isRecording) {
                                            scope.launch {
                                                controller.stopVideoRecording { ok ->
                                                    onRecordingChange(false)
                                                    showMessage(appResources.getString(if (ok) R.string.msg_video_saved else R.string.msg_video_failed))
                                                }
                                            }
                                        } else {
                                            controller.startVideoRecording(tv, s.recordAudioInVideo, s.videoProfile) { started ->
                                                onRecordingChange(started)
                                            }
                                        }
                                    }
                                },
                            ) {}
                            IconButton(
                                enabled = !isRecording,
                                onClick = { onUpdateSettings { it.copy(lensFacingBack = !it.lensFacingBack) } },
                            ) {
                                Icon(Icons.Outlined.Cameraswitch, contentDescription = null, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
