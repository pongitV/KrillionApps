package com.krillion.maps

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.maps.data.MapsRepository
import com.krillion.maps.ui.MapsApp
import com.krillion.maps.ui.MapsTab

class MainActivity : KrillionActivity() {
    private var incomingGeoUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == Intent.ACTION_VIEW) {
            incomingGeoUri = intent.dataString
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) {
            incomingGeoUri = intent.dataString
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = MapsRepository.getInstance(applicationContext)
        val database by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(MapsTab.MAP) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        hostContent {
            MapsApp(
                appState = appState,
                repository = repository,
                database = database,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                incomingGeoUri = incomingGeoUri,
                onConsumeIncomingGeoUri = { incomingGeoUri = null },
            )
        }
    }
}
