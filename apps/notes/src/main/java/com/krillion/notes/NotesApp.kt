package com.krillion.notes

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
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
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
import androidx.compose.foundation.shape.CircleShape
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
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSettingsCard
import com.krillion.core.designsystem.components.KrillionSwipeCard
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.krillionPressScale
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

enum class NotesTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    NOTES(
        labelRes = R.string.tab_notes,
        selectedIcon = Icons.Rounded.Description,
        unselectedIcon = Icons.Outlined.Description,
    ),
    FOLDERS(
        labelRes = R.string.tab_folders,
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    GRAPH(
        labelRes = R.string.graph_title,
        selectedIcon = Icons.Outlined.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
    ),
    TRASH(
        labelRes = R.string.tab_trash,
        selectedIcon = Icons.Rounded.Delete,
        unselectedIcon = Icons.Outlined.DeleteOutline,
    ),
}

@Composable
fun NotesApp(
    appState: KrillionAppState,
    database: NotesDatabase,
    userPrefs: NotesUserPreferences,
    allFilters: List<String>,
    selectedTab: NotesTab,
    onSelectTab: (NotesTab) -> Unit,
    editingNote: NoteItem?,
    initialEditorMode: EditorMode,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    selectedFolderId: String?,
    onSelectFolderId: (String?) -> Unit,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    pinnedOnly: Boolean,
    onSelectPinnedOnly: (Boolean) -> Unit,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenNote: (NoteItem, EditorMode) -> Unit,
    onCloseEditor: (NoteItem) -> Unit,
    onAutoSaveNote: suspend (NoteItem) -> Unit,
    onDuplicateNote: (NoteItem) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onTogglePin: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSetFolderTags: (String, List<String>) -> Unit,
    onCreateFilter: (String) -> Unit,
    onRenameFilter: (String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onUpsertTemplate: (NoteTemplateItem) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onCopyAttachment: suspend (android.net.Uri) -> String?,
    onDefaultTemplateChange: (PageTemplate) -> Unit,
    onGridViewChange: (Boolean) -> Unit,
    onSortOrderChange: (NoteSortOrder) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Int,
) {
    val scope = rememberCoroutineScope()
    if (editingNote != null) {
        NoteEditorScreen(
            initialNote = editingNote,
            initialMode = initialEditorMode,
            folders = database.folders,
            allNotes = database.notes,
            templates = database.templates,
            availableFilters = allFilters,
            onCopyAttachment = onCopyAttachment,
            onAutoSave = onAutoSaveNote,
            onDuplicate = onDuplicateNote,
            onUpsertTemplate = onUpsertTemplate,
            onDeleteTemplate = onDeleteTemplate,
            onOpenLinkedNote = { targetTitle ->
                scope.launch {
                    val existing = database.notes.firstOrNull {
                        !it.isTrashed && it.title.equals(targetTitle.trim(), ignoreCase = true)
                    }
                    if (existing != null) {
                        onOpenNote(existing, EditorMode.TEXT)
                    } else {
                        val created = NoteItem(
                            title = targetTitle.trim(),
                            folderId = selectedFolderId,
                            pageTemplate = userPrefs.defaultPageTemplate,
                        )
                        onAutoSaveNote(created)
                        onOpenNote(created, EditorMode.TEXT)
                    }
                }
            },
            onMoveToTrash = { noteId ->
                onMoveToTrash(noteId)
                onCloseEditor(editingNote.copy(isTrashed = true))
            },
            onBack = onCloseEditor,
        )
        return
    }

    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "notes") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = userPrefs.isGridView,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = userPrefs.sortOrder.name,
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }

    // Sincroniza notas de contatos salvas pelo Krillion Phone em Documents/KrillionNotes/Contacts/
    var diskContactNotes by remember { mutableStateOf<Pair<NoteFolder?, List<NoteItem>>>(null to emptyList()) }
    LaunchedEffect(selectedTab) {
        if (selectedTab == NotesTab.NOTES || selectedTab == NotesTab.FOLDERS) {
            diskContactNotes = NotesMarkdownVaultSync.readContactNotesFromDisk(context, database.folders)
        }
    }
    val mergedFolders = remember(database.folders, diskContactNotes) {
        val cBook = diskContactNotes.first
        if (cBook != null && database.folders.none { it.name.equals("Contacts", ignoreCase = true) }) {
            database.folders + cBook
        } else {
            database.folders
        }
    }
    val mergedNotes = remember(database.notes, diskContactNotes) {
        val existingIds = database.notes.mapTo(HashSet()) { it.id }
        database.notes + diskContactNotes.second.filter { it.id !in existingIds }
    }

    var showSortMenu by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<NoteFolder?>(null) }
    var assigningFiltersFolder by remember { mutableStateOf<NoteFolder?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<NoteFolder?>(null) }
    var showCreateFilterDialog by remember { mutableStateOf(false) }
    var showManageFiltersDialog by remember { mutableStateOf(false) }
    var renamingFilter by remember { mutableStateOf<String?>(null) }
    var confirmDeleteFilter by remember { mutableStateOf<String?>(null) }
    var confirmTrashNote by remember { mutableStateOf<NoteItem?>(null) }
    var confirmDeleteNoteForever by remember { mutableStateOf<NoteItem?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var unlockingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showDefaultTemplateDialog by remember { mutableStateOf(false) }
    var useRegexSearch by remember { mutableStateOf(false) }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val lastImportedCount = remember { java.util.concurrent.atomic.AtomicInteger(0) }
    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = onExportBackupJson,
        onImportJson = { json ->
            lastImportedCount.set(onImportBackupJson(json))
            true
        },
        onExportFinished = { ok ->
            showMessage(
                appResources.getString(
                    if (ok) R.string.msg_backup_saved else R.string.msg_export_error,
                ),
            )
        },
        onImportFinished = { ok ->
            if (ok) {
                showMessage(appResources.getString(R.string.msg_backup_restored, lastImportedCount.get()))
            } else {
                showMessage(appResources.getString(R.string.msg_backup_invalid))
            }
        },
    )

    BackHandler(enabled = fabExpanded) {
        fabExpanded = false
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && !fabExpanded,
    )

    val isTrashTab = selectedTab == NotesTab.TRASH
    val filteredNotes = remember(
        mergedNotes,
        mergedFolders,
        searchQuery,
        useRegexSearch,
        selectedFolderId,
        selectedTag,
        pinnedOnly,
        isTrashTab,
        userPrefs.sortOrder,
    ) {
        NoteFilterEngine.filterAndSort(
            notes = mergedNotes,
            query = searchQuery,
            folderId = selectedFolderId,
            tag = selectedTag,
            pinnedOnly = pinnedOnly,
            showTrash = isTrashTab,
            sortOrder = userPrefs.sortOrder,
            folders = mergedFolders,
            useRegex = useRegexSearch,
        )
    }

    val isSearchRegexValid = remember(searchQuery, useRegexSearch) {
        NoteFilterEngine.isValidRegex(searchQuery, useRegexSearch)
    }
    val totalSearchMatches = remember(filteredNotes, searchQuery, useRegexSearch) {
        if (searchQuery.isBlank()) 0
        else filteredNotes.sumOf { NoteFilterEngine.countMatches(it, searchQuery, useRegexSearch) }
    }

    val filteredFolders = remember(mergedFolders, selectedTag) {
        NoteFilterEngine.filterFolders(mergedFolders, selectedTag)
    }

    val activeFolder = remember(mergedFolders, selectedFolderId) {
        mergedFolders.find { it.id == selectedFolderId }
    }

    val navItems = NotesTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx ->
            fabExpanded = false
            onSelectTab(NotesTab.entries[idx])
        },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            KrillionTopAppBar(
                title = when (selectedTab) {
                    NotesTab.NOTES -> appString(R.string.app_name)
                    NotesTab.FOLDERS -> appString(R.string.tab_folders)
                    NotesTab.GRAPH -> appString(R.string.graph_title)
                    NotesTab.TRASH -> appString(R.string.tab_trash)
                },
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                onOpenGridSort = if (selectedTab == NotesTab.NOTES || selectedTab == NotesTab.TRASH) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen && !(selectedTab == NotesTab.NOTES && searchActive)) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx ->
                        fabExpanded = false
                        onSelectTab(NotesTab.entries[idx])
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab == NotesTab.NOTES && !searchActive) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedVisibility(visible = fabExpanded) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickCreateMiniFab(
                                label = appString(R.string.fab_new_sketch),
                                icon = Icons.Outlined.Brush,
                                onClick = {
                                    fabExpanded = false
                                    onOpenNote(
                                        NoteItem(
                                            folderId = selectedFolderId,
                                            tags = selectedTag?.let { listOf(it) } ?: emptyList(),
                                            pageTemplate = userPrefs.defaultPageTemplate,
                                        ),
                                        EditorMode.DRAW,
                                    )
                                },
                            )
                            QuickCreateMiniFab(
                                label = appString(R.string.fab_new_checklist),
                                icon = Icons.Outlined.CheckBox,
                                onClick = {
                                    fabExpanded = false
                                    onOpenNote(
                                        NoteItem(
                                            folderId = selectedFolderId,
                                            tags = selectedTag?.let { listOf(it) } ?: emptyList(),
                                            pageTemplate = userPrefs.defaultPageTemplate,
                                            checklist = listOf(ChecklistItem(text = "")),
                                        ),
                                        EditorMode.TEXT,
                                    )
                                },
                            )
                            QuickCreateMiniFab(
                                label = appString(R.string.fab_new_note),
                                icon = Icons.AutoMirrored.Outlined.NoteAdd,
                                onClick = {
                                    fabExpanded = false
                                    onOpenNote(
                                        NoteItem(
                                            folderId = selectedFolderId,
                                            tags = selectedTag?.let { listOf(it) } ?: emptyList(),
                                            pageTemplate = userPrefs.defaultPageTemplate,
                                        ),
                                        EditorMode.TEXT,
                                    )
                                },
                            )
                        }
                    }
                    KrillionPrimaryFab(
                        icon = if (fabExpanded) Icons.Outlined.Close else Icons.Outlined.Add,
                        contentDescription = appString(R.string.fab_new_note),
                        onClick = { fabExpanded = !fabExpanded },
                    )
                }
            } else if (!showSettingsScreen && selectedTab == NotesTab.FOLDERS) {
                KrillionPrimaryFab(
                    icon = Icons.Outlined.BookmarkAdd,
                    contentDescription = appString(R.string.filter_new_folder),
                    onClick = { showCreateFolderDialog = true },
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
                    KrillionSettingsGroupRows(title = appString(R.string.section_notes_prefs)) {
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_default_template),
                            subtitle = appString(userPrefs.defaultPageTemplate.labelRes()),
                            icon = Icons.Outlined.Description,
                            onClick = { showDefaultTemplateDialog = true },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_backup_title),
                            subtitle = appString(R.string.pref_backup_sub),
                            icon = Icons.Outlined.Backup,
                            onClick = { backupLaunchers.launchExport("krillion-notes-backup.json") },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_restore_title),
                            subtitle = appString(R.string.pref_restore_sub),
                            icon = Icons.Outlined.RestorePage,
                            onClick = {
                                backupLaunchers.launchImport()
                            },
                        )
                    }
                },
            )
        } else if (activeTab == NotesTab.GRAPH) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
                ObsidianGraphTab(
                    notes = mergedNotes.filterNot { it.isTrashed },
                    onOpenNote = { note -> onOpenNote(note, EditorMode.TEXT) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding.withoutBottom()),
                )
            }
        } else if (activeTab == NotesTab.FOLDERS) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
                FoldersListScreen(
                folders = filteredFolders,
                notes = mergedNotes,
                allFilters = allFilters,
                selectedFolderId = selectedFolderId,
                selectedTag = selectedTag,
                onSelectAll = {
                    onSelectTag(null)
                    onSelectFolderId(null)
                    onSelectPinnedOnly(false)
                    onSelectTab(NotesTab.NOTES)
                },
                onSelectTag = onSelectTag,
                onCreateFilter = { showCreateFilterDialog = true },
                onCreateFilterDirect = onCreateFilter,
                onRenameFilterDirect = onRenameFilter,
                onDeleteFilterDirect = onDeleteFilter,
                onMoveFilterDirect = onMoveFilter,
                onManageFilters = { showManageFiltersDialog = true },
                onSelectFolder = { folder ->
                    onSelectPinnedOnly(false)
                    onSelectFolderId(folder.id)
                    onSelectTab(NotesTab.NOTES)
                },
                onCreateFolder = { showCreateFolderDialog = true },
                onAssignFilters = { folder -> assigningFiltersFolder = folder },
                onEditFolder = { folder -> editingFolder = folder },
                onDeleteFolder = { folder -> confirmDeleteFolder = folder },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding.withoutBottom()),
            )
            }
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding.withoutBottom()),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    KrillionActiveSearchChip(
                        query = searchQuery,
                        onOpenSearch = { onSearchActiveChange(true) },
                        onClear = { onSearchQueryChange("") },
                    )
                    if (searchQuery.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { useRegexSearch = !useRegexSearch },
                                shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
                                color = if (useRegexSearch) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Text(
                                    text = appString(R.string.search_regex_mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (useRegexSearch) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = if (!isSearchRegexValid) {
                                    appString(R.string.search_regex_invalid)
                                } else {
                                    appResources.getString(R.string.search_matches_fmt, totalSearchMatches)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!isSearchRegexValid) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    if (selectedTab == NotesTab.NOTES) {
                    // Fixed "All" + "Pinned" chips with custom filters kept inside a clean dropdown
                    FiltersTopBar(
                        isAllSelected = !pinnedOnly && selectedTag == null && selectedFolderId == null,
                        pinnedOnly = pinnedOnly,
                        showPinnedChip = true,
                        selectedTag = selectedTag,
                        allFilters = allFilters,
                        activeFolder = activeFolder,
                        onSelectAll = {
                            onSelectPinnedOnly(false)
                            onSelectTag(null)
                            onSelectFolderId(null)
                        },
                        onTogglePinned = { onSelectPinnedOnly(!pinnedOnly) },
                        onSelectTag = onSelectTag,
                        onClearFolder = { onSelectFolderId(null) },
                        onCreateFilter = { showCreateFilterDialog = true },
                        onCreateFilterDirect = onCreateFilter,
                        onRenameFilterDirect = onRenameFilter,
                        onDeleteFilterDirect = onDeleteFilter,
                        onMoveFilterDirect = onMoveFilter,
                        onManageFilters = { showManageFiltersDialog = true },
                    )
                }

                if (isTrashTab && filteredNotes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        KrillionHoldToConfirmButton(
                            label = appString(R.string.btn_empty_trash),
                            onConfirmed = onEmptyTrash,
                            icon = Icons.Outlined.DeleteSweep,
                        )
                    }
                }

                if (filteredNotes.isEmpty()) {
                    val (titleRes, subRes) = when {
                        isTrashTab -> R.string.empty_trash_title to R.string.empty_trash_sub
                        searchQuery.isNotBlank() || selectedTag != null || selectedFolderId != null || pinnedOnly -> {
                            R.string.empty_search_title to R.string.empty_search_sub
                        }
                        else -> R.string.empty_notes_title to R.string.empty_notes_sub
                    }
                    KrillionEmptyState(
                        icon = if (isTrashTab) Icons.Outlined.DeleteOutline else Icons.Outlined.Description,
                        title = appString(titleRes),
                        subtitle = appString(subRes),
                        modifier = Modifier.weight(1f),
                    )
                } else if (gridSort.isGrid) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                        contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .krillionScrollVelocityTilt(maxDegrees = 2.4f),
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            KrillionSwipeCard(
                                enabled = !isTrashTab,
                                onSwipeStartToEnd = { onTogglePin(note.id) },
                                onSwipeEndToStart = { confirmTrashNote = note },
                                startToEndIcon = Icons.Outlined.PushPin,
                                endToStartIcon = Icons.Outlined.DeleteOutline,
                            ) {
                                NoteSummaryCard(
                                    note = note,
                                    showTrashActions = isTrashTab,
                                    onClick = {
                                        if (isTrashTab) {
                                            onRestoreNote(note.id)
                                        } else if (note.isLocked) {
                                            unlockingNote = note
                                        } else {
                                            onOpenNote(note, EditorMode.TEXT)
                                        }
                                    },
                                    onTogglePin = { onTogglePin(note.id) },
                                    onMoveToTrash = { confirmTrashNote = note },
                                    onRestore = { onRestoreNote(note.id) },
                                    onDeleteForever = { confirmDeleteNoteForever = note },
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .krillionScrollVelocityTilt(maxDegrees = 2.4f),
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            KrillionSwipeCard(
                                enabled = !isTrashTab,
                                onSwipeStartToEnd = { onTogglePin(note.id) },
                                onSwipeEndToStart = { confirmTrashNote = note },
                                startToEndIcon = Icons.Outlined.PushPin,
                                endToStartIcon = Icons.Outlined.DeleteOutline,
                            ) {
                                NoteSummaryCard(
                                    note = note,
                                    showTrashActions = isTrashTab,
                                    onClick = {
                                        if (isTrashTab) {
                                            onRestoreNote(note.id)
                                        } else if (note.isLocked) {
                                            unlockingNote = note
                                        } else {
                                            onOpenNote(note, EditorMode.TEXT)
                                        }
                                    },
                                    onTogglePin = { onTogglePin(note.id) },
                                    onMoveToTrash = { confirmTrashNote = note },
                                    onRestore = { onRestoreNote(note.id) },
                                    onDeleteForever = { confirmDeleteNoteForever = note },
                                )
                            }
                        }
                    }
                }
                }
                AnimatedVisibility(
                    visible = !fabExpanded,
                    enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                    exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(
                        end = if (searchActive) 0.dp else 16.dp,
                        bottom = if (searchActive) 0.dp else 84.dp,
                    ),
                ) {
                    KrillionExpandableSearchFab(
                        expanded = searchActive,
                        query = searchQuery,
                        placeholder = appString(R.string.search_hint),
                        onExpandedChange = onSearchActiveChange,
                        onQueryChange = onSearchQueryChange,
                    )
                }
                AnimatedVisibility(
                    visible = fabExpanded,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.52f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { fabExpanded = false },
                    )
                }
            }
            }
        }
        }
    }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = NoteSortOrder.entries.map { order ->
                KrillionSortOption(order.name, appString(order.labelRes()))
            },
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
                onGridViewChange(next.isGrid)
                runCatching { NoteSortOrder.valueOf(next.sortFieldId) }.getOrNull()?.let(onSortOrderChange)
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    if (showCreateFolderDialog) {
        SingleNameDialog(
            title = appString(R.string.dialog_new_folder),
            label = appString(R.string.dialog_folder_name),
            initialName = "",
            onConfirm = { name ->
                onCreateFolder(name)
                showCreateFolderDialog = false
            },
            onDismiss = { showCreateFolderDialog = false },
        )
    }

    editingFolder?.let { folder ->
        SingleNameDialog(
            title = appString(R.string.dialog_rename_folder),
            label = appString(R.string.dialog_folder_name),
            initialName = folder.name,
            onConfirm = { newName ->
                onRenameFolder(folder.id, newName)
                editingFolder = null
            },
            onDismiss = { editingFolder = null },
        )
    }

    assigningFiltersFolder?.let { targetFolder ->
        val currentFolder = database.folders.find { it.id == targetFolder.id }
            ?: targetFolder
        AssignFolderFiltersDialog(
            folder = currentFolder,
            availableFilters = allFilters,
            onUpdateTags = { updatedTags ->
                onSetFolderTags(currentFolder.id, updatedTags)
            },
            onDismiss = { assigningFiltersFolder = null },
        )
    }

    confirmDeleteFolder?.let { folder ->
        ConfirmActionDialog(
            title = appString(R.string.confirm_delete_folder_title),
            message = appString(R.string.confirm_delete_folder_msg, folder.name),
            confirmLabel = appString(R.string.btn_delete),
            isDestructive = true,
            onConfirm = {
                if (selectedFolderId == folder.id) onSelectFolderId(null)
                onDeleteFolder(folder.id)
                confirmDeleteFolder = null
            },
            onDismiss = { confirmDeleteFolder = null },
        )
    }

    if (showCreateFilterDialog) {
        SingleNameDialog(
            title = appString(R.string.dialog_new_filter),
            label = appString(R.string.dialog_filter_name),
            initialName = "",
            onConfirm = { name ->
                val clean = name.trim().removePrefix("#")
                if (clean.isNotEmpty()) {
                    onCreateFilter(clean)
                }
                showCreateFilterDialog = false
            },
            onDismiss = { showCreateFilterDialog = false },
        )
    }

    if (showManageFiltersDialog) {
        ManageFiltersDialog(
            filters = allFilters,
            onCreateFilter = onCreateFilter,
            onRenameClick = { filter -> renamingFilter = filter },
            onDeleteClick = { filter -> confirmDeleteFilter = filter },
            onDismiss = { showManageFiltersDialog = false },
        )
    }

    renamingFilter?.let { oldFilter ->
        SingleNameDialog(
            title = appString(R.string.dialog_rename_filter),
            label = appString(R.string.dialog_filter_name),
            initialName = oldFilter,
            onConfirm = { newName ->
                val clean = newName.trim().removePrefix("#")
                if (clean.isNotEmpty()) {
                    onRenameFilter(oldFilter, clean)
                    if (selectedTag.equals(oldFilter, ignoreCase = true)) {
                        onSelectTag(clean)
                    }
                }
                renamingFilter = null
            },
            onDismiss = { renamingFilter = null },
        )
    }

    confirmDeleteFilter?.let { targetFilter ->
        ConfirmActionDialog(
            title = appString(R.string.confirm_delete_filter_title),
            message = appString(R.string.confirm_delete_filter_msg, targetFilter),
            confirmLabel = appString(R.string.btn_delete),
            isDestructive = true,
            onConfirm = {
                if (selectedTag.equals(targetFilter, ignoreCase = true)) {
                    onSelectTag(null)
                }
                onDeleteFilter(targetFilter)
                confirmDeleteFilter = null
            },
            onDismiss = { confirmDeleteFilter = null },
        )
    }

    confirmTrashNote?.let { note ->
        val displayTitle = note.title.ifBlank { appString(R.string.note_untitled) }
        ConfirmActionDialog(
            title = appString(R.string.confirm_trash_note_title),
            message = appString(R.string.confirm_trash_note_msg, displayTitle),
            confirmLabel = appString(R.string.btn_delete),
            isDestructive = false,
            onConfirm = {
                onMoveToTrash(note.id)
                confirmTrashNote = null
            },
            onDismiss = { confirmTrashNote = null },
        )
    }

    confirmDeleteNoteForever?.let { note ->
        val displayTitle = note.title.ifBlank { appString(R.string.note_untitled) }
        ConfirmActionDialog(
            title = appString(R.string.confirm_delete_note_title),
            message = appString(R.string.confirm_delete_note_msg, displayTitle),
            confirmLabel = appString(R.string.btn_delete_forever),
            isDestructive = true,
            onConfirm = {
                onDeletePermanently(note.id)
                confirmDeleteNoteForever = null
            },
            onDismiss = { confirmDeleteNoteForever = null },
        )
    }

    if (confirmEmptyTrash) {
        ConfirmActionDialog(
            title = appString(R.string.confirm_empty_trash_title),
            message = appString(R.string.confirm_empty_trash_msg),
            confirmLabel = appString(R.string.btn_empty_trash),
            isDestructive = true,
            onConfirm = {
                onEmptyTrash()
                confirmEmptyTrash = false
            },
            onDismiss = { confirmEmptyTrash = false },
        )
    }

    unlockingNote?.let { note ->
        UnlockPinDialog(
            note = note,
            onUnlocked = {
                unlockingNote = null
                onOpenNote(note, EditorMode.TEXT)
            },
            onDismiss = { unlockingNote = null },
        )
    }

    if (showDefaultTemplateDialog) {
        DefaultTemplateDialog(
            selected = userPrefs.defaultPageTemplate,
            onSelect = { tpl ->
                onDefaultTemplateChange(tpl)
                showDefaultTemplateDialog = false
            },
            onDismiss = { showDefaultTemplateDialog = false },
        )
    }
}

@Composable
private fun FiltersTopBar(
    isAllSelected: Boolean,
    pinnedOnly: Boolean,
    showPinnedChip: Boolean,
    selectedTag: String?,
    allFilters: List<String>,
    activeFolder: NoteFolder?,
    onSelectAll: () -> Unit,
    onTogglePinned: () -> Unit,
    onSelectTag: (String?) -> Unit,
    onClearFolder: () -> Unit,
    onCreateFilter: () -> Unit,
    onCreateFilterDirect: (String) -> Unit,
    onRenameFilterDirect: (String, String) -> Unit,
    onDeleteFilterDirect: (String) -> Unit,
    onMoveFilterDirect: (String, Int) -> Unit,
    onManageFilters: () -> Unit,
) {
    val filterItems = remember(allFilters) {
        allFilters.map { KrillionFilterItem(id = it, label = "#$it") }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        KrillionEditableFilterBar(
            filters = filterItems,
            selectedFilterId = if (isAllSelected) null else selectedTag,
            onSelectFilter = { id ->
                if (id == null) onSelectAll() else onSelectTag(id)
            },
            onCreateFilter = { label, _ -> onCreateFilterDirect(label.removePrefix("#")) },
            onUpdateFilter = { oldId, newLabel, _ ->
                val clean = newLabel.removePrefix("#").trim()
                onRenameFilterDirect(oldId, clean)
                if (selectedTag.equals(oldId, ignoreCase = true) && clean.isNotEmpty()) {
                    onSelectTag(clean)
                }
            },
            onDeleteFilter = { id ->
                if (selectedTag.equals(id, ignoreCase = true)) onSelectTag(null)
                onDeleteFilterDirect(id)
            },
            onMoveFilter = onMoveFilterDirect,
            allLabel = appString(R.string.filter_all),
            leadingContent = {
                if (showPinnedChip) {
                    FilterChip(
                        selected = pinnedOnly,
                        onClick = onTogglePinned,
                        leadingIcon = { Icon(Icons.Outlined.PushPin, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(appString(R.string.filter_pinned)) },
                    )
                }
            },
        )
        if (activeFolder != null) {
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                InputChip(
                    selected = true,
                    onClick = onClearFolder,
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(activeFolder.name) },
                    trailingIcon = { Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp)) },
                )
            }
        }
    }
}


@Composable
private fun QuickCreateMiniFab(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 8.dp,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        val accent = MaterialTheme.colorScheme.primary
        val onAccent = if (accent.luminance() < 0.5f) Color.White else Color.Black
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = accent,
            contentColor = onAccent,
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(44.dp)
                .krillionMagneticPress(maxPullDp = 3.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteSummaryCard(
    note: NoteItem,
    showTrashActions: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    val tintColor = note.tint.resolvedColor()
    val formattedDate = remember(note.updatedAt) {
        DateFormat.getDateInstance(DateFormat.SHORT).format(Date(note.updatedAt))
    }
    val stripeColor = when {
        note.isPinned -> MaterialTheme.colorScheme.primary
        note.tint.name != "DEFAULT" -> tintColor
        else -> null
    }

    KrillionBundledCard(
        onClick = onClick,
        accentStripeColor = stripeColor,
        containerColor = if (note.tint.name == "DEFAULT") {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            tintColor
        },
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = note.title.ifBlank { appString(R.string.note_untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (note.isLocked) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                } else if (!showTrashActions && note.isPinned) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = appString(R.string.cd_unpin),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (note.isLocked) {
                Text(
                    text = appString(R.string.note_locked_preview),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (note.strokes.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        PageBackgroundCanvas(
                            template = note.pageTemplate,
                            tint = note.tint,
                            spacing = 14.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                        DrawingCanvas(
                            strokes = note.strokes,
                            selectedTool = DrawingTool.PEN,
                            selectedColorArgb = 0xFFFF6D1AL,
                            strokeWidthRatio = 0.01f,
                            interactive = false,
                            onStrokesChanged = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (note.checklist.isNotEmpty()) {
                        val done = note.checklist.count { it.checked }
                        NoteMetaPill(
                            icon = Icons.Outlined.CheckBox,
                            text = "$done/${note.checklist.size}",
                        )
                    }
                    if (note.strokes.isNotEmpty()) {
                        NoteMetaPill(
                            icon = Icons.Outlined.Brush,
                            text = appString(R.string.note_sketch_badge),
                        )
                    }
                    if (note.imagePaths.isNotEmpty()) {
                        NoteMetaPill(
                            icon = Icons.Outlined.PhotoLibrary,
                            text = appString(R.string.note_photos_badge, note.imagePaths.size),
                        )
                    }
                    note.tags.take(3).forEach { tag ->
                        KrillionBadge(
                            text = "#$tag",
                            highlighted = true,
                            showDot = true,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (showTrashActions) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onRestore, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Outlined.RestoreFromTrash,
                                contentDescription = appString(R.string.btn_restore),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onDeleteForever, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = appString(R.string.btn_delete_forever),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!note.isPinned && !note.isLocked) {
                            KrillionLiquidToggleIcon(
                                checked = note.isPinned,
                                onCheckedChange = { onTogglePin() },
                                checkedIcon = Icons.Rounded.PushPin,
                                uncheckedIcon = Icons.Outlined.PushPin,
                                contentDescription = appString(R.string.cd_pin),
                                checkedTint = MaterialTheme.colorScheme.primary,
                                uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconSize = 18.dp,
                            )
                        }
                        IconButton(onClick = onMoveToTrash, modifier = Modifier.size(44.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = appString(R.string.menu_move_trash),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteMetaPill(
    icon: ImageVector,
    text: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, null, modifier = Modifier.size(12.dp))
            Text(text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@StringRes
internal fun NoteSortOrder.labelRes(): Int = when (this) {
    NoteSortOrder.UPDATED_DESC -> R.string.sort_updated
    NoteSortOrder.CREATED_DESC -> R.string.sort_created
    NoteSortOrder.TITLE_ASC -> R.string.sort_title
}

