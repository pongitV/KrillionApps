package com.krillion.files

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.files.data.FilesRepository
import com.krillion.files.data.StorageOverview
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FileSortOrder
import kotlinx.coroutines.launch
import java.io.File

sealed interface BrowseLocation {
    data class Local(val dir: File) : BrowseLocation
    data class Saf(val treeUriString: String, val docId: String, val trail: List<Pair<String, String>>) : BrowseLocation
}

/**
 * Activity principal do Krillion Files com navegação local/SAF, filtros editáveis, LocalSend, criptografia e ZIP.
 */
class MainActivity : KrillionActivity() {
    private var activeRepository: FilesRepository? = null

    override fun onDestroy() {
        activeRepository?.localSendEngine?.stop()
        super.onDestroy()
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember {
            FilesRepository(applicationContext).also { activeRepository = it }
        }
        val database by repository.database.collectAsStateWithLifecycle()
        val lanState by repository.localSendEngine.state.collectAsStateWithLifecycle()
        val externalRefreshTick by repository.externalRefreshTick.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()

        var selectedTab by rememberSaveable { mutableStateOf(FilesTab.BROWSE) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var sortOrder by rememberSaveable { mutableStateOf(FileSortOrder.NAME_ASC) }
        var currentLocation by remember { mutableStateOf<BrowseLocation>(BrowseLocation.Local(repository.workspaceDir)) }
        var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
        var storageOverview by remember { mutableStateOf<StorageOverview?>(null) }
        var folderUsage by remember { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
        var refreshNonce by remember { mutableIntStateOf(0) }
        val selectedEntryIds = remember { mutableStateListOf<String>() }

        LaunchedEffect(currentLocation, refreshNonce, externalRefreshTick) {
            entries = when (val loc = currentLocation) {
                is BrowseLocation.Local -> repository.listLocalDirectory(loc.dir)
                is BrowseLocation.Saf -> repository.listSafDirectory(Uri.parse(loc.treeUriString), loc.docId)
            }
            storageOverview = repository.getStorageOverview()
            folderUsage = repository.computeFolderUsage(repository.workspaceDir)
        }

        hostContent {
            FilesApp(
                appState = appState,
                repository = repository,
                database = database,
                lanState = lanState,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                selectedFilterId = selectedFilterId,
                onSelectFilterId = { selectedFilterId = it },
                sortOrder = sortOrder,
                onSortOrderChange = { sortOrder = it },
                currentLocation = currentLocation,
                entries = entries,
                selectedEntryIds = selectedEntryIds,
                onToggleSelectEntry = { entryId ->
                    if (entryId in selectedEntryIds) selectedEntryIds.remove(entryId)
                    else selectedEntryIds.add(entryId)
                },
                onClearSelection = { selectedEntryIds.clear() },
                storageOverview = storageOverview,
                folderUsage = folderUsage,
                onOpenDirectory = { entry ->
                    selectedEntryIds.clear()
                    when (val loc = currentLocation) {
                        is BrowseLocation.Local -> {
                            entry.localPath?.let { path ->
                                currentLocation = BrowseLocation.Local(File(path))
                            }
                        }
                        is BrowseLocation.Saf -> {
                            currentLocation = BrowseLocation.Saf(
                                treeUriString = loc.treeUriString,
                                docId = entry.id,
                                trail = loc.trail + (entry.id to entry.name),
                            )
                        }
                    }
                },
                onNavigateUp = {
                    selectedEntryIds.clear()
                    when (val loc = currentLocation) {
                        is BrowseLocation.Local -> {
                            if (loc.dir.absolutePath != repository.workspaceDir.absolutePath) {
                                loc.dir.parentFile?.let { parent ->
                                    currentLocation = BrowseLocation.Local(parent)
                                }
                            }
                        }
                        is BrowseLocation.Saf -> {
                            if (loc.trail.size > 1) {
                                val nextTrail = loc.trail.dropLast(1)
                                currentLocation = BrowseLocation.Saf(
                                    treeUriString = loc.treeUriString,
                                    docId = nextTrail.last().first,
                                    trail = nextTrail,
                                )
                            } else {
                                currentLocation = BrowseLocation.Local(repository.workspaceDir)
                            }
                        }
                    }
                },
                onOpenLocalRoot = { dir ->
                    selectedEntryIds.clear()
                    currentLocation = BrowseLocation.Local(dir)
                    selectedTab = FilesTab.BROWSE
                },
                onOpenSafTree = { treeUriString, label ->
                    selectedEntryIds.clear()
                    val rootId = DocumentsContract.getTreeDocumentId(Uri.parse(treeUriString))
                    currentLocation = BrowseLocation.Saf(
                        treeUriString = treeUriString,
                        docId = rootId,
                        trail = listOf(rootId to label),
                    )
                    selectedTab = FilesTab.BROWSE
                },
                onRefresh = {
                    selectedEntryIds.clear()
                    refreshNonce++
                },
                onLinkSafTree = { uri, label ->
                    coroutineScope.launch {
                        val bm = repository.addSafBookmark(uri, label)
                        val rootId = DocumentsContract.getTreeDocumentId(uri)
                        currentLocation = BrowseLocation.Saf(
                            treeUriString = bm.target,
                            docId = rootId,
                            trail = listOf(rootId to bm.label),
                        )
                    }
                },
                onCreateFilter = { label, rule ->
                    coroutineScope.launch { repository.createFilter(label, rule) }
                },
                onUpdateFilter = { id, label, rule ->
                    coroutineScope.launch { repository.updateFilter(id, label, rule) }
                },
                onDeleteFilter = { id ->
                    coroutineScope.launch { repository.deleteFilter(id) }
                },
                onMoveFilter = { id, delta ->
                    coroutineScope.launch { repository.moveFilter(id, delta) }
                },
                onResetDefaultFilters = {
                    coroutineScope.launch { repository.resetDefaultFilters() }
                },
            )
        }
    }
}
