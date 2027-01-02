package com.krillion.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.notes.data.NotesUserPreferences
import com.krillion.notes.model.NoteFilterEngine
import com.krillion.notes.model.NoteItem
import com.krillion.notes.ui.EditorMode

class MainActivity : KrillionActivity() {
    private var incoming by mutableStateOf<android.content.Intent?>(null)
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        incoming = intent
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewModel: NotesViewModel = viewModel()
        val database by viewModel.database.collectAsStateWithLifecycle()
        val userPrefs by viewModel.preferences.collectAsStateWithLifecycle(
            initialValue = NotesUserPreferences(),
        )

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

        val request = incoming ?: intent
        val openId = request.getStringExtra("open_note")
        LaunchedEffect(openId, database) {
            if (openId != null && database.notes.any { it.id == openId && !it.isLocked && !it.isTrashed }) {
                request.removeExtra("open_note")
                activeNoteId = openId
                initialEditorMode = EditorMode.TEXT
                showSettingsScreen = false
            }
        }
        LaunchedEffect(request) {
            if (request.action == android.content.Intent.ACTION_SEND && request.type?.startsWith("audio/") == true) {
                val uri = androidx.core.content.IntentCompat.getParcelableExtra(request, android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java)
                request.removeExtra(android.content.Intent.EXTRA_STREAM)
                if (uri?.scheme == "content") {
                    val path = viewModel.copyAttachment(uri)
                    if (path != null) {
                        val note = NoteItem(title = request.getStringExtra(android.content.Intent.EXTRA_SUBJECT).orEmpty(), imagePaths = listOf(path))
                        draftNewNote = note
                        activeNoteId = note.id
                        initialEditorMode = EditorMode.TEXT
                    } else android.widget.Toast.makeText(applicationContext, R.string.bad_audio, android.widget.Toast.LENGTH_SHORT).show()
                }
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
                    viewModel.upsertNote(finalNote)
                },
                onAutoSaveNote = viewModel::autoSaveNote,
                onDuplicateNote = viewModel::duplicateNote,
                onMoveToTrash = viewModel::moveToTrash,
                onRestoreNote = viewModel::restoreFromTrash,
                onDeletePermanently = viewModel::deletePermanently,
                onEmptyTrash = viewModel::emptyTrash,
                onTogglePin = viewModel::togglePin,
                onCreateFolder = viewModel::createFolder,
                onRenameFolder = viewModel::renameFolder,
                onDeleteFolder = viewModel::deleteFolder,
                onSetFolderTags = viewModel::setFolderTags,
                onCreateFilter = viewModel::createFilter,
                onRenameFilter = viewModel::renameFilter,
                onDeleteFilter = viewModel::deleteFilter,
                onMoveFilter = viewModel::moveFilter,
                onUpsertTemplate = viewModel::upsertTemplate,
                onDeleteTemplate = viewModel::deleteTemplate,
                onCopyAttachment = viewModel::copyAttachment,
                onDefaultTemplateChange = viewModel::setDefaultPageTemplate,
                onGridViewChange = viewModel::setGridView,
                onSortOrderChange = viewModel::setSortOrder,
                onExportBackupJson = viewModel::exportBackupJson,
                onImportBackupJson = viewModel::importBackupJson,
            )
        }
    }
}
