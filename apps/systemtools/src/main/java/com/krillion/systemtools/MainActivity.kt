package com.krillion.systemtools

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.*
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(appState: KrillionAppState, hostContent: @Composable (@Composable () -> Unit) -> Unit) {
        hostContent { SystemTools(appState) }
    }
}

private enum class ToolTab(val labelRes: Int, val unselectedIcon: ImageVector, val selectedIcon: ImageVector) {
    Shell(R.string.shell, Icons.Outlined.Terminal, Icons.Rounded.Terminal),
    Monitor(R.string.monitor, Icons.Outlined.MonitorHeart, Icons.Rounded.MonitorHeart),
    Hardware(R.string.hardware, Icons.Outlined.Memory, Icons.Rounded.Memory),
    Diagnostics(R.string.diagnostics, Icons.Outlined.Troubleshoot, Icons.Rounded.Troubleshoot),
    Tools(R.string.tools, Icons.Outlined.Settings, Icons.Rounded.Settings),
}

@Composable
private fun SystemTools(appState: KrillionAppState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("tools", 0) }
    var initial by remember { mutableStateOf(ToolTab.entries.firstOrNull { it.name == prefs.getString("start", "") } ?: ToolTab.Shell) }
    var selectedTab by rememberSaveable { mutableStateOf(ToolTab.Shell) }
    var opened by rememberSaveable { mutableStateOf(false) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    val onSelectTab: (ToolTab) -> Unit = { tab ->
        if (tab == ToolTab.Monitor || tab == ToolTab.Hardware) {
            context.startActivity(Intent(context, com.krillion.sysinfo.MainActivity::class.java)
                .putExtra("hardware", tab == ToolTab.Hardware))
        } else selectedTab = tab
    }
    LaunchedEffect(Unit) { if (!opened) { opened = true; onSelectTab(initial) } }
    val onShowSettingsScreen: (Boolean) -> Unit = { showSettingsScreen = it }
    val state by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<Pair<String, String>>() }
    val ok = appString(R.string.done)
    val unavailable = appString(R.string.unavailable)
    var error by remember { mutableStateOf("") }

    fun runCommand(command: String) {
        if (busy || !state.isReady || command.isBlank()) return
        busy = true
        selectedTab = ToolTab.Shell
        scope.launch {
            try {
                val result = KrillionShizukuBridge.runShizukuCommand(context, command, 30000)
                history.add(0, command to result.fold({ it.ifBlank { ok } }, { it.message ?: unavailable }))
                if (history.size > 20) history.removeAt(history.lastIndex)
            } finally {
                busy = false
            }
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = ToolTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(ToolTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(selectedTab.labelRes),
                    showSettingsScreen = showSettingsScreen,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onShowSettingsScreen(true) },
                    onBackFromSettings = { onShowSettingsScreen(false) },
                )
            },
            bottomBar = {
                if (!isExpandedWidth && !showSettingsScreen) {
                    KrillionGlideNavigationBar(
                        items = navItems,
                        selectedIndex = selectedTab.ordinal,
                        onSelect = { idx -> onSelectTab(ToolTab.entries[idx]) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            },
        ) { innerPadding ->
            KrillionTabTransition(
                targetState = if (showSettingsScreen) null else selectedTab,
                modifier = Modifier.fillMaxSize(),
            ) { activeTab ->
                if (activeTab == null) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.pref_privacy_sub),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.padding(innerPadding),
                        extraSections = {
                            Text(appString(R.string.start_tab), style = MaterialTheme.typography.titleMedium)
                            JournalChoices(ToolTab.entries.map { appString(it.labelRes) }, initial.ordinal) {
                                initial = ToolTab.entries[it]
                                prefs.edit().putString("start", initial.name).apply()
                            }
                            KrillionShizukuSettingsCard(benefitDescription = appString(R.string.benefit))
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!state.isReady && activeTab != ToolTab.Tools) item {
                            KrillionShizukuSettingsCard(benefitDescription = appString(R.string.benefit))
                        }
                        when (activeTab) {
                            ToolTab.Monitor, ToolTab.Hardware -> Unit
                            ToolTab.Shell -> {
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(if (state.uid == 0) appString(R.string.root_warning) else appString(R.string.shell_help),
                                                color = if (state.uid == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                            OutlinedTextField(
                                                value = input, onValueChange = { input = it.take(8192) },
                                                modifier = Modifier.fillMaxWidth(), maxLines = 5,
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                                label = { Text("sh • UID ${state.uid}") },
                                                placeholder = { Text("getprop ro.build.version.release") },
                                            )
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                TextButton(onClick = { history.clear(); input = "" }) { Text(appString(R.string.clear)) }
                                                Button(enabled = state.isReady && !busy && input.isNotBlank(), onClick = {
                                                    runCommand(input)
                                                    input = ""
                                                }) { Text(appString(R.string.run_command)) }
                                            }
                                            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                                items(history.toList()) { (command, output) ->
                                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                        Column {
                                            TextButton(onClick = { input = command }) {
                                                Text("› $command", fontFamily = FontFamily.Monospace)
                                            }
                                            SelectionContainer {
                                                Text(output, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }
                            }
                            ToolTab.Diagnostics -> {
                                items(listOf(
                                    R.string.battery to "dumpsys battery",
                                    R.string.memory to "cat /proc/meminfo",
                                    R.string.storage to "df -h /data /system",
                                    R.string.display to "wm size; wm density",
                                    R.string.processes to "top -b -n 1 | head -40",
                                    R.string.packages to "pm list packages -3 -U",
                                )) { (title, command) ->
                                    KrillionBundledCard(onClick = { runCommand(command) }, contentPadding = PaddingValues(16.dp)) {
                                        Column {
                                            Text(appString(title), style = MaterialTheme.typography.titleMedium)
                                            Text(command, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            ToolTab.Tools -> {
                                item {
                                    val manager = remember { context.packageManager.getLaunchIntentForPackage("com.krillion.appmanager") }
                                    if (manager != null) {
                                        var search by remember { mutableStateOf("") }
                                        val packages by produceState<List<String>>(emptyList()) {
                                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                context.packageManager.getInstalledApplications(0).map { it.packageName }.sorted()
                                            }
                                        }
                                        JournalCard {
                                            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.inspect)) })
                                            if (search.length >= 2) {
                                                packages.filter { it.contains(search, true) }.take(8).forEach { pkg ->
                                                    TextButton({ context.startActivity(android.content.Intent(manager).putExtra("inspect", pkg)) }) { Text(pkg) }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (error.isNotEmpty()) item { Text(error, color = MaterialTheme.colorScheme.error) }
                                items(listOf(
                                    R.string.developer to Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
                                    R.string.apps to Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,
                                    R.string.access to Settings.ACTION_USAGE_ACCESS_SETTINGS,
                                    R.string.optimize to Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                                    R.string.network to Settings.ACTION_WIRELESS_SETTINGS,
                                    R.string.accessibility to Settings.ACTION_ACCESSIBILITY_SETTINGS,
                                )) { (title, action) ->
                                    KrillionBundledCard(onClick = {
                                        error = ""
                                        runCatching { context.startActivity(Intent(action)) }.onFailure { error = unavailable }
                                    }, contentPadding = PaddingValues(16.dp)) {
                                        Text(appString(title), style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
