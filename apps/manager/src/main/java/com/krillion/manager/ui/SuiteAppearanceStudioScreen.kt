package com.krillion.manager.ui

import com.krillion.core.common.KrillionSpacing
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionAppAppearanceOverride
import com.krillion.core.common.KrillionDockAlignment
import com.krillion.core.common.KrillionDockLabelMode
import com.krillion.core.common.KrillionDockStyle
import com.krillion.core.common.KrillionPaletteOverride
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionThemePalette
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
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

private sealed class AppearanceEditTarget {
    data object Global : AppearanceEditTarget()
    data class SingleApp(val app: SuitePreviewAppSpec) : AppearanceEditTarget()
}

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
    onApply: (KrillionSuiteAppearance, String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var draft by remember(initialAppearance) { mutableStateOf(initialAppearance) }
    var editingDark by remember { mutableStateOf(true) }
    var colorDialogSlot by remember { mutableStateOf<PaletteSlot?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val previewApps = remember { buildSuitePreviewApps() }
    val editTargets = remember(previewApps) {
        listOf(AppearanceEditTarget.Global) + previewApps.map { AppearanceEditTarget.SingleApp(it) }
    }
    var selectedTarget by remember { mutableStateOf<AppearanceEditTarget>(AppearanceEditTarget.Global) }
    var previewSampleApp by remember { mutableStateOf(previewApps.first { it.id == "notes" }) }
    var showFullScreenPreview by remember { mutableStateOf(false) }

    val singleApp = (selectedTarget as? AppearanceEditTarget.SingleApp)?.app
    val activePreviewApp = singleApp ?: previewSampleApp
    var previewTabIndex by remember(activePreviewApp.id) { mutableIntStateOf(0) }

    val resolvedAppearance = remember(draft, singleApp?.packageName) {
        if (singleApp != null) draft.resolveForPackage(singleApp.packageName) else draft
    }
    val previewResolvedAppearance = remember(draft, activePreviewApp.packageName) {
        draft.resolveForPackage(activePreviewApp.packageName)
    }
    val appOverride = singleApp?.let { draft.appOverrides[it.packageName] }
    val activePalette = resolvedAppearance.paletteFor(editingDark)
    val activePaletteOverride = appOverride?.paletteOverrideFor(editingDark)
    val defaultPalette = if (editingDark) KrillionThemePalette.DefaultDark else KrillionThemePalette.DefaultLight
    val presets = if (editingDark) DARK_PRESETS else LIGHT_PRESETS
    val resetParamCd = appString(R.string.appearance_cd_reset_param)
    val globalTag = appString(R.string.appearance_inherited_label)
    val customBadge = appString(R.string.appearance_custom_badge_short)
    val globalTargetLabel = appString(R.string.appearance_target_global)

    fun updateSingleAppOverride(transform: (KrillionAppAppearanceOverride) -> KrillionAppAppearanceOverride) {
        val targetApp = singleApp ?: return
        draft = draft.withAppOverride(targetApp.packageName, transform)
    }

    fun updateColorSlot(slot: PaletteSlot, newHex: String) {
        if (singleApp == null) {
            val updated = when (slot) {
                PaletteSlot.ACCENT -> activePalette.copy(accentHex = newHex)
                PaletteSlot.BACKGROUND -> activePalette.copy(backgroundHex = newHex)
                PaletteSlot.CARD -> activePalette.copy(cardSurfaceHex = newHex)
                PaletteSlot.BORDER -> activePalette.copy(cardBorderHex = newHex)
                PaletteSlot.DOCK -> activePalette.copy(dockSurfaceHex = newHex)
            }
            draft = draft.withPalette(editingDark, updated)
        } else {
            updateSingleAppOverride { ov ->
                val cur = ov.paletteOverrideFor(editingDark) ?: KrillionPaletteOverride()
                val next = when (slot) {
                    PaletteSlot.ACCENT -> cur.copy(accentHex = newHex)
                    PaletteSlot.BACKGROUND -> cur.copy(backgroundHex = newHex)
                    PaletteSlot.CARD -> cur.copy(cardSurfaceHex = newHex)
                    PaletteSlot.BORDER -> cur.copy(cardBorderHex = newHex)
                    PaletteSlot.DOCK -> cur.copy(dockSurfaceHex = newHex)
                }
                ov.withPaletteOverride(editingDark, next)
            }
        }
    }

    fun resetColorSlot(slot: PaletteSlot) {
        if (singleApp == null) {
            val updated = when (slot) {
                PaletteSlot.ACCENT -> activePalette.copy(accentHex = defaultPalette.accentHex)
                PaletteSlot.BACKGROUND -> activePalette.copy(backgroundHex = defaultPalette.backgroundHex)
                PaletteSlot.CARD -> activePalette.copy(cardSurfaceHex = defaultPalette.cardSurfaceHex)
                PaletteSlot.BORDER -> activePalette.copy(cardBorderHex = defaultPalette.cardBorderHex)
                PaletteSlot.DOCK -> activePalette.copy(dockSurfaceHex = defaultPalette.dockSurfaceHex)
            }
            draft = draft.withPalette(editingDark, updated)
        } else {
            updateSingleAppOverride { ov ->
                val cur = ov.paletteOverrideFor(editingDark) ?: return@updateSingleAppOverride ov
                val next = when (slot) {
                    PaletteSlot.ACCENT -> cur.copy(accentHex = null)
                    PaletteSlot.BACKGROUND -> cur.copy(backgroundHex = null)
                    PaletteSlot.CARD -> cur.copy(cardSurfaceHex = null)
                    PaletteSlot.BORDER -> cur.copy(cardBorderHex = null)
                    PaletteSlot.DOCK -> cur.copy(dockSurfaceHex = null)
                }
                ov.withPaletteOverride(editingDark, next)
            }
        }
    }

    fun isSlotModified(slot: PaletteSlot): Boolean = if (singleApp == null) {
        when (slot) {
            PaletteSlot.ACCENT -> !activePalette.accentHex.equals(defaultPalette.accentHex, ignoreCase = true)
            PaletteSlot.BACKGROUND -> !activePalette.backgroundHex.equals(defaultPalette.backgroundHex, ignoreCase = true)
            PaletteSlot.CARD -> !activePalette.cardSurfaceHex.equals(defaultPalette.cardSurfaceHex, ignoreCase = true)
            PaletteSlot.BORDER -> !activePalette.cardBorderHex.equals(defaultPalette.cardBorderHex, ignoreCase = true)
            PaletteSlot.DOCK -> !activePalette.dockSurfaceHex.equals(defaultPalette.dockSurfaceHex, ignoreCase = true)
        }
    } else {
        when (slot) {
            PaletteSlot.ACCENT -> activePaletteOverride?.accentHex != null
            PaletteSlot.BACKGROUND -> activePaletteOverride?.backgroundHex != null
            PaletteSlot.CARD -> activePaletteOverride?.cardSurfaceHex != null
            PaletteSlot.BORDER -> activePaletteOverride?.cardBorderHex != null
            PaletteSlot.DOCK -> activePaletteOverride?.dockSurfaceHex != null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp)),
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
                                text = singleApp?.label ?: globalTargetLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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

        // Seletor unificado do alvo de edição (Global ou app individual)
        item(key = "edit_target_picker") {
            KrillionDropdownSelector(
                items = editTargets,
                selectedItem = selectedTarget,
                itemLabel = { target ->
                    when (target) {
                        AppearanceEditTarget.Global -> globalTargetLabel
                        is AppearanceEditTarget.SingleApp -> {
                            if (draft.hasCustomizationsFor(target.app.packageName)) {
                                "${target.app.label} • $customBadge"
                            } else {
                                target.app.label
                            }
                        }
                    }
                },
                onSelect = { target ->
                    selectedTarget = target
                    if (target is AppearanceEditTarget.SingleApp) {
                        previewSampleApp = target.app
                    }
                },
                prefixLabel = appString(R.string.appearance_edit_target_label),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // No modo Global, permite escolher qual app usar apenas como amostra de preview
        if (singleApp == null) {
            item(key = "preview_app_picker") {
                KrillionDropdownSelector(
                    items = previewApps,
                    selectedItem = previewSampleApp,
                    itemLabel = { it.label },
                    onSelect = { previewSampleApp = it },
                    prefixLabel = appString(R.string.appearance_preview_app_label),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Pré-visualização ao vivo (isolada com applySystemBars = false para não afetar a status bar do host)
        item(key = "live_preview") {
            SuiteThemePreviewCard(
                appSpec = activePreviewApp,
                editingDark = editingDark,
                resolvedAppearance = previewResolvedAppearance,
                previewTabIndex = previewTabIndex,
                onSelectPreviewTab = { previewTabIndex = it },
                onOpenFullScreen = { showFullScreenPreview = true },
            )
        }

        // Presets rápidos do tema atualmente em edição
        item(key = "presets_header") {
            val colorsModified = if (singleApp == null) {
                activePalette != defaultPalette
            } else {
                activePaletteOverride != null && !activePaletteOverride.isEmpty
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionSectionHeader(
                    title = appString(R.string.appearance_section_presets),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 0.dp),
                )
                ParameterResetIconButton(
                    isModified = colorsModified,
                    contentDescription = resetParamCd,
                    onClick = {
                        if (singleApp == null) {
                            draft = draft.withPalette(editingDark, defaultPalette)
                        } else {
                            updateSingleAppOverride { it.withPaletteOverride(editingDark, null) }
                        }
                    },
                )
            }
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
                            onClick = {
                                if (singleApp == null) {
                                    draft = draft.withPalette(editingDark, preset.palette)
                                } else {
                                    updateSingleAppOverride { ov ->
                                        ov.withPaletteOverride(
                                            editingDark,
                                            KrillionPaletteOverride(
                                                accentHex = preset.palette.accentHex,
                                                backgroundHex = preset.palette.backgroundHex,
                                                cardSurfaceHex = preset.palette.cardSurfaceHex,
                                                cardBorderHex = preset.palette.cardBorderHex,
                                                dockSurfaceHex = preset.palette.dockSurfaceHex,
                                            ),
                                        )
                                    }
                                }
                            },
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
                    isModified = isSlotModified(PaletteSlot.ACCENT),
                    statusTag = if (singleApp != null && !isSlotModified(PaletteSlot.ACCENT)) globalTag else null,
                    resetContentDescription = resetParamCd,
                    onClick = { colorDialogSlot = PaletteSlot.ACCENT },
                    onReset = { resetColorSlot(PaletteSlot.ACCENT) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_bg),
                    hex = activePalette.backgroundHex,
                    fallbackHex = defaultPalette.backgroundHex,
                    isModified = isSlotModified(PaletteSlot.BACKGROUND),
                    statusTag = if (singleApp != null && !isSlotModified(PaletteSlot.BACKGROUND)) globalTag else null,
                    resetContentDescription = resetParamCd,
                    onClick = { colorDialogSlot = PaletteSlot.BACKGROUND },
                    onReset = { resetColorSlot(PaletteSlot.BACKGROUND) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_card),
                    hex = activePalette.cardSurfaceHex,
                    fallbackHex = defaultPalette.cardSurfaceHex,
                    isModified = isSlotModified(PaletteSlot.CARD),
                    statusTag = if (singleApp != null && !isSlotModified(PaletteSlot.CARD)) globalTag else null,
                    resetContentDescription = resetParamCd,
                    onClick = { colorDialogSlot = PaletteSlot.CARD },
                    onReset = { resetColorSlot(PaletteSlot.CARD) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_border),
                    hex = activePalette.cardBorderHex,
                    fallbackHex = defaultPalette.cardBorderHex,
                    isModified = isSlotModified(PaletteSlot.BORDER),
                    statusTag = if (singleApp != null && !isSlotModified(PaletteSlot.BORDER)) globalTag else null,
                    resetContentDescription = resetParamCd,
                    onClick = { colorDialogSlot = PaletteSlot.BORDER },
                    onReset = { resetColorSlot(PaletteSlot.BORDER) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ColorEditRow(
                    title = appString(R.string.appearance_color_dock),
                    hex = activePalette.dockSurfaceHex,
                    fallbackHex = defaultPalette.dockSurfaceHex,
                    isModified = isSlotModified(PaletteSlot.DOCK),
                    statusTag = if (singleApp != null && !isSlotModified(PaletteSlot.DOCK)) globalTag else null,
                    resetContentDescription = resetParamCd,
                    onClick = { colorDialogSlot = PaletteSlot.DOCK },
                    onReset = { resetColorSlot(PaletteSlot.DOCK) },
                )
            }
        }

        // Dock de navegação (global ou individual)
        item(key = "dock_header") {
            KrillionSectionHeader(
                title = appString(R.string.appearance_section_dock),
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        item(key = "dock_card") {
            if (singleApp != null && singleApp.tabs.isEmpty()) {
                KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = appString(R.string.appearance_dock_not_used),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val styleModified = if (singleApp == null) {
                    draft.dockStyle != KrillionSuiteAppearance.Default.dockStyle
                } else {
                    appOverride?.dockStyle != null
                }
                val alignModified = if (singleApp == null) {
                    draft.dockAlignment != KrillionSuiteAppearance.Default.dockAlignment
                } else {
                    appOverride?.dockAlignment != null
                }
                val labelsModified = if (singleApp == null) {
                    draft.dockLabelMode != KrillionSuiteAppearance.Default.dockLabelMode
                } else {
                    appOverride?.dockLabelMode != null
                }
                val offsetModified = if (singleApp == null) {
                    draft.dockBottomOffsetDp != KrillionSuiteAppearance.Default.dockBottomOffsetDp
                } else {
                    appOverride?.dockBottomOffsetDp != null
                }
                val reverseModified = if (singleApp == null) {
                    draft.dockReverseOrder != KrillionSuiteAppearance.Default.dockReverseOrder
                } else {
                    appOverride?.dockReverseOrder != null
                }

                KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ParameterHeaderRow(
                            label = appString(R.string.appearance_spacing),
                            isModified = if (singleApp == null) draft.spacing != KrillionSpacing.STANDARD else appOverride?.spacing != null,
                            resetContentDescription = resetParamCd,
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(spacing = KrillionSuiteAppearance.Default.spacing)
                                } else {
                                    updateSingleAppOverride { it.copy(spacing = null) }
                                }
                            },
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KrillionSpacing.entries.forEach { style ->
                                OptionPill(
                                    label = appString(
                                        when (style) {
                                            KrillionSpacing.STANDARD -> R.string.appearance_spacing_standard
                                            KrillionSpacing.COMFORTABLE -> R.string.appearance_spacing_comfortable
                                            KrillionSpacing.COMPACT -> R.string.appearance_spacing_compact
                                        },
                                    ),
                                    selected = resolvedAppearance.spacing == style,
                                    onClick = {
                                        if (singleApp == null) {
                                            draft = draft.copy(spacing = style)
                                        } else {
                                            updateSingleAppOverride { it.copy(spacing = style) }
                                        }
                                    },
                                )
                            }
                        }

                        ParameterHeaderRow(
                            label = appString(R.string.appearance_dock_style),
                            isModified = styleModified,
                            resetContentDescription = resetParamCd,
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(dockStyle = KrillionSuiteAppearance.Default.dockStyle)
                                } else {
                                    updateSingleAppOverride { it.copy(dockStyle = null) }
                                }
                            },
                        )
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
                                    selected = resolvedAppearance.dockStyle == style,
                                    onClick = {
                                        if (singleApp == null) {
                                            draft = draft.copy(dockStyle = style)
                                        } else {
                                            updateSingleAppOverride { it.copy(dockStyle = style) }
                                        }
                                    },
                                )
                            }
                        }

                        ParameterHeaderRow(
                            label = appString(R.string.appearance_dock_alignment),
                            isModified = alignModified,
                            resetContentDescription = resetParamCd,
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(dockAlignment = KrillionSuiteAppearance.Default.dockAlignment)
                                } else {
                                    updateSingleAppOverride { it.copy(dockAlignment = null) }
                                }
                            },
                        )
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
                                    selected = resolvedAppearance.dockAlignment == align,
                                    onClick = {
                                        if (singleApp == null) {
                                            draft = draft.copy(dockAlignment = align)
                                        } else {
                                            updateSingleAppOverride { it.copy(dockAlignment = align) }
                                        }
                                    },
                                )
                            }
                        }

                        ParameterHeaderRow(
                            label = appString(R.string.appearance_dock_labels),
                            isModified = labelsModified,
                            resetContentDescription = resetParamCd,
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(dockLabelMode = KrillionSuiteAppearance.Default.dockLabelMode)
                                } else {
                                    updateSingleAppOverride { it.copy(dockLabelMode = null) }
                                }
                            },
                        )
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
                                    selected = resolvedAppearance.dockLabelMode == mode,
                                    onClick = {
                                        if (singleApp == null) {
                                            draft = draft.copy(dockLabelMode = mode)
                                        } else {
                                            updateSingleAppOverride { it.copy(dockLabelMode = mode) }
                                        }
                                    },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KrillionValueStepper(
                                label = appString(R.string.appearance_dock_offset),
                                valueText = "${resolvedAppearance.dockBottomOffsetDp}dp",
                                isHighlighted = offsetModified,
                                onDecrement = {
                                    val next = (resolvedAppearance.dockBottomOffsetDp - 2)
                                        .coerceAtLeast(KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP)
                                    if (singleApp == null) {
                                        draft = draft.copy(dockBottomOffsetDp = next)
                                    } else {
                                        updateSingleAppOverride { it.copy(dockBottomOffsetDp = next) }
                                    }
                                },
                                onIncrement = {
                                    val next = (resolvedAppearance.dockBottomOffsetDp + 2)
                                        .coerceAtMost(KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP)
                                    if (singleApp == null) {
                                        draft = draft.copy(dockBottomOffsetDp = next)
                                    } else {
                                        updateSingleAppOverride { it.copy(dockBottomOffsetDp = next) }
                                    }
                                },
                                onReset = {
                                    if (singleApp == null) {
                                        draft = draft.copy(dockBottomOffsetDp = KrillionSuiteAppearance.Default.dockBottomOffsetDp)
                                    } else {
                                        updateSingleAppOverride { it.copy(dockBottomOffsetDp = null) }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            ParameterResetIconButton(
                                isModified = offsetModified,
                                contentDescription = resetParamCd,
                                onClick = {
                                    if (singleApp == null) {
                                        draft = draft.copy(dockBottomOffsetDp = KrillionSuiteAppearance.Default.dockBottomOffsetDp)
                                    } else {
                                        updateSingleAppOverride { it.copy(dockBottomOffsetDp = null) }
                                    }
                                },
                            )
                        }

                        SwitchParameterRow(
                            title = appString(
                                if (singleApp == null) R.string.appearance_dock_reverse else R.string.appearance_dock_reverse_app,
                            ),
                            subtitle = if (singleApp == null) appString(R.string.appearance_dock_reverse_sub) else null,
                            checked = resolvedAppearance.dockReverseOrder,
                            isModified = reverseModified,
                            resetContentDescription = resetParamCd,
                            onCheckedChange = { checked ->
                                if (singleApp == null) {
                                    draft = draft.copy(dockReverseOrder = checked)
                                } else {
                                    updateSingleAppOverride { it.copy(dockReverseOrder = checked) }
                                }
                            },
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(dockReverseOrder = KrillionSuiteAppearance.Default.dockReverseOrder)
                                } else {
                                    updateSingleAppOverride { it.copy(dockReverseOrder = null) }
                                }
                            },
                        )
                    }
                }
            }
        }

        // Ordem individual das abas (acompanha diretamente o app selecionado no topo)
        if (singleApp == null || singleApp.tabs.isNotEmpty()) {
            item(key = "tab_order_header") {
                KrillionSectionHeader(
                    title = if (singleApp != null) {
                        appString(R.string.appearance_tab_order_for_app, singleApp.label)
                    } else {
                        appString(R.string.appearance_section_tab_order)
                    },
                    modifier = Modifier.padding(horizontal = 0.dp),
                )
            }
            item(key = "tab_order_card") {
                if (singleApp == null) {
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        Text(
                            text = appString(R.string.appearance_tab_order_select_app_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val tabLabels = singleApp.tabs.map { it.label }
                    val hasCustomOrder = singleApp.packageName in draft.appTabOrders
                    val currentOrder = KrillionSuiteAppearance.resolveTabDisplayOrder(
                        itemCount = tabLabels.size,
                        customOrder = draft.appTabOrders[singleApp.packageName],
                        reverse = resolvedAppearance.dockReverseOrder,
                    )
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ParameterHeaderRow(
                                label = singleApp.label,
                                isModified = hasCustomOrder,
                                resetContentDescription = resetParamCd,
                                onReset = {
                                    draft = draft.copy(appTabOrders = draft.appTabOrders - singleApp.packageName)
                                },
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
                                            text = tabLabels[originalIdx],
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
                                                    appTabOrders = draft.appTabOrders + (singleApp.packageName to mutable),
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
                                                    appTabOrders = draft.appTabOrders + (singleApp.packageName to mutable),
                                                )
                                            },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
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
            val radiusModified = if (singleApp == null) {
                draft.cardCornerRadiusDp != KrillionSuiteAppearance.Default.cardCornerRadiusDp
            } else {
                appOverride?.cardCornerRadiusDp != null
            }
            val stripeModified = if (singleApp == null) {
                draft.showCardAccentStripe != KrillionSuiteAppearance.Default.showCardAccentStripe
            } else {
                appOverride?.showCardAccentStripe != null
            }
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionValueStepper(
                            label = appString(R.string.appearance_card_radius),
                            valueText = "${resolvedAppearance.cardCornerRadiusDp}dp",
                            isHighlighted = radiusModified,
                            onDecrement = {
                                val next = (resolvedAppearance.cardCornerRadiusDp - 2)
                                    .coerceAtLeast(KrillionSuiteAppearance.MIN_CARD_RADIUS_DP)
                                if (singleApp == null) {
                                    draft = draft.copy(cardCornerRadiusDp = next)
                                } else {
                                    updateSingleAppOverride { it.copy(cardCornerRadiusDp = next) }
                                }
                            },
                            onIncrement = {
                                val next = (resolvedAppearance.cardCornerRadiusDp + 2)
                                    .coerceAtMost(KrillionSuiteAppearance.MAX_CARD_RADIUS_DP)
                                if (singleApp == null) {
                                    draft = draft.copy(cardCornerRadiusDp = next)
                                } else {
                                    updateSingleAppOverride { it.copy(cardCornerRadiusDp = next) }
                                }
                            },
                            onReset = {
                                if (singleApp == null) {
                                    draft = draft.copy(cardCornerRadiusDp = KrillionSuiteAppearance.Default.cardCornerRadiusDp)
                                } else {
                                    updateSingleAppOverride { it.copy(cardCornerRadiusDp = null) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        ParameterResetIconButton(
                            isModified = radiusModified,
                            contentDescription = resetParamCd,
                            onClick = {
                                if (singleApp == null) {
                                    draft = draft.copy(cardCornerRadiusDp = KrillionSuiteAppearance.Default.cardCornerRadiusDp)
                                } else {
                                    updateSingleAppOverride { it.copy(cardCornerRadiusDp = null) }
                                }
                            },
                        )
                    }
                    SwitchParameterRow(
                        title = appString(R.string.appearance_card_stripe),
                        subtitle = appString(R.string.appearance_card_stripe_sub),
                        checked = resolvedAppearance.showCardAccentStripe,
                        isModified = stripeModified,
                        resetContentDescription = resetParamCd,
                        onCheckedChange = { checked ->
                            if (singleApp == null) {
                                draft = draft.copy(showCardAccentStripe = checked)
                            } else {
                                updateSingleAppOverride { it.copy(showCardAccentStripe = checked) }
                            }
                        },
                        onReset = {
                            if (singleApp == null) {
                                draft = draft.copy(showCardAccentStripe = KrillionSuiteAppearance.Default.showCardAccentStripe)
                            } else {
                                updateSingleAppOverride { it.copy(showCardAccentStripe = null) }
                            }
                        },
                    )
                }
            }
        }

        // Idioma Global & Acessibilidade (Alto Contraste)
        if (singleApp == null) {
            item(key = "global_accessibility_card") {
                KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = appString(R.string.appearance_section_global_a11y),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val langOptions = listOf(
                            "" to appString(R.string.appearance_lang_per_app),
                            "en" to "English (US)",
                            "pt-BR" to "Português (Brasil)",
                        )
                        val selLang = langOptions.firstOrNull { it.first == draft.globalLanguageCode } ?: langOptions.first()
                        KrillionDropdownSelector(
                            items = langOptions,
                            selectedItem = selLang,
                            itemLabel = { it.second },
                            onSelect = { draft = draft.copy(globalLanguageCode = it.first) },
                            fillWidth = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SwitchParameterRow(
                            title = appString(R.string.appearance_high_contrast_title),
                            subtitle = appString(R.string.appearance_high_contrast_sub),
                            checked = draft.highContrast,
                            isModified = draft.highContrast,
                            resetContentDescription = resetParamCd,
                            onCheckedChange = { draft = draft.copy(highContrast = it) },
                            onReset = { draft = draft.copy(highContrast = false) },
                        )
                        SwitchParameterRow(
                            title = appString(R.string.pref_high_refresh_120hz_title),
                            subtitle = appString(
                                if (draft.highRefreshRate120Hz) R.string.pref_high_refresh_120hz_on_sub
                                else R.string.pref_high_refresh_120hz_off_sub,
                            ),
                            checked = draft.highRefreshRate120Hz,
                            isModified = draft.highRefreshRate120Hz,
                            resetContentDescription = resetParamCd,
                            onCheckedChange = { draft = draft.copy(highRefreshRate120Hz = it) },
                            onReset = { draft = draft.copy(highRefreshRate120Hz = false) },
                        )
                    }
                }
            }
        }

        // Ações finais: Aplicar + Restaurar app para global (quando aplicável) + Restaurar padrões globais
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val msg = if (singleApp != null) {
                            appResources.getString(R.string.appearance_msg_applied_app, singleApp.label)
                        } else {
                            appResources.getString(R.string.appearance_msg_applied)
                        }
                        onApply(draft, msg)
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (singleApp != null) {
                            appString(R.string.appearance_btn_apply_app, singleApp.label)
                        } else {
                            appString(R.string.appearance_btn_apply_all)
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (singleApp != null && draft.hasCustomizationsFor(singleApp.packageName)) {
                    OutlinedButton(
                        onClick = {
                            val next = draft.clearAppCustomizations(singleApp.packageName)
                            draft = next
                            onApply(
                                next,
                                appResources.getString(R.string.appearance_msg_reset_app, singleApp.label),
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.appearance_btn_reset_app, singleApp.label),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                updateColorSlot(slot, newHex)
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
            appSpec = activePreviewApp,
            allApps = previewApps,
            editingDark = editingDark,
            appearance = draft,
            onSelectApp = { nextApp ->
                previewSampleApp = nextApp
                if (selectedTarget is AppearanceEditTarget.SingleApp) {
                    selectedTarget = AppearanceEditTarget.SingleApp(nextApp)
                }
            },
            onToggleTheme = { editingDark = !editingDark },
            onDismiss = { showFullScreenPreview = false },
        )
    }
}

@Composable
private fun ParameterResetIconButton(
    isModified: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isModified) accent.copy(alpha = 0.14f) else Color.Transparent,
        border = if (isModified) BorderStroke(1.dp, accent.copy(alpha = 0.35f)) else null,
        modifier = Modifier.size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = contentDescription,
                tint = if (isModified) accent else accent.copy(alpha = 0.72f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun ParameterHeaderRow(
    label: String,
    isModified: Boolean,
    resetContentDescription: String,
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
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ParameterResetIconButton(
            isModified = isModified,
            contentDescription = resetContentDescription,
            onClick = onReset,
        )
    }
}

@Composable
private fun SwitchParameterRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    isModified: Boolean,
    resetContentDescription: String,
    onCheckedChange: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            KrillionSwitch(
                checked = checked,
                onCheckedChange = null,
            )
        }
        ParameterResetIconButton(
            isModified = isModified,
            contentDescription = resetContentDescription,
            onClick = onReset,
        )
    }
}

@Composable
private fun SuiteThemePreviewCard(
    appSpec: SuitePreviewAppSpec,
    editingDark: Boolean,
    resolvedAppearance: KrillionSuiteAppearance,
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
            suiteAppearance = resolvedAppearance,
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
    isModified: Boolean,
    statusTag: String?,
    resetContentDescription: String,
    onClick: () -> Unit,
    onReset: () -> Unit,
) {
    val swatch = parseSuiteColorHex(hex, fallbackHex)
    val hexText = KrillionThemePalette.normalizeHex(hex, fallbackHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(swatch)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (statusTag != null) "$hexText • $statusTag" else hexText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = if (isModified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        ParameterResetIconButton(
            isModified = isModified,
            contentDescription = resetContentDescription,
            onClick = onReset,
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
