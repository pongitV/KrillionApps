package com.krillion.notes.ui

import com.krillion.notes.ui.*
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.notes.data.NotesMarkdownVaultSync
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.notes.data.NotesUserPreferences
import com.krillion.notes.model.ChecklistItem
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteFilterEngine
import com.krillion.notes.model.NoteGraphEngine
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NotePinHasher
import com.krillion.notes.model.NoteSortOrder
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import com.krillion.notes.ui.DrawingCanvas
import com.krillion.notes.ui.EditorMode
import com.krillion.notes.ui.NoteEditorScreen
import com.krillion.notes.ui.PageBackgroundCanvas
import com.krillion.notes.ui.labelRes
import com.krillion.notes.ui.resolvedColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import com.krillion.notes.*
import com.krillion.notes.R
import com.krillion.core.designsystem.R as DesignR

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoldersListScreen(
    folders: List<NoteFolder>,
    notes: List<NoteItem>,
    allFilters: List<String>,
    selectedFolderId: String?,
    selectedTag: String?,
    onSelectAll: () -> Unit,
    onSelectTag: (String?) -> Unit,
    onCreateFilter: () -> Unit,
    onCreateFilterDirect: (String) -> Unit,
    onRenameFilterDirect: (String, String) -> Unit,
    onDeleteFilterDirect: (String) -> Unit,
    onMoveFilterDirect: (String, Int) -> Unit,
    onManageFilters: () -> Unit,
    onSelectFolder: (NoteFolder) -> Unit,
    onCreateFolder: () -> Unit,
    onAssignFilters: (NoteFolder) -> Unit,
    onEditFolder: (NoteFolder) -> Unit,
    onDeleteFolder: (NoteFolder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeNotes = remember(notes) { notes.filterNot { it.isTrashed } }

    Column(modifier = modifier) {
        // Removido filtro não padrão e padding excessivo na aba Books
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = krillionListPaddingWithDock(PaddingValues(horizontal = 16.dp, vertical = 8.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "shortcut_all") {
                FolderShortcutRow(
                    title = appString(R.string.filter_all),
                    count = activeNotes.size,
                    icon = Icons.Outlined.Description,
                    selected = selectedFolderId == null && selectedTag == null,
                    onClick = onSelectAll,
                )
            }

            item(key = "my_folders_header") {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    KrillionSectionHeader(title = appString(R.string.folders_my_folders))
                    TextButton(onClick = onCreateFolder) {
                        Icon(Icons.Outlined.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.filter_new_folder))
                    }
                }
            }

            if (folders.isEmpty()) {
                item(key = "folders_empty") {
                    KrillionEmptyState(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = appString(R.string.folders_empty_title),
                        subtitle = appString(R.string.folders_empty_sub),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                    )
                }
            } else {
                val bundleAccents = listOf(
                    androidx.compose.ui.graphics.Color(0xFFFF7222),
                    androidx.compose.ui.graphics.Color(0xFF64B5F6),
                    androidx.compose.ui.graphics.Color(0xFF66BB6A),
                    androidx.compose.ui.graphics.Color(0xFFFFB74D),
                    androidx.compose.ui.graphics.Color(0xFFBA68C8),
                    androidx.compose.ui.graphics.Color(0xFF4DD0E1),
                )
                val rows = folders.chunked(2)
                items(rows.size, key = { idx -> "bundle_row_${rows[idx].first().id}" }) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEachIndexed { colIdx, folder ->
                            val count = activeNotes.count { it.folderId == folder.id }
                            val isSelected = selectedFolderId == folder.id
                            val accent = bundleAccents[(rowIdx * 2 + colIdx) % bundleAccents.size]
                            KrillionBundledCard(
                                onClick = { onSelectFolder(folder) },
                                selected = isSelected,
                                accentColor = accent,
                                accentStripeColor = accent,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        KrillionIconBadge(
                                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                                            tint = accent,
                                            size = 38.dp,
                                            iconSize = 19.dp,
                                        )
                                        KrillionBadge(
                                            text = "$count",
                                            accentColor = accent,
                                            showDot = true,
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = appString(R.string.folders_note_count, count),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (folder.tags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            folder.tags.take(2).forEach { tag ->
                                                KrillionBadge(text = "#$tag", accentColor = accent)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        IconButton(
                                            onClick = { onAssignFilters(folder) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Label,
                                                contentDescription = appString(R.string.cd_folder_filters),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onEditFolder(folder) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = appString(R.string.cd_edit_folder),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteFolder(folder) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = appString(R.string.cd_delete_folder),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FolderShortcutRow(
    title: String,
    count: Int,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AssignFolderFiltersDialog(
    folder: NoteFolder,
    availableFilters: List<String>,
    onUpdateTags: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val allOptions = remember(availableFilters, folder.tags) {
        (availableFilters + folder.tags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${appString(R.string.dialog_folder_filters)}: ${folder.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KrillionActionInputBar(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = appString(R.string.dialog_tags_hint),
                    actionContentDescription = appString(R.string.btn_add),
                    onSubmit = {
                        val clean = input.trim().removePrefix("#")
                        if (clean.isNotEmpty() &&
                            folder.tags.none { it.equals(clean, ignoreCase = true) }
                        ) {
                            onUpdateTags(folder.tags + clean)
                        }
                        input = ""
                    },
                )
                if (allOptions.isEmpty()) {
                    Text(
                        text = appString(R.string.filters_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allOptions.forEach { option ->
                            val isAssigned = folder.tags.any { it.equals(option, ignoreCase = true) }
                            FilterChip(
                                selected = isAssigned,
                                onClick = {
                                    val updated = if (isAssigned) {
                                        folder.tags.filterNot { it.equals(option, ignoreCase = true) }
                                    } else {
                                        folder.tags + option
                                    }
                                    onUpdateTags(updated)
                                },
                                label = { Text("#$option") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.cd_close)) }
        },
    )
}

@Composable
internal fun ManageFiltersDialog(
    filters: List<String>,
    onCreateFilter: (String) -> Unit,
    onRenameClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_manage_filters)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KrillionActionInputBar(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = appString(R.string.dialog_tags_hint),
                    actionContentDescription = appString(R.string.btn_add),
                    onSubmit = {
                        if (input.isNotBlank()) {
                            onCreateFilter(input.trim())
                            input = ""
                        }
                    },
                )
                if (filters.isEmpty()) {
                    Text(
                        text = appString(R.string.filters_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        filters.forEach { filter ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#$filter",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { onRenameClick(filter) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = appString(R.string.btn_rename),
                                    )
                                }
                                IconButton(onClick = { onDeleteClick(filter) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.btn_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.cd_close)) }
        },
    )
}
