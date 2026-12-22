package com.krillion.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.notes.data.NotesRepository
import com.krillion.notes.data.NotesUserPreferences
import com.krillion.notes.model.NoteFilterEngine
import com.krillion.notes.model.NoteItem
import com.krillion.notes.ui.EditorMode
import kotlinx.coroutines.launch

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { NotesRepository(applicationContext) }
        val database by repository.database.collectAsStateWithLifecycle()
        val userPrefs by repository.preferences.collectAsStateWithLifecycle(
            initialValue = NotesUserPreferences(),
        )
        val coroutineScope = rememberCoroutineScope()

        // Hoist library & editor state above hostContent so water transition layers stay synced
        var activeNoteId by rememberSaveable { mutableStateOf<String?>(null) }
        var draftNewNote by remember { mutableStateOf<NoteItem?>(null) }
        var initialEditorMode by rememberSaveable { mutableStateOf(EditorMode.TEXT) }
        var selectedTab by rememberSaveable { mutableStateOf(NotesTab.NOTES) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
        var pinnedOnly by rememberSaveable { mutableStateOf(false) }
        var searchActive by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }

        val allFilters = remember(database) { NoteFilterEngine.collectAllFilters(database) }

        // Abre automaticamente o editor com o texto compartilhado via ACTION_SEND por outros apps Krillion
        val sharedPayload = appState.incomingSharedPayload
        LaunchedEffect(sharedPayload) {
            if (sharedPayload != null) {
                val newNote = NoteItem(
                    title = sharedPayload.title.orEmpty(),
                    content = sharedPayload.body,
                )
                draftNewNote = newNote
                initialEditorMode = EditorMode.TEXT
                activeNoteId = newNote.id
                appState.onConsumeSharedPayload()
            }
        }

        val activeNote = activeNoteId?.let { id ->
            database.notes.find { it.id == id } ?: draftNewNote?.takeIf { it.id == id }
        }

        hostContent {
            NotesApp(
                appState = appState,
                database = database,
                userPrefs = userPrefs,
                allFilters = allFilters,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                editingNote = activeNote,
                initialEditorMode = initialEditorMode,
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                selectedFolderId = selectedFolderId,
                onSelectFolderId = { selectedFolderId = it },
                selectedTag = selectedTag,
                onSelectTag = { selectedTag = it },
                pinnedOnly = pinnedOnly,
                onSelectPinnedOnly = { pinnedOnly = it },
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onOpenNote = { note, mode ->
                    if (database.notes.none { it.id == note.id }) {
                        draftNewNote = note
                    }
                    initialEditorMode = mode
                    activeNoteId = note.id
                },
                onCloseEditor = { finalNote ->
                    activeNoteId = null
                    draftNewNote = null
                    coroutineScope.launch {
                        repository.upsertNote(finalNote)
                    }
                },
                onAutoSaveNote = { note ->
                    repository.upsertNote(note)
                },
                onDuplicateNote = { note ->
                    coroutineScope.launch {
                        repository.upsertNote(note)
                        repository.duplicateNote(note.id)
                    }
                },
                onMoveToTrash = { noteId ->
                    coroutineScope.launch { repository.moveToTrash(noteId) }
                },
                onRestoreNote = { noteId ->
                    coroutineScope.launch { repository.restoreFromTrash(noteId) }
                },
                onDeletePermanently = { noteId ->
                    coroutineScope.launch { repository.deletePermanently(noteId) }
                },
                onEmptyTrash = {
                    coroutineScope.launch { repository.emptyTrash() }
                },
                onTogglePin = { noteId ->
                    coroutineScope.launch { repository.togglePin(noteId) }
                },
                onCreateFolder = { name ->
                    coroutineScope.launch { repository.createFolder(name) }
                },
                onRenameFolder = { folderId, newName ->
                    coroutineScope.launch { repository.renameFolder(folderId, newName) }
                },
                onDeleteFolder = { folderId ->
                    coroutineScope.launch { repository.deleteFolder(folderId) }
                },
                onSetFolderTags = { folderId, tags ->
                    coroutineScope.launch { repository.setFolderTags(folderId, tags) }
                },
                onCreateFilter = { name ->
                    coroutineScope.launch { repository.createFilter(name) }
                },
                onRenameFilter = { oldName, newName ->
                    coroutineScope.launch { repository.renameFilter(oldName, newName) }
                },
                onDeleteFilter = { name ->
                    coroutineScope.launch { repository.deleteFilter(name) }
                },
                onMoveFilter = { name, delta ->
                    coroutineScope.launch { repository.moveFilter(name, delta) }
                },
                onUpsertTemplate = { template ->
                    coroutineScope.launch { repository.upsertTemplate(template) }
                },
                onDeleteTemplate = { id ->
                    coroutineScope.launch { repository.deleteTemplate(id) }
                },
                onCopyAttachment = { uri -> repository.copyAttachmentFromUri(uri) },
                onDefaultTemplateChange = { tpl ->
                    coroutineScope.launch { repository.setDefaultPageTemplate(tpl) }
                },
                onGridViewChange = { isGrid ->
                    coroutineScope.launch { repository.setGridView(isGrid) }
                },
                onSortOrderChange = { order ->
                    coroutineScope.launch { repository.setSortOrder(order) }
                },
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { json -> repository.importBackupJson(json) },
            )
        }
    }
}
