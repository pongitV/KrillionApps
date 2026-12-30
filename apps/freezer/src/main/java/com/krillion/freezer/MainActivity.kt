package com.krillion.freezer

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.freezer.data.FreezerController
import com.krillion.freezer.data.FreezerRepository
import com.krillion.freezer.data.FreezerShortcutHelper
import com.krillion.freezer.model.FreezerAppEntry
import com.krillion.freezer.widget.FreezerWidgetProvider
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion App Freezer com grupos editáveis, whitelist e modos Disable/Suspend/Hide.
 */
class MainActivity : KrillionActivity() {
    private var pendingShortcutPkg by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(FreezerShortcutHelper.EXTRA_LAUNCH_PACKAGE)?.takeIf { it.isNotBlank() }?.let {
            pendingShortcutPkg = it
            intent.removeExtra(FreezerShortcutHelper.EXTRA_LAUNCH_PACKAGE)
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { FreezerRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        var selectedTab by rememberSaveable { mutableStateOf(FreezerTab.UNFROZEN) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var selectedAppPkg by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var apps by remember { mutableStateOf<List<FreezerAppEntry>?>(null) }
        var refreshNonce by remember { mutableIntStateOf(0) }
        val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
        val rootAvailable = remember { FreezerController.isRootAvailable() }
        LaunchedEffect(Unit) {
            KrillionShizukuBridge.init(applicationContext)
            intent?.getStringExtra(FreezerShortcutHelper.EXTRA_LAUNCH_PACKAGE)?.takeIf { it.isNotBlank() }?.let {
                pendingShortcutPkg = it
                intent?.removeExtra(FreezerShortcutHelper.EXTRA_LAUNCH_PACKAGE)
            }
        }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            KrillionShizukuBridge.refresh(applicationContext)
        }
        val privilegedAvailable = shizukuState.isReady || rootAvailable

        LaunchedEffect(refreshNonce) {
            apps = FreezerController.scanPackages(applicationContext)
            FreezerWidgetProvider.requestUpdate(applicationContext)
        }

        LaunchedEffect(pendingShortcutPkg, privilegedAvailable) {
            val shortcutPkg = pendingShortcutPkg ?: return@LaunchedEffect
            if (privilegedAvailable) {
                FreezerController.executeSingle(applicationContext, shortcutPkg, db.freezeMode, freeze = false)
            }
            pendingShortcutPkg = null
            FreezerController.launchApp(applicationContext, shortcutPkg)
        }

        hostContent {
            FreezerApp(
                appState = appState,
                database = db,
                apps = apps,
                rootAvailable = privilegedAvailable,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                selectedAppPkg = selectedAppPkg,
                onSelectAppPkg = { selectedAppPkg = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                onRefresh = { refreshNonce++ },
                onCreateGroup = repository::addGroup,
                onUpdateGroup = repository::updateGroup,
                onDeleteGroup = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    repository.deleteGroup(id)
                },
                onMoveGroup = repository::moveGroup,
                onResetGroups = {
                    selectedFilterId = null
                    repository.resetGroups()
                },
                onToggleAppInGroup = repository::toggleAppInGroup,
                onToggleWhitelist = repository::toggleWhitelist,
                onSetFreezeMode = repository::setFreezeMode,
                onUpdatePolicy = repository::updatePolicy,
                onExportJson = repository::exportJson,
                onImportJson = repository::importJson,
                onExecuteRootScript = { script, onDone ->
                    scope.launch {
                        val res = FreezerController.executeBatch(applicationContext, script)
                        if (res.isSuccess) {
                            refreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onExecuteRootSingle = { pkg, freeze, onDone ->
                    scope.launch {
                        val res = FreezerController.executeSingle(applicationContext, pkg, db.freezeMode, freeze)
                        if (res.isSuccess) {
                            refreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
            )
        }
    }
}
