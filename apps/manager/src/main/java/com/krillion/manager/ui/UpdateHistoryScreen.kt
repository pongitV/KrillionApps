package com.krillion.manager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.manager.R
import com.krillion.manager.data.CommitHistoryResult
import com.krillion.manager.data.GitHubCommitItem
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.ReleaseUpdateMatcher
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.data.UpdateError

private enum class HistoryViewMode {
    COMMITS,
    RELEASES,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateHistoryScreen(
    githubRepo: String,
    commitHistory: CommitHistoryResult,
    updateResult: UpdateCheckResult,
    onRefresh: () -> Unit,
    onConfigureRepo: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val sem = LocalKrillionSemanticColors.current

    var viewMode by remember { mutableStateOf(HistoryViewMode.COMMITS) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var selectedScope by remember { mutableStateOf<String?>(null) }
    var expandedSha by remember { mutableStateOf<String?>(null) }

    val allCommits = (commitHistory as? CommitHistoryResult.Success)?.commits.orEmpty()
    val fromCache = (commitHistory as? CommitHistoryResult.Success)?.fromCache == true
    val allReleases = (updateResult as? UpdateCheckResult.Success)?.releases.orEmpty()

    val topScopes = remember(allCommits) {
        val counts = LinkedHashMap<String, Int>()
        allCommits.forEach { commit ->
            commit.scopeTag.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { sc ->
                counts[sc] = (counts[sc] ?: 0) + 1
            }
        }
        counts.entries.sortedByDescending { it.value }.take(10).map { it.key }
    }

    val filteredCommits = remember(allCommits, selectedScope, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allCommits.filter { commit ->
            val okScope = selectedScope == null || commit.scopeTag.split(',').any { it.trim().equals(selectedScope, ignoreCase = true) }
            val okQuery = q.isEmpty() ||
                commit.title.lowercase().contains(q) ||
                commit.body.lowercase().contains(q) ||
                commit.scopeTag.lowercase().contains(q) ||
                commit.shortSha.lowercase().contains(q) ||
                commit.authorName.lowercase().contains(q)
            okScope && okQuery
        }
    }

    val filteredReleases = remember(allReleases, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allReleases.filter { rel ->
            q.isEmpty() ||
                rel.tagName.lowercase().contains(q) ||
                rel.title.lowercase().contains(q) ||
                rel.body.lowercase().contains(q) ||
                rel.apkAssets.any { it.name.lowercase().contains(q) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { showSearchDialog = true },
                onClear = { searchQuery = "" },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "history_header") {
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = githubRepo.ifBlank { appString(R.string.updates_repo_not_set) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = appResources.getString(R.string.history_summary_fmt, allCommits.size, allReleases.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (fromCache) {
                                    KrillionBadge(
                                        text = appString(R.string.history_cached_badge),
                                        accentColor = sem.warning,
                                        showDot = true,
                                    )
                                }
                                OutlinedButton(
                                    onClick = if (githubRepo.isBlank()) onConfigureRepo else onRefresh,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = appString(if (githubRepo.isBlank()) R.string.btn_configure else R.string.btn_check_now),
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = viewMode == HistoryViewMode.COMMITS,
                                    onClick = { viewMode = HistoryViewMode.COMMITS },
                                    label = { Text(appString(R.string.history_view_commits)) },
                                )
                                FilterChip(
                                    selected = viewMode == HistoryViewMode.RELEASES,
                                    onClick = { viewMode = HistoryViewMode.RELEASES },
                                    label = { Text(appString(R.string.history_view_releases)) },
                                )
                            }
                        }
                    }
                }

                if (viewMode == HistoryViewMode.COMMITS && topScopes.isNotEmpty()) {
                    item(key = "history_scope_chips") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedScope == null,
                                    onClick = { selectedScope = null },
                                    label = { Text(appString(R.string.history_filter_all)) },
                                )
                            }
                            items(topScopes, key = { it }) { scope ->
                                FilterChip(
                                    selected = selectedScope == scope,
                                    onClick = { selectedScope = if (selectedScope == scope) null else scope },
                                    label = { Text(scope) },
                                )
                            }
                        }
                    }
                }

                when (viewMode) {
                    HistoryViewMode.COMMITS -> {
                        when {
                            commitHistory is CommitHistoryResult.Loading && allCommits.isEmpty() -> {
                                item(key = "commits_loading") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            KrillionLoadingSpinner(size = 40.dp)
                                            Text(appString(R.string.history_loading), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            commitHistory is CommitHistoryResult.RepoNotConfigured -> {
                                item(key = "commits_no_repo") {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.History,
                                        title = appString(R.string.updates_no_repo_title),
                                        subtitle = appString(R.string.updates_no_repo_subtitle),
                                    )
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Button(onClick = onConfigureRepo) {
                                            Text(appString(R.string.btn_set_repository))
                                        }
                                    }
                                }
                            }
                            commitHistory is CommitHistoryResult.Error && allCommits.isEmpty() -> {
                                item(key = "commits_err") {
                                    val detail = when (val e = commitHistory.error) {
                                        UpdateError.InvalidFormat -> appString(R.string.err_repo_invalid)
                                        is UpdateError.NotFound -> appString(R.string.err_repo_not_found, e.repoSlug)
                                        is UpdateError.HttpError -> appString(R.string.err_github_http, e.code)
                                        is UpdateError.NetworkError -> appString(R.string.err_github_network, e.detail ?: appString(R.string.err_unknown))
                                    }
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.CloudOff,
                                        title = appString(R.string.updates_error_title),
                                        subtitle = detail,
                                    )
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        OutlinedButton(onClick = onRefresh) {
                                            Text(appString(R.string.btn_try_again))
                                        }
                                    }
                                }
                            }
                            filteredCommits.isEmpty() -> {
                                item(key = "commits_empty") {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.History,
                                        title = appString(R.string.history_empty_commits),
                                        subtitle = appString(R.string.history_empty_commits_sub),
                                    )
                                }
                            }
                            else -> {
                                items(filteredCommits, key = { it.sha }) { commit ->
                                    CommitHistoryCard(
                                        commit = commit,
                                        expanded = expandedSha == commit.sha,
                                        onToggleExpand = {
                                            expandedSha = if (expandedSha == commit.sha) null else commit.sha
                                        },
                                        onOpenUrl = { if (commit.htmlUrl.isNotBlank()) onOpenUrl(commit.htmlUrl) },
                                    )
                                }
                            }
                        }
                    }

                    HistoryViewMode.RELEASES -> {
                        when {
                            updateResult is UpdateCheckResult.Loading && allReleases.isEmpty() -> {
                                item(key = "rel_loading") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        KrillionLoadingSpinner(size = 40.dp)
                                    }
                                }
                            }
                            filteredReleases.isEmpty() -> {
                                item(key = "rel_empty") {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.SystemUpdate,
                                        title = appString(R.string.updates_empty_title),
                                        subtitle = appResources.getString(R.string.updates_empty_subtitle, githubRepo),
                                    )
                                }
                            }
                            else -> {
                                items(filteredReleases, key = { it.tagName }) { rel ->
                                    ReleaseHistoryCard(
                                        release = rel,
                                        onOpenUrl = { if (rel.htmlUrl.isNotBlank()) onOpenUrl(rel.htmlUrl) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appString(R.string.hint_search_history),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = { searchQuery = it },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (showSearchDialog) 0.dp else 16.dp,
                    bottom = if (showSearchDialog) 0.dp else 16.dp,
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommitHistoryCard(
    commit: GitHubCommitItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenUrl: () -> Unit,
) {
    val sem = LocalKrillionSemanticColors.current
    val stripeColor = when (commit.changeKind) {
        "feat" -> MaterialTheme.colorScheme.primary
        "fix" -> sem.warning
        "refactor", "perf" -> sem.info
        else -> null
    }
    KrillionBundledCard(
        onClick = if (commit.body.isNotBlank()) onToggleExpand else null,
        accentStripeColor = stripeColor,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (commit.changeKind.isNotBlank()) {
                        KrillionBadge(
                            text = commit.changeKind.uppercase(),
                            accentColor = stripeColor,
                            highlighted = stripeColor != null,
                        )
                    }
                    if (commit.scopeTag.isNotBlank()) {
                        KrillionBadge(text = commit.scopeTag)
                    }
                    KrillionBadge(text = commit.shortSha)
                }
                if (commit.dateIso.isNotBlank()) {
                    Text(
                        text = commit.dateIso,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (commit.htmlUrl.isNotBlank()) {
                    IconButton(onClick = onOpenUrl, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = appString(R.string.cd_open_browser),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Text(
                text = commit.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (commit.body.isNotBlank() && expanded) {
                Text(
                    text = commit.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = commit.authorName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReleaseHistoryCard(
    release: GitHubRelease,
    onOpenUrl: () -> Unit,
) {
    val appResources = LocalAppResources.current
    KrillionBundledCard(
        accentStripeColor = MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionBadge(text = release.tagName, highlighted = true)
                if (release.publishedAt.isNotBlank()) {
                    Text(
                        text = appResources.getString(R.string.updates_published_on, release.publishedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (release.apkAssets.isNotEmpty()) {
                    KrillionBadge(text = appResources.getString(R.string.history_assets_fmt, release.apkAssets.size))
                }
            }
            Text(
                text = release.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (release.body.isNotBlank()) {
                Text(
                    text = release.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            release.apkAssets.forEach { asset ->
                Text(
                    text = "${asset.name} (${ReleaseUpdateMatcher.formatSize(asset.sizeBytes)})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (release.htmlUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = onOpenUrl,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appString(R.string.btn_view_release_github))
                }
            }
        }
    }
}
