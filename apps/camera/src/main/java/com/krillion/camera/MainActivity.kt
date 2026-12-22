package com.krillion.camera

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.camera.data.Camera2Controller
import com.krillion.camera.data.CameraRepository
import com.krillion.camera.model.CameraPresetEngine
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState

/**
 * Activity principal do Krillion Camera com visor Camera2, histograma ao vivo, nível e limpeza EXIF/GPS.
 */
class MainActivity : KrillionActivity() {
    private lateinit var cameraController: Camera2Controller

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
        val db by repository.database.collectAsState()
        val controller = remember { Camera2Controller(applicationContext).also { cameraController = it } }

        var selectedPresetId by rememberSaveable { mutableStateOf<String?>(null) }
        var showProDrawer by rememberSaveable { mutableStateOf(false) }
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
                showProDrawer = showProDrawer,
                onShowProDrawer = { showProDrawer = it },
                isRecording = isRecording,
                onRecordingChange = { isRecording = it },
                countdownSec = countdownSec,
                onCountdownChange = { countdownSec = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
            )
        }
    }
}
