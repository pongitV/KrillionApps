package com.krillion.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.model.LibraryDisplayMode
import com.krillion.reader.model.LibrarySortOrder
import com.krillion.reader.model.ReaderShelf
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.online.HttpSource

/**
 * Aba "Prateleiras": exibe cada categoria/prateleira nomeada como uma estante física
 * estilizada com as capas das obras apoiadas sobre a prateleira.
 */
@Composable
fun ShelvesOverviewScreen(
    shelves: List<ReaderShelf>,
    works: List<ReaderWork>,
    sourceProvider: (Long) -> HttpSource?,
    onOpenShelf: (ReaderShelf) -> Unit,
    onCreateShelf: (String) -> Unit,
    onRenameShelf: (String, String) -> Unit,
    onDeleteShelf: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingShelf by remember { mutableStateOf<ReaderShelf?>(null) }

    if (shelves.isEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            KrillionEmptyState(
                icon = Icons.Outlined.CollectionsBookmark,
                title = appString(R.string.empty_shelves_title),
                subtitle = appString(R.string.empty_shelves_sub),
                actionLabel = appString(R.string.btn_new_shelf),
                onAction = { showCreateDialog = true },
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = krillionListPaddingWithDock(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(shelves.sortedBy { it.order }, key = { it.id }) { shelf ->
                val shelfWorks = remember(works, shelf.id) {
                    works.filter { shelf.id in it.shelfIds }.sortedByDescending { it.lastOpenedMillis }
                }
                VisualBookshelfCard(
                    shelf = shelf,
                    works = shelfWorks,
                    sourceProvider = sourceProvider,
                    onClick = { onOpenShelf(shelf) },
                    onRename = { renamingShelf = shelf },
                    onDelete = { onDeleteShelf(shelf.id) },
                )
            }
            item {
                KrillionBundledCard(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.btn_new_shelf),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ShelfNameDialog(
            title = appString(R.string.btn_new_shelf),
            initialName = "",
            onConfirm = { name ->
                onCreateShelf(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renamingShelf?.let { shelf ->
        ShelfNameDialog(
            title = appString(R.string.btn_rename_shelf),
            initialName = shelf.name,
            onConfirm = { next ->
                onRenameShelf(shelf.id, next)
                renamingShelf = null
            },
            onDismiss = { renamingShelf = null },
        )
    }
}

@Composable
private fun VisualBookshelfCard(
    shelf: ReaderShelf,
    works: List<ReaderWork>,
    sourceProvider: (Long) -> HttpSource?,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val unreadTotal = remember(works) { works.sumOf { it.unreadCount } }

    KrillionBundledCard(
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Placa com o nome da prateleira no padrão Krillion Bundled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KrillionIconBadge(
                    icon = Icons.Outlined.CollectionsBookmark,
                    size = 36.dp,
                    iconSize = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shelf.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = appString(R.string.label_shelf_meta, works.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (unreadTotal > 0) {
                    KrillionBadge(text = "$unreadTotal", highlighted = true)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = null)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(appString(R.string.btn_rename_shelf)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(appString(R.string.btn_remove)) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            // Obras em pé apoiadas na prateleira
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                if (works.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = appString(R.string.label_shelf_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        works.take(5).forEach { w ->
                            WorkCoverImage(
                                work = w,
                                source = sourceProvider(w.sourceId),
                                modifier = Modifier
                                    .width(58.dp)
                                    .height(86.dp)
                                    .shadow(4.dp, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                            )
                        }
                        if (works.size > 5) {
                            Box(
                                modifier = Modifier
                                    .height(86.dp)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+${works.size - 5}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Prancha visual da estante (efeito madeira / superfície elevada)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.95f),
                                MaterialTheme.colorScheme.surfaceContainerHighest,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.Black.copy(alpha = 0.14f)),
            )
        }
    }
}

/**
 * Visão interna de uma prateleira nomeada: mostra a coleção inteira conforme o modo de grade ou lista escolhido.
 */
@Composable
fun ShelfDetailScreen(
    shelf: ReaderShelf,
    allWorks: List<ReaderWork>,
    displayMode: LibraryDisplayMode,
    columns: Int,
    sortOrder: LibrarySortOrder,
    sourceProvider: (Long) -> HttpSource?,
    onOpenWork: (ReaderWork) -> Unit,
    onToggleWorkInShelf: (String) -> Unit,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onImportLocalToShelf: () -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    var showDisplayDialog by remember { mutableStateOf(false) }
    var showAssignDialog by remember { mutableStateOf(false) }
    val shelfWorks = remember(allWorks, shelf.id, sortOrder) {
        sortWorks(allWorks.filter { shelf.id in it.shelfIds }, sortOrder)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shelf.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = appString(R.string.label_shelf_meta, shelfWorks.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showAssignDialog = true }) {
                Icon(Icons.Outlined.LibraryAdd, contentDescription = appString(R.string.btn_assign_works))
            }
            IconButton(onClick = { showDisplayDialog = true }) {
                Icon(Icons.Outlined.GridView, contentDescription = appString(R.string.label_display_settings))
            }
        }

        if (shelfWorks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                KrillionEmptyState(
                    icon = Icons.Outlined.CollectionsBookmark,
                    title = appString(R.string.label_shelf_empty),
                    subtitle = appString(R.string.empty_shelf_detail_sub),
                    actionLabel = appString(R.string.btn_import_local),
                    onAction = onImportLocalToShelf,
                )
            }
        } else {
            WorkCollectionView(
                works = shelfWorks,
                displayMode = displayMode,
                columns = columns,
                sourceProvider = sourceProvider,
                onOpenWork = onOpenWork,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showDisplayDialog) {
        DisplayModeSortDialog(
            displayMode = displayMode,
            columns = columns,
            sortOrder = sortOrder,
            onDisplayModeChange = onDisplayModeChange,
            onColumnsChange = onColumnsChange,
            onSortOrderChange = onSortOrderChange,
            onDismiss = { showDisplayDialog = false },
        )
    }

    if (showAssignDialog) {
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text(appString(R.string.btn_assign_works)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                    items(allWorks.sortedBy { it.title.lowercase() }, key = { it.id }) { work ->
                        val checked = shelf.id in work.shelfIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleWorkInShelf(work.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { onToggleWorkInShelf(work.id) })
                            Text(
                                text = work.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssignDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}

@Composable
private fun ShelfNameDialog(
    title: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(appString(R.string.label_shelf_name)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim()) },
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_close)) }
        },
    )
}
