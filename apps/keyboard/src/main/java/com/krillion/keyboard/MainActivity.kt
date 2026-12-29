package com.krillion.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.keyboard.data.KeyboardRepository
import com.krillion.keyboard.ui.KeyboardApp
import com.krillion.keyboard.ui.KeyboardTab

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = KeyboardRepository.getInstance(applicationContext)
        val database by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(KeyboardTab.SETUP) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        hostContent {
            KeyboardApp(
                appState = appState,
                repository = repository,
                database = database,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
            )
        }
    }
}
