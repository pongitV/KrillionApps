package com.krillion.sysinfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.sysinfo.data.SysInfoCollector
import com.krillion.sysinfo.data.SystemReport
import kotlinx.coroutines.Dispatchers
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
        var selectedTab by rememberSaveable { mutableStateOf(SysInfoTab.OVERVIEW) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var sensorQuery by rememberSaveable { mutableStateOf("") }
        var report by remember { mutableStateOf<SystemReport?>(null) }
        var refreshNonce by remember { mutableStateOf(0) }

        LaunchedEffect(refreshNonce) {
            report = withContext(Dispatchers.IO) {
                SysInfoCollector.collect(applicationContext)
            }
        }

        hostContent {
            SysInfoApp(
                appState = appState,
                report = report,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                sensorQuery = sensorQuery,
                onSensorQueryChange = { sensorQuery = it },
                onRefresh = { refreshNonce++ },
            )
        }
    }
}
