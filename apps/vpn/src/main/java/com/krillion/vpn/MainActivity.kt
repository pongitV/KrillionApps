package com.krillion.vpn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewModel: VpnViewModel = viewModel()
        val database by viewModel.database.collectAsStateWithLifecycle()
        val runtimeStats by viewModel.runtimeStats.collectAsStateWithLifecycle()
        val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(if (intent.getBooleanExtra("firewall", false)) VpnTab.FIREWALL else VpnTab.CONNECT) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        hostContent {
            VpnApp(
                appState = appState,
                viewModel = viewModel,
                database = database,
                runtimeStats = runtimeStats,
                installedApps = installedApps,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
            )
        }
    }
}
