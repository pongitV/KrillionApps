package com.krillion.notes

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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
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

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val json = onExportBackupJson()
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                showMessage(
                    appResources.getString(
                        if (ok) R.string.msg_backup_saved else R.string.msg_export_error,
                    ),
                )
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readBytes().toString(Charsets.UTF_8)
                        }
                    }.getOrNull()
                }
                if (json == null) {
                    showMessage(appResources.getString(R.string.msg_backup_invalid))
                } else {
                    val count = onImportBackupJson(json)
                    showMessage(appResources.getString(R.string.msg_backup_restored, count))
                }
            }
        }
    }

    BackHandler(enabled = fabExpanded) {
        fabExpanded = false
    }

    BackHandler(enabled = showSettingsScreen) {
        onShowSettingsScreen(false)
    }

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
            if (!showSettingsScreen) {
                val navItems = NotesTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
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
            if (!showSettingsScreen && selectedTab == NotesTab.NOTES) {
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
                    FloatingActionButton(
                        onClick = { fabExpanded = !fabExpanded },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 8.dp,
                            pressedElevation = 12.dp,
                        ),
                        modifier = Modifier.krillionMagneticPress(maxPullDp = 5.dp),
                    ) {
                        Icon(
                            imageVector = if (fabExpanded) Icons.Outlined.Close else Icons.Outlined.Add,
                            contentDescription = appString(R.string.fab_new_note),
                        )
                    }
                }
            } else if (!showSettingsScreen && selectedTab == NotesTab.FOLDERS) {
                FloatingActionButton(
                    onClick = { showCreateFolderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 8.dp,
                        pressedElevation = 12.dp,
                    ),
                    modifier = Modifier.krillionMagneticPress(maxPullDp = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkAdd,
                        contentDescription = appString(R.string.filter_new_folder),
                    )
                }
            }
        },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionSectionHeader(title = appString(R.string.section_notes_prefs))
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_default_template),
                        subtitle = appString(userPrefs.defaultPageTemplate.labelRes()),
                        icon = Icons.Outlined.Description,
                        onClick = { showDefaultTemplateDialog = true },
                    )
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_backup_title),
                        subtitle = appString(R.string.pref_backup_sub),
                        icon = Icons.Outlined.Backup,
                        onClick = { backupExportLauncher.launch("krillion-notes-backup.json") },
                    )
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_restore_title),
                        subtitle = appString(R.string.pref_restore_sub),
                        icon = Icons.Outlined.RestorePage,
                        onClick = {
                            backupImportLauncher.launch(arrayOf("application/json", "text/plain"))
                        },
                    )
                },
            )
        } else if (selectedTab == NotesTab.GRAPH) {
            ObsidianGraphTab(
                notes = mergedNotes.filterNot { it.isTrashed },
                onOpenNote = { note -> onOpenNote(note, EditorMode.TEXT) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (selectedTab == NotesTab.FOLDERS) {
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
                    .padding(innerPadding),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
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
                        contentPadding = KrillionTokens.ListPaddingWithDualFab,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .krillionScrollVelocityTilt(maxDegrees = 2.4f),
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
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
                } else {
                    LazyColumn(
                        contentPadding = KrillionTokens.ListPaddingWithDualFab,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .krillionScrollVelocityTilt(maxDegrees = 2.4f),
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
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
                AnimatedVisibility(
                    visible = !fabExpanded,
                    enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                    exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 84.dp),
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

    if (editingFolder != null) {
        val folder = editingFolder!!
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

    if (assigningFiltersFolder != null) {
        val currentFolder = database.folders.find { it.id == assigningFiltersFolder!!.id }
            ?: assigningFiltersFolder!!
        AssignFolderFiltersDialog(
            folder = currentFolder,
            availableFilters = allFilters,
            onUpdateTags = { updatedTags ->
                onSetFolderTags(currentFolder.id, updatedTags)
            },
            onDismiss = { assigningFiltersFolder = null },
        )
    }

    if (confirmDeleteFolder != null) {
        val folder = confirmDeleteFolder!!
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

    if (renamingFilter != null) {
        val oldFilter = renamingFilter!!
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

    if (confirmDeleteFilter != null) {
        val targetFilter = confirmDeleteFilter!!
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

    if (confirmTrashNote != null) {
        val note = confirmTrashNote!!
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

    if (confirmDeleteNoteForever != null) {
        val note = confirmDeleteNoteForever!!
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

    if (unlockingNote != null) {
        val note = unlockingNote!!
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoldersListScreen(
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                items(folders, key = { it.id }) { folder ->
                    val count = activeNotes.count { it.folderId == folder.id }
                    val isSelected = selectedFolderId == folder.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectFolder(folder) },
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = appString(R.string.folders_note_count, count),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onAssignFilters(folder) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Label,
                                        contentDescription = appString(R.string.cd_folder_filters),
                                    )
                                }
                                IconButton(onClick = { onEditFolder(folder) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = appString(R.string.cd_edit_folder),
                                    )
                                }
                                IconButton(onClick = { onDeleteFolder(folder) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.cd_delete_folder),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            if (folder.tags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(start = 34.dp, end = 8.dp),
                                ) {
                                    folder.tags.forEach { tag ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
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
private fun FolderShortcutRow(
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
private fun AssignFolderFiltersDialog(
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
private fun ManageFiltersDialog(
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
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 8.dp,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp,
            ),
        ) {
            Icon(imageVector = icon, contentDescription = label)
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (note.tint.name == "DEFAULT") {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                tintColor
            },
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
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

@Composable
private fun SingleNameDialog(
    title: String,
    label: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun UnlockPinDialog(
    note: NoteItem,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_enter_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        wrongPin = false
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(appString(R.string.dialog_pin_label)) },
                    isError = wrongPin,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (wrongPin) {
                    Text(
                        text = appString(R.string.msg_wrong_pin),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (NotePinHasher.verifyPin(pin.trim(), note.id, note.lockPinHash)) {
                        onUnlocked()
                    } else {
                        wrongPin = true
                    }
                },
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun DefaultTemplateDialog(
    selected: PageTemplate,
    onSelect: (PageTemplate) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.pref_default_template)) },
        text = {
            Column {
                PageTemplate.entries.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) { onSelect(tpl) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tpl == selected, onClick = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(appString(tpl.labelRes()))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.cd_close)) }
        },
    )
}

@StringRes
private fun NoteSortOrder.labelRes(): Int = when (this) {
    NoteSortOrder.UPDATED_DESC -> R.string.sort_updated
    NoteSortOrder.CREATED_DESC -> R.string.sort_created
    NoteSortOrder.TITLE_ASC -> R.string.sort_title
}

/**
 * Aba dedicada de Grafo estilo Obsidian:
 * - Nós em coordenadas de mundo em pixels com espaçamento anti-colisão dinâmico
 * - Pinch zoom in/out, pan no canvas, arraste de nós com ajuste em tempo real dos vizinhos
 * - Toque em um nó abre popup com título, trecho e botão para abrir a nota
 */
@Composable
private fun ObsidianGraphTab(
    notes: List<NoteItem>,
    onOpenNote: (NoteItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val graph = remember(notes) { NoteGraphEngine.buildGraph(notes) }
    val radiiMap = remember(graph) {
        graph.nodes.associate { node ->
            node.noteId to (16f + node.degree * 4.5f).coerceAtMost(32f)
        }
    }
    val edgePairs = remember(graph) {
        graph.edges.map { e -> graph.nodes[e.fromIndex].noteId to graph.nodes[e.toIndex].noteId }
    }

    val nodePositions = remember(graph) { mutableStateMapOf<String, Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var previewNote by remember { mutableStateOf<NoteItem?>(null) }

    fun initializeWorldPositions(size: IntSize) {
        if (size.width <= 0 || size.height <= 0 || graph.nodes.isEmpty()) return
        val count = graph.nodes.size
        val minWorld = kotlin.math.sqrt(count.toFloat()) * 160f
        val worldW = maxOf(size.width.toFloat(), minWorld)
        val worldH = maxOf(size.height.toFloat(), minWorld)
        val offsetX = (size.width.toFloat() - worldW) / 2f
        val offsetY = (size.height.toFloat() - worldH) / 2f
        val rawMap = LinkedHashMap<String, Pair<Float, Float>>(count)
        graph.nodes.forEach { n ->
            rawMap[n.noteId] = (offsetX + n.xNorm * worldW) to (offsetY + n.yNorm * worldH)
        }
        val resolved = NoteGraphEngine.resolvePixelCollisions(
            positions = rawMap,
            radii = radiiMap,
            pinnedId = null,
            edges = edgePairs,
            minGapPx = 28f,
            iterations = 32,
        )
        nodePositions.clear()
        resolved.forEach { (id, pt) -> nodePositions[id] = Offset(pt.first, pt.second) }
    }

    LaunchedEffect(graph, canvasSize) {
        if (canvasSize.width > 0 && canvasSize.height > 0 && graph.nodes.isNotEmpty()) {
            initializeWorldPositions(canvasSize)
        }
    }

    val edgeColor = MaterialTheme.colorScheme.outlineVariant
    val nodeColor = MaterialTheme.colorScheme.primary
    val hubColor = MaterialTheme.colorScheme.tertiary
    val ringColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelPaint = remember(labelColor) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (graph.nodes.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.AccountTree,
                title = appString(R.string.graph_title),
                subtitle = appString(R.string.graph_empty),
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(graph, edgePairs, radiiMap) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val startPos = firstDown.position
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)

                            // Detecta se o primeiro toque atingiu algum nó
                            val hitNode = graph.nodes.minByOrNull { n ->
                                val wp = nodePositions[n.noteId] ?: Offset(w / 2f, h / 2f)
                                val sx = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x
                                val sy = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y
                                (startPos.x - sx) * (startPos.x - sx) + (startPos.y - sy) * (startPos.y - sy)
                            }
                            val pickedNodeId = if (hitNode != null) {
                                val wp = nodePositions[hitNode.noteId] ?: Offset(w / 2f, h / 2f)
                                val sx = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x
                                val sy = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y
                                val rPx = (radiiMap[hitNode.noteId] ?: 18f) * zoom.coerceIn(0.6f, 1.5f)
                                val hitRadius = (rPx + 24f).coerceAtLeast(48f)
                                val dSq = (startPos.x - sx) * (startPos.x - sx) + (startPos.y - sy) * (startPos.y - sy)
                                if (dSq <= hitRadius * hitRadius) hitNode.noteId else null
                            } else {
                                null
                            }

                            var maxPointers = 1
                            var totalDrag = 0f
                            var lastSinglePos = startPos
                            if (pickedNodeId != null) draggingNodeId = pickedNodeId

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size > maxPointers) maxPointers = pressed.size

                                    if (pressed.size >= 2) {
                                        draggingNodeId = null
                                        val deltaZoom = event.calculateZoom()
                                        val deltaPan = event.calculatePan()
                                        zoom = (zoom * deltaZoom).coerceIn(0.35f, 3.0f)
                                        panOffset += deltaPan
                                        totalDrag += deltaPan.getDistance()
                                        event.changes.forEach { it.consume() }
                                    } else if (pressed.size == 1) {
                                        val ch = pressed.first()
                                        val delta = ch.position - lastSinglePos
                                        lastSinglePos = ch.position
                                        totalDrag += delta.getDistance()

                                        if (delta.getDistance() > 0f) {
                                            if (maxPointers == 1 && pickedNodeId != null) {
                                                val cur = nodePositions[pickedNodeId] ?: Offset(w / 2f, h / 2f)
                                                val moved = Offset(
                                                    x = cur.x + delta.x / zoom,
                                                    y = cur.y + delta.y / zoom,
                                                )
                                                val raw = LinkedHashMap<String, Pair<Float, Float>>(nodePositions.size)
                                                nodePositions.forEach { (id, pt) ->
                                                    raw[id] = if (id == pickedNodeId) (moved.x to moved.y) else (pt.x to pt.y)
                                                }
                                                val adjusted = NoteGraphEngine.resolvePixelCollisions(
                                                    positions = raw,
                                                    radii = radiiMap,
                                                    pinnedId = pickedNodeId,
                                                    edges = edgePairs,
                                                    minGapPx = 28f,
                                                    iterations = 8,
                                                )
                                                adjusted.forEach { (id, pt) -> nodePositions[id] = Offset(pt.first, pt.second) }
                                                ch.consume()
                                            } else if (maxPointers == 1) {
                                                panOffset += delta
                                                ch.consume()
                                            }
                                        }
                                    }

                                    if (pressed.isEmpty()) {
                                        if (maxPointers == 1 && totalDrag < 18f && pickedNodeId != null) {
                                            previewNote = notes.firstOrNull { it.id == pickedNodeId }
                                        }
                                        break
                                    }
                                }
                            } finally {
                                draggingNodeId = null
                            }
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                fun toScreen(n: com.krillion.notes.model.GraphNode): Offset {
                    val wp = nodePositions[n.noteId] ?: Offset(n.xNorm * w, n.yNorm * h)
                    return Offset(
                        x = (wp.x - w / 2f) * zoom + w / 2f + panOffset.x,
                        y = (wp.y - h / 2f) * zoom + h / 2f + panOffset.y,
                    )
                }

                graph.edges.forEach { edge ->
                    val a = toScreen(graph.nodes[edge.fromIndex])
                    val b = toScreen(graph.nodes[edge.toIndex])
                    drawLine(color = edgeColor, start = a, end = b, strokeWidth = 2.5f)
                }

                labelPaint.textSize = (24f * zoom.coerceIn(0.65f, 1.35f)).coerceIn(16f, 32f)
                graph.nodes.forEach { node ->
                    val center = toScreen(node)
                    val baseR = radiiMap[node.noteId] ?: 18f
                    val r = baseR * zoom.coerceIn(0.6f, 1.5f)
                    val isDragged = draggingNodeId == node.noteId
                    val fill = if (node.degree > 0) hubColor else nodeColor

                    if (isDragged) {
                        drawCircle(
                            color = fill.copy(alpha = 0.28f),
                            radius = r + 10f,
                            center = center,
                        )
                    }
                    drawCircle(
                        color = fill,
                        radius = r,
                        center = center,
                    )
                    drawCircle(
                        color = ringColor,
                        radius = r,
                        center = center,
                        style = Stroke(width = if (isDragged) 3.5f else 1.5f),
                    )
                    val shortTitle = if (node.label.length > 16) node.label.take(15) + "…" else node.label
                    drawContext.canvas.nativeCanvas.drawText(
                        shortTitle,
                        center.x,
                        center.y + r + labelPaint.textSize + 4f,
                        labelPaint,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            ) {
                Text(
                    text = "${graph.nodes.size} notes • ${graph.edges.size} links • ${String.format(java.util.Locale.US, "%.1fx", zoom)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            TextButton(
                onClick = {
                    zoom = 1f
                    panOffset = Offset.Zero
                    initializeWorldPositions(canvasSize)
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
                Text("Reset")
            }
        }
    }

    previewNote?.let { note ->
        AlertDialog(
            onDismissRequest = { previewNote = null },
            title = { Text(note.title.ifBlank { appString(R.string.note_untitled) }, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = note.content.trim().take(180).ifBlank { "(Empty note)" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(onClick = { previewNote = null; onOpenNote(note) }) {
                    Text("Open Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewNote = null }) {
                    Text(appString(R.string.cd_close))
                }
            },
        )
    }
}
