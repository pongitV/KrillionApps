package com.krillion.cleaner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState

/**
 * Activity principal do Krillion Cleaner (limpeza local inspirada no SD Maid SE).
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewPrefsRepo = remember { KrillionViewPrefsRepository(applicationContext, "cleaner") }
        hostContent {
            CleanerApp(
                appState = appState,
                viewPrefsRepo = viewPrefsRepo,
                requestedFolder = intent.getStringExtra("storageFolder"),
            )
        }
    }
}
