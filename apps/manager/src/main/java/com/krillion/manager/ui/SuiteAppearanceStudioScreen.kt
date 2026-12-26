package com.krillion.manager.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionDockAlignment
import com.krillion.core.common.KrillionDockLabelMode
import com.krillion.core.common.KrillionDockStyle
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionThemePalette
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.KrillionTheme
import com.krillion.core.designsystem.theme.parseSuiteColorHex
import com.krillion.manager.R

private data class SuitePreset(
    val name: String,
    val palette: KrillionThemePalette,
)

private val DARK_PRESETS = listOf(
    SuitePreset("Krillion AMOLED", KrillionThemePalette.DefaultDark),
    SuitePreset(
        "Midnight Indigo",
        KrillionThemePalette("#7C8CFF", "#040610", "#0E1224", "#222A48", "#0E1224"),
    ),
    SuitePreset(
        "Emerald Pitch",
        KrillionThemePalette("#34D399", "#020A07", "#0C1813", "#1E352B", "#0C1813"),
    ),
    SuitePreset(
        "Crimson Night",
        KrillionThemePalette("#FF5C77", "#080305", "#170C10", "#321C24", "#170C10"),
    ),
    SuitePreset(
        "Ocean Slate",
        KrillionThemePalette("#38BDF8", "#02080D", "#0B151F", "#1B2D3E", "#0B151F"),
    ),
)

private val LIGHT_PRESETS = listOf(
    SuitePreset("Krillion Light", KrillionThemePalette.DefaultLight),
    SuitePreset(
        "Warm Paper",
        KrillionThemePalette("#C25A1A", "#FCF9F4", "#F4ECE1", "#E2D6C5", "#F4ECE1"),
    ),
    SuitePreset(
        "Nordic Blue",
        KrillionThemePalette("#2563EB", "#F8FAFC", "#EFF4FB", "#D8E3F2", "#EFF4FB"),
    ),
    SuitePreset(
        "Sage Mist",
        KrillionThemePalette("#059669", "#F7FBF9", "#EAF4F0", "#CEE3DA", "#EAF4F0"),
    ),
    SuitePreset(
        "Rose Cloud",
        KrillionThemePalette("#BE185D", "#FFF9FB", "#F8ECF1", "#E6D0DA", "#F8ECF1"),
    ),
)

private data class TabbedAppSpec(
    val packageName: String,
    val label: String,
    val defaultTabs: List<String>,
)

private val TABBED_SUITE_APPS = listOf(
    TabbedAppSpec("com.krillion.manager", "Krillion Manager", listOf("Apps", "Updates", "Appearance", "Backups")),
    TabbedAppSpec("com.krillion.freezer", "App Freezer", listOf("Unfrozen", "Frozen", "Policy")),
    TabbedAppSpec("com.krillion.appmanager", "App Manager", listOf("Packages", "Debloat", "AppOps")),
    TabbedAppSpec("com.krillion.calculator", "Calculator", listOf("Calculate", "Graphs", "Solver", "Tools")),
    TabbedAppSpec("com.krillion.calendar", "Calendar", listOf("Month", "Week", "Agenda")),
    TabbedAppSpec("com.krillion.cleaner", "Cleaner", listOf("Overview", "Junk", "Duplicates", "Storage")),
    TabbedAppSpec("com.krillion.clock", "Clock", listOf("Clock", "Alarms", "Timer", "Stopwatch")),
    TabbedAppSpec("com.krillion.email", "Email", listOf("Mail", "Accounts", "Privacy")),
    TabbedAppSpec("com.krillion.files", "Files", listOf("Browse", "LAN Share", "Storage", "Bookmarks")),
    TabbedAppSpec("com.krillion.gallery", "Gallery", listOf("Timeline", "Albums", "Vault")),
    TabbedAppSpec("com.krillion.messages", "Messages", listOf("Inbox", "Scheduled", "Spam")),
    TabbedAppSpec("com.krillion.music", "Music", listOf("Library", "Player", "Tags", "DSP / EQ")),
    TabbedAppSpec("com.krillion.notes", "Notes", listOf("Notes", "Books", "Graph", "Trash")),
    TabbedAppSpec("com.krillion.phone", "Phone", listOf("Keypad", "Recents", "Contacts", "Blocker")),
    TabbedAppSpec("com.krillion.sysinfo", "System Info", listOf("Overview", "Battery", "Hardware", "Sensors")),
    TabbedAppSpec("com.krillion.tasks", "Tasks", listOf("Tasks", "Lists", "Completed")),
    TabbedAppSpec("com.krillion.video", "Video", listOf("Videos", "Folders")),
    TabbedAppSpec("com.krillion.weather", "Weather", listOf("Forecast", "Risk Map", "Locations", "Layout")),
)

private enum class PaletteSlot {
    ACCENT,
    BACKGROUND,
    CARD,
    BORDER,
    DOCK,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuiteAppearanceStudioScreen(
    initialAppearance: KrillionSuiteAppearance,
    onApply: (KrillionSuiteAppearance) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(initialAppearance) { mutableStateOf(initialAppearance) }
    var editingDark by remember { mutableStateOf(true) }
    var colorDialogSlot by remember { mutableStateOf<PaletteSlot?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var selectedTabApp by remember { mutableStateOf(TABBED_SUITE_APPS.first { it.packageName == "com.krillion.notes" }) }
    val previewApps = remember { buildSuitePreviewApps() }
    var selectedPreviewApp by remember { mutableStateOf(previewApps.first { it.id == "notes" }) }
    var showFullScreenPreview by remember { mutableStateOf(false) }
    var previewTabIndex by remember(selectedPreviewApp.id) { mutableIntStateOf(0) }

    val activePalette = draft.paletteFor(editingDark)
    val defaultPalette = if (editingDark) KrillionThemePalette.DefaultDark else KrillionThemePalette.DefaultLight
    val presets = if (editingDark) DARK_PRESETS else LIGHT_PRESETS

    fun updateActivePalette(transform: (KrillionThemePalette) -> KrillionThemePalette) {
        draft = draft.withPalette(editingDark, transform(activePalette))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Barra superior mostrando APENAS o tema em edição + botões limpos sem truncamento
        item(key = "theme_switcher") {
            KrillionBundledCard(
                accentStripeColor = parseSuiteColorHex(activePalette.accentHex, defaultPalette.accentHex),
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionIconBadge(
                            icon = if (editingDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            tint = MaterialTheme.colorScheme.primary,
                            size = 40.dp,
                            iconSize = 20.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(
                                    if (editingDark) R.string.appearance_editing_dark else R.string.appearance_editing_light,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = appString(R.string.appearance_preview_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { editingDark = !editingDark },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = if (editingDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(
                                    if (editingDark) R.string.appearance_switch_to_light else R.string.appearance_switch_to_dark,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = { showFullScreenPreview = true },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = appString(R.string.appearance_btn_fullscreen_preview),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Seletor de app para preview (todos os 20 apps)
        item(key = "preview_app_picker") {
            KrillionDropdownSelector(
                items = previewApps,
                selectedItem = selectedPreviewApp,
                itemLabel = { it.label },
                onSelect = { selectedPreviewApp = it },
                prefixLabel = appString(R.string.appearance_preview_app_label),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Pré-visualização ao vivo (isolada com applySystemBars = false para não afetar a status bar do host)
        item(key = "live_preview") {
            SuiteThemePreviewCard(
                appSpec = selectedPreviewApp,
                editingDark = editingDark,
                draft = draft,
                previewTabIndex = previewTabIndex,
                onSelectPreviewTab = { previewTabIndex = it },
                onOpenFullScreen = { showFullScreenPreview = true },
            )
        }

        // Presets rápidos do tema atualmente em edição
        item(key = "presets_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_presets),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "presets") {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        val isSelected = activePalette == preset.palette
                        val swatchColor = parseSuiteColorHex(preset.palette.accentHex, defaultPalette.accentHex)
                        Surface(
                            onClick = { draft = draft.withPalette(editingDark, preset.palette) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) swatchColor else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                )
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cores do tema selecionado
        item(key = "colors_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_colors),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "colors_card") {
            KrillionBundledCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                ColorEditRow(
                    title = appString(R.string.appearance_color_accent),
                    hex = activePalette.accentHex,
                    fallbackHex = defaultPalette.accentHex,
                    onClick = { colorDialogSlot = PaletteSlot.ACCENT },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_bg),
                    hex = activePalette.backgroundHex,
                    fallbackHex = defaultPalette.backgroundHex,
                    onClick = { colorDialogSlot = PaletteSlot.BACKGROUND },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_card),
                    hex = activePalette.cardSurfaceHex,
                    fallbackHex = defaultPalette.cardSurfaceHex,
                    onClick = { colorDialogSlot = PaletteSlot.CARD },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_border),
                    hex = activePalette.cardBorderHex,
                    fallbackHex = defaultPalette.cardBorderHex,
                    onClick = { colorDialogSlot = PaletteSlot.BORDER },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_dock),
                    hex = activePalette.dockSurfaceHex,
                    fallbackHex = defaultPalette.dockSurfaceHex,
                    onClick = { colorDialogSlot = PaletteSlot.DOCK },
                )
            }
        }

        // Dock de navegação global
        item(key = "dock_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_dock),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "dock_card") {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(appString(R.string.appearance_dock_style), style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionDockStyle.entries.forEach { style ->
                            OptionPill(
                                label = appString(
                                    when (style) {
                                        KrillionDockStyle.FLOATING -> R.string.appearance_dock_style_floating
                                        KrillionDockStyle.DOCKED -> R.string.appearance_dock_style_docked
                                        KrillionDockStyle.COMPACT -> R.string.appearance_dock_style_compact
                                    },
                                ),
                                selected = draft.dockStyle == style,
                                onClick = { draft = draft.copy(dockStyle = style) },
                            )
                        }
                    }

                    Text(appString(R.string.appearance_dock_alignment), style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionDockAlignment.entries.forEach { align ->
                            OptionPill(
                                label = appString(
                                    when (align) {
                                        KrillionDockAlignment.SPREAD -> R.string.appearance_dock_align_spread
                                        KrillionDockAlignment.LEFT -> R.string.appearance_dock_align_left
                                        KrillionDockAlignment.CENTER -> R.string.appearance_dock_align_center
                                        KrillionDockAlignment.RIGHT -> R.string.appearance_dock_align_right
                                    },
                                ),
                                selected = draft.dockAlignment == align,
                                onClick = { draft = draft.copy(dockAlignment = align) },
                            )
                        }
                    }

                    Text(appString(R.string.appearance_dock_labels), style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionDockLabelMode.entries.forEach { mode ->
                            OptionPill(
                                label = appString(
                                    when (mode) {
                                        KrillionDockLabelMode.ALWAYS -> R.string.appearance_dock_labels_always
                                        KrillionDockLabelMode.SELECTED_ONLY -> R.string.appearance_dock_labels_selected
                                        KrillionDockLabelMode.ICONS_ONLY -> R.string.appearance_dock_labels_icons
                                    },
                                ),
                                selected = draft.dockLabelMode == mode,
                                onClick = { draft = draft.copy(dockLabelMode = mode) },
                            )
                        }
                    }

                    KrillionValueStepper(
                        label = appString(R.string.appearance_dock_offset),
                        valueText = "${draft.dockBottomOffsetDp}dp",
                        isHighlighted = draft.dockBottomOffsetDp != KrillionSuiteAppearance.Default.dockBottomOffsetDp,
                        onDecrement = {
                            draft = draft.copy(
                                dockBottomOffsetDp = (draft.dockBottomOffsetDp - 2)
                                    .coerceAtLeast(KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP),
                            )
                        },
                        onIncrement = {
                            draft = draft.copy(
                                dockBottomOffsetDp = (draft.dockBottomOffsetDp + 2)
                                    .coerceAtMost(KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP),
                            )
                        },
                        onReset = {
                            draft = draft.copy(dockBottomOffsetDp = KrillionSuiteAppearance.Default.dockBottomOffsetDp)
                        },
                    )

                    KrillionSwitchRow(
                        title = appString(R.string.appearance_dock_reverse),
                        subtitle = appString(R.string.appearance_dock_reverse_sub),
                        checked = draft.dockReverseOrder,
                        onCheckedChange = { draft = draft.copy(dockReverseOrder = it) },
                    )
                }
            }
        }

        // Ordem individual das abas por app
        item(key = "tab_order_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_tab_order),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "tab_order_card") {
            val currentOrder = KrillionSuiteAppearance.resolveTabDisplayOrder(
                itemCount = selectedTabApp.defaultTabs.size,
                customOrder = draft.appTabOrders[selectedTabApp.packageName],
                reverse = draft.dockReverseOrder,
            )
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionDropdownSelector(
                        items = TABBED_SUITE_APPS,
                        selectedItem = selectedTabApp,
                        itemLabel = { it.label },
                        onSelect = { selectedTabApp = it },
                        prefixLabel = appString(R.string.appearance_tab_order_app_label),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    currentOrder.forEachIndexed { pos, originalIdx ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KrillionBadge(text = "${pos + 1}", highlighted = true)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = selectedTabApp.defaultTabs[originalIdx],
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    enabled = pos > 0,
                                    onClick = {
                                        val mutable = currentOrder.toMutableList()
                                        val tmp = mutable[pos - 1]
                                        mutable[pos - 1] = mutable[pos]
                                        mutable[pos] = tmp
                                        draft = draft.copy(
                                            appTabOrders = draft.appTabOrders + (selectedTabApp.packageName to mutable),
                                        )
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = pos < currentOrder.lastIndex,
                                    onClick = {
                                        val mutable = currentOrder.toMutableList()
                                        val tmp = mutable[pos + 1]
                                        mutable[pos + 1] = mutable[pos]
                                        mutable[pos] = tmp
                                        draft = draft.copy(
                                            appTabOrders = draft.appTabOrders + (selectedTabApp.packageName to mutable),
                                        )
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (selectedTabApp.packageName in draft.appTabOrders) {
                        TextButton(
                            onClick = {
                                draft = draft.copy(appTabOrders = draft.appTabOrders - selectedTabApp.packageName)
                            },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text(appString(R.string.appearance_tab_order_reset_app))
                        }
                    }
                }
            }
        }

        // Estilo dos cards e itens
        item(key = "cards_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_cards),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "cards_card") {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionValueStepper(
                        label = appString(R.string.appearance_card_radius),
                        valueText = "${draft.cardCornerRadiusDp}dp",
                        isHighlighted = draft.cardCornerRadiusDp != KrillionSuiteAppearance.Default.cardCornerRadiusDp,
                        onDecrement = {
                            draft = draft.copy(
                                cardCornerRadiusDp = (draft.cardCornerRadiusDp - 2)
                                    .coerceAtLeast(KrillionSuiteAppearance.MIN_CARD_RADIUS_DP),
                            )
                        },
                        onIncrement = {
                            draft = draft.copy(
                                cardCornerRadiusDp = (draft.cardCornerRadiusDp + 2)
                                    .coerceAtMost(KrillionSuiteAppearance.MAX_CARD_RADIUS_DP),
                            )
                        },
                        onReset = {
                            draft = draft.copy(cardCornerRadiusDp = KrillionSuiteAppearance.Default.cardCornerRadiusDp)
                        },
                    )
                    KrillionSwitchRow(
                        title = appString(R.string.appearance_card_stripe),
                        subtitle = appString(R.string.appearance_card_stripe_sub),
                        checked = draft.showCardAccentStripe,
                        onCheckedChange = { draft = draft.copy(showCardAccentStripe = it) },
                    )
                }
            }
        }

        // Ações finais: Aplicar para todos + Restaurar padrões
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onApply(draft) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(appString(R.string.appearance_btn_apply_all), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(appString(R.string.appearance_btn_reset))
                }
            }
        }
    }

    colorDialogSlot?.let { slot ->
        val currentHex = when (slot) {
            PaletteSlot.ACCENT -> activePalette.accentHex
            PaletteSlot.BACKGROUND -> activePalette.backgroundHex
            PaletteSlot.CARD -> activePalette.cardSurfaceHex
            PaletteSlot.BORDER -> activePalette.cardBorderHex
            PaletteSlot.DOCK -> activePalette.dockSurfaceHex
        }
        val fallbackHex = when (slot) {
            PaletteSlot.ACCENT -> defaultPalette.accentHex
            PaletteSlot.BACKGROUND -> defaultPalette.backgroundHex
            PaletteSlot.CARD -> defaultPalette.cardSurfaceHex
            PaletteSlot.BORDER -> defaultPalette.cardBorderHex
            PaletteSlot.DOCK -> defaultPalette.dockSurfaceHex
        }
        SuiteColorPickerDialog(
            title = appString(
                when (slot) {
                    PaletteSlot.ACCENT -> R.string.appearance_color_accent
                    PaletteSlot.BACKGROUND -> R.string.appearance_color_bg
                    PaletteSlot.CARD -> R.string.appearance_color_card
                    PaletteSlot.BORDER -> R.string.appearance_color_border
                    PaletteSlot.DOCK -> R.string.appearance_color_dock
                },
            ),
            initialHex = currentHex,
            fallbackHex = fallbackHex,
            onDismiss = { colorDialogSlot = null },
            onPick = { newHex ->
                updateActivePalette { p ->
                    when (slot) {
                        PaletteSlot.ACCENT -> p.copy(accentHex = newHex)
                        PaletteSlot.BACKGROUND -> p.copy(backgroundHex = newHex)
                        PaletteSlot.CARD -> p.copy(cardSurfaceHex = newHex)
                        PaletteSlot.BORDER -> p.copy(cardBorderHex = newHex)
                        PaletteSlot.DOCK -> p.copy(dockSurfaceHex = newHex)
                    }
                }
                colorDialogSlot = null
            },
        )
    }

    if (showResetConfirm) {
        KrillionConfirmDialog(
            title = appString(R.string.appearance_reset_title),
            message = appString(R.string.appearance_reset_msg),
            onConfirm = {
                draft = KrillionSuiteAppearance.Default
                showResetConfirm = false
                onReset()
            },
            onDismiss = { showResetConfirm = false },
        )
    }

    if (showFullScreenPreview) {
        SuiteFullScreenPreviewDialog(
            appSpec = selectedPreviewApp,
            allApps = previewApps,
            editingDark = editingDark,
            appearance = draft,
            onSelectApp = { selectedPreviewApp = it },
            onToggleTheme = { editingDark = !editingDark },
            onDismiss = { showFullScreenPreview = false },
        )
    }
}

@Composable
private fun SuiteThemePreviewCard(
    appSpec: SuitePreviewAppSpec,
    editingDark: Boolean,
    draft: KrillionSuiteAppearance,
    previewTabIndex: Int,
    onSelectPreviewTab: (Int) -> Unit,
    onOpenFullScreen: () -> Unit,
) {
    Surface(
        onClick = onOpenFullScreen,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        KrillionTheme(
            isDarkTheme = editingDark,
            dynamicColor = false,
            applySystemBars = false,
            suiteAppearance = draft,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = 14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = appSpec.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                            Icon(
                                imageVector = if (editingDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                SuiteCompactAppPreviewBody(appSpec = appSpec)

                if (appSpec.tabs.isNotEmpty()) {
                    KrillionGlideNavigationBar(
                        items = appSpec.tabs,
                        selectedIndex = previewTabIndex.coerceIn(0, appSpec.tabs.lastIndex),
                        onSelect = onSelectPreviewTab,
                        packageNameOverride = appSpec.packageName,
                        applyNavigationBarsPadding = false,
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ColorEditRow(
    title: String,
    hex: String,
    fallbackHex: String,
    onClick: () -> Unit,
) {
    val swatch = parseSuiteColorHex(hex, fallbackHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(swatch)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = KrillionThemePalette.normalizeHex(hex, fallbackHex),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuiteColorPickerDialog(
    title: String,
    initialHex: String,
    fallbackHex: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val swatches = listOf(
        "#FF7222", "#FF5C77", "#F59E0B", "#34D399", "#38BDF8", "#7C8CFF", "#BA68C8",
        "#000000", "#06080F", "#0C0C0E", "#121216", "#18181E", "#23232A",
        "#FFFFFF", "#F8FAFC", "#F0F2F5", "#DCE0E6", "#5A5E66", "#2563EB", "#059669",
    )
    var hexText by remember { mutableStateOf(KrillionThemePalette.normalizeHex(initialHex, fallbackHex)) }
    val initColor = KrillionThemePalette.parseRgbInt(hexText, fallbackHex)
    var red by remember { mutableIntStateOf((initColor shr 16) and 0xFF) }
    var green by remember { mutableIntStateOf((initColor shr 8) and 0xFF) }
    var blue by remember { mutableIntStateOf(initColor and 0xFF) }

    fun syncHexFromRgb() {
        hexText = String.format("#%02X%02X%02X", red, green, blue)
    }

    val previewColor = Color(red, green, blue)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = hexText,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (previewColor.luminance() > 0.5f) Color.Black else Color.White,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    swatches.forEach { sw ->
                        val swRgb = KrillionThemePalette.parseRgbInt(sw, fallbackHex)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(swRgb))
                                .border(
                                    width = if (hexText.equals(sw, ignoreCase = true)) 2.dp else 1.dp,
                                    color = if (hexText.equals(sw, ignoreCase = true)) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape,
                                )
                                .clickable {
                                    red = (swRgb shr 16) and 0xFF
                                    green = (swRgb shr 8) and 0xFF
                                    blue = swRgb and 0xFF
                                    hexText = sw
                                },
                        )
                    }
                }

                Slider(
                    value = red.toFloat(),
                    onValueChange = { red = it.toInt(); syncHexFromRgb() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFEF4444), activeTrackColor = Color(0xFFEF4444)),
                )
                Slider(
                    value = green.toFloat(),
                    onValueChange = { green = it.toInt(); syncHexFromRgb() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF22C55E), activeTrackColor = Color(0xFF22C55E)),
                )
                Slider(
                    value = blue.toFloat(),
                    onValueChange = { blue = it.toInt(); syncHexFromRgb() },
                    valueRange = 0f..255f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6)),
                )

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        hexText = raw.take(7)
                        val normalized = KrillionThemePalette.normalizeHex(raw, "")
                        if (normalized.length == 7) {
                            val rgb = KrillionThemePalette.parseRgbInt(normalized, fallbackHex)
                            red = (rgb shr 16) and 0xFF
                            green = (rgb shr 8) and 0xFF
                            blue = rgb and 0xFF
                        }
                    },
                    label = { Text(appString(R.string.appearance_color_hex_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPick(KrillionThemePalette.normalizeHex(hexText, fallbackHex)) },
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(appString(DesignR.string.krillion_btn_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}
