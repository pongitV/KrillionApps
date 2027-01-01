package com.krillion.reader.ui

import com.krillion.reader.extensions.resolveSources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.common.shizuku.ShizukuStatus
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTabBackStackHandler
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.BuildConfig
import com.krillion.reader.R
import com.krillion.reader.ReaderCrashLog
import com.krillion.reader.data.ChapterDownloadManager
import com.krillion.reader.data.ReaderRepository
import com.krillion.reader.extensions.ExtensionInstallMethod
import com.krillion.reader.extensions.OpdsFeedConfig
import com.krillion.reader.extensions.RepoExtensionInfo
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.KomikkuImportSummary
import com.krillion.reader.model.LibraryDisplayMode
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderFontFamily
import com.krillion.reader.model.ReaderThemeMode
import com.krillion.reader.model.ReaderWork
import com.krillion.reader.widget.ReaderWidgetProvider
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

enum class ReaderTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LIBRARY(R.string.tab_library, Icons.Rounded.Book, Icons.Outlined.Book),
    SHELVES(R.string.tab_shelves, Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    BROWSE(R.string.tab_browse, Icons.Rounded.Explore, Icons.Outlined.Explore),
    HISTORY(R.string.tab_history, Icons.Rounded.History, Icons.Outlined.History),
}

private enum class LibraryFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    MANGA(R.string.filter_manga),
    BOOKS(R.string.filter_books),
    PDF(R.string.filter_pdf),
    UNREAD(R.string.filter_unread),
}

@Composable
fun ReaderApp(
    appState: KrillionAppState,
    repository: ReaderRepository,
    database: ReaderDatabase,
    selectedTab: ReaderTab,
    onSelectTab: (ReaderTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    incomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val installedExtensions by repository.extensionLoader.installed.collectAsStateWithLifecycle()
    val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()

    var openShelfId by remember { mutableStateOf<String?>(null) }
    var openWorkId by remember { mutableStateOf<String?>(null) }
    var tempRemoteWork by remember { mutableStateOf<ReaderWork?>(null) }
    var openDocWorkId by remember { mutableStateOf<String?>(null) }
    var openMangaSession by remember { mutableStateOf<Pair<ReaderWork, ReaderChapter?>?>(null) }
    var activeSource by remember { mutableStateOf<Source?>(null) }
    var activeOpdsFeed by remember { mutableStateOf<OpdsFeedConfig?>(null) }
    var webViewUrl by remember { mutableStateOf<String?>(null) }
    var browseSubTab by remember { mutableIntStateOf(0) }

    var showDisplayDialog by remember { mutableStateOf(false) }
    var showAddRepoDialog by remember { mutableStateOf(false) }
    var showAddOpdsDialog by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var librarySearchQuery by remember { mutableStateOf("") }
    var librarySearchExpanded by remember { mutableStateOf(false) }
    var extensionFailures by remember { mutableStateOf(emptyList<String>()) }
    var installingPkg by remember { mutableStateOf<String?>(null) }
    var syncingRepoUrl by remember { mutableStateOf<String?>(null) }
    var isRefreshingWork by remember { mutableStateOf(false) }
    var downloadingChapterUrl by remember { mutableStateOf<String?>(null) }
    var pendingImportShelfId by remember { mutableStateOf<String?>(null) }
    var komikkuSummary by remember { mutableStateOf<KomikkuImportSummary?>(null) }
    var showMissingExtDialog by remember { mutableStateOf(false) }
    var resolvingMissingExts by remember { mutableStateOf(false) }
    var matchedMissingExts by remember { mutableStateOf<List<RepoExtensionInfo>>(emptyList()) }
    var batchInstallingExts by remember { mutableStateOf(false) }
    var batchExtDone by remember { mutableIntStateOf(0) }
    var batchExtTotal by remember { mutableIntStateOf(0) }
    var batchExtCurrentName by remember { mutableStateOf("") }

    fun triggerResolveMissingExtensions(
        sourceIds: Set<Long> = emptySet(),
        sourceNames: List<String> = emptyList(),
    ) {
        scope.launch {
            resolvingMissingExts = true
            matchedMissingExts = emptyList()
            matchedMissingExts = repository.resolveMissingExtensions(
                missingSourceIds = sourceIds,
                missingSourceNames = sourceNames,
                syncAllRepos = true,
            )
            resolvingMissingExts = false
        }
    }

    LaunchedEffect(komikkuSummary) {
        val s = komikkuSummary ?: return@LaunchedEffect
        if (s.missingSourceIds.isNotEmpty() || s.missingSourceNames.isNotEmpty()) {
            triggerResolveMissingExtensions(s.missingSourceIds, s.missingSourceNames)
        }
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val sourceProvider: (Long) -> HttpSource? = remember(installedExtensions, database.extensionRepos, database.knownSources) {
        val index = resolveSources(installedExtensions, database.extensionRepos, database.knownSources)
        index::get
    }

    fun importDocument(uri: Uri, targetShelfId: String? = null) {
        scope.launch {
            val work = repository.importFromUri(uri, targetShelfId = targetShelfId)
            if (work != null) {
                ReaderWidgetProvider.requestUpdate(context)
                if (targetShelfId == null) {
                    if (work.format == DocumentFormat.CBZ) {
                        openMangaSession = work to null
                    } else {
                        openDocWorkId = work.id
                    }
                }
                showMessage(appResources.getString(R.string.msg_imported))
            } else {
                showMessage(appResources.getString(R.string.msg_import_error))
            }
        }
    }

    LaunchedEffect(incomingUri) {
        incomingUri?.let { uri ->
            onConsumeIncomingUri()
            importDocument(uri)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val shelfTarget = pendingImportShelfId
        pendingImportShelfId = null
        if (uri != null) importDocument(uri, shelfTarget)
    }

    val importKomikkuLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Cannot read file")
                    repository.importKomikkuBackup(bytes)
                }
            }.onSuccess { summary ->
                ReaderWidgetProvider.requestUpdate(context)
                komikkuSummary = summary
            }.onFailure { err ->
                showMessage("${appResources.getString(R.string.msg_backup_error)}: ${err.message.orEmpty()}")
            }
        }
    }

    val exportKomikkuLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = repository.exportKomikkuBackup()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: error("Cannot write file")
                }
            }.onSuccess {
                showMessage(appResources.getString(R.string.msg_backup_ok))
            }.onFailure {
                showMessage(appResources.getString(R.string.msg_backup_error))
            }
        }
    }

    val jsonBackupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportLibraryJson() },
        onImportJson = { repository.importLibraryJsonSuspend(it) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
        onImportFinished = { ok ->
            if (ok) {
                ReaderWidgetProvider.requestUpdate(context)
                scope.launch { repository.extensionLoader.reloadExtensions() }
            }
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
    )

    // --- Overlays em tela cheia ---
    webViewUrl?.let { url ->
        SourceWebViewDialog(initialUrl = url, onDismiss = { webViewUrl = null })
    }

    val activeDocWork = openDocWorkId?.let { id -> database.works.firstOrNull { it.id == id } }
    if (activeDocWork != null) {
        DocumentViewerScreen(
            book = activeDocWork,
            repository = repository,
            settings = database.settings,
            onUpdateSettings = repository::updateSettings,
            onProgressChanged = { unit, total ->
                repository.updateProgress(activeDocWork.id, unit, total)
                ReaderWidgetProvider.requestUpdate(context)
            },
            onAddBookmark = { unit, label ->
                repository.addBookmark(activeDocWork.id, unit, label)
                showMessage(appResources.getString(R.string.msg_bookmark_added))
            },
            onBack = { openDocWorkId = null },
        )
        return
    }

    openMangaSession?.let { (work, chapter) ->
        val src = sourceProvider(work.sourceId)
        val localCbz = if (work.format == DocumentFormat.CBZ && work.localFileName.isNotBlank()) {
            repository.fileFor(work)
        } else null
        MangaChapterViewerScreen(
            work = work,
            chapter = chapter,
            localCbzFile = localCbz,
            source = src,
            initialMode = work.preferredReadingMode ?: database.settings.defaultMangaReadingMode,
            onModeChange = { mode -> repository.setWorkReadingMode(work.id, mode) },
            onProgressChanged = { pageIdx, total, markRead ->
                if (chapter != null) {
                    repository.updateChapterProgress(work.id, chapter.url, pageIdx, total, markRead)
                } else {
                    repository.updateProgress(work.id, pageIdx, total)
                }
                ReaderWidgetProvider.requestUpdate(context)
            },
            onBack = { openMangaSession = null },
        )
        return
    }

    if (extensionFailures.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { extensionFailures = emptyList() },
            title = { Text(appString(R.string.reader_extension_failures)) },
            text = {
                LazyColumn {
                    itemsIndexed(extensionFailures) { _, failure ->
                        Text(failure, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { extensionFailures = emptyList() }) { Text(appString(android.R.string.ok)) }
            },
        )
    }

    val detailWork = openWorkId?.let { id -> database.works.firstOrNull { it.id == id } } ?: tempRemoteWork
    if (detailWork != null) {
        val src = sourceProvider(detailWork.sourceId)
        val loadErrors by repository.extensionLoader.lastErrors.collectAsStateWithLifecycle()
        val indexed = remember(database.extensionRepos, detailWork.sourceId) {
            database.extensionRepos.asSequence().flatMap { it.cachedExtensions.asSequence() }
                .firstOrNull { ext -> ext.sources.any { it.id == detailWork.sourceId } }
        }
        WorkDetailScreen(
            sourceIssue = when {
                src != null -> null
                indexed == null && database.extensionRepos.any { it.cachedExtensions.isNotEmpty() } ->
                    appString(R.string.source_not_indexed, detailWork.sourceName.ifBlank { detailWork.sourceId.toString() })
                indexed != null && indexed.pkgName in loadErrors ->
                    appString(R.string.source_load_failed, indexed.name, loadErrors[indexed.pkgName].orEmpty().take(180))
                else -> null
            },
            work = detailWork,
            history = database.history,
            onPageCount = { url, count -> repository.rememberPageCount(detailWork.id, url, count) },
            shelves = database.shelves,
            source = src,
            isRefreshing = isRefreshingWork,
            downloadingChapterUrl = downloadingChapterUrl,
            onToggleLibrary = {
                if (database.works.none { it.id == detailWork.id }) {
                    repository.upsertWork(detailWork.copy(isFavorite = true, inLibrary = true))
                    openWorkId = detailWork.id
                    tempRemoteWork = null
                } else {
                    repository.toggleFavorite(detailWork.id)
                }
                ReaderWidgetProvider.requestUpdate(context)
            },
            onToggleShelf = { shelfId ->
                if (database.works.none { it.id == detailWork.id }) {
                    repository.upsertWork(detailWork.copy(shelfIds = listOf(shelfId), inLibrary = true))
                    openWorkId = detailWork.id
                    tempRemoteWork = null
                } else {
                    repository.toggleWorkInShelf(detailWork.id, shelfId)
                }
            },
            onRefreshFromSource = {
                val http = src ?: return@WorkDetailScreen
                scope.launch {
                    isRefreshingWork = true
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val sManga = SManga.create().apply {
                                url = detailWork.remoteUrl
                                title = detailWork.title
                            }
                            val existingSChs = detailWork.chapters.map { ch ->
                                SChapter.create().apply {
                                    url = ch.url
                                    name = ch.name
                                }
                            }
                            val update = http.getMangaUpdate(sManga, existingSChs, fetchDetails = true, fetchChapters = true)
                            val updatedManga = update.manga()
                            val updatedChs = update.chapters()
                            val mergedChs = updatedChs.mapIndexed { idx, sCh ->
                                val prev = detailWork.chapters.firstOrNull { it.url == sCh.url }
                                @Suppress("DEPRECATION")
                                ReaderChapter(
                                    url = sCh.url,
                                    name = sCh.name,
                                    scanlator = sCh.scanlator.orEmpty(),
                                    chapterNumber = sCh.chapter_number,
                                    dateUpload = sCh.date_upload,
                                    read = prev?.read ?: false,
                                    bookmarked = prev?.bookmarked ?: false,
                                    lastPageRead = prev?.lastPageRead ?: 0,
                                    totalPages = prev?.totalPages ?: 0,
                                    downloaded = prev?.downloaded ?: false,
                                    sourceOrder = idx,
                                )
                            }
                            @Suppress("DEPRECATION")
                            detailWork.copy(
                                title = updatedManga.title.ifBlank { detailWork.title },
                                author = updatedManga.author.orEmpty().ifBlank { detailWork.author },
                                artist = updatedManga.artist.orEmpty().ifBlank { detailWork.artist },
                                description = updatedManga.description.orEmpty().ifBlank { detailWork.description },
                                genres = updatedManga.genres.ifEmpty { detailWork.genres },
                                status = updatedManga.status,
                                coverUrl = updatedManga.thumbnail_url ?: detailWork.coverUrl,
                                chapters = mergedChs.ifEmpty { detailWork.chapters },
                            )
                        }
                    }.onSuccess { refreshed ->
                        repository.upsertWork(refreshed)
                        if (tempRemoteWork != null) {
                            openWorkId = refreshed.id
                            tempRemoteWork = null
                        }
                        showMessage(appResources.getString(R.string.msg_work_updated))
                    }.onFailure { err ->
                        showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                    }
                    isRefreshingWork = false
                }
            },
            onOpenWebView = { webViewUrl = it },
            onOpenLocalDocument = {
                if (detailWork.format == DocumentFormat.CBZ) {
                    openMangaSession = detailWork to null
                } else {
                    openDocWorkId = detailWork.id
                }
            },
            onReadChapter = { ch ->
                if (database.works.none { it.id == detailWork.id }) {
                    repository.upsertWork(detailWork)
                    openWorkId = detailWork.id
                    tempRemoteWork = null
                }
                openMangaSession = detailWork to ch
            },
            onToggleChapterRead = { ch -> repository.setChapterRead(detailWork.id, ch.url, !ch.read) },
            onToggleChapterBookmark = { ch -> repository.toggleChapterBookmark(detailWork.id, ch.url) },
            onDownloadChapter = { ch ->
                val http = src ?: return@WorkDetailScreen
                scope.launch {
                    downloadingChapterUrl = ch.url
                    val res = ChapterDownloadManager.downloadChapter(
                        context = context,
                        source = http,
                        workUrl = detailWork.remoteUrl,
                        chapterUrl = ch.url,
                        chapterName = ch.name,
                    )
                    res.onSuccess { count ->
                        repository.markChapterDownloaded(detailWork.id, ch.url, true, count)
                        showMessage(appResources.getString(R.string.msg_chapter_downloaded, count))
                    }.onFailure { err ->
                        showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                    }
                    downloadingChapterUrl = null
                }
            },
            onDeleteWork = {
                repository.removeWork(detailWork.id)
                openWorkId = null
                tempRemoteWork = null
                ReaderWidgetProvider.requestUpdate(context)
            },
            onBack = {
                openWorkId = null
                tempRemoteWork = null
            },
        )
        return
    }

    activeSource?.let { src ->
        SourceCatalogueScreen(
            source = src,
            onSelectManga = { sManga ->
                val existing = database.works.firstOrNull { it.sourceId == src.id && it.remoteUrl == sManga.url }
                if (existing != null) {
                    openWorkId = existing.id
                } else {
                    tempRemoteWork = ReaderWork(
                        type = LibraryItemType.EXTENSION_MANGA,
                        title = sManga.title,
                        author = sManga.author.orEmpty(),
                        artist = sManga.artist.orEmpty(),
                        description = sManga.description.orEmpty(),
                        genres = sManga.genres,
                        status = sManga.status,
                        coverUrl = sManga.thumbnail_url,
                        sourceId = src.id,
                        sourceName = src.name,
                        remoteUrl = sManga.url,
                        inLibrary = false,
                    )
                }
            },
            onOpenWebView = { webViewUrl = it },
            onBack = { activeSource = null },
        )
        return
    }

    activeOpdsFeed?.let { feed ->
        OpdsBrowserScreen(
            feed = feed,
            onDownloadBook = { entry ->
                val url = entry.acquisitionUrl ?: return@OpdsBrowserScreen
                scope.launch {
                    val imported = repository.importOpdsFile(
                        title = entry.title,
                        author = entry.author,
                        coverUrl = entry.coverUrl,
                        downloadUrl = url,
                        mime = entry.acquisitionMime,
                    )
                    if (imported != null) {
                        ReaderWidgetProvider.requestUpdate(context)
                        showMessage(appResources.getString(R.string.msg_imported))
                    } else {
                        showMessage(appResources.getString(R.string.msg_import_error))
                    }
                }
            },
            onBack = { activeOpdsFeed = null },
        )
        return
    }

    BackHandler(enabled = showSettingsScreen || openShelfId != null) {
        when {
            showSettingsScreen -> onShowSettingsScreen(false)
            openShelfId != null -> openShelfId = null
        }
    }
    KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && openShelfId == null,
    )

    val libraryWorks = remember(database.works) {
        database.works.filter { it.inLibrary }
    }

    val filteredLibrary = remember(libraryWorks, libraryFilter, librarySearchQuery, database.settings.sortOrder) {
        val q = librarySearchQuery.trim().lowercase()
        val base = when (libraryFilter) {
            LibraryFilter.ALL -> libraryWorks
            LibraryFilter.MANGA -> libraryWorks.filter { it.isVisualSeries }
            LibraryFilter.BOOKS -> libraryWorks.filter {
                it.type == LibraryItemType.LOCAL_BOOK || it.type == LibraryItemType.OPDS_BOOK
            }
            LibraryFilter.PDF -> libraryWorks.filter { it.format == DocumentFormat.PDF }
            LibraryFilter.UNREAD -> libraryWorks.filter { it.unreadCount > 0 }
        }.filter { w ->
            q.isEmpty() ||
                w.title.lowercase().contains(q) ||
                w.author.lowercase().contains(q) ||
                w.sourceName.lowercase().contains(q) ||
                w.genres.any { it.lowercase().contains(q) }
        }
        sortWorks(base, database.settings.sortOrder)
    }

    val navItems = listOf(
        KrillionNavItem(appString(R.string.tab_library), Icons.Outlined.Book, Icons.Rounded.Book, badgeCount = libraryWorks.size),
        KrillionNavItem(appString(R.string.tab_shelves), Icons.Outlined.CollectionsBookmark, Icons.Rounded.CollectionsBookmark, badgeCount = database.shelves.size),
        KrillionNavItem(appString(R.string.tab_browse), Icons.Outlined.Explore, Icons.Rounded.Explore),
        KrillionNavItem(appString(R.string.tab_history), Icons.Outlined.History, Icons.Rounded.History),
    )

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = {
            openShelfId = null
            onShowSettingsScreen(false)
            onSelectTab(ReaderTab.entries[it])
        },
        showNavigation = !showSettingsScreen,
    ) { isExpanded ->
        val dockReserve = if (!showSettingsScreen && !isExpanded) 86.dp else 0.dp
        CompositionLocalProvider(LocalKrillionDockBottomPadding provides dockReserve) {
            Scaffold(
                topBar = {
                    val topSubtitle = when (selectedTab) {
                        ReaderTab.LIBRARY -> appString(R.string.label_shelf_meta, libraryWorks.size)
                        ReaderTab.SHELVES -> appString(R.string.label_shelf_meta, database.shelves.size)
                        else -> null
                    }
                    KrillionTopAppBar(
                        title = appString(R.string.app_name),
                        subtitle = topSubtitle,
                        showSettingsScreen = showSettingsScreen,
                        themeTransitionState = appState.themeTransitionState,
                        onOpenSettings = { onShowSettingsScreen(true) },
                        onBackFromSettings = { onShowSettingsScreen(false) },
                        onOpenGridSort = if (!showSettingsScreen && (selectedTab == ReaderTab.LIBRARY || openShelfId != null)) {
                            { showDisplayDialog = true }
                        } else null,
                    )
                },
                floatingActionButton = {
                    if (!showSettingsScreen && !librarySearchExpanded && (selectedTab == ReaderTab.LIBRARY || openShelfId != null)) {
                        KrillionPrimaryFab(
                            icon = Icons.Outlined.Add,
                            contentDescription = appString(R.string.btn_open_file),
                            onClick = {
                                pendingImportShelfId = openShelfId
                                openDocLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/epub+zip",
                                        "text/plain",
                                        "text/markdown",
                                        "application/vnd.comicbook+zip",
                                        "application/octet-stream",
                                    ),
                                )
                            },
                            modifier = Modifier.padding(bottom = dockReserve),
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = dockReserve),
                    )
                },
                bottomBar = {
                    if (!showSettingsScreen && !isExpanded) {
                        KrillionGlideNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab.ordinal,
                            onSelect = {
                                openShelfId = null
                                onSelectTab(ReaderTab.entries[it])
                            },
                        )
                    }
                },
            ) { innerPadding ->
                if (showSettingsScreen) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.privacy_summary),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        extraSections = {
                            KrillionSettingsGroup(title = appString(R.string.section_settings_repos)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showAddRepoDialog = true }) {
                                        Text(appString(R.string.btn_add_repo))
                                    }
                                    OutlinedButton(onClick = { showAddOpdsDialog = true }) {
                                        Text(appString(R.string.btn_add_opds))
                                    }
                                }
                                if (database.extensionRepos.isEmpty() && database.opdsFeeds.isEmpty()) {
                                    Text(
                                        text = appString(R.string.empty_extensions_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                database.extensionRepos.forEach { repo ->
                                    val isSyncing = syncingRepoUrl == repo.baseUrl
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${repo.name} (${repo.cachedExtensions.size})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = repo.baseUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.width(20.dp).height(20.dp),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        syncingRepoUrl = repo.baseUrl
                                                        repository.addAndSyncExtensionRepo(repo.baseUrl).onSuccess { r ->
                                                            showMessage(appResources.getString(R.string.msg_repo_synced, r.name, r.cachedExtensions.size))
                                                        }.onFailure { err ->
                                                            showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                                                        }
                                                        syncingRepoUrl = null
                                                    }
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.btn_sync_repo))
                                            }
                                        }
                                        IconButton(onClick = { repository.removeExtensionRepo(repo.baseUrl) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                                        }
                                    }
                                }
                                database.opdsFeeds.forEach { feed ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(feed.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(feed.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { repository.removeOpdsFeed(feed.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                                        }
                                    }
                                }
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_show_nsfw),
                                    checked = database.settings.showNsfwExtensions,
                                    onCheckedChange = { checked ->
                                        repository.updateSettings { it.copy(showNsfwExtensions = checked) }
                                    },
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = appString(
                                            if (shizukuState.isReady) R.string.label_shizuku_ready else R.string.label_shizuku_optional,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (shizukuState.isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (!shizukuState.isReady) {
                                        TextButton(
                                            onClick = {
                                                if (shizukuState.status == ShizukuStatus.PERMISSION_REQUIRED) {
                                                    KrillionShizukuBridge.requestPermission()
                                                } else {
                                                    KrillionShizukuBridge.openShizukuApp(context)
                                                }
                                            },
                                        ) {
                                            Text(
                                                appString(
                                                    if (shizukuState.status == ShizukuStatus.PERMISSION_REQUIRED) R.string.btn_grant_shizuku else R.string.btn_open_shizuku,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                            KrillionSettingsGroup(title = appString(R.string.section_settings_manga)) {
                                Text(appString(R.string.label_reading_mode), style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MangaReadingMode.entries.take(3).forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.defaultMangaReadingMode == mode,
                                            onClick = { repository.updateSettings { it.copy(defaultMangaReadingMode = mode) } },
                                            label = {
                                                Text(
                                                    appString(
                                                        when (mode) {
                                                            MangaReadingMode.RTL -> R.string.mode_rtl
                                                            MangaReadingMode.LTR -> R.string.mode_ltr
                                                            MangaReadingMode.WEBTOON -> R.string.mode_webtoon
                                                            MangaReadingMode.SINGLE_VERTICAL -> R.string.mode_vertical
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_volume_keys),
                                    checked = database.settings.volumeKeyNavigation,
                                    onCheckedChange = { checked ->
                                        repository.updateSettings { it.copy(volumeKeyNavigation = checked) }
                                    },
                                )
                            }
                            KrillionSettingsGroup(title = appString(R.string.section_settings_books)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReaderThemeMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.themeMode == mode,
                                            onClick = { repository.updateSettings { it.copy(themeMode = mode) } },
                                            label = {
                                                Text(
                                                    appString(
                                                        when (mode) {
                                                            ReaderThemeMode.AMOLED -> R.string.theme_amoled
                                                            ReaderThemeMode.DARK -> R.string.theme_dark
                                                            ReaderThemeMode.SEPIA -> R.string.theme_sepia
                                                            ReaderThemeMode.PAPER -> R.string.theme_paper
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                Text(appString(R.string.label_font_family), style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReaderFontFamily.entries.forEach { fam ->
                                        FilterChip(
                                            selected = database.settings.fontFamily == fam,
                                            onClick = { repository.updateSettings { it.copy(fontFamily = fam) } },
                                            label = {
                                                Text(
                                                    appString(
                                                        when (fam) {
                                                            ReaderFontFamily.SERIF -> R.string.font_serif
                                                            ReaderFontFamily.SANS -> R.string.font_sans
                                                            ReaderFontFamily.MONO -> R.string.font_mono
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                Text(appString(R.string.label_font_size, database.settings.fontSizeSp))
                                Slider(
                                    value = database.settings.fontSizeSp.toFloat(),
                                    onValueChange = { v -> repository.updateSettings { it.copy(fontSizeSp = v.toInt()) } },
                                    valueRange = 12f..32f,
                                )
                                Text(appString(R.string.label_margins, database.settings.marginDp))
                                Slider(
                                    value = database.settings.marginDp.toFloat(),
                                    onValueChange = { v -> repository.updateSettings { it.copy(marginDp = v.toInt()) } },
                                    valueRange = 8f..48f,
                                )
                            }
                            KrillionSettingsGroup(title = appString(R.string.section_settings_display)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LibraryDisplayMode.entries.take(2).forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.displayMode == mode,
                                            onClick = { repository.updateSettings { it.copy(displayMode = mode) } },
                                            label = {
                                                Text(appString(if (mode == LibraryDisplayMode.COMPACT_GRID) R.string.display_compact else R.string.display_comfortable))
                                            },
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LibraryDisplayMode.entries.drop(2).forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.displayMode == mode,
                                            onClick = { repository.updateSettings { it.copy(displayMode = mode) } },
                                            label = {
                                                Text(appString(if (mode == LibraryDisplayMode.COVER_ONLY_GRID) R.string.display_cover_only else R.string.display_list))
                                            },
                                        )
                                    }
                                }
                                if (database.settings.displayMode != LibraryDisplayMode.LIST) {
                                    Text(appString(R.string.label_grid_columns, database.settings.gridColumns))
                                    Slider(
                                        value = database.settings.gridColumns.toFloat(),
                                        onValueChange = { v ->
                                            val next = kotlin.math.round(v).toInt().coerceIn(2, 5)
                                            if (next != database.settings.gridColumns) {
                                                repository.updateSettings { it.copy(gridColumns = next) }
                                            }
                                        },
                                        valueRange = 2f..5f,
                                        steps = 2,
                                    )
                                }
                            }
                            KrillionSettingsGroup(title = appString(R.string.section_komikku_backup)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { importKomikkuLauncher.launch(arrayOf("*/*")) }) {
                                        Text(appString(R.string.btn_import_tachibk))
                                    }
                                    FilterChip(
                                        selected = false,
                                        onClick = { exportKomikkuLauncher.launch("krillion-reader.tachibk") },
                                        label = { Text(appString(R.string.btn_export_tachibk)) },
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        showMissingExtDialog = true
                                        triggerResolveMissingExtensions()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.btn_download_missing_exts))
                                }
                            }
                            KrillionBackupSection(
                                onExportClick = { jsonBackupLaunchers.launchExport("krillion-reader-backup.json") },
                                onImportClick = { jsonBackupLaunchers.launchImport() },
                            )
                            var crashLogText by remember { mutableStateOf(ReaderCrashLog.read(context)) }
                            crashLogText?.let { logText ->
                                KrillionSettingsGroup(title = appString(R.string.section_diagnostics)) {
                                    Text(
                                        text = logText.take(600),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 10,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("Krillion Reader Crash Log", logText))
                                                showMessage(appResources.getString(R.string.msg_log_copied))
                                            },
                                        ) {
                                            Text(appString(R.string.btn_copy_log))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ReaderCrashLog.clear(context)
                                                crashLogText = null
                                            },
                                        ) {
                                            Text(appString(R.string.btn_clear_log))
                                        }
                                    }
                                }
                            }
                        },
                    )
                } else {
                    val contentMod = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())
                    when (selectedTab) {
                        ReaderTab.LIBRARY -> Box(modifier = contentMod) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                KrillionActiveSearchChip(
                                    query = librarySearchQuery,
                                    onOpenSearch = { librarySearchExpanded = true },
                                    onClear = { librarySearchQuery = "" },
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(LibraryFilter.entries) { f ->
                                        FilterChip(
                                            selected = libraryFilter == f,
                                            onClick = { libraryFilter = f },
                                            label = { Text(appString(f.labelRes)) },
                                        )
                                    }
                                }
                                if (filteredLibrary.isEmpty()) {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        KrillionEmptyState(
                                            icon = Icons.Outlined.Book,
                                            title = appString(R.string.empty_library_title),
                                            subtitle = appString(R.string.empty_library_sub),
                                            actionLabel = appString(R.string.btn_open_file),
                                            onAction = {
                                                openDocLauncher.launch(
                                                    arrayOf(
                                                        "application/pdf",
                                                        "application/epub+zip",
                                                        "text/plain",
                                                        "text/markdown",
                                                        "application/vnd.comicbook+zip",
                                                        "application/octet-stream",
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                } else {
                                    WorkCollectionView(
                                        works = filteredLibrary,
                                        displayMode = database.settings.displayMode,
                                        columns = database.settings.gridColumns,
                                        sourceProvider = sourceProvider,
                                        onOpenWork = { work -> openWorkId = work.id },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            KrillionExpandableSearchFab(
                                expanded = librarySearchExpanded,
                                query = librarySearchQuery,
                                placeholder = appString(R.string.label_search_hint),
                                onExpandedChange = { librarySearchExpanded = it },
                                onQueryChange = { librarySearchQuery = it },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = if (librarySearchExpanded) 0.dp else 16.dp,
                                        bottom = if (librarySearchExpanded) 0.dp else 84.dp,
                                    ),
                            )
                        }

                        ReaderTab.SHELVES -> {
                            val activeShelf = openShelfId?.let { id -> database.shelves.firstOrNull { it.id == id } }
                            if (activeShelf != null) {
                                Box(modifier = contentMod) {
                                    ShelfDetailScreen(
                                        shelf = activeShelf,
                                        allWorks = database.works,
                                        displayMode = activeShelf.displayModeOverride ?: database.settings.displayMode,
                                        columns = database.settings.gridColumns,
                                        sortOrder = database.settings.sortOrder,
                                        sourceProvider = sourceProvider,
                                        onOpenWork = { openWorkId = it.id },
                                        onToggleWorkInShelf = { workId -> repository.toggleWorkInShelf(workId, activeShelf.id) },
                                        onDisplayModeChange = { mode -> repository.updateSettings { it.copy(displayMode = mode) } },
                                        onColumnsChange = { cols -> repository.updateSettings { it.copy(gridColumns = cols) } },
                                        onSortOrderChange = { order -> repository.updateSettings { it.copy(sortOrder = order) } },
                                        onImportLocalToShelf = {
                                            pendingImportShelfId = activeShelf.id
                                            openDocLauncher.launch(
                                                arrayOf("application/pdf", "application/epub+zip", "text/plain", "text/markdown", "application/vnd.comicbook+zip", "application/octet-stream"),
                                            )
                                        },
                                        onBack = { openShelfId = null },
                                    )
                                }
                            } else {
                                ShelvesOverviewScreen(
                                    shelves = database.shelves,
                                    works = libraryWorks,
                                    sourceProvider = sourceProvider,
                                    onOpenShelf = { openShelfId = it.id },
                                    onOpenWork = { openWorkId = it.id },
                                    onCreateShelf = { repository.createShelf(it) },
                                    onRenameShelf = repository::renameShelf,
                                    onDeleteShelf = repository::deleteShelf,
                                    modifier = contentMod,
                                )
                            }
                        }

                        ReaderTab.BROWSE -> BrowseScreen(
                            installedExtensions = installedExtensions,
                            extensionRepos = database.extensionRepos,
                            opdsFeeds = database.opdsFeeds,
                            knownSourceIds = database.knownSources.keys,
                            showNsfw = database.settings.showNsfwExtensions,
                            onOpenSource = { activeSource = it },
                            onOpenOpdsFeed = { activeOpdsFeed = it },
                            onInstallExtension = { info ->
                                scope.launch {
                                    installingPkg = info.pkgName
                                    val res = repository.extensionLoader.installExtensionSmart(info, preferShizuku = true)
                                    res.onSuccess { installed ->
                                        val msgRes = if (installed.method == ExtensionInstallMethod.SHIZUKU_SILENT) {
                                            R.string.msg_ext_installed_shizuku
                                        } else {
                                            R.string.msg_ext_installed
                                        }
                                        showMessage(appResources.getString(msgRes, installed.extension.name))
                                    }.onFailure { err ->
                                        showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                                    }
                                    installingPkg = null
                                }
                            },
                            onUninstallExtension = { pkg ->
                                scope.launch {
                                    repository.extensionLoader.uninstallPrivateExtension(pkg)
                                    showMessage(appResources.getString(R.string.msg_ext_removed))
                                }
                            },
                            onAddRepo = { url ->
                                scope.launch {
                                    syncingRepoUrl = url
                                    repository.addAndSyncExtensionRepo(url).onSuccess { repo ->
                                        showMessage(appResources.getString(R.string.msg_repo_synced, repo.name, repo.cachedExtensions.size))
                                    }.onFailure { err ->
                                        showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                                    }
                                    syncingRepoUrl = null
                                }
                            },
                            onSyncRepo = { url ->
                                scope.launch {
                                    syncingRepoUrl = url
                                    repository.addAndSyncExtensionRepo(url).onSuccess { repo ->
                                        showMessage(appResources.getString(R.string.msg_repo_synced, repo.name, repo.cachedExtensions.size))
                                    }.onFailure { err ->
                                        showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                                    }
                                    syncingRepoUrl = null
                                }
                            },
                            onRemoveRepo = repository::removeExtensionRepo,
                            onAddOpdsFeed = repository::addOpdsFeed,
                            onRemoveOpdsFeed = repository::removeOpdsFeed,
                            installingPkg = installingPkg,
                            syncingRepoUrl = syncingRepoUrl,
                            initialSubTab = browseSubTab,
                            modifier = contentMod,
                        )

                        ReaderTab.HISTORY -> {
                            val historyRows = remember(database.history, database.works) {
                                database.history.mapNotNull { h ->
                                    val w = database.works.firstOrNull { it.id == h.workId } ?: return@mapNotNull null
                                    h to w
                                }
                            }
                            if (historyRows.isEmpty()) {
                                Box(modifier = contentMod) {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.History,
                                        title = appString(R.string.empty_history_title),
                                        subtitle = appString(R.string.empty_history_sub),
                                    )
                                }
                            } else {
                                val df = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
                                LazyColumn(
                                    modifier = contentMod,
                                    contentPadding = krillionListPaddingWithDock(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    item {
                                        KrillionSectionHeader(
                                            title = appString(R.string.tab_history),
                                            trailingBadge = "${historyRows.size}",
                                        )
                                    }
                                    itemsIndexed(historyRows, key = { idx, row -> "${row.first.id}#$idx" }) { _, (h, work) ->
                                        KrillionBundledCard(
                                            onClick = { openWorkId = work.id },
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                WorkCoverImage(
                                                    work = work,
                                                    source = sourceProvider(work.sourceId),
                                                    modifier = Modifier.width(44.dp).height(64.dp).clip(RoundedCornerShape(8.dp)),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(work.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    val chapter = work.chapters.firstOrNull { it.url == h.chapterUrl }
                                                    val position = chapter?.let { chapterProgressText(it, started = true) }
                                                    Text(listOfNotNull(h.chapterName, position).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                                                    Text(
                                                        text = df.format(Date(h.lastReadMillis)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                KrillionBadge(text = work.badgeLabel, highlighted = false)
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

    if (showAddRepoDialog) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRepoDialog = false },
            title = { Text(appString(R.string.btn_add_repo)) },
            text = {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(appString(R.string.label_repo_url_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = url.startsWith("http"),
                    onClick = {
                        val trimmed = url.trim()
                        showAddRepoDialog = false
                        scope.launch {
                            syncingRepoUrl = trimmed
                            repository.addAndSyncExtensionRepo(trimmed).onSuccess { r ->
                                showMessage(appResources.getString(R.string.msg_repo_synced, r.name, r.cachedExtensions.size))
                            }.onFailure { err ->
                                showMessage(err.message ?: appResources.getString(R.string.msg_load_error))
                            }
                            syncingRepoUrl = null
                        }
                    },
                ) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddRepoDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }

    if (showAddOpdsDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddOpdsDialog = false },
            title = { Text(appString(R.string.btn_add_opds)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(appString(R.string.label_shelf_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(appString(R.string.label_opds_url_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = url.startsWith("http"),
                    onClick = {
                        repository.addOpdsFeed(name.trim(), url.trim())
                        showAddOpdsDialog = false
                    },
                ) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddOpdsDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }

    if (showDisplayDialog) {
        DisplayModeSortDialog(
            displayMode = database.settings.displayMode,
            columns = database.settings.gridColumns,
            sortOrder = database.settings.sortOrder,
            onDisplayModeChange = { mode -> repository.updateSettings { it.copy(displayMode = mode) } },
            onColumnsChange = { cols -> repository.updateSettings { it.copy(gridColumns = cols) } },
            onSortOrderChange = { order -> repository.updateSettings { it.copy(sortOrder = order) } },
            onDismiss = { showDisplayDialog = false },
        )
    }

    if (komikkuSummary != null || showMissingExtDialog) {
        val summary = komikkuSummary
        val closeDialog = {
            if (!batchInstallingExts) {
                komikkuSummary = null
                showMissingExtDialog = false
            }
        }
        AlertDialog(
            onDismissRequest = closeDialog,
            title = {
                Text(
                    appString(
                        if (summary != null) R.string.title_komikku_imported else R.string.btn_download_missing_exts,
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (summary != null) {
                        Text(appString(R.string.summary_komikku_counts, summary.worksAdded, summary.shelvesAdded, summary.reposAdded, summary.historyAdded))
                        if (summary.missingSourceNames.isNotEmpty()) {
                            Text(
                                text = appString(R.string.summary_komikku_missing, summary.missingSourceNames.take(8).joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Status Shizuku (opcional para instalação silenciosa)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = appString(
                                    if (shizukuState.isReady) R.string.label_shizuku_ready else R.string.label_shizuku_optional,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (shizukuState.isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (!shizukuState.isReady && !batchInstallingExts) {
                                TextButton(
                                    onClick = {
                                        if (shizukuState.status == ShizukuStatus.PERMISSION_REQUIRED) {
                                            KrillionShizukuBridge.requestPermission()
                                        } else {
                                            KrillionShizukuBridge.openShizukuApp(context)
                                        }
                                    },
                                ) {
                                    Text(
                                        appString(
                                            if (shizukuState.status == ShizukuStatus.PERMISSION_REQUIRED) R.string.btn_grant_shizuku else R.string.btn_open_shizuku,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }

                    when {
                        batchInstallingExts -> {
                            Text(
                                text = appString(R.string.label_installing_ext_progress, batchExtDone + 1, batchExtTotal.coerceAtLeast(1), batchExtCurrentName),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            LinearProgressIndicator(
                                progress = {
                                    if (batchExtTotal > 0) batchExtDone.toFloat() / batchExtTotal.toFloat() else 0f
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        resolvingMissingExts -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                                Text(appString(R.string.label_resolving_exts), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        matchedMissingExts.isNotEmpty() -> {
                            Text(
                                text = appString(R.string.label_matched_exts_count, matchedMissingExts.size),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = matchedMissingExts.joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> {
                            Text(
                                text = appString(R.string.label_no_missing_exts),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (matchedMissingExts.isNotEmpty() && !batchInstallingExts) {
                    Button(
                        onClick = {
                            val toInstall = matchedMissingExts
                            scope.launch {
                                batchInstallingExts = true
                                batchExtTotal = toInstall.size
                                batchExtDone = 0
                                var okCount = 0
                                val failures = mutableListOf<String>()
                                toInstall.forEachIndexed { idx, ext ->
                                    batchExtCurrentName = ext.name
                                    batchExtDone = idx
                                    val r = repository.extensionLoader.installExtensionSmart(ext, preferShizuku = true)
                                    if (r.isSuccess) okCount++ else {
                                        val reason = r.exceptionOrNull()?.message ?: appResources.getString(R.string.msg_load_error)
                                        failures += "${ext.name} · $reason"
                                    }
                                }
                                batchExtDone = toInstall.size
                                batchInstallingExts = false
                                matchedMissingExts = emptyList()
                                komikkuSummary = null
                                showMissingExtDialog = false
                                showMessage(appResources.getString(R.string.msg_batch_ext_done, okCount, failures.size))
                                extensionFailures = failures
                            }
                        },
                    ) {
                        Text(appString(R.string.btn_install_all_count, matchedMissingExts.size))
                    }
                } else {
                    TextButton(
                        enabled = !batchInstallingExts,
                        onClick = {
                            val goBrowse = (summary?.missingSourceNames?.isNotEmpty() == true) || ((summary?.reposAdded ?: 0) > 0)
                            closeDialog()
                            if (goBrowse) {
                                onShowSettingsScreen(false)
                                browseSubTab = if ((summary?.reposAdded ?: 0) > 0) 2 else 1
                                onSelectTab(ReaderTab.BROWSE)
                            }
                        },
                    ) {
                        Text(appString(if (summary?.missingSourceNames?.isNotEmpty() == true) R.string.btn_open_extensions else R.string.btn_close))
                    }
                }
            },
            dismissButton = {
                if (!batchInstallingExts && matchedMissingExts.isNotEmpty()) {
                    TextButton(onClick = closeDialog) { Text(appString(R.string.btn_close)) }
                }
            },
        )
    }
}
