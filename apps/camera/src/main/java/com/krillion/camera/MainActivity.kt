package com.krillion.camera

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.camera.data.Camera2Controller
import com.krillion.camera.data.CameraRepository
import com.krillion.camera.model.CameraCaptureMode
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState

/**
 * Activity principal do Krillion Camera com visor Camera2 em tela cheia, modos Foto/Vídeo distintos,
 * zoom real, grade alternável, nível de horizonte e limpeza EXIF/GPS.
 */
class MainActivity : KrillionActivity() {
    private lateinit var cameraController: Camera2Controller
    private var externalCaptureMode by mutableStateOf<CameraCaptureMode?>(null)
    private var externalOutputUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        extractCaptureIntent(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractCaptureIntent(intent)
    }

    private fun extractCaptureIntent(intent: Intent?) {
        val widgetMode = intent?.getStringExtra(com.krillion.camera.widget.CameraWidgetProvider.EXTRA_CAMERA_MODE)
        if (widgetMode == "VIDEO") {
            externalCaptureMode = CameraCaptureMode.VIDEO
        } else if (widgetMode == "PHOTO" || widgetMode == "PRO") {
            externalCaptureMode = CameraCaptureMode.PHOTO
        }
        val action = intent?.action ?: return
        when (action) {
            MediaStore.ACTION_IMAGE_CAPTURE,
            MediaStore.ACTION_IMAGE_CAPTURE_SECURE,
            -> {
                externalCaptureMode = CameraCaptureMode.PHOTO
                externalOutputUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT)
                }
            }
            MediaStore.ACTION_VIDEO_CAPTURE -> {
                externalCaptureMode = CameraCaptureMode.VIDEO
                externalOutputUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::cameraController.isInitialized) {
            cameraController.closeCamera()
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { CameraRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()
        val controller = remember { Camera2Controller(applicationContext).also { cameraController = it } }

        var selectedPresetId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var isRecording by remember { mutableStateOf(false) }
        var countdownSec by remember { mutableIntStateOf(0) }
        var hasCameraPerm by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
            )
        }

        LaunchedEffect(db.settings) {
            controller.updateSettings(db.settings)
        }

        LaunchedEffect(externalCaptureMode) {
            val forcedMode = externalCaptureMode ?: return@LaunchedEffect
            repository.updateSettings { it.copy(mode = forcedMode) }
        }

        hostContent {
            CameraApp(
                appState = appState,
                database = db,
                controller = controller,
                hasCameraPerm = hasCameraPerm,
                onCameraPermResult = { hasCameraPerm = it },
                selectedPresetId = selectedPresetId,
                onSelectPreset = { id ->
                    selectedPresetId = id
                    val preset = db.presets.firstOrNull { it.id == id }
                    if (preset != null) {
                        repository.updateSettings { CameraPresetEngine.applyPreset(it, preset) }
                    }
                },
                onCreatePreset = repository::addPreset,
                onUpdatePreset = repository::updatePreset,
                onDeletePreset = { id ->
                    if (selectedPresetId == id) selectedPresetId = null
                    repository.deletePreset(id)
                },
                onMovePreset = repository::movePreset,
                onResetPresets = {
                    selectedPresetId = null
                    repository.resetPresets()
                },
                onUpdateSettings = repository::updateSettings,
                isRecording = isRecording,
                onRecordingChange = { isRecording = it },
                countdownSec = countdownSec,
                onCountdownChange = { countdownSec = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                externalCaptureOutputUri = if (externalCaptureMode != null) externalOutputUri else null,
                isExternalCaptureRequest = externalCaptureMode != null,
                onExternalCaptureCompleted = { ok, uri ->
                    if (ok) {
                        val result = Intent().apply {
                            if (uri != null) {
                                data = uri
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        }
                        setResult(Activity.RESULT_OK, result)
                    } else {
                        setResult(Activity.RESULT_CANCELED)
                    }
                    finish()
                },
            )
        }
    }
}
