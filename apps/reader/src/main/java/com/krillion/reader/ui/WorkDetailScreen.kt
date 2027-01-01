package com.krillion.reader.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import com.krillion.reader.model.ReaderHistoryEntry
import com.krillion.reader.model.savedPageNumber
import com.krillion.reader.model.resumeChapter
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.Dispatchers
import eu.kanade.tachiyomi.network.interceptor.verification
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.CancellationException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderShelf
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.online.HttpSource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkDetailScreen(
    work: ReaderWork,
    history: List<ReaderHistoryEntry>,
    onPageCount: (String, Int) -> Unit,
    shelves: List<ReaderShelf>,
    source: HttpSource?,
    sourceIssue: String? = null,
    isRefreshing: Boolean,
    downloadingChapterUrl: String?,
    onToggleLibrary: () -> Unit,
    onToggleShelf: (String) -> Unit,
    onRefreshFromSource: () -> Unit,
    onOpenWebView: (String) -> Unit,
    onOpenLocalDocument: () -> Unit,
    onReadChapter: (ReaderChapter) -> Unit,
    onToggleChapterRead: (ReaderChapter) -> Unit,
    onToggleChapterBookmark: (ReaderChapter) -> Unit,
    onDownloadChapter: (ReaderChapter) -> Unit,
    onDeleteWork: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showShelvesDialog by remember { mutableStateOf(false) }
    var expandDesc by remember { mutableStateOf(false) }
    var reverseOrder by remember { mutableStateOf(false) }

    val orderedChapters = remember(work.chapters, reverseOrder) {
        val base = work.chapters.sortedByDescending { it.chapterNumber.takeIf { n -> n >= 0f } ?: -it.sourceOrder.toFloat() }
        if (reverseOrder) base.reversed() else base
    }
    val recent = remember(history, work.id) {
        history.filter { it.workId == work.id }.sortedByDescending { it.lastReadMillis }
    }
    val visited = remember(recent) { recent.mapTo(mutableSetOf()) { it.chapterUrl } }
    val lastUrl = recent.firstOrNull()?.chapterUrl
    val nextUnread = remember(work.chapters, lastUrl) { work.chapters.resumeChapter(lastUrl) }
    val pageCounts = remember(work.id) { mutableStateMapOf<String, Int>() }
    var pauseCounts by remember(work.id, source) { mutableStateOf(false) }
    val pageRequests = remember(work.id) { Semaphore(1) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close))
                }
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (source != null) {
                    IconButton(onClick = onRefreshFromSource, enabled = !isRefreshing) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.btn_sync_repo))
                        }
                    }
                    if (work.remoteUrl.isNotBlank()) {
                        IconButton(onClick = {
                            val fullUrl = if (work.remoteUrl.startsWith("http")) work.remoteUrl
                            else source.baseUrl + work.remoteUrl
                            onOpenWebView(fullUrl)
                        }) {
                            Icon(Icons.Outlined.Public, contentDescription = "WebView")
                        }
                    }
                }
                IconButton(onClick = onDeleteWork) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            WorkCoverImage(
                                work = work,
                                source = source,
                                modifier = Modifier
                                    .width(106.dp)
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = work.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (work.author.isNotBlank()) {
                                    Text(
                                        text = work.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    KrillionBadge(text = work.badgeLabel, highlighted = true)
                                    if (work.sourceName.isNotBlank()) {
                                        KrillionBadge(text = work.sourceName, highlighted = false)
                                    }
                                }
                                if (work.type == LibraryItemType.EXTENSION_MANGA && source == null) {
                                    Text(
                                        text = sourceIssue ?: appString(R.string.label_source_missing),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }

                // Ações principais
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (work.type == LibraryItemType.EXTENSION_MANGA) {
                                    nextUnread?.let(onReadChapter)
                                } else {
                                    onOpenLocalDocument()
                                }
                            },
                            enabled = work.type != LibraryItemType.EXTENSION_MANGA || (nextUnread != null && (source != null || nextUnread.downloaded)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            val resume = nextUnread?.takeIf { it.url == lastUrl }
                            Text(if (resume == null) appString(R.string.btn_read_now) else
                                appString(R.string.reader_resume_at, chapterProgressText(resume, true)))
                        }
                        IconButton(onClick = onToggleLibrary) {
                            Icon(
                                imageVector = if (work.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = appString(R.string.btn_favorite),
                                tint = if (work.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { showShelvesDialog = true }) {
                            Icon(Icons.Outlined.CollectionsBookmark, contentDescription = appString(R.string.tab_shelves))
                        }
                    }
                }

                if (work.description.isNotBlank()) {
                    item {
                        KrillionBundledCard(
                            onClick = { expandDesc = !expandDesc },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Text(
                                text = work.description,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = if (expandDesc) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (work.genres.isNotEmpty()) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            work.genres.take(12).forEach { g ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = g,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (work.chapters.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KrillionSectionHeader(
                                title = appString(R.string.label_chapters_count, work.chapters.size, work.unreadCount),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { reverseOrder = !reverseOrder }) {
                                Icon(Icons.Outlined.SwapVert, contentDescription = null)
                            }
                        }
                    }

                    itemsIndexed(orderedChapters, key = { idx, ch -> "${ch.url}#$idx" }) { _, ch ->
                        val isDownloading = downloadingChapterUrl == ch.url
                        // Somente linhas compostas, sem baixar imagens ou percorrer toda a obra.
                        LaunchedEffect(work.id, ch.url, ch.totalPages, source) {
                            if (ch.totalPages > 0 || source == null || pageCounts.containsKey(ch.url)) return@LaunchedEffect
                            delay(700)
                            pageRequests.withPermit {
                                if (pauseCounts) return@withPermit
                                val count = try {
                                    withContext(Dispatchers.IO) {
                                        val chapter = SChapter.create().apply { url = ch.url; name = ch.name }
                                        source.getPageList(chapter).size
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: LinkageError) {
                                    pauseCounts = true
                                    0
                                } catch (error: Exception) {
                                    if (error.verification() != null) pauseCounts = true
                                    0
                                }
                                pageCounts[ch.url] = count
                                if (count > 0) onPageCount(ch.url, count)
                            }
                        }
                        KrillionBundledCard(
                            onClick = if (source != null || ch.downloaded) {
                                { onReadChapter(ch) }
                            } else {
                                null
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.alpha(if (ch.read) 0.58f else 1f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name.ifBlank { ch.url.substringAfterLast('/') },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (ch.read) FontWeight.Normal else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val progress = chapterProgressText(
                                        if (ch.totalPages > 0) ch else ch.copy(totalPages = pageCounts[ch.url] ?: 0),
                                        ch.url in visited,
                                    )
                                    val label = if (ch.url == lastUrl) appString(R.string.reader_stopped, progress) else progress
                                    val sub = listOf(label, ch.scanlator).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(onClick = { onToggleChapterBookmark(ch) }) {
                                    Icon(
                                        imageVector = if (ch.bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (ch.bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onToggleChapterRead(ch) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (ch.read) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (source != null) {
                                    IconButton(
                                        onClick = { onDownloadChapter(ch) },
                                        enabled = !isDownloading,
                                    ) {
                                        if (isDownloading) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = if (ch.downloaded) Icons.Outlined.DownloadDone else Icons.Outlined.Download,
                                                contentDescription = null,
                                                tint = if (ch.downloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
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

    if (showShelvesDialog) {
        AlertDialog(
            onDismissRequest = { showShelvesDialog = false },
            title = { Text(appString(R.string.tab_shelves)) },
            text = {
                if (shelves.isEmpty()) {
                    Text(appString(R.string.empty_shelves_sub))
                } else {
                    Column {
                        shelves.sortedBy { it.order }.forEach { shelf ->
                            val checked = shelf.id in work.shelfIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleShelf(shelf.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { onToggleShelf(shelf.id) })
                                Text(shelf.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShelvesDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}

@Composable
internal fun chapterProgressText(chapter: ReaderChapter, started: Boolean): String {
    val page = chapter.savedPageNumber(started)
    return when {
        page != null && chapter.totalPages > 0 -> appString(R.string.label_page_of, page, chapter.totalPages)
        page != null -> appString(R.string.reader_page_only, page)
        chapter.totalPages == 1 -> appString(R.string.reader_one_page)
        chapter.totalPages > 1 -> appString(R.string.reader_page_count, chapter.totalPages)
        else -> ""
    }
}
