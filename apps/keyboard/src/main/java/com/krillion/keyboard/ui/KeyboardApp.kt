package com.krillion.keyboard.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSettingsGroup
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
import com.krillion.keyboard.ime.KeyboardListener
import com.krillion.keyboard.ime.KrillionKeyboardView
import com.krillion.keyboard.model.KeyAction
import com.krillion.keyboard.model.KeySpec
import com.krillion.keyboard.model.KeyboardAlignment
import com.krillion.keyboard.model.KeyboardDatabase
import com.krillion.keyboard.model.KeyboardLanguage
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardLayoutMode
import com.krillion.keyboard.model.KeyboardThemeColors
import com.krillion.keyboard.model.KeyboardThemePreset
import com.krillion.keyboard.model.KeyboardVariant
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
    var statusTick by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        statusTick++
    }
    val isEnabled = remember(database, selectedTab, statusTick) {
        imm?.enabledInputMethodList?.any { it.packageName == context.packageName } == true
    }
    val isDefault = remember(database, selectedTab, statusTick) {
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
                                    LiveKeyboardStudioPreview(database = database, interactive = true)
                                }
                            }
                        }

                        KeyboardTab.THEME -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                            ) {
                                // Previa interativa fixada no topo para ver mudancas em tempo real
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    LiveKeyboardStudioPreview(database = database, interactive = true)
                                }

                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    contentPadding = listPad,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    item {
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_presets)) {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                KeyboardThemePreset.entries.forEach { preset ->
                                                    val accent = Color(KeyboardLayoutEngine.parseHexColor(preset.accentHex, AndroidColor.parseColor("#FF6D1A")))
                                                    FilterChip(
                                                        selected = s.themePreset == preset,
                                                        onClick = {
                                                            repository.updateSettings { it.copy(themePreset = preset) }
                                                            KeyboardWidgetProvider.requestUpdate(context)
                                                        },
                                                        leadingIcon = {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(12.dp)
                                                                    .clip(CircleShape)
                                                                    .background(accent)
                                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                                            )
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
                                                HexField(appString(R.string.label_special_key_hex), s.customColors.specialKeyHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(specialKeyHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_accent_hex), s.customColors.accentHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(accentHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_text_hex), s.customColors.textHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(textHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_border_hex), s.customColors.borderHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(borderHex = hex)) }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        val effectiveMode = s.effectiveLayoutMode()
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_layout_mode)) {
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                val modeOptions = listOf(
                                                    KeyboardLayoutMode.NORMAL to R.string.layout_mode_normal,
                                                    KeyboardLayoutMode.SPLIT to R.string.layout_mode_split,
                                                    KeyboardLayoutMode.ONE_HANDED_LEFT to R.string.one_handed_left,
                                                    KeyboardLayoutMode.ONE_HANDED_RIGHT to R.string.one_handed_right,
                                                )
                                                modeOptions.forEach { (mode, labelRes) ->
                                                    FilterChip(
                                                        selected = effectiveMode == mode,
                                                        onClick = {
                                                            val legacy = when (mode) {
                                                                KeyboardLayoutMode.ONE_HANDED_LEFT -> OneHandedMode.LEFT
                                                                KeyboardLayoutMode.ONE_HANDED_RIGHT -> OneHandedMode.RIGHT
                                                                else -> OneHandedMode.OFF
                                                            }
                                                            repository.updateSettings {
                                                                it.copy(layoutMode = mode, oneHandedMode = legacy)
                                                            }
                                                        },
                                                        label = { Text(appString(labelRes)) },
                                                    )
                                                }
                                            }
                                            Text(appString(R.string.label_kb_width, s.widthPercent))
                                            Slider(
                                                value = s.widthPercent.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(widthPercent = v.toInt()) } },
                                                valueRange = 70f..100f,
                                            )
                                            if (effectiveMode == KeyboardLayoutMode.SPLIT) {
                                                Text(appString(R.string.label_split_gap, s.splitGapDp))
                                                Slider(
                                                    value = s.splitGapDp.toFloat(),
                                                    onValueChange = { v -> repository.updateSettings { it.copy(splitGapDp = v.toInt()) } },
                                                    valueRange = 16f..96f,
                                                )
                                            }
                                            if (effectiveMode == KeyboardLayoutMode.NORMAL && s.widthPercent < 100) {
                                                Text(appString(R.string.label_kb_alignment), style = MaterialTheme.typography.labelLarge)
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    KeyboardAlignment.entries.forEach { align ->
                                                        FilterChip(
                                                            selected = s.alignment == align,
                                                            onClick = { repository.updateSettings { it.copy(alignment = align) } },
                                                            label = {
                                                                Text(
                                                                    appString(
                                                                        when (align) {
                                                                            KeyboardAlignment.LEFT -> R.string.align_left
                                                                            KeyboardAlignment.CENTER -> R.string.align_center
                                                                            KeyboardAlignment.RIGHT -> R.string.align_right
                                                                        },
                                                                    ),
                                                                )
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                            Text(appString(R.string.label_side_padding, s.sidePaddingDp))
                                            Slider(
                                                value = s.sidePaddingDp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(sidePaddingDp = v.toInt()) } },
                                                valueRange = 0f..24f,
                                            )
                                        }
                                    }

                                    item {
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_geometry)) {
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
                                                valueRange = 0f..44f,
                                            )
                                            Text(appString(R.string.label_key_text_size, s.keyTextSizeSp))
                                            Slider(
                                                value = s.keyTextSizeSp.toFloat(),
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyTextSizeSp = v.toInt()) } },
                                                valueRange = 14f..26f,
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_bold_keys),
                                                checked = s.boldKeyLabels,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(boldKeyLabels = c) } },
                                            )
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_key_hints),
                                                checked = s.showKeyHints,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(showKeyHints = c) } },
                                            )
                                        }
                                    }

                                    item {
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_borders_mode)) {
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
                                            if (s.showBorders) {
                                                Text(appString(R.string.label_border_width, s.borderWidthDp))
                                                Slider(
                                                    value = s.borderWidthDp.toFloat(),
                                                    onValueChange = { v -> repository.updateSettings { it.copy(borderWidthDp = v.toInt()) } },
                                                    valueRange = 1f..3f,
                                                )
                                            }
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_key_shadow),
                                                checked = s.keyShadow,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(keyShadow = c) } },
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    repository.updateSettings {
                                                        it.copy(
                                                            themePreset = KeyboardThemePreset.AMOLED,
                                                            customColors = KeyboardThemeColors(),
                                                            layoutMode = KeyboardLayoutMode.NORMAL,
                                                            alignment = KeyboardAlignment.CENTER,
                                                            widthPercent = 100,
                                                            splitGapDp = 44,
                                                            sidePaddingDp = 4,
                                                            keyHeightDp = 46,
                                                            cornerRadiusDp = 9,
                                                            keyGapDp = 4,
                                                            bottomPaddingDp = 10,
                                                            keyOpacityPercent = 100,
                                                            keyTextSizeSp = 19,
                                                            boldKeyLabels = false,
                                                            showKeyHints = true,
                                                            showBorders = true,
                                                            borderWidthDp = 1,
                                                            keyShadow = false,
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
                                    KrillionSettingsGroup(title = appString(R.string.section_kb_lang_layout)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            KeyboardLanguage.entries.forEach { lang ->
                                                FilterChip(
                                                    selected = s.language == lang,
                                                    onClick = {
                                                        val defaultVar = if (lang == KeyboardLanguage.PT_BR) KeyboardVariant.QWERTY_BR else KeyboardVariant.QWERTY
                                                        repository.updateSettings { it.copy(language = lang, variant = defaultVar) }
                                                        KeyboardWidgetProvider.requestUpdate(context)
                                                    },
                                                    label = { Text(lang.label) },
                                                )
                                            }
                                        }
                                        Text(appString(R.string.label_layout_variant), style = MaterialTheme.typography.labelLarge)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            KeyboardVariant.entries.forEach { v ->
                                                FilterChip(
                                                    selected = s.variant == v,
                                                    onClick = { repository.updateSettings { it.copy(variant = v) } },
                                                    label = { Text(v.label) },
                                                )
                                            }
                                        }
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_number_row),
                                            checked = s.showNumberRow,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showNumberRow = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_show_toolbar),
                                            checked = s.showToolbar,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showToolbar = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_show_emoji_key),
                                            checked = s.showEmojiKey,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showEmojiKey = c) } },
                                        )
                                    }
                                }
                                item {
                                    KrillionSettingsGroup(title = appString(R.string.section_kb_feedback)) {
                                        Text(appString(R.string.label_haptic_ms, s.hapticMs))
                                        Slider(
                                            value = s.hapticMs.toFloat(),
                                            onValueChange = { v -> repository.updateSettings { it.copy(hapticMs = v.toInt()) } },
                                            valueRange = 0f..50f,
                                        )
                                        Text(appString(R.string.label_long_press_ms, s.longPressDelayMs))
                                        Slider(
                                            value = s.longPressDelayMs.toFloat(),
                                            onValueChange = { v -> repository.updateSettings { it.copy(longPressDelayMs = v.toInt()) } },
                                            valueRange = 180f..550f,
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
                                            title = appString(R.string.label_space_swipe),
                                            checked = s.spaceCursorSwipe,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(spaceCursorSwipe = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_backspace_swipe),
                                            checked = s.backspaceSwipeDeleteWord,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(backspaceSwipeDeleteWord = c) } },
                                        )
                                    }
                                }
                                item {
                                    KrillionSettingsGroup(title = appString(R.string.section_kb_smart)) {
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_incognito),
                                            subtitle = appString(R.string.label_incognito_sub),
                                            checked = s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(incognitoMode = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_dictionary_enabled),
                                            checked = s.dictionaryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(dictionaryEnabled = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_personal_dict_enabled),
                                            checked = s.personalDictionaryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(personalDictionaryEnabled = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_suggestions),
                                            checked = s.showSuggestions,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showSuggestions = c) } },
                                        )
                                        KrillionSwitchRow(
                                            title = appString(R.string.label_clipboard),
                                            checked = s.clipboardHistoryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(clipboardHistoryEnabled = c) } },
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
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(appString(R.string.label_personal_dict, database.userWords.size), fontWeight = FontWeight.Bold)
                                                if (database.userWords.isNotEmpty()) {
                                                    OutlinedButton(onClick = {
                                                        repository.clearUserWords()
                                                        KeyboardWidgetProvider.requestUpdate(context)
                                                    }) {
                                                        Text(appString(R.string.btn_clear_dict))
                                                    }
                                                }
                                            }
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_personal_dict_enabled),
                                                checked = s.personalDictionaryEnabled,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(personalDictionaryEnabled = c) } },
                                            )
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
                                            KrillionSwitchRow(
                                                title = appString(R.string.label_clipboard),
                                                checked = s.clipboardHistoryEnabled,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(clipboardHistoryEnabled = c) } },
                                            )
                                            if (database.clipboardHistory.isEmpty()) {
                                                Text(
                                                    appString(R.string.label_clipboard_empty),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            } else {
                                                database.clipboardHistory.forEach { clip ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            clip,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        IconButton(onClick = { repository.removeClipboardSnippet(clip) }) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_clear_clipboard))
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
    }
}

@Composable
private fun LiveKeyboardStudioPreview(
    database: KeyboardDatabase,
    interactive: Boolean,
) {
    val spaceLabel = appString(
        if (database.settings.language == KeyboardLanguage.PT_BR) R.string.label_space_pt else R.string.label_space_en,
    )
    var previewLayer by remember { mutableStateOf(KeyboardLayer.ALPHA) }
    var previewShift by remember { mutableStateOf(ShiftState.OFF) }
    var previewTyped by remember { mutableStateOf("") }

    KrillionBundledCard(contentPadding = PaddingValues(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = appString(R.string.label_preview),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                listOf(
                    KeyboardLayer.ALPHA to "ABC",
                    KeyboardLayer.SYMBOLS_1 to "?123",
                    KeyboardLayer.NUMPAD to "123",
                ).forEach { (layerOpt, lbl) ->
                    Surface(
                        onClick = { previewLayer = layerOpt },
                        shape = RoundedCornerShape(999.dp),
                        color = if (previewLayer == layerOpt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (previewLayer == layerOpt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (interactive && previewTyped.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = previewTyped,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { previewTyped = "" }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            AndroidView(
                factory = { ctx ->
                    KrillionKeyboardView(ctx, previewOnly = false, interactivePreview = interactive).apply {
                        if (interactive) {
                            listener = object : KeyboardListener {
                                override fun onKeyPressed(key: KeySpec) {
                                    when (key.action) {
                                        KeyAction.CHAR -> {
                                            previewTyped = (previewTyped + key.output).takeLast(60)
                                            if (previewShift == ShiftState.SHIFT) previewShift = ShiftState.OFF
                                        }
                                        KeyAction.SPACE -> previewTyped = "$previewTyped ".takeLast(60)
                                        KeyAction.BACKSPACE -> previewTyped = previewTyped.dropLast(1)
                                        KeyAction.SHIFT -> {
                                            previewShift = when (previewShift) {
                                                ShiftState.OFF -> ShiftState.SHIFT
                                                ShiftState.SHIFT -> ShiftState.CAPS_LOCK
                                                ShiftState.CAPS_LOCK -> ShiftState.OFF
                                            }
                                        }
                                        KeyAction.ENTER -> previewTyped = ""
                                        KeyAction.TOGGLE_SYMBOLS_1 -> previewLayer = KeyboardLayer.SYMBOLS_1
                                        KeyAction.TOGGLE_SYMBOLS_2 -> previewLayer = KeyboardLayer.SYMBOLS_2
                                        KeyAction.TOGGLE_ALPHA -> previewLayer = KeyboardLayer.ALPHA
                                        KeyAction.EMOJI -> previewLayer = KeyboardLayer.EMOJI
                                        KeyAction.SWITCH_LANG -> Unit
                                    }
                                }
                                override fun onCharCommitted(text: String) {
                                    previewTyped = (previewTyped + text).takeLast(60)
                                }
                                override fun onCursorMove(deltaChars: Int) = Unit
                                override fun onDeletePreviousWord() {
                                    previewTyped = previewTyped.trimEnd().substringBeforeLast(' ', "")
                                }
                                override fun onSuggestionPicked(word: String) {
                                    previewTyped = "$previewTyped$word ".takeLast(60)
                                }
                                override fun onClipboardPicked(text: String) {
                                    previewTyped = (previewTyped + text).takeLast(60)
                                }
                                override fun onToolbarLayer(layer: KeyboardLayer) {
                                    previewLayer = layer
                                }
                                override fun onToggleOneHanded() = Unit
                                override fun onOpenSettings() = Unit
                            }
                        }
                    }
                },
                update = { view ->
                    view.updateState(
                        settings = database.settings,
                        layer = previewLayer,
                        shiftState = previewShift,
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
    val swatch = Color(KeyboardLayoutEngine.parseHexColor(value, AndroidColor.DKGRAY))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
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
            modifier = Modifier.weight(1f),
        )
    }
}
