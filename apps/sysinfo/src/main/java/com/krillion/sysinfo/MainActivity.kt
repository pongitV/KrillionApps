package com.krillion.sysinfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.sysinfo.data.SysInfoCollector
import com.krillion.sysinfo.data.SysInfoPrefsRepository
import com.krillion.sysinfo.data.SysInfoTelemetryHistory
import com.krillion.sysinfo.data.SystemReport
import com.krillion.sysinfo.data.TelemetrySample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Activity principal do Krillion System Info coletando métricas offline do aparelho.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val prefsRepository = remember { SysInfoPrefsRepository(applicationContext) }
        val sensorFilters by prefsRepository.filters.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(if (intent.getBooleanExtra("hardware", false)) SysInfoTab.HARDWARE else SysInfoTab.OVERVIEW) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var sensorQuery by rememberSaveable { mutableStateOf("") }
        var selectedSensorFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var showDisplayTest by rememberSaveable { mutableStateOf(false) }
        var liveRefresh by rememberSaveable { mutableStateOf(true) }
        var isForeground by remember { mutableStateOf(true) }
        var report by remember { mutableStateOf<SystemReport?>(null) }
        var telemetryHistory by remember { mutableStateOf<List<TelemetrySample>>(emptyList()) }
        var refreshNonce by remember { mutableStateOf(0) }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                isForeground = when (event) {
                    Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> true
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                    else -> isForeground
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        LaunchedEffect(refreshNonce) {
            val next = withContext(Dispatchers.IO) {
                SysInfoCollector.collect(applicationContext)
            }
            report = next
            telemetryHistory = SysInfoTelemetryHistory.append(telemetryHistory, next)
        }

        // Amostragem contínua em tempo real (1s) enquanto o aplicativo está aberto em primeiro plano
        LaunchedEffect(liveRefresh, isForeground) {
            if (!liveRefresh || !isForeground) return@LaunchedEffect
            while (liveRefresh && isForeground) {
                delay(1000L)
                val previous = report
                val next = withContext(Dispatchers.IO) {
                    SysInfoCollector.collect(applicationContext, previous)
                }
                report = next
                telemetryHistory = SysInfoTelemetryHistory.append(telemetryHistory, next)
            }
        }

        hostContent {
            SysInfoApp(
                appState = appState,
                report = report,
                telemetryHistory = telemetryHistory,
                sensorFilters = sensorFilters,
                selectedSensorFilterId = selectedSensorFilterId,
                onSelectSensorFilter = { selectedSensorFilterId = it },
                onCreateSensorFilter = prefsRepository::addFilter,
                onUpdateSensorFilter = prefsRepository::updateFilter,
                onDeleteSensorFilter = { id ->
                    if (selectedSensorFilterId == id) selectedSensorFilterId = null
                    prefsRepository.deleteFilter(id)
                },
                onMoveSensorFilter = prefsRepository::moveFilter,
                onResetSensorFilters = {
                    selectedSensorFilterId = null
                    prefsRepository.resetDefaults()
                },
                showDisplayTest = showDisplayTest,
                onShowDisplayTest = { showDisplayTest = it },
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                sensorQuery = sensorQuery,
                onSensorQueryChange = { sensorQuery = it },
                liveRefresh = liveRefresh,
                onToggleLiveRefresh = { liveRefresh = !liveRefresh },
                onRefresh = { refreshNonce++ },
            )
        }
    }
}
