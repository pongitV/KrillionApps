package com.krillion.sysinfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
        val sensorFilters by prefsRepository.filters.collectAsState()

        var selectedTab by rememberSaveable { mutableStateOf(SysInfoTab.OVERVIEW) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var sensorQuery by rememberSaveable { mutableStateOf("") }
        var selectedSensorFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var showDisplayTest by rememberSaveable { mutableStateOf(false) }
        var liveRefresh by rememberSaveable { mutableStateOf(false) }
        var report by remember { mutableStateOf<SystemReport?>(null) }
        var telemetryHistory by remember { mutableStateOf<List<TelemetrySample>>(emptyList()) }
        var refreshNonce by remember { mutableStateOf(0) }

        LaunchedEffect(refreshNonce) {
            val next = withContext(Dispatchers.IO) {
                SysInfoCollector.collect(applicationContext)
            }
            report = next
            telemetryHistory = SysInfoTelemetryHistory.append(telemetryHistory, next)
        }

        LaunchedEffect(liveRefresh) {
            if (!liveRefresh) return@LaunchedEffect
            while (liveRefresh) {
                delay(2000L)
                val next = withContext(Dispatchers.IO) {
                    SysInfoCollector.collect(applicationContext)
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
