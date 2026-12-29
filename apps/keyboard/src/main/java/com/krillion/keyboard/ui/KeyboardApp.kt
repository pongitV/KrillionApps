package com.krillion.keyboard.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackToHomeHandler
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.keyboard.BuildConfig
import com.krillion.keyboard.R
import com.krillion.keyboard.data.KeyboardRepository
import com.krillion.keyboard.ime.KrillionKeyboardView
import com.krillion.keyboard.model.KeyboardDatabase
import com.krillion.keyboard.model.KeyboardLanguage
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardThemeColors
import com.krillion.keyboard.model.KeyboardThemePreset
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState
import com.krillion.keyboard.widget.KeyboardWidgetProvider
import kotlinx.coroutines.launch

enum class KeyboardTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    SETUP(R.string.tab_setup, Icons.Rounded.Keyboard, Icons.Outlined.Keyboard),
    THEME(R.string.tab_theme, Icons.Rounded.Palette, Icons.Outlined.Palette),
    TYPING(R.string.tab_typing, Icons.Rounded.Tune, Icons.Outlined.Tune),
    DATA(R.string.tab_data, Icons.Rounded.Storage, Icons.Outlined.Storage),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyboardApp(
    appState: KrillionAppState,
    repository: KeyboardRepository,
    database: KeyboardDatabase,
    selectedTab: KeyboardTab,
    onSelectTab: (KeyboardTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportBackupJson() },
        onImportJson = { repository.importBackupJson(it) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
    )

    val imm = remember(context) { context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager }
    val isEnabled = remember(database, selectedTab) {
        imm?.enabledInputMethodList?.any { it.packageName == context.packageName } == true
    }
    val isDefault = remember(database, selectedTab) {
        val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        current.startsWith(context.packageName)
    }

    androidx.activity.compose.BackHandler(enabled = showSettingsScreen) {
        onShowSettingsScreen(false)
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = listOf(
        KrillionNavItem(appString(R.string.tab_setup), Icons.Outlined.Keyboard, Icons.Rounded.Keyboard),
        KrillionNavItem(appString(R.string.tab_theme), Icons.Outlined.Palette, Icons.Rounded.Palette),
        KrillionNavItem(appString(R.string.tab_typing), Icons.Outlined.Tune, Icons.Rounded.Tune),
        KrillionNavItem(appString(R.string.tab_data), Icons.Outlined.Storage, Icons.Rounded.Storage),
    )

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = {
            onShowSettingsScreen(false)
            onSelectTab(KeyboardTab.entries[it])
        },
        showNavigation = !showSettingsScreen,
    ) { isExpanded ->
        val dockReserve = if (!showSettingsScreen && !isExpanded) 86.dp else 0.dp
        CompositionLocalProvider(LocalKrillionDockBottomPadding provides dockReserve) {
            Scaffold(
                topBar = {
                    KrillionTopAppBar(
                        title = appString(R.string.app_name),
                        showSettingsScreen = showSettingsScreen,
                        themeTransitionState = appState.themeTransitionState,
                        onOpenSettings = { onShowSettingsScreen(true) },
                        onBackFromSettings = { onShowSettingsScreen(false) },
                    )
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = dockReserve),
                    )
                },
                bottomBar = {
                    if (!showSettingsScreen && !isExpanded) {
                        KrillionGlideNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab.ordinal,
                            onSelect = { onSelectTab(KeyboardTab.entries[it]) },
                        )
                    }
                },
            ) { innerPadding ->
                if (showSettingsScreen) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.privacy_summary),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        extraSections = {
                            KrillionBackupSection(
                                onExportClick = { backupLaunchers.launchExport("krillion-keyboard-backup.json") },
                                onImportClick = { backupLaunchers.launchImport() },
                            )
                        },
                    )
                } else {
                    val s = database.settings
                    val listPad = krillionListPaddingWithDock()
                    when (selectedTab) {
                        KeyboardTab.SETUP -> {
                            var testText by remember { mutableStateOf("") }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                                contentPadding = listPad,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                KrillionBadge(
                                                    text = appString(if (isEnabled) R.string.label_ime_enabled else R.string.label_ime_disabled),
                                                    highlighted = isEnabled,
                                                    showDot = isEnabled,
                                                )
                                                KrillionBadge(
                                                    text = appString(if (isDefault) R.string.label_ime_active else R.string.label_ime_inactive),
                                                    highlighted = isDefault,
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                                    }
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) { Text(appString(R.string.btn_enable_ime)) }
                                            OutlinedButton(
                                                onClick = { imm?.showInputMethodPicker() },
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) { Text(appString(R.string.btn_select_ime)) }
                                        }
                                    }
                                }
                                item {
                                    OutlinedTextField(
                                        value = testText,
                                        onValueChange = { testText = it },
                                        label = { Text(appString(R.string.label_test_field)) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                item {
                                    KeyboardPreviewCard(database)
                                }
                            }
                        }

                        KeyboardTab.THEME -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                                contentPadding = listPad,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item { KeyboardPreviewCard(database) }
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(appString(R.string.label_theme_preset), fontWeight = FontWeight.Bold)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                KeyboardThemePreset.entries.forEach { preset ->
                                                    FilterChip(
                                                        selected = s.themePreset == preset,
                                                        onClick = {
                                                            repository.updateSettings { it.copy(themePreset = preset) }
                                                            KeyboardWidgetProvider.requestUpdate(context)
                                                        },
                                                        label = { Text(preset.label) },
                                                    )
                                                }
                                            }
                                            if (s.themePreset == KeyboardThemePreset.CUSTOM) {
                                                Text(appString(R.string.label_custom_colors), style = MaterialTheme.typography.labelLarge)
                                                HexField(appString(R.string.label_bg_hex), s.customColors.bgHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(bgHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_key_hex), s.customColors.keyHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(keyHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_accent_hex), s.customColors.accentHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(accentHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_text_hex), s.customColors.textHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(textHex = hex)) }
                                                }
                                            }
                                            Text(appString(R.string.label_key_height, s.keyHeightDp))
                                            Slider(
                                                value = s.keyHeightDp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyHeightDp = v.toInt()) } },
                                                valueRange = 34f..68f,
                                            )
                                            Text(appString(R.string.label_corner_radius, s.cornerRadiusDp))
                                            Slider(
                                                value = s.cornerRadiusDp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(cornerRadiusDp = v.toInt()) } },
                                                valueRange = 0f..24f,
                                            )
                                            Text(appString(R.string.label_key_gap, s.keyGapDp))
                                            Slider(
                                                value = s.keyGapDp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyGapDp = v.toInt()) } },
                                                valueRange = 1f..10f,
                                            )
                                            Text(appString(R.string.label_bottom_padding, s.bottomPaddingDp))
                                            Slider(
                                                value = s.bottomPaddingDp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(bottomPaddingDp = v.toInt()) } },
                                                valueRange = 0f..40f,
                                            )
                                            Text(appString(R.string.label_key_opacity, s.keyOpacityPercent))
                                            Slider(
                                                value = s.keyOpacityPercent.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyOpacityPercent = v.toInt()) } },
                                                valueRange = 40f..100f,
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_show_borders),
                                                checked = s.showBorders,
                                                onCheckedChange = { checked -> repository.updateSettings { it.copy(showBorders = checked) } },
                                            )
                                            Text(appString(R.string.label_one_handed), style = MaterialTheme.typography.labelLarge)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OneHandedMode.entries.forEach { mode ->
                                                    FilterChip(
                                                        selected = s.oneHandedMode == mode,
                                                        onClick = { repository.updateSettings { it.copy(oneHandedMode = mode) } },
                                                        label = {
                                                            Text(
                                                                appString(
                                                                    when (mode) {
                                                                        OneHandedMode.OFF -> R.string.one_handed_off
                                                                        OneHandedMode.LEFT -> R.string.one_handed_left
                                                                        OneHandedMode.RIGHT -> R.string.one_handed_right
                                                                    },
                                                                ),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    repository.updateSettings {
                                                        it.copy(
                                                            themePreset = KeyboardThemePreset.AMOLED,
                                                            customColors = KeyboardThemeColors(),
                                                            keyHeightDp = 46,
                                                            cornerRadiusDp = 9,
                                                            keyGapDp = 4,
                                                            bottomPaddingDp = 10,
                                                            keyOpacityPercent = 100,
                                                            showBorders = true,
                                                            oneHandedMode = OneHandedMode.OFF,
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) { Text(appString(R.string.btn_reset_theme)) }
                                        }
                                    }
                                }
                            }
                        }

                        KeyboardTab.TYPING -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                                contentPadding = listPad,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(appString(R.string.label_layout_lang), fontWeight = FontWeight.Bold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                KeyboardLanguage.entries.forEach { lang ->
                                                    FilterChip(
                                                        selected = s.language == lang,
                                                        onClick = {
                                                            repository.updateSettings { it.copy(language = lang) }
                                                            KeyboardWidgetProvider.requestUpdate(context)
                                                        },
                                                        label = { Text(lang.label) },
                                                    )
                                                }
                                            }
                                            Text(appString(R.string.label_haptic_ms, s.hapticMs))
                                            Slider(
                                                value = s.hapticMs.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(hapticMs = v.toInt()) } },
                                                valueRange = 0f..50f,
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_number_row),
                                                checked = s.showNumberRow,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(showNumberRow = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_sound),
                                                checked = s.keySound,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(keySound = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_popup),
                                                checked = s.showKeyPopup,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(showKeyPopup = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_auto_cap),
                                                checked = s.autoCapitalize,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(autoCapitalize = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_double_space),
                                                checked = s.doubleSpacePeriod,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(doubleSpacePeriod = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_suggestions),
                                                checked = s.showSuggestions,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(showSuggestions = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_clipboard),
                                                checked = s.clipboardHistoryEnabled,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(clipboardHistoryEnabled = c) } },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        KeyboardTab.DATA -> {
                            var newWord by remember { mutableStateOf("") }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                                contentPadding = listPad,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(appString(R.string.label_personal_dict, database.userWords.size), fontWeight = FontWeight.Bold)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                OutlinedTextField(
                                                    value = newWord,
                                                    onValueChange = { newWord = it },
                                                    label = { Text(appString(R.string.label_new_word_hint)) },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Button(onClick = {
                                                    repository.addUserWord(newWord)
                                                    KeyboardWidgetProvider.requestUpdate(context)
                                                    newWord = ""
                                                }) { Text(appString(R.string.btn_add_word)) }
                                            }
                                        }
                                    }
                                }
                                items(database.userWords, key = { "w:$it" }) { word ->
                                    KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(word, modifier = Modifier.weight(1f))
                                            IconButton(onClick = {
                                                repository.removeUserWord(word)
                                                KeyboardWidgetProvider.requestUpdate(context)
                                            }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = word)
                                            }
                                        }
                                    }
                                }
                                item {
                                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    appString(R.string.label_clipboard_history, database.clipboardHistory.size),
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                if (database.clipboardHistory.isNotEmpty()) {
                                                    OutlinedButton(onClick = { repository.clearClipboardHistory() }) {
                                                        Text(appString(R.string.btn_clear_clipboard))
                                                    }
                                                }
                                            }
                                            if (database.clipboardHistory.isEmpty()) {
                                                Text(
                                                    appString(R.string.label_clipboard_empty),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            } else {
                                                database.clipboardHistory.forEach { clip ->
                                                    Text(clip, style = MaterialTheme.typography.bodySmall)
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
        }
    }
}

@Composable
private fun KeyboardPreviewCard(database: KeyboardDatabase) {
    val spaceLabel = appString(
        if (database.settings.language == KeyboardLanguage.PT_BR) R.string.label_space_pt else R.string.label_space_en,
    )
    KrillionBundledCard(contentPadding = PaddingValues(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = appString(R.string.label_preview),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            AndroidView(
                factory = { ctx -> KrillionKeyboardView(ctx, previewOnly = true) },
                update = { view ->
                    view.updateState(
                        settings = database.settings,
                        layer = KeyboardLayer.ALPHA,
                        shiftState = ShiftState.OFF,
                        suggestions = emptyList(),
                        clipboardItems = database.clipboardHistory,
                        spaceLabel = spaceLabel,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HexField(label: String, value: String, onValidHex: (String) -> Unit) {
    var draft by remember(value) { mutableStateOf(value) }
    OutlinedTextField(
        value = draft,
        onValueChange = { next ->
            draft = next
            val clean = next.trim()
            if (Regex("^#[0-9A-Fa-f]{6}$").matches(clean)) {
                onValidHex(clean.uppercase())
            }
        },
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
