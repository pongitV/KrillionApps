package com.krillion.appmanager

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
import com.krillion.appmanager.data.AppManagerPrefsRepository
import com.krillion.appmanager.data.PackageInspector
import com.krillion.appmanager.model.AppOpEntry
import com.krillion.appmanager.model.AppOpsShizukuEngine
import com.krillion.appmanager.model.BackgroundControlEngine
import com.krillion.appmanager.model.BackgroundRunMode
import com.krillion.appmanager.model.BackgroundSnapshot
import com.krillion.appmanager.model.ManagedAppEntry
import com.krillion.appmanager.model.PackageSortMode
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion App Manager com inspeção de pacotes, scanner de rastreadores e debloat estilo Canta.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val prefsRepository = remember { AppManagerPrefsRepository(applicationContext) }
        val filters by prefsRepository.filters.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        var selectedTab by rememberSaveable { mutableStateOf(AppManagerTab.PACKAGES) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var sortMode by rememberSaveable { mutableStateOf(PackageSortMode.NAME) }
        var selectedPackages by rememberSaveable { mutableStateOf(emptyList<String>()) }
        var inspectedPackageName by rememberSaveable { mutableStateOf(intent.getStringExtra("inspect")) }
        var sessionHistory by rememberSaveable { mutableStateOf(emptyList<String>()) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var packages by remember { mutableStateOf<List<ManagedAppEntry>?>(null) }
        var refreshNonce by remember { mutableIntStateOf(0) }
        var backgroundSnapshot by remember { mutableStateOf(BackgroundSnapshot()) }
        var backgroundLoading by remember { mutableStateOf(false) }
        var bgRefreshNonce by remember { mutableIntStateOf(0) }
        val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { KrillionShizukuBridge.init(applicationContext) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            KrillionShizukuBridge.refresh(applicationContext)
        }
        val rootAvailable = shizukuState.isReady || remember { PackageInspector.isRootAvailable() }

        LaunchedEffect(refreshNonce) {
            packages = PackageInspector.inspectAll(applicationContext)
        }
        LaunchedEffect(rootAvailable, bgRefreshNonce) {
            if (rootAvailable) {
                backgroundLoading = true
                val res = KrillionShizukuBridge.runPrivilegedCommand(
                    applicationContext,
                    BackgroundControlEngine.buildQueryAllStatesCommand(),
                )
                if (res.isSuccess) {
                    backgroundSnapshot = BackgroundControlEngine.parseQueryAllStatesOutput(res.getOrNull().orEmpty())
                }
                backgroundLoading = false
            }
        }

        hostContent {
            AppManagerApp(
                appState = appState,
                packages = packages,
                rootAvailable = rootAvailable,
                shizukuState = shizukuState,
                filters = filters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                onCreateFilter = prefsRepository::addFilter,
                onUpdateFilter = prefsRepository::updateFilter,
                onDeleteFilter = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    prefsRepository.deleteFilter(id)
                },
                onMoveFilter = prefsRepository::moveFilter,
                onResetFilters = {
                    selectedFilterId = null
                    prefsRepository.resetDefaults()
                },
                selectedTab = selectedTab,
                onSelectTab = {
                    if (it == AppManagerTab.FREEZER) {
                        startActivity(android.content.Intent(this, com.krillion.freezer.MainActivity::class.java))
                    } else selectedTab = it
                },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                sortMode = sortMode,
                onSortModeChange = { sortMode = it },
                selectedPackages = selectedPackages.toSet(),
                onTogglePackageSelection = { pkg ->
                    selectedPackages = if (pkg in selectedPackages) {
                        selectedPackages - pkg
                    } else {
                        selectedPackages + pkg
                    }
                },
                onClearSelection = { selectedPackages = emptyList() },
                inspectedPackageName = inspectedPackageName,
                onInspectPackage = { inspectedPackageName = it },
                sessionHistory = sessionHistory,
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                onRefresh = {
                    refreshNonce++
                    if (rootAvailable) bgRefreshNonce++
                },
                backgroundSnapshot = backgroundSnapshot,
                backgroundLoading = backgroundLoading,
                onRefreshBackground = { bgRefreshNonce++ },
                onSetBackgroundRunMode = { pkg, mode, onDone ->
                    val cmd = BackgroundControlEngine.buildSetRunModeCommand(pkg, mode)
                    if (cmd == null) {
                        onDone(false, "Invalid package")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            backgroundSnapshot = when (mode) {
                                BackgroundRunMode.RESTRICTED -> backgroundSnapshot.copy(
                                    restrictedPackages = backgroundSnapshot.restrictedPackages + pkg,
                                    unrestrictedPackages = backgroundSnapshot.unrestrictedPackages - pkg,
                                )
                                BackgroundRunMode.UNRESTRICTED -> backgroundSnapshot.copy(
                                    restrictedPackages = backgroundSnapshot.restrictedPackages - pkg,
                                    unrestrictedPackages = backgroundSnapshot.unrestrictedPackages + pkg,
                                )
                                BackgroundRunMode.OPTIMIZED -> backgroundSnapshot.copy(
                                    restrictedPackages = backgroundSnapshot.restrictedPackages - pkg,
                                    unrestrictedPackages = backgroundSnapshot.unrestrictedPackages - pkg,
                                )
                            }
                            bgRefreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onSetBackgroundData = { uid, restrict, onDone ->
                    val cmd = BackgroundControlEngine.buildSetBackgroundDataCommand(uid, restrict)
                    if (cmd == null) {
                        onDone(false, "Invalid UID")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            backgroundSnapshot = backgroundSnapshot.copy(
                                restrictedDataUids = if (restrict) {
                                    backgroundSnapshot.restrictedDataUids + uid
                                } else {
                                    backgroundSnapshot.restrictedDataUids - uid
                                },
                            )
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onForceStopPackage = { pkg, onDone ->
                    val cmd = BackgroundControlEngine.buildForceStopCommand(pkg)
                    if (cmd == null) {
                        onDone(false, "Invalid package")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        onDone(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
                    }
                },
                onToggleFreezePackage = { pkg, freeze, onDone ->
                    val cmd = BackgroundControlEngine.buildFreezeToggleCommand(pkg, freeze)
                    if (cmd == null) {
                        onDone(false, "Invalid package")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            val updated = PackageInspector.inspectSingle(applicationContext, pkg)
                            if (updated != null) {
                                packages = packages?.map { if (it.packageName == pkg) updated else it }
                            }
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onArchivePackage = { pkg, onDone ->
                    val cmd = BackgroundControlEngine.buildArchiveCommand(pkg)
                    if (cmd == null) {
                        onDone(false, "Invalid package")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            refreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onBatchRestrictBackground = { targets, restrictData, forceStop, onDone ->
                    val cmd = BackgroundControlEngine.buildBatchRestrictCommand(targets, restrictData, forceStop)
                    if (cmd == null) {
                        onDone(false, "No eligible apps")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            bgRefreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onLoadOpBlockedPackages = { opName, onLoaded ->
                    val cmd = AppOpsShizukuEngine.buildQueryOpBlockedPackagesCommand(opName)
                    if (cmd == null) {
                        onLoaded(emptySet())
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            onLoaded(AppOpsShizukuEngine.parseQueryOpPackagesOutput(res.getOrNull().orEmpty()))
                        } else {
                            onLoaded(emptySet())
                        }
                    }
                },
                onRunRootScript = { pkgs, script, onDone ->
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, script)
                        if (res.isSuccess) {
                            sessionHistory = (sessionHistory + pkgs).distinct()
                            refreshNonce++
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onTogglePermission = { pkg, perm, allow, onDone ->
                    val cmd = AppOpsShizukuEngine.buildPermissionToggleCommand(pkg, perm, allow)
                    if (cmd == null) {
                        onDone(false, "Invalid identifier")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            val updated = PackageInspector.inspectSingle(applicationContext, pkg)
                            if (updated != null) {
                                packages = packages?.map { if (it.packageName == pkg) updated else it }
                            }
                            onDone(true, null)
                        } else {
                            onDone(false, res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onLoadAppOps = { pkg, onLoaded ->
                    if (!AppOpsShizukuEngine.isSafeIdentifier(pkg)) {
                        onLoaded(emptyList(), "Invalid package")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, "cmd appops get $pkg")
                        if (res.isSuccess) {
                            val entries = AppOpsShizukuEngine.parseAppOpsGetOutput(res.getOrNull().orEmpty())
                            onLoaded(entries, null)
                        } else {
                            onLoaded(emptyList(), res.exceptionOrNull()?.localizedMessage)
                        }
                    }
                },
                onSetAppOp = { pkg, opName, mode, onDone ->
                    val cmd = AppOpsShizukuEngine.buildAppOpSetCommand(pkg, opName, mode)
                    if (cmd == null) {
                        onDone(false, "Invalid operation")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        onDone(res.isSuccess, res.exceptionOrNull()?.localizedMessage)
                    }
                },
                onToggleComponent = { pkg, compName, enable, onDone ->
                    val cmd = AppOpsShizukuEngine.buildComponentToggleCommand(pkg, compName, enable)
                    if (cmd == null) {
                        onDone(false, "Invalid component")
                        return@AppManagerApp
                    }
                    scope.launch {
                        val res = KrillionShizukuBridge.runPrivilegedCommand(applicationContext, cmd)
                        if (res.isSuccess) {
                            val updated = PackageInspector.inspectSingle(applicationContext, pkg)
                            if (updated != null) {
                                packages = packages?.map { if (it.packageName == pkg) updated else it }
                            }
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
