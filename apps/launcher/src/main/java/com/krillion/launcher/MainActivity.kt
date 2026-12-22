package com.krillion.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.LauncherAppItem

/**
 * Activity principal do Krillion Launcher combinando personalização Nova Launcher e ergonomia Smart Launcher 5.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { LauncherRepository(applicationContext) }
        val database by repository.database.collectAsState()
        var installedApps by remember { mutableStateOf<List<LauncherAppItem>>(emptyList()) }
        var refreshNonce by remember { mutableIntStateOf(0) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var showDrawer by rememberSaveable { mutableStateOf(false) }

        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    refreshNonce++
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                applicationContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            onDispose { runCatching { applicationContext.unregisterReceiver(receiver) } }
        }

        LaunchedEffect(refreshNonce) {
            val loaded = InstalledLauncherAppsLoader.loadLaunchableApps(applicationContext)
            installedApps = loaded
            repository.seedInitialHomeIfEmpty(loaded.map { it.packageName })
        }

        hostContent {
            LauncherApp(
                appState = appState,
                database = database,
                apps = installedApps,
                repository = repository,
                showDrawer = showDrawer,
                onShowDrawer = { showDrawer = it },
                showSettingsScreen = showSettings,
                onShowSettingsScreen = { showSettings = it },
                onRefresh = { refreshNonce++ },
            )
        }
    }
}
