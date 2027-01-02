package com.krillion.core.designsystem.components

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
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch

import androidx.compose.foundation.lazy.LazyListScope
import com.krillion.core.common.Entry
import com.krillion.core.common.LocalJournal
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle

data class JournalTab(val label: Int, val unselectedIcon: ImageVector, val selectedIcon: ImageVector = unselectedIcon)

@Composable
fun JournalScreen(appState: KrillionAppState, tabs: List<JournalTab>, privacy: String,
    version: String, errorText: String, settings: @Composable () -> Unit = {},
    content: LazyListScope.(Int, List<Entry>) -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { scope.launch { LocalJournal.load(context) } }
    val entries by LocalJournal.entries.collectAsStateWithLifecycle()
    val failed by LocalJournal.failure.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    val onSelectTab: (Int) -> Unit = { selectedTab = it }
    val onShowSettingsScreen: (Boolean) -> Unit = { showSettingsScreen = it }
    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = tabs.map { tab ->
        val label = appString(tab.label)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab,
        onSelect = { idx -> onSelectTab(idx) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(tabs[selectedTab].label),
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
                        selectedIndex = selectedTab,
                        onSelect = { idx -> onSelectTab(idx) },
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
                        versionName = version,
                        privacySummary = privacy,
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.padding(innerPadding),
                        extraSections = {
                            settings()
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (failed) item {
                            TextButton(onClick = { scope.launch { LocalJournal.load(context) } }) {
                                Text(errorText, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (entries == null && !failed) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        entries?.let { content(activeTab, it) }
                    }
                }
            }
        }
    }
}

@Composable
fun JournalCard(content: @Composable ColumnScope.() -> Unit) {
    KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun JournalChoices(choices: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEachIndexed { i, value ->
            FilterChip(selected == i, { onSelect(i) }, label = { Text(value) })
        }
    }
}
