package com.krillion.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.extensions.ExtensionRepoCodec
import com.krillion.reader.extensions.InstalledExtension
import com.krillion.reader.extensions.OpdsEntry
import com.krillion.reader.extensions.OpdsFeedConfig
import com.krillion.reader.extensions.RepoExtensionInfo
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun BrowseScreen(
    installedExtensions: List<InstalledExtension>,
    extensionRepos: List<ExtensionRepo>,
    opdsFeeds: List<OpdsFeedConfig>,
    knownSourceIds: Set<Long>,
    showNsfw: Boolean,
    onOpenSource: (Source) -> Unit,
    onOpenOpdsFeed: (OpdsFeedConfig) -> Unit,
    onInstallExtension: (RepoExtensionInfo) -> Unit,
    onUninstallExtension: (String) -> Unit,
    onAddRepo: (String) -> Unit,
    onSyncRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onAddOpdsFeed: (String, String) -> Unit,
    onRemoveOpdsFeed: (String) -> Unit,
    installingPkg: String?,
    syncingRepoUrl: String?,
    initialSubTab: Int = 0,
    modifier: Modifier = Modifier,
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val titles = listOf(
        appString(R.string.browse_sources),
        appString(R.string.browse_extensions),
        appString(R.string.browse_repos),
    )

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            titles.forEachIndexed { idx, label ->
                FilterChip(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        when (subTab) {
            0 -> SourcesSubTab(
                installedExtensions = installedExtensions,
                opdsFeeds = opdsFeeds,
                onOpenSource = onOpenSource,
                onOpenOpdsFeed = onOpenOpdsFeed,
            )
            1 -> ExtensionsSubTab(
                installedExtensions = installedExtensions,
                extensionRepos = extensionRepos,
                knownSourceIds = knownSourceIds,
                showNsfw = showNsfw,
                installingPkg = installingPkg,
                onInstallExtension = onInstallExtension,
                onUninstallExtension = onUninstallExtension,
            )
            else -> ReposSubTab(
                extensionRepos = extensionRepos,
                opdsFeeds = opdsFeeds,
                syncingRepoUrl = syncingRepoUrl,
                onAddRepo = onAddRepo,
                onSyncRepo = onSyncRepo,
                onRemoveRepo = onRemoveRepo,
                onAddOpdsFeed = onAddOpdsFeed,
                onRemoveOpdsFeed = onRemoveOpdsFeed,
            )
        }
    }
}

@Composable
private fun SourcesSubTab(
    installedExtensions: List<InstalledExtension>,
    opdsFeeds: List<OpdsFeedConfig>,
    onOpenSource: (Source) -> Unit,
    onOpenOpdsFeed: (OpdsFeedConfig) -> Unit,
) {
    val sources = remember(installedExtensions) {
        installedExtensions.flatMap { ext -> ext.sources }.distinctBy { it.id }
    }
    val uniqueFeeds = remember(opdsFeeds) { opdsFeeds.distinctBy { it.id } }
    if (sources.isEmpty() && uniqueFeeds.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.Extension,
            title = appString(R.string.empty_sources_title),
            subtitle = appString(R.string.empty_sources_sub),
        )
        return
    }
    LazyColumn(
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (uniqueFeeds.isNotEmpty()) {
            item {
                KrillionSectionHeader(title = appString(R.string.label_opds_catalogs))
            }
            items(uniqueFeeds, key = { it.id }) { feed ->
                KrillionBundledCard(
                    onClick = { onOpenOpdsFeed(feed) },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionIconBadge(icon = Icons.Outlined.Public)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feed.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(feed.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        KrillionBadge(text = "OPDS", highlighted = true)
                    }
                }
            }
        }
        items(sources, key = { it.id }) { source ->
            KrillionBundledCard(
                onClick = { onOpenSource(source) },
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KrillionIconBadge(icon = Icons.Outlined.Language)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(source.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        @Suppress("DEPRECATION")
                        Text(
                            text = source.lang.ifBlank { source.language }.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtensionsSubTab(
    installedExtensions: List<InstalledExtension>,
    extensionRepos: List<ExtensionRepo>,
    knownSourceIds: Set<Long>,
    showNsfw: Boolean,
    installingPkg: String?,
    onInstallExtension: (RepoExtensionInfo) -> Unit,
    onUninstallExtension: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var onlyBackupMatches by remember { mutableStateOf(false) }

    val installedByPkg = remember(installedExtensions) { installedExtensions.associateBy { it.pkgName } }
    val allRepoExts = remember(extensionRepos, showNsfw) {
        extensionRepos.flatMap { it.cachedExtensions }
            .distinctBy { it.pkgName }
            .filter { showNsfw || !it.isNsfw }
            .sortedBy { it.name.lowercase() }
    }
    val filtered = remember(allRepoExts, query, onlyBackupMatches, knownSourceIds) {
        val q = query.trim().lowercase()
        allRepoExts.filter { ext ->
            val matchQ = q.isEmpty() || ext.name.lowercase().contains(q) || ext.primaryLang.lowercase().contains(q)
            val matchBackup = !onlyBackupMatches || ext.sources.any { it.id in knownSourceIds }
            matchQ && matchBackup
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(appString(R.string.hint_search_extensions)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        )
        if (knownSourceIds.isNotEmpty()) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                FilterChip(
                    selected = onlyBackupMatches,
                    onClick = { onlyBackupMatches = !onlyBackupMatches },
                    label = { Text(appString(R.string.filter_backup_sources)) },
                )
            }
        }
        if (filtered.isEmpty() && installedExtensions.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Extension,
                title = appString(R.string.empty_extensions_title),
                subtitle = appString(R.string.empty_extensions_sub),
            )
            return
        }
        LazyColumn(
            contentPadding = krillionListPaddingWithDock(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered.take(250), key = { it.pkgName }) { ext ->
                val installed = installedByPkg[ext.pkgName]
                val isInstalling = installingPkg == ext.pkgName
                val needsUpdate = installed != null && ext.versionCode > installed.versionCode
                KrillionBundledCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KrillionIconBadge(icon = Icons.Outlined.Extension, size = 36.dp, iconSize = 18.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = ext.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (ext.isNsfw) KrillionBadge(text = "18+", highlighted = false)
                            }
                            Text(
                                text = "${ext.primaryLang.uppercase()} • v${ext.versionName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        when {
                            isInstalling -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            installed != null && !needsUpdate -> {
                                if (installed.isPrivate) {
                                    IconButton(onClick = { onUninstallExtension(ext.pkgName) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                                    }
                                } else {
                                    KrillionBadge(text = appString(R.string.label_installed), highlighted = true)
                                }
                            }
                            else -> Button(
                                onClick = { onInstallExtension(ext) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(appString(if (needsUpdate) R.string.btn_update else R.string.btn_install))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReposSubTab(
    extensionRepos: List<ExtensionRepo>,
    opdsFeeds: List<OpdsFeedConfig>,
    syncingRepoUrl: String?,
    onAddRepo: (String) -> Unit,
    onSyncRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onAddOpdsFeed: (String, String) -> Unit,
    onRemoveOpdsFeed: (String) -> Unit,
) {
    var showAddRepo by remember { mutableStateOf(false) }
    var showAddOpds by remember { mutableStateOf(false) }
    val uniqueRepos = remember(extensionRepos) { extensionRepos.distinctBy { it.baseUrl } }
    val uniqueFeeds = remember(opdsFeeds) { opdsFeeds.distinctBy { it.id } }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddRepo = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(appString(R.string.btn_add_repo))
                }
                FilterChip(
                    selected = false,
                    onClick = { showAddOpds = true },
                    label = { Text(appString(R.string.btn_add_opds)) },
                )
            }
        }
        items(uniqueRepos, key = { it.baseUrl }) { repo ->
            val syncing = syncingRepoUrl == repo.baseUrl
            KrillionBundledCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = repo.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = appString(R.string.label_repo_ext_count, repo.cachedExtensions.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = repo.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (syncing) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { onSyncRepo(repo.baseUrl) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.btn_sync_repo))
                        }
                    }
                    IconButton(onClick = { onRemoveRepo(repo.baseUrl) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                    }
                }
            }
        }
        if (uniqueFeeds.isNotEmpty()) {
            item {
                KrillionSectionHeader(title = appString(R.string.label_opds_catalogs))
            }
            items(uniqueFeeds, key = { it.id }) { feed ->
                KrillionBundledCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(feed.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(feed.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onRemoveOpdsFeed(feed.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                        }
                    }
                }
            }
        }
    }

    if (showAddRepo) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRepo = false },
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
                        onAddRepo(url.trim())
                        showAddRepo = false
                    },
                ) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddRepo = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }

    if (showAddOpds) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddOpds = false },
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
                        onAddOpdsFeed(name.trim(), url.trim())
                        showAddOpds = false
                    },
                ) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddOpds = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}

@Composable
fun SourceCatalogueScreen(
    source: Source,
    onSelectManga: (SManga) -> Unit,
    onOpenWebView: (String) -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    var mode by remember { mutableIntStateOf(0) } // 0=popular, 1=latest, 2=search
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<SManga>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun load(selectedMode: Int, q: String) {
        scope.launch {
            isLoading = true
            errorMsg = null
            runCatching {
                withContext(Dispatchers.IO) {
                    when {
                        selectedMode == 2 && q.isNotBlank() -> source.getSearchManga(1, q, FilterList())
                        selectedMode == 1 && source.supportsLatest -> source.getLatestUpdates(1)
                        else -> source.getPopularManga(1)
                    }
                }
            }.onSuccess { page ->
                items = page.mangas
            }.onFailure { err ->
                errorMsg = err.message ?: "Error"
            }
            isLoading = false
        }
    }

    LaunchedEffect(source.id, mode) {
        if (mode != 2) load(mode, query)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close))
            }
            Text(
                text = source.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (source is HttpSource) {
                IconButton(onClick = { onOpenWebView(source.getHomeUrl()) }) {
                    Icon(Icons.Outlined.Public, contentDescription = "WebView")
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(appString(R.string.catalogue_popular)) })
            if (source.supportsLatest) {
                FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(appString(R.string.catalogue_latest)) })
            }
            FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text(appString(R.string.btn_search)) })
        }
        if (mode == 2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(appString(R.string.label_search_hint)) },
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { load(2, query) }) {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorMsg != null -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { load(mode, query) }) { Text(appString(R.string.btn_retry)) }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items) { manga ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectManga(manga) },
                        ) {
                            RemoteCoverImage(
                                url = manga.thumbnail_url,
                                title = manga.title,
                                source = source as? HttpSource,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.68f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Text(
                                text = manga.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpdsBrowserScreen(
    feed: OpdsFeedConfig,
    onDownloadBook: (OpdsEntry) -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    var stack by remember(feed.id) { mutableStateOf(listOf(feed.url)) }
    var entries by remember { mutableStateOf<List<OpdsEntry>>(emptyList()) }
    var pageTitle by remember { mutableStateOf(feed.name) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val currentUrl = stack.last()
    LaunchedEffect(currentUrl) {
        isLoading = true
        errorMsg = null
        runCatching {
            withContext(Dispatchers.IO) {
                val client = Injekt.get<NetworkHelper>().client
                val bytes = client.newCall(Request.Builder().url(currentUrl).build()).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body.bytes()
                }
                ExtensionRepoCodec.parseOpdsFeed(currentUrl, bytes) ?: error("Invalid OPDS feed")
            }
        }.onSuccess { page ->
            pageTitle = page.title
            entries = page.entries
        }.onFailure { err ->
            errorMsg = err.message
        }
        isLoading = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                if (stack.size > 1) stack = stack.dropLast(1) else onBack()
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close))
            }
            Text(
                text = pageTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorMsg != null -> Text(errorMsg!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center))
                else -> LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(entries, key = { idx, entry -> "${entry.id}#$idx" }) { _, entry ->
                        KrillionBundledCard(
                            onClick = {
                                if (entry.navigationUrl != null && entry.acquisitionUrl == null) {
                                    stack = stack + entry.navigationUrl
                                } else if (entry.acquisitionUrl != null) {
                                    onDownloadBook(entry)
                                }
                            },
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RemoteCoverImage(
                                    url = entry.coverUrl,
                                    title = entry.title,
                                    modifier = Modifier.width(46.dp).height(66.dp).clip(RoundedCornerShape(6.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                    if (entry.author.isNotBlank()) {
                                        Text(entry.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (entry.summary.isNotBlank()) {
                                        Text(entry.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (entry.acquisitionUrl != null) {
                                    IconButton(onClick = { onDownloadBook(entry) }) {
                                        Icon(Icons.Outlined.Download, contentDescription = appString(R.string.btn_install))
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
