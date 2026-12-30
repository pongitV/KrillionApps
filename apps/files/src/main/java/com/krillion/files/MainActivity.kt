package com.krillion.files

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.files.model.FileSortOrder
import java.io.File

sealed interface BrowseLocation {
    data class Local(val dir: File) : BrowseLocation
    data class Saf(val treeUriString: String, val docId: String, val trail: List<Pair<String, String>>) : BrowseLocation
}

/**
 * Activity principal do Krillion Files com navegação local/SAF, filtros editáveis, LocalSend, criptografia e ZIP.
 */
class MainActivity : KrillionActivity() {
    private var pendingSendUri by mutableStateOf<Uri?>(null)
    private var pendingViewUri by mutableStateOf<Uri?>(null)
    private var isPickerMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        handleIncomingIntent(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_GET_CONTENT) {
            isPickerMode = true
        }
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            pendingViewUri = intent.data
        }
        if (intent.action == Intent.ACTION_SEND) {
            val stream = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (stream != null) {
                pendingSendUri = stream
            }
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewModel: FilesViewModel = viewModel()
        val repository = viewModel.repository
        val database by viewModel.database.collectAsStateWithLifecycle()
        val lanState by viewModel.lanState.collectAsStateWithLifecycle()
        val externalRefreshTick by viewModel.externalRefreshTick.collectAsStateWithLifecycle()
        val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
        val entries by viewModel.entries.collectAsStateWithLifecycle()
        val storageOverview by viewModel.storageOverview.collectAsStateWithLifecycle()
        val folderUsage by viewModel.folderUsage.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(FilesTab.BROWSE) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        val initialSortOrder = remember {
            val saved = KrillionViewPrefsRepository(this, "files").load().sortField
            runCatching { FileSortOrder.valueOf(saved) }.getOrDefault(FileSortOrder.MODIFIED_DESC)
        }
        var sortOrder by rememberSaveable { mutableStateOf(initialSortOrder) }
        var refreshNonce by remember { mutableIntStateOf(0) }
        val selectedEntryIds = remember { mutableStateListOf<String>() }

        LaunchedEffect(currentLocation, refreshNonce, externalRefreshTick) {
            viewModel.refreshListing()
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
                onSetSelectedEntries = { ids ->
                    selectedEntryIds.clear()
                    selectedEntryIds.addAll(ids)
                },
                onClearSelection = { selectedEntryIds.clear() },
                storageOverview = storageOverview,
                folderUsage = folderUsage,
                onOpenDirectory = { entry ->
                    selectedEntryIds.clear()
                    viewModel.openDirectory(entry)
                },
                onNavigateUp = {
                    selectedEntryIds.clear()
                    viewModel.navigateUp()
                },
                onOpenLocalRoot = { dir ->
                    selectedEntryIds.clear()
                    viewModel.openLocalRoot(dir)
                    selectedTab = FilesTab.BROWSE
                },
                onOpenSafTree = { treeUriString, label ->
                    selectedEntryIds.clear()
                    viewModel.openSafTree(treeUriString, label)
                    selectedTab = FilesTab.BROWSE
                },
                onRefresh = {
                    selectedEntryIds.clear()
                    refreshNonce++
                },
                onLinkSafTree = viewModel::linkSafTree,
                onCreateFilter = viewModel::createFilter,
                onUpdateFilter = viewModel::updateFilter,
                onDeleteFilter = viewModel::deleteFilter,
                onMoveFilter = viewModel::moveFilter,
                onResetDefaultFilters = viewModel::resetDefaultFilters,
                isPickerMode = isPickerMode,
                onPickEntryUri = { uri ->
                    setResult(
                        Activity.RESULT_OK,
                        Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    )
                    finish()
                },
                pendingSendUri = pendingSendUri,
                onConsumePendingSendUri = { pendingSendUri = null },
                pendingViewUri = pendingViewUri,
                onConsumePendingViewUri = { pendingViewUri = null },
                defaultReceiveDir = if (
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
                ) {
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                } else {
                    java.io.File(filesDir, "received").apply { mkdirs() }
                },
            )
        }
    }
}
