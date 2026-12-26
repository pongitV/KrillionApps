package com.krillion.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString

/**
 * Barra padrão de filtros editáveis da suíte Krillion, usando menu dropdown vertical
 * sem rolagem horizontal para acesso direto em até 2 toques.
 */
@Composable
fun KrillionEditableFilterBar(
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (label: String, rule: String) -> Unit,
    onUpdateFilter: (id: String, label: String, rule: String) -> Unit,
    onDeleteFilter: (id: String) -> Unit,
    onMoveFilter: ((id: String, delta: Int) -> Unit)? = null,
    onResetDefaults: (() -> Unit)? = null,
    showRuleField: Boolean = false,
    ruleHint: String = "",
    allLabel: String = appString(R.string.krillion_filter_all),
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    fillWidth: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var editingFilter by remember { mutableStateOf<KrillionFilterItem?>(null) }
    val chevronRotState = animateFloatAsState(
        targetValue = if (showFilterMenu) 180f else 0f,
        animationSpec = tween(180),
        label = "filter_chevron_rot",
    )

    val activeFilter = remember(filters, selectedFilterId) {
        filters.firstOrNull { it.id == selectedFilterId }
    }
    val menuOffsetY = with(LocalDensity.current) { 44.dp.roundToPx() }
    val triggerLabel = activeFilter?.label ?: allLabel

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingContent != null) {
                leadingContent()
            }

            Box(modifier = Modifier.weight(1f, fill = fillWidth)) {
            Surface(
                onClick = { showFilterMenu = true },
                shape = RoundedCornerShape(999.dp),
                color = if (activeFilter != null || fillWidth) {
                    accentColor.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (activeFilter != null || fillWidth) {
                        accentColor.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = (if (fillWidth) {
                    Modifier.fillMaxWidth().heightIn(min = 44.dp)
                } else {
                    Modifier.heightIn(min = 44.dp)
                })
                    .minimumInteractiveComponentSize()
                    .semantics { role = Role.DropdownList },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = triggerLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeFilter != null || fillWidth) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = fillWidth),
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        tint = if (activeFilter != null || fillWidth) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = chevronRotState.value },
                    )
                }
            }

            KrillionOriginMenu(
                expanded = showFilterMenu,
                onDismissRequest = { showFilterMenu = false },
                transformOrigin = TransformOrigin(0.12f, 0f),
                offset = IntOffset(0, menuOffsetY),
                modifier = Modifier.widthIn(min = 210.dp),
            ) {
                val allSelected = selectedFilterId == null
                DropdownMenuItem(
                    text = {
                        Text(
                            text = allLabel,
                            color = if (allSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    leadingIcon = {
                        if (allSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    onClick = {
                        showFilterMenu = false
                        onSelectFilter(null)
                    },
                )

                filters.forEach { filter ->
                    val isSelected = selectedFilterId == filter.id
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = filter.label,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        onClick = {
                            showFilterMenu = false
                            onSelectFilter(if (isSelected) null else filter.id)
                        },
                    )
                }

                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text(appString(R.string.krillion_filter_new)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showFilterMenu = false
                        showCreateDialog = true
                    },
                )

                DropdownMenuItem(
                    text = { Text(appString(R.string.krillion_filter_manage)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showFilterMenu = false
                        showManageDialog = true
                    },
                )
            }
        }

            if (selectedFilterId != null) {
                IconButton(
                    onClick = { onSelectFilter(null) },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = appString(R.string.krillion_search_clear),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (trailingContent != null) {
            trailingContent()
        }
    }

    if (showCreateDialog) {
        KrillionFilterEditorDialog(
            title = appString(R.string.krillion_filter_new),
            initialLabel = "",
            initialRule = "",
            showRuleField = showRuleField,
            ruleHint = ruleHint,
            onConfirm = { label, rule ->
                onCreateFilter(label, rule)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    val targetEdit = editingFilter
    if (targetEdit != null) {
        KrillionFilterEditorDialog(
            title = appString(R.string.krillion_filter_edit),
            initialLabel = targetEdit.label,
            initialRule = targetEdit.rule,
            showRuleField = showRuleField,
            ruleHint = ruleHint,
            onConfirm = { label, rule ->
                onUpdateFilter(targetEdit.id, label, rule)
                editingFilter = null
            },
            onDismiss = { editingFilter = null },
        )
    }

    if (showManageDialog) {
        KrillionManageFiltersDialog(
            filters = filters,
            showRuleField = showRuleField,
            ruleHint = ruleHint,
            onCreateFilter = onCreateFilter,
            onEditFilter = { editingFilter = it },
            onDeleteFilter = { id ->
                if (selectedFilterId == id) onSelectFilter(null)
                onDeleteFilter(id)
            },
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetDefaults,
            onDismiss = { showManageDialog = false },
        )
    }
}

@Composable
private fun KrillionManageFiltersDialog(
    filters: List<KrillionFilterItem>,
    showRuleField: Boolean,
    ruleHint: String,
    onCreateFilter: (label: String, rule: String) -> Unit,
    onEditFilter: (KrillionFilterItem) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: ((String, Int) -> Unit)?,
    onResetDefaults: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var quickLabel by remember { mutableStateOf("") }
    var quickRule by remember { mutableStateOf("") }
    var pendingDeleteFilter by remember { mutableStateOf<KrillionFilterItem?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.krillion_filter_manage), fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = quickLabel,
                    onValueChange = { quickLabel = it },
                    singleLine = true,
                    label = { Text(appString(R.string.krillion_filter_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showRuleField) {
                    OutlinedTextField(
                        value = quickRule,
                        onValueChange = { quickRule = it },
                        singleLine = true,
                        label = { Text(appString(R.string.krillion_filter_rule_label)) },
                        placeholder = if (ruleHint.isNotBlank()) {
                            { Text(ruleHint) }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onResetDefaults != null) {
                        TextButton(onClick = onResetDefaults) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.krillion_filter_reset_defaults))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Button(
                        onClick = {
                            if (quickLabel.isNotBlank()) {
                                onCreateFilter(quickLabel, quickRule)
                                quickLabel = ""
                                quickRule = ""
                            }
                        },
                        enabled = quickLabel.isNotBlank(),
                    ) {
                        Text(appString(R.string.krillion_btn_add))
                    }
                }

                if (filters.isEmpty()) {
                    Text(
                        text = appString(R.string.krillion_filter_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        filters.forEachIndexed { index, filter ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (showRuleField && filter.rule.isNotBlank()) {
                                        Text(
                                            text = filter.rule,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (onMoveFilter != null) {
                                    IconButton(
                                        onClick = { onMoveFilter(filter.id, -1) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ArrowUpward,
                                            contentDescription = appString(R.string.krillion_cd_move_up),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveFilter(filter.id, 1) },
                                        enabled = index < filters.lastIndex,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ArrowDownward,
                                            contentDescription = appString(R.string.krillion_cd_move_down),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditFilter(filter) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = appString(R.string.krillion_filter_edit),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteFilter = filter },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.krillion_filter_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.krillion_btn_close))
            }
        },
    )

    pendingDeleteFilter?.let { target ->
        KrillionConfirmDialog(
            title = appString(R.string.krillion_filter_delete_confirm_title),
            message = appString(R.string.krillion_filter_delete_confirm_msg, target.label),
            onConfirm = {
                onDeleteFilter(target.id)
                pendingDeleteFilter = null
            },
            onDismiss = { pendingDeleteFilter = null },
        )
    }
}

@Composable
private fun KrillionFilterEditorDialog(
    title: String,
    initialLabel: String,
    initialRule: String,
    showRuleField: Boolean,
    ruleHint: String,
    onConfirm: (label: String, rule: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var rule by remember(initialRule) { mutableStateOf(initialRule) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text(appString(R.string.krillion_filter_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showRuleField) {
                    OutlinedTextField(
                        value = rule,
                        onValueChange = { rule = it },
                        singleLine = true,
                        label = { Text(appString(R.string.krillion_filter_rule_label)) },
                        placeholder = if (ruleHint.isNotBlank()) {
                            { Text(ruleHint) }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, rule) },
                enabled = label.isNotBlank(),
            ) {
                Text(appString(R.string.krillion_btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.krillion_btn_cancel))
            }
        },
    )
}
