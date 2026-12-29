package com.krillion.recorder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.recorder.data.RecorderRepository
import com.krillion.recorder.service.RecorderService
import com.krillion.recorder.ui.RecorderApp
import com.krillion.recorder.ui.RecorderTab

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = RecorderRepository.getInstance(applicationContext)
        val database by repository.database.collectAsStateWithLifecycle()
        val liveState by RecorderService.liveState.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(RecorderTab.RECORD) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        hostContent {
            RecorderApp(
                appState = appState,
                repository = repository,
                database = database,
                liveState = liveState,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
            )
        }
    }
}
