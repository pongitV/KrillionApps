package com.krillion.notes

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.notes.data.NotesRepository
import com.krillion.notes.data.NotesUserPreferences
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteSortOrder
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel do Krillion Notes centralizando ciclo de vida do repositório e mutações em viewModelScope.
 */
class NotesViewModel(application: Application) : AndroidViewModel(application) {
    val repository = NotesRepository(application)
    val database: StateFlow<NotesDatabase> = repository.database
    val preferences: Flow<NotesUserPreferences> = repository.preferences

    fun upsertNote(note: NoteItem) {
        viewModelScope.launch { repository.upsertNote(note) }
    }

    suspend fun autoSaveNote(note: NoteItem) {
        repository.upsertNote(note)
    }

    fun duplicateNote(note: NoteItem) {
        viewModelScope.launch {
            repository.upsertNote(note)
            repository.duplicateNote(note.id)
        }
    }

    fun moveToTrash(noteId: String) {
        viewModelScope.launch { repository.moveToTrash(noteId) }
    }

    fun restoreFromTrash(noteId: String) {
        viewModelScope.launch { repository.restoreFromTrash(noteId) }
    }

    fun deletePermanently(noteId: String) {
        viewModelScope.launch { repository.deletePermanently(noteId) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    fun togglePin(noteId: String) {
        viewModelScope.launch { repository.togglePin(noteId) }
    }

    fun createFolder(name: String) {
        viewModelScope.launch { repository.createFolder(name) }
    }

    fun renameFolder(folderId: String, newName: String) {
        viewModelScope.launch { repository.renameFolder(folderId, newName) }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch { repository.deleteFolder(folderId) }
    }

    fun setFolderTags(folderId: String, tags: List<String>) {
        viewModelScope.launch { repository.setFolderTags(folderId, tags) }
    }

    fun createFilter(name: String) {
        viewModelScope.launch { repository.createFilter(name) }
    }

    fun renameFilter(oldName: String, newName: String) {
        viewModelScope.launch { repository.renameFilter(oldName, newName) }
    }

    fun deleteFilter(name: String) {
        viewModelScope.launch { repository.deleteFilter(name) }
    }

    fun moveFilter(name: String, delta: Int) {
        viewModelScope.launch { repository.moveFilter(name, delta) }
    }

    fun upsertTemplate(template: NoteTemplateItem) {
        viewModelScope.launch { repository.upsertTemplate(template) }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    suspend fun copyAttachment(uri: Uri): String? = repository.copyAttachmentFromUri(uri)

    fun setDefaultPageTemplate(tpl: PageTemplate) {
        viewModelScope.launch { repository.setDefaultPageTemplate(tpl) }
    }

    fun setGridView(isGrid: Boolean) {
        viewModelScope.launch { repository.setGridView(isGrid) }
    }

    fun setSortOrder(order: NoteSortOrder) {
        viewModelScope.launch { repository.setSortOrder(order) }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Int = repository.importBackupJson(json)
}
