package com.krillion.files

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.files.data.FilesRepository
import com.krillion.files.data.StorageOverview
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FilesDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel do Krillion Files mantendo navegação, estado LocalSend e limpeza no onCleared.
 */
class FilesViewModel(application: Application) : AndroidViewModel(application) {
    val repository = FilesRepository(application)
    val database: StateFlow<FilesDatabase> = repository.database
    val lanState = repository.localSendEngine.state
    val externalRefreshTick = repository.externalRefreshTick

    private val _currentLocation = MutableStateFlow<BrowseLocation>(BrowseLocation.Local(repository.storageRootDir))
    val currentLocation: StateFlow<BrowseLocation> = _currentLocation.asStateFlow()

    private val _entries = MutableStateFlow<List<FileEntry>>(emptyList())
    val entries: StateFlow<List<FileEntry>> = _entries.asStateFlow()

    private val _storageOverview = MutableStateFlow<StorageOverview?>(null)
    val storageOverview: StateFlow<StorageOverview?> = _storageOverview.asStateFlow()

    private val _folderUsage = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    val folderUsage: StateFlow<List<Pair<String, Long>>> = _folderUsage.asStateFlow()

    fun refreshListing() {
        val loc = _currentLocation.value
        viewModelScope.launch {
            _entries.value = when (loc) {
                is BrowseLocation.Local -> repository.listLocalDirectory(loc.dir)
                is BrowseLocation.Saf -> repository.listSafDirectory(Uri.parse(loc.treeUriString), loc.docId)
            }
            _storageOverview.value = repository.getStorageOverview()
            _folderUsage.value = repository.computeFolderUsage(repository.storageRootDir)
        }
    }

    fun openDirectory(entry: FileEntry) {
        when (val loc = _currentLocation.value) {
            is BrowseLocation.Local -> {
                entry.localPath?.let { path ->
                    _currentLocation.value = BrowseLocation.Local(File(path))
                }
            }
            is BrowseLocation.Saf -> {
                _currentLocation.value = BrowseLocation.Saf(
                    treeUriString = loc.treeUriString,
                    docId = entry.id,
                    trail = loc.trail + (entry.id to entry.name),
                )
            }
        }
    }

    fun navigateUp() {
        when (val loc = _currentLocation.value) {
            is BrowseLocation.Local -> {
                if (loc.dir.absolutePath != repository.storageRootDir.absolutePath) {
                    loc.dir.parentFile?.let { parent ->
                        _currentLocation.value = BrowseLocation.Local(parent)
                    }
                }
            }
            is BrowseLocation.Saf -> {
                if (loc.trail.size > 1) {
                    val nextTrail = loc.trail.dropLast(1)
                    _currentLocation.value = BrowseLocation.Saf(
                        treeUriString = loc.treeUriString,
                        docId = nextTrail.last().first,
                        trail = nextTrail,
                    )
                } else {
                    _currentLocation.value = BrowseLocation.Local(repository.storageRootDir)
                }
            }
        }
    }

    fun openLocalRoot(dir: File) {
        _currentLocation.value = BrowseLocation.Local(dir)
    }

    fun openSafTree(treeUriString: String, label: String) {
        val rootId = DocumentsContract.getTreeDocumentId(Uri.parse(treeUriString))
        _currentLocation.value = BrowseLocation.Saf(
            treeUriString = treeUriString,
            docId = rootId,
            trail = listOf(rootId to label),
        )
    }

    fun linkSafTree(uri: Uri, label: String) {
        viewModelScope.launch {
            val bm = repository.addSafBookmark(uri, label)
            val rootId = DocumentsContract.getTreeDocumentId(uri)
            _currentLocation.value = BrowseLocation.Saf(
                treeUriString = bm.target,
                docId = rootId,
                trail = listOf(rootId to bm.label),
            )
        }
    }

    fun createFilter(label: String, rule: String) {
        viewModelScope.launch { repository.createFilter(label, rule) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        viewModelScope.launch { repository.updateFilter(id, label, rule) }
    }

    fun deleteFilter(id: String) {
        viewModelScope.launch { repository.deleteFilter(id) }
    }

    fun moveFilter(id: String, delta: Int) {
        viewModelScope.launch { repository.moveFilter(id, delta) }
    }

    fun resetDefaultFilters() {
        viewModelScope.launch { repository.resetDefaultFilters() }
    }

    fun setShowHiddenFiles(show: Boolean) {
        viewModelScope.launch { repository.setShowHiddenFiles(show) }
    }

    override fun onCleared() {
        repository.localSendEngine.stop()
        super.onCleared()
    }
}
