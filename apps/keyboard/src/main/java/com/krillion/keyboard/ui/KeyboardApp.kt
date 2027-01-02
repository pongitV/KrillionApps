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
import androidx.compose.material.icons.outlined.RestartAlt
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
import com.krillion.keyboard.model.KeyboardSettings
import com.krillion.keyboard.model.KeyboardThemeColors
import com.krillion.keyboard.model.KeyboardThemePreset
import com.krillion.keyboard.model.KeyboardVariant
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState
import com.krillion.keyboard.widget.KeyboardWidgetProvider
import kotlinx.coroutines.launch

private val DefaultSettings = KeyboardSettings()
private val DefaultColors = KeyboardThemeColors()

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
                                        minLines = 2,
                                        maxLines = 4,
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
                                            ResettableHeader(
                                                label = appString(R.string.label_theme_preset),
                                                isModified = s.themePreset != DefaultSettings.themePreset,
                                                onReset = {
                                                    repository.updateSettings { it.copy(themePreset = DefaultSettings.themePreset) }
                                                    KeyboardWidgetProvider.requestUpdate(context)
                                                },
                                            )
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
                                                HexField(appString(R.string.label_bg_hex), s.customColors.bgHex, DefaultColors.bgHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(bgHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_key_hex), s.customColors.keyHex, DefaultColors.keyHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(keyHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_special_key_hex), s.customColors.specialKeyHex, DefaultColors.specialKeyHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(specialKeyHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_accent_hex), s.customColors.accentHex, DefaultColors.accentHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(accentHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_text_hex), s.customColors.textHex, DefaultColors.textHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(textHex = hex)) }
                                                }
                                                HexField(appString(R.string.label_border_hex), s.customColors.borderHex, DefaultColors.borderHex) { hex ->
                                                    repository.updateSettings { it.copy(customColors = it.customColors.copy(borderHex = hex)) }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        val effectiveMode = s.effectiveLayoutMode()
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_layout_mode)) {
                                            ResettableHeader(
                                                label = appString(R.string.section_kb_layout_mode),
                                                isModified = effectiveMode != DefaultSettings.layoutMode,
                                                onReset = {
                                                    repository.updateSettings {
                                                        it.copy(layoutMode = KeyboardLayoutMode.NORMAL, oneHandedMode = OneHandedMode.OFF)
                                                    }
                                                },
                                            )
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
                                            ResettableSlider(
                                                label = appString(R.string.label_kb_width, s.widthPercent),
                                                value = s.widthPercent.toFloat(),
                                                valueRange = 70f..100f,
                                                isModified = s.widthPercent != DefaultSettings.widthPercent,
                                                onValueChange = { v -> repository.updateSettings { it.copy(widthPercent = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(widthPercent = DefaultSettings.widthPercent) } },
                                            )
                                            if (effectiveMode == KeyboardLayoutMode.SPLIT) {
                                                ResettableSlider(
                                                    label = appString(R.string.label_split_gap, s.splitGapDp),
                                                    value = s.splitGapDp.toFloat(),
                                                    valueRange = 16f..96f,
                                                    isModified = s.splitGapDp != DefaultSettings.splitGapDp,
                                                    onValueChange = { v -> repository.updateSettings { it.copy(splitGapDp = v.toInt()) } },
                                                    onReset = { repository.updateSettings { it.copy(splitGapDp = DefaultSettings.splitGapDp) } },
                                                )
                                            }
                                            if (effectiveMode == KeyboardLayoutMode.NORMAL && s.widthPercent < 100) {
                                                ResettableHeader(
                                                    label = appString(R.string.label_kb_alignment),
                                                    isModified = s.alignment != DefaultSettings.alignment,
                                                    onReset = { repository.updateSettings { it.copy(alignment = DefaultSettings.alignment) } },
                                                )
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
                                            ResettableSlider(
                                                label = appString(R.string.label_side_padding, s.sidePaddingDp),
                                                value = s.sidePaddingDp.toFloat(),
                                                valueRange = 0f..24f,
                                                isModified = s.sidePaddingDp != DefaultSettings.sidePaddingDp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(sidePaddingDp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(sidePaddingDp = DefaultSettings.sidePaddingDp) } },
                                            )
                                        }
                                    }

                                    item {
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_geometry)) {
                                            ResettableSlider(
                                                label = appString(R.string.label_key_height, s.keyHeightDp),
                                                value = s.keyHeightDp.toFloat(),
                                                valueRange = 34f..68f,
                                                isModified = s.keyHeightDp != DefaultSettings.keyHeightDp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyHeightDp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(keyHeightDp = DefaultSettings.keyHeightDp) } },
                                            )
                                            ResettableSlider(
                                                label = appString(R.string.label_corner_radius, s.cornerRadiusDp),
                                                value = s.cornerRadiusDp.toFloat(),
                                                valueRange = 0f..24f,
                                                isModified = s.cornerRadiusDp != DefaultSettings.cornerRadiusDp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(cornerRadiusDp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(cornerRadiusDp = DefaultSettings.cornerRadiusDp) } },
                                            )
                                            ResettableSlider(
                                                label = appString(R.string.label_key_gap, s.keyGapDp),
                                                value = s.keyGapDp.toFloat(),
                                                valueRange = 1f..10f,
                                                isModified = s.keyGapDp != DefaultSettings.keyGapDp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyGapDp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(keyGapDp = DefaultSettings.keyGapDp) } },
                                            )
                                            ResettableSlider(
                                                label = appString(R.string.label_bottom_padding, s.bottomPaddingDp),
                                                value = s.bottomPaddingDp.toFloat(),
                                                valueRange = 0f..44f,
                                                isModified = s.bottomPaddingDp != DefaultSettings.bottomPaddingDp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(bottomPaddingDp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(bottomPaddingDp = DefaultSettings.bottomPaddingDp) } },
                                            )
                                            ResettableSlider(
                                                label = appString(R.string.label_key_text_size, s.keyTextSizeSp),
                                                value = s.keyTextSizeSp.toFloat(),
                                                valueRange = 14f..26f,
                                                isModified = s.keyTextSizeSp != DefaultSettings.keyTextSizeSp,
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyTextSizeSp = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(keyTextSizeSp = DefaultSettings.keyTextSizeSp) } },
                                            )
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_bold_keys),
                                                checked = s.boldKeyLabels,
                                                defaultChecked = DefaultSettings.boldKeyLabels,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(boldKeyLabels = c) } },
                                                onReset = { repository.updateSettings { it.copy(boldKeyLabels = DefaultSettings.boldKeyLabels) } },
                                            )
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_key_hints),
                                                checked = s.showKeyHints,
                                                defaultChecked = DefaultSettings.showKeyHints,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(showKeyHints = c) } },
                                                onReset = { repository.updateSettings { it.copy(showKeyHints = DefaultSettings.showKeyHints) } },
                                            )
                                        }
                                    }

                                    item {
                                        KrillionSettingsGroup(title = appString(R.string.section_kb_borders_mode)) {
                                            ResettableSlider(
                                                label = appString(R.string.label_key_opacity, s.keyOpacityPercent),
                                                value = s.keyOpacityPercent.toFloat(),
                                                valueRange = 40f..100f,
                                                isModified = s.keyOpacityPercent != DefaultSettings.keyOpacityPercent,
                                                onValueChange = { v -> repository.updateSettings { it.copy(keyOpacityPercent = v.toInt()) } },
                                                onReset = { repository.updateSettings { it.copy(keyOpacityPercent = DefaultSettings.keyOpacityPercent) } },
                                            )
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_show_borders),
                                                checked = s.showBorders,
                                                defaultChecked = DefaultSettings.showBorders,
                                                onCheckedChange = { checked -> repository.updateSettings { it.copy(showBorders = checked) } },
                                                onReset = { repository.updateSettings { it.copy(showBorders = DefaultSettings.showBorders) } },
                                            )
                                            if (s.showBorders) {
                                                ResettableSlider(
                                                    label = appString(R.string.label_border_width, s.borderWidthDp),
                                                    value = s.borderWidthDp.toFloat(),
                                                    valueRange = 1f..3f,
                                                    isModified = s.borderWidthDp != DefaultSettings.borderWidthDp,
                                                    onValueChange = { v -> repository.updateSettings { it.copy(borderWidthDp = v.toInt()) } },
                                                    onReset = { repository.updateSettings { it.copy(borderWidthDp = DefaultSettings.borderWidthDp) } },
                                                )
                                            }
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_key_shadow),
                                                checked = s.keyShadow,
                                                defaultChecked = DefaultSettings.keyShadow,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(keyShadow = c) } },
                                                onReset = { repository.updateSettings { it.copy(keyShadow = DefaultSettings.keyShadow) } },
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    repository.updateSettings {
                                                        it.copy(
                                                            themePreset = DefaultSettings.themePreset,
                                                            customColors = DefaultColors,
                                                            layoutMode = DefaultSettings.layoutMode,
                                                            alignment = DefaultSettings.alignment,
                                                            widthPercent = DefaultSettings.widthPercent,
                                                            splitGapDp = DefaultSettings.splitGapDp,
                                                            sidePaddingDp = DefaultSettings.sidePaddingDp,
                                                            keyHeightDp = DefaultSettings.keyHeightDp,
                                                            cornerRadiusDp = DefaultSettings.cornerRadiusDp,
                                                            keyGapDp = DefaultSettings.keyGapDp,
                                                            bottomPaddingDp = DefaultSettings.bottomPaddingDp,
                                                            keyOpacityPercent = DefaultSettings.keyOpacityPercent,
                                                            keyTextSizeSp = DefaultSettings.keyTextSizeSp,
                                                            boldKeyLabels = DefaultSettings.boldKeyLabels,
                                                            showKeyHints = DefaultSettings.showKeyHints,
                                                            showBorders = DefaultSettings.showBorders,
                                                            borderWidthDp = DefaultSettings.borderWidthDp,
                                                            keyShadow = DefaultSettings.keyShadow,
                                                            oneHandedMode = DefaultSettings.oneHandedMode,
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
                                        ResettableHeader(
                                            label = appString(R.string.label_layout_lang),
                                            isModified = s.language != DefaultSettings.language,
                                            onReset = {
                                                repository.updateSettings { it.copy(language = DefaultSettings.language) }
                                                KeyboardWidgetProvider.requestUpdate(context)
                                            },
                                        )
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
                                        ResettableHeader(
                                            label = appString(R.string.label_layout_variant),
                                            isModified = s.variant != DefaultSettings.variant,
                                            onReset = { repository.updateSettings { it.copy(variant = DefaultSettings.variant) } },
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            KeyboardVariant.entries.forEach { v ->
                                                FilterChip(
                                                    selected = s.variant == v,
                                                    onClick = { repository.updateSettings { it.copy(variant = v) } },
                                                    label = { Text(v.label) },
                                                )
                                            }
                                        }
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_number_row),
                                            checked = s.showNumberRow,
                                            defaultChecked = DefaultSettings.showNumberRow,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showNumberRow = c) } },
                                            onReset = { repository.updateSettings { it.copy(showNumberRow = DefaultSettings.showNumberRow) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_show_toolbar),
                                            checked = s.showToolbar,
                                            defaultChecked = DefaultSettings.showToolbar,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showToolbar = c) } },
                                            onReset = { repository.updateSettings { it.copy(showToolbar = DefaultSettings.showToolbar) } },
                                        )
                                    }
                                }
                                item {
                                    KrillionSettingsGroup(title = appString(R.string.section_kb_feedback)) {
                                        ResettableSlider(
                                            label = appString(R.string.label_haptic_ms, s.hapticMs),
                                            value = s.hapticMs.toFloat(),
                                            valueRange = 0f..50f,
                                            isModified = s.hapticMs != DefaultSettings.hapticMs,
                                            onValueChange = { v -> repository.updateSettings { it.copy(hapticMs = v.toInt()) } },
                                            onReset = { repository.updateSettings { it.copy(hapticMs = DefaultSettings.hapticMs) } },
                                        )
                                        ResettableSlider(
                                            label = appString(R.string.label_long_press_ms, s.longPressDelayMs),
                                            value = s.longPressDelayMs.toFloat(),
                                            valueRange = 180f..550f,
                                            isModified = s.longPressDelayMs != DefaultSettings.longPressDelayMs,
                                            onValueChange = { v -> repository.updateSettings { it.copy(longPressDelayMs = v.toInt()) } },
                                            onReset = { repository.updateSettings { it.copy(longPressDelayMs = DefaultSettings.longPressDelayMs) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_enter_sends),
                                            subtitle = appString(R.string.label_enter_sends_sub),
                                            checked = s.enterKeySends,
                                            defaultChecked = DefaultSettings.enterKeySends,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(enterKeySends = c) } },
                                            onReset = { repository.updateSettings { it.copy(enterKeySends = DefaultSettings.enterKeySends) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_sound),
                                            checked = s.keySound,
                                            defaultChecked = DefaultSettings.keySound,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(keySound = c) } },
                                            onReset = { repository.updateSettings { it.copy(keySound = DefaultSettings.keySound) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_popup),
                                            checked = s.showKeyPopup,
                                            defaultChecked = DefaultSettings.showKeyPopup,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showKeyPopup = c) } },
                                            onReset = { repository.updateSettings { it.copy(showKeyPopup = DefaultSettings.showKeyPopup) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_space_swipe),
                                            checked = s.spaceCursorSwipe,
                                            defaultChecked = DefaultSettings.spaceCursorSwipe,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(spaceCursorSwipe = c) } },
                                            onReset = { repository.updateSettings { it.copy(spaceCursorSwipe = DefaultSettings.spaceCursorSwipe) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_backspace_swipe),
                                            checked = s.backspaceSwipeDeleteWord,
                                            defaultChecked = DefaultSettings.backspaceSwipeDeleteWord,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(backspaceSwipeDeleteWord = c) } },
                                            onReset = { repository.updateSettings { it.copy(backspaceSwipeDeleteWord = DefaultSettings.backspaceSwipeDeleteWord) } },
                                        )
                                    }
                                }
                                item {
                                    KrillionSettingsGroup(title = appString(R.string.section_kb_smart)) {
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_incognito),
                                            subtitle = appString(R.string.label_incognito_sub),
                                            checked = s.incognitoMode,
                                            defaultChecked = DefaultSettings.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(incognitoMode = c) } },
                                            onReset = { repository.updateSettings { it.copy(incognitoMode = DefaultSettings.incognitoMode) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_dictionary_enabled),
                                            checked = s.dictionaryEnabled,
                                            defaultChecked = DefaultSettings.dictionaryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(dictionaryEnabled = c) } },
                                            onReset = { repository.updateSettings { it.copy(dictionaryEnabled = DefaultSettings.dictionaryEnabled) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_personal_dict_enabled),
                                            checked = s.personalDictionaryEnabled,
                                            defaultChecked = DefaultSettings.personalDictionaryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(personalDictionaryEnabled = c) } },
                                            onReset = { repository.updateSettings { it.copy(personalDictionaryEnabled = DefaultSettings.personalDictionaryEnabled) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_suggestions),
                                            checked = s.showSuggestions,
                                            defaultChecked = DefaultSettings.showSuggestions,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(showSuggestions = c) } },
                                            onReset = { repository.updateSettings { it.copy(showSuggestions = DefaultSettings.showSuggestions) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_clipboard),
                                            checked = s.clipboardHistoryEnabled,
                                            defaultChecked = DefaultSettings.clipboardHistoryEnabled,
                                            enabled = !s.incognitoMode,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(clipboardHistoryEnabled = c) } },
                                            onReset = { repository.updateSettings { it.copy(clipboardHistoryEnabled = DefaultSettings.clipboardHistoryEnabled) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_auto_cap),
                                            checked = s.autoCapitalize,
                                            defaultChecked = DefaultSettings.autoCapitalize,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(autoCapitalize = c) } },
                                            onReset = { repository.updateSettings { it.copy(autoCapitalize = DefaultSettings.autoCapitalize) } },
                                        )
                                        ResettableSwitchRow(
                                            title = appString(R.string.label_double_space),
                                            checked = s.doubleSpacePeriod,
                                            defaultChecked = DefaultSettings.doubleSpacePeriod,
                                            onCheckedChange = { c -> repository.updateSettings { it.copy(doubleSpacePeriod = c) } },
                                            onReset = { repository.updateSettings { it.copy(doubleSpacePeriod = DefaultSettings.doubleSpacePeriod) } },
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
                                item { TemplateCard() }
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
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_personal_dict_enabled),
                                                checked = s.personalDictionaryEnabled,
                                                defaultChecked = DefaultSettings.personalDictionaryEnabled,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(personalDictionaryEnabled = c) } },
                                                onReset = { repository.updateSettings { it.copy(personalDictionaryEnabled = DefaultSettings.personalDictionaryEnabled) } },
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
                                            ResettableSwitchRow(
                                                title = appString(R.string.label_clipboard),
                                                checked = s.clipboardHistoryEnabled,
                                                defaultChecked = DefaultSettings.clipboardHistoryEnabled,
                                                onCheckedChange = { c -> repository.updateSettings { it.copy(clipboardHistoryEnabled = c) } },
                                                onReset = { repository.updateSettings { it.copy(clipboardHistoryEnabled = DefaultSettings.clipboardHistoryEnabled) } },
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
private fun ResetParamButton(
    isModified: Boolean,
    onReset: () -> Unit,
) {
    IconButton(
        onClick = onReset,
        enabled = isModified,
        modifier = Modifier.size(32.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.RestartAlt,
            contentDescription = appString(R.string.cd_reset_param),
            tint = if (isModified) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
            },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ResettableHeader(
    label: String,
    isModified: Boolean,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
        )
        ResetParamButton(isModified = isModified, onReset = onReset)
    }
}

@Composable
private fun ResettableSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isModified: Boolean,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            ResetParamButton(isModified = isModified, onReset = onReset)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun ResettableSwitchRow(
    title: String,
    checked: Boolean,
    defaultChecked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        KrillionSwitchRow(
            title = title,
            subtitle = subtitle,
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.weight(1f),
        )
        ResetParamButton(isModified = checked != defaultChecked, onReset = onReset)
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
    var previewShift by remember { mutableStateOf(ShiftState.SHIFT) }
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
                    KeyboardLayer.SYMBOLS_1 to "!#1",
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
                            maxLines = 2,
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
                                            previewTyped = (previewTyped + key.output).takeLast(80)
                                            if (previewShift == ShiftState.SHIFT) previewShift = ShiftState.OFF
                                        }
                                        KeyAction.SPACE -> previewTyped = "$previewTyped ".takeLast(80)
                                        KeyAction.BACKSPACE -> previewTyped = previewTyped.dropLast(1)
                                        KeyAction.SHIFT -> {
                                            previewShift = when (previewShift) {
                                                ShiftState.OFF -> ShiftState.SHIFT
                                                ShiftState.SHIFT -> ShiftState.CAPS_LOCK
                                                ShiftState.CAPS_LOCK -> ShiftState.OFF
                                            }
                                        }
                                        KeyAction.ENTER -> previewTyped = "$previewTyped\n".takeLast(80)
                                        KeyAction.TOGGLE_SYMBOLS_1 -> previewLayer = KeyboardLayer.SYMBOLS_1
                                        KeyAction.TOGGLE_SYMBOLS_2 -> previewLayer = KeyboardLayer.SYMBOLS_2
                                        KeyAction.TOGGLE_ALPHA -> previewLayer = KeyboardLayer.ALPHA
                                        KeyAction.EMOJI -> previewLayer = KeyboardLayer.EMOJI
                                        KeyAction.SWITCH_LANG -> Unit
                                    }
                                }
                                override fun onEnterLongPressed() {
                                    previewTyped = ""
                                }
                                override fun onCharCommitted(text: String) {
                                    previewTyped = (previewTyped + text).takeLast(80)
                                }
                                override fun onCursorMove(deltaChars: Int) = Unit
                                override fun onDeletePreviousWord() {
                                    previewTyped = previewTyped.trimEnd().substringBeforeLast(' ', "")
                                }
                                override fun onSuggestionPicked(word: String) {
                                    previewTyped = "$previewTyped$word ".takeLast(80)
                                }
                                override fun onClipboardPicked(text: String) {
                                    previewTyped = (previewTyped + text).takeLast(80)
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

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

@Composable
private fun HexField(
    label: String,
    value: String,
    defaultValue: String,
    onValidHex: (String) -> Unit,
) {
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
                if (HEX_COLOR_REGEX.matches(clean)) {
                    onValidHex(clean.uppercase())
                }
            },
            label = { Text(label) },
            trailingIcon = {
                ResetParamButton(
                    isModified = !value.equals(defaultValue, ignoreCase = true),
                    onReset = { onValidHex(defaultValue) },
                )
            },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TemplateCard() {
    val prefs = LocalContext.current.getSharedPreferences("templates", 0)
    var keys by remember { mutableStateOf(prefs.all.keys.sorted()) }
    var key by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    com.krillion.core.designsystem.components.JournalCard {
        Text(appString(R.string.shortcuts), style = MaterialTheme.typography.titleMedium)
        Text(appString(R.string.shortcuts_help), style = MaterialTheme.typography.bodySmall)
        androidx.compose.material3.OutlinedTextField(key, { key = it.filterNot(Char::isWhitespace).take(32) }, label = { Text(appString(R.string.short_key)) })
        androidx.compose.material3.OutlinedTextField(text, { text = it.take(4096) }, label = { Text(appString(R.string.short_text)) })
        OutlinedButton({
            prefs.edit().putString(key.lowercase(), text).apply()
            keys = prefs.all.keys.sorted()
            key = ""; text = ""
        }, enabled = key.isNotBlank() && text.isNotBlank()) { Text(appString(R.string.short_add)) }
        keys.forEach { name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextButton({ key = name; text = prefs.getString(name, "").orEmpty() }, Modifier.weight(1f)) { Text(name) }
                androidx.compose.material3.TextButton({
                    prefs.edit().remove(name).apply()
                    keys = prefs.all.keys.sorted()
                }) { Text(appString(R.string.short_remove)) }
            }
        }
    }
}
