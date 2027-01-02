package com.krillion.notes.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteSortOrder
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private val Context.notesPrefsStore: DataStore<Preferences> by preferencesDataStore(
    name = "krillion_notes_prefs",
)

data class NotesUserPreferences(
    val defaultPageTemplate: PageTemplate = PageTemplate.BLANK,
    val isGridView: Boolean = true,
    val sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC,
)

/**
 * Local-only repository persisting notes, folders, checklists, vector drawings, and
 * copied photo attachments in app-private storage with zero network or telemetry.
 */
class NotesRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "krillion_notes_db.json")
    private val dbTempFile = File(appContext.filesDir, "krillion_notes_db.json.tmp")
    private val attachmentsDir = File(appContext.filesDir, "attachments").apply { mkdirs() }
    private val writeMutex = Mutex()

    private val _database = MutableStateFlow(loadDatabaseFromDisk())
    val database: StateFlow<NotesDatabase> = _database.asStateFlow()

    private object Keys {
        val DEFAULT_TEMPLATE = stringPreferencesKey("default_page_template")
        val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    val preferences: Flow<NotesUserPreferences> = appContext.notesPrefsStore.data.map { prefs ->
        val templateName = prefs[Keys.DEFAULT_TEMPLATE]
        val sortName = prefs[Keys.SORT_ORDER]
        NotesUserPreferences(
            defaultPageTemplate = PageTemplate.entries.find { it.name == templateName }
                ?: PageTemplate.BLANK,
            isGridView = prefs[Keys.IS_GRID_VIEW] ?: true,
            sortOrder = NoteSortOrder.entries.find { it.name == sortName }
                ?: NoteSortOrder.UPDATED_DESC,
        )
    }

    suspend fun setDefaultPageTemplate(template: PageTemplate) {
        appContext.notesPrefsStore.edit { it[Keys.DEFAULT_TEMPLATE] = template.name }
    }

    suspend fun setGridView(isGrid: Boolean) {
        appContext.notesPrefsStore.edit { it[Keys.IS_GRID_VIEW] = isGrid }
    }

    suspend fun setSortOrder(order: NoteSortOrder) {
        appContext.notesPrefsStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun upsertNote(note: NoteItem) {
        var bookName: String? = null
        updateDatabase { current ->
            bookName = current.folders.firstOrNull { it.id == note.folderId }?.name
            val exists = current.notes.any { it.id == note.id }
            val updatedList = if (note.isEffectivelyEmpty && !exists) {
                current.notes
            } else if (exists) {
                current.notes.map { if (it.id == note.id) note else it }
            } else {
                listOf(note) + current.notes
            }
            val mergedFilters = (current.filters + note.tags)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            current.copy(notes = updatedList, filters = mergedFilters)
        }
        // Espelha fisicamente em Markdown real dentro da pasta do Livro (estilo Obsidian)
        NotesMarkdownVaultSync.mirrorNoteToDisk(appContext, note, bookName)
    }

    suspend fun duplicateNote(noteId: String): NoteItem? {
        var created: NoteItem? = null
        updateDatabase { current ->
            val source = current.notes.find { it.id == noteId } ?: return@updateDatabase current
            val now = System.currentTimeMillis()
            val copy = source.copy(
                id = UUID.randomUUID().toString(),
                title = if (source.title.isBlank()) "" else "${source.title} (2)",
                isPinned = false,
                isTrashed = false,
                lockPinHash = null,
                createdAt = now,
                updatedAt = now,
                checklist = source.checklist.map { it.copy(id = UUID.randomUUID().toString()) },
                strokes = source.strokes.map { it.copy(id = UUID.randomUUID().toString()) },
            )
            created = copy
            current.copy(notes = listOf(copy) + current.notes)
        }
        return created
    }

    suspend fun moveToTrash(noteId: String) {
        var removedNote: NoteItem? = null
        var bookName: String? = null
        updateDatabase { current ->
            removedNote = current.notes.firstOrNull { it.id == noteId }
            bookName = current.folders.firstOrNull { it.id == removedNote?.folderId }?.name
            current.copy(
                notes = current.notes.map {
                    if (it.id == noteId) it.copy(isTrashed = true, isPinned = false, updatedAt = System.currentTimeMillis()) else it
                },
            )
        }
        removedNote?.let { NotesMarkdownVaultSync.deleteMirroredNote(appContext, it, bookName) }
    }

    suspend fun restoreFromTrash(noteId: String) {
        updateNoteById(noteId) {
            it.copy(isTrashed = false, updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun deletePermanently(noteId: String) {
        var removedNote: NoteItem? = null
        var bookName: String? = null
        updateDatabase { current ->
            removedNote = current.notes.firstOrNull { it.id == noteId }
            bookName = current.folders.firstOrNull { it.id == removedNote?.folderId }?.name
            val remaining = current.notes.filterNot { it.id == noteId }
            pruneUnusedAttachments(remaining)
            current.copy(notes = remaining)
        }
        removedNote?.let { NotesMarkdownVaultSync.deleteMirroredNote(appContext, it, bookName) }
    }

    suspend fun emptyTrash() {
        updateDatabase { current ->
            val remaining = current.notes.filterNot { it.isTrashed }
            pruneUnusedAttachments(remaining)
            current.copy(notes = remaining)
        }
    }

    suspend fun togglePin(noteId: String) {
        updateNoteById(noteId) {
            it.copy(isPinned = !it.isPinned)
        }
    }

    suspend fun moveToFolder(noteId: String, folderId: String?) {
        updateNoteById(noteId) {
            it.copy(folderId = folderId, updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun setNoteLock(noteId: String, pinHash: String?) {
        var lockedNote: NoteItem? = null
        var bookName: String? = null
        updateDatabase { current ->
            lockedNote = current.notes.firstOrNull { it.id == noteId }
            bookName = current.folders.firstOrNull { it.id == lockedNote?.folderId }?.name
            current.copy(
                notes = current.notes.map {
                    if (it.id == noteId) it.copy(lockPinHash = pinHash, updatedAt = System.currentTimeMillis()) else it
                },
            )
        }
        if (!pinHash.isNullOrBlank()) {
            lockedNote?.let { NotesMarkdownVaultSync.deleteMirroredNote(appContext, it, bookName) }
        }
    }

    suspend fun createFolder(
        name: String,
        tags: List<String> = emptyList(),
        colorArgb: Long = 0xFFFF6D1AL,
    ): NoteFolder {
        val trimmed = name.trim()
        val cleanTags = tags.map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        val folder = NoteFolder(name = trimmed, tags = cleanTags, colorArgb = colorArgb)
        if (trimmed.isNotEmpty()) {
            updateDatabase { current ->
                val mergedFilters = (current.filters + cleanTags)
                    .distinctBy { it.lowercase() }
                current.copy(
                    folders = current.folders + folder,
                    filters = mergedFilters,
                )
            }
        }
        return folder
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        updateDatabase { current ->
            current.copy(
                folders = current.folders.map {
                    if (it.id == folderId) it.copy(name = trimmed) else it
                },
            )
        }
    }

    suspend fun setFolderTags(folderId: String, tags: List<String>) {
        val cleanTags = tags.map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        updateDatabase { current ->
            val mergedFilters = (current.filters + cleanTags)
                .distinctBy { it.lowercase() }
            current.copy(
                folders = current.folders.map {
                    if (it.id == folderId) it.copy(tags = cleanTags) else it
                },
                filters = mergedFilters,
            )
        }
    }

    suspend fun createFilter(name: String) {
        val clean = name.trim().removePrefix("#")
        if (clean.isEmpty()) return
        updateDatabase { current ->
            if (current.filters.any { it.equals(clean, ignoreCase = true) }) {
                current
            } else {
                current.copy(filters = current.filters + clean)
            }
        }
    }

    suspend fun renameFilter(oldName: String, newName: String) {
        val cleanNew = newName.trim().removePrefix("#")
        if (cleanNew.isEmpty()) return
        updateDatabase { current ->
            val updatedFilters = (current.filters.map {
                if (it.equals(oldName, ignoreCase = true)) cleanNew else it
            } + cleanNew).distinctBy { it.lowercase() }
            val updatedFolders = current.folders.map { folder ->
                folder.copy(
                    tags = folder.tags.map {
                        if (it.equals(oldName, ignoreCase = true)) cleanNew else it
                    }.distinctBy { it.lowercase() },
                )
            }
            val updatedNotes = current.notes.map { note ->
                note.copy(
                    tags = note.tags.map {
                        if (it.equals(oldName, ignoreCase = true)) cleanNew else it
                    }.distinctBy { it.lowercase() },
                )
            }
            current.copy(
                filters = updatedFilters,
                folders = updatedFolders,
                notes = updatedNotes,
            )
        }
    }

    suspend fun deleteFilter(name: String) {
        updateDatabase { current ->
            current.copy(
                filters = current.filters.filterNot { it.equals(name, ignoreCase = true) },
                folders = current.folders.map { folder ->
                    folder.copy(tags = folder.tags.filterNot { it.equals(name, ignoreCase = true) })
                },
                notes = current.notes.map { note ->
                    note.copy(tags = note.tags.filterNot { it.equals(name, ignoreCase = true) })
                },
            )
        }
    }

    suspend fun moveFilter(name: String, delta: Int) {
        updateDatabase { current ->
            val idx = current.filters.indexOfFirst { it.equals(name, ignoreCase = true) }
            if (idx == -1) return@updateDatabase current
            val targetIdx = (idx + delta).coerceIn(0, current.filters.lastIndex)
            if (idx == targetIdx) return@updateDatabase current
            val mutable = current.filters.toMutableList()
            val moved = mutable.removeAt(idx)
            mutable.add(targetIdx, moved)
            current.copy(filters = mutable)
        }
    }

    suspend fun upsertTemplate(template: NoteTemplateItem) {
        if (template.name.isBlank()) return
        updateDatabase { current ->
            val exists = current.templates.any { it.id == template.id }
            val updated = if (exists) {
                current.templates.map { if (it.id == template.id) template else it }
            } else {
                current.templates + template
            }
            current.copy(templates = updated)
        }
    }

    suspend fun deleteTemplate(id: String) {
        updateDatabase { current ->
            current.copy(templates = current.templates.filterNot { it.id == id })
        }
    }

    suspend fun deleteFolder(folderId: String) {
        updateDatabase { current ->
            current.copy(
                folders = current.folders.filterNot { it.id == folderId },
                notes = current.notes.map {
                    if (it.folderId == folderId) it.copy(folderId = null) else it
                },
            )
        }
    }

    suspend fun copyAttachmentFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            require(uri.scheme == "content")
            val audio = appContext.contentResolver.getType(uri)?.startsWith("audio/") == true
            val suffix = if (audio) ".audio" else ".jpg"
            val destFile = File(attachmentsDir, UUID.randomUUID().toString() + suffix)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                com.krillion.core.common.AtomicFileStore.writeAtomic(destFile) { output ->
                    val buffer = ByteArray(65536)
                    var size = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        size += count
                        require(size <= 256L * 1024 * 1024)
                        output.write(buffer, 0, count)
                    }
                    require(size > 0)
                }
            } ?: return@withContext null
            destFile.absolutePath
        }.getOrNull()
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            NotesJsonCodec.encode(_database.value)
        }
    }

    suspend fun importBackupJson(json: String): Int = withContext(Dispatchers.IO) {
        val incoming = runCatching { NotesJsonCodec.decode(json) }.getOrNull() ?: return@withContext 0
        var importedCount = 0
        updateDatabase { current ->
            val mergedFolders = LinkedHashMap<String, NoteFolder>()
            current.folders.forEach { mergedFolders[it.id] = it }
            incoming.folders.forEach { mergedFolders.putIfAbsent(it.id, it) }

            val mergedNotes = LinkedHashMap<String, NoteItem>()
            current.notes.forEach { mergedNotes[it.id] = it }
            incoming.notes.forEach { note ->
                val existing = mergedNotes[note.id]
                if (existing == null || note.updatedAt > existing.updatedAt) {
                    mergedNotes[note.id] = note
                    importedCount++
                }
            }
            val mergedFilters = (current.filters + incoming.filters)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            val mergedTemplates = (current.templates + incoming.templates).distinctBy { it.id }
            NotesDatabase(
                folders = mergedFolders.values.toList(),
                notes = mergedNotes.values.toList(),
                filters = mergedFilters,
                templates = mergedTemplates,
            )
        }
        importedCount
    }

    private suspend fun updateNoteById(noteId: String, transform: (NoteItem) -> NoteItem) {
        updateDatabase { current ->
            current.copy(
                notes = current.notes.map { if (it.id == noteId) transform(it) else it },
            )
        }
    }

    private suspend fun updateDatabase(transform: (NotesDatabase) -> NotesDatabase) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val updated = transform(_database.value)
                _database.value = updated
                saveDatabaseToDisk(updated)
            }
        }
    }

    private fun loadDatabaseFromDisk(): NotesDatabase {
        if (!dbFile.exists()) return NotesDatabase()
        return runCatching {
            val loaded = NotesJsonCodec.decode(dbFile.readText(Charsets.UTF_8))
            val cleanedNotes = loaded.notes.filterNot { it.id.startsWith("contact_md_") }
            val cleanedFolders = if (cleanedNotes.none { it.folderId == "book_contacts" }) {
                loaded.folders.filterNot { it.id == "book_contacts" }
            } else {
                loaded.folders
            }
            if (cleanedNotes.size != loaded.notes.size || cleanedFolders.size != loaded.folders.size) {
                loaded.copy(notes = cleanedNotes, folders = cleanedFolders).also { saveDatabaseToDisk(it) }
            } else {
                loaded
            }
        }.getOrDefault(NotesDatabase())
    }

    private fun saveDatabaseToDisk(db: NotesDatabase) {
        runCatching {
            com.krillion.core.common.AtomicFileStore.writeTextAtomic(dbFile, NotesJsonCodec.encode(db))
        }
        runCatching { com.krillion.notes.widget.NotesWidgetProvider.requestUpdate(appContext) }
    }

    private fun pruneUnusedAttachments(remainingNotes: List<NoteItem>) {
        val referencedPaths = remainingNotes.flatMap { it.imagePaths }.toHashSet()
        attachmentsDir.listFiles()?.forEach { file ->
            if (file.absolutePath !in referencedPaths) {
                file.delete()
            }
        }
    }
}
