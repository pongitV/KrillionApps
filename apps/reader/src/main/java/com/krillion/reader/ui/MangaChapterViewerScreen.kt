package com.krillion.reader.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import android.graphics.Bitmap
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.ReaderCrashLog
import com.krillion.reader.data.ChapterDownloadManager
import com.krillion.reader.data.PdfAndCbzLoader
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.model.Page
import com.krillion.reader.data.ChapterPages
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.network.interceptor.verification
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface ChapterPageItem {
    data class LocalFile(val file: File) : ChapterPageItem
    data class CbzEntry(val zipFile: File, val entryName: String) : ChapterPageItem
    data class RemotePage(val page: Page) : ChapterPageItem
}

/**
 * Leitor visual estilo Komikku para capítulos de extensões e arquivos CBZ locais.
 * Modos: RTL (Mangá), LTR (HQ), Webtoon (tira vertical contínua) e Vertical paginado.
 */
@Composable
fun MangaChapterViewerScreen(
    work: ReaderWork,
    chapter: ReaderChapter?,
    localCbzFile: File?,
    source: HttpSource?,
    initialMode: MangaReadingMode,
    onModeChange: (MangaReadingMode) -> Unit,
    onProgressChanged: (pageIndex: Int, totalPages: Int, markRead: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember(work.id) { mutableStateOf(initialMode) }
    var hudVisible by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<Throwable?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var pages by remember(work.id, chapter?.url, localCbzFile) { mutableStateOf<List<ChapterPageItem>>(emptyList()) }

    DisposableEffect(work.id, chapter?.url) {
        onDispose { ReaderCrashLog.chapterStage = null }
    }
    LaunchedEffect(work.id, chapter?.url, localCbzFile, source, attempt) {
        ReaderCrashLog.chapterStage = "loading page list"
        isLoading = true
        loadError = null
        runCatching {
            withContext(Dispatchers.IO) {
                when {
                    localCbzFile != null && localCbzFile.exists() -> {
                        PdfAndCbzLoader.listCbzImageNames(localCbzFile).map { name ->
                            ChapterPageItem.CbzEntry(localCbzFile, name)
                        }
                    }
                    chapter != null -> {
                        val dir = ChapterDownloadManager.chapterDir(context, work.sourceId, work.remoteUrl, chapter.url)
                        val downloaded = ChapterDownloadManager.completedFiles(dir, chapter)
                        if (downloaded.isNotEmpty()) {
                            downloaded.map { ChapterPageItem.LocalFile(it) }
                        } else if (source != null) {
                            ChapterPages.list(source, chapter, refresh = attempt > 0).map { ChapterPageItem.RemotePage(it) }
                        } else {
                            error("Source extension not installed")
                        }
                    }
                    else -> emptyList()
                }
            }
        }.onSuccess { list ->
            ReaderCrashLog.chapterStage = "opening viewer ($mode)"
            pages = list
            if (list.isEmpty()) loadError = IllegalStateException("No pages found")
        }.onFailure { err ->
            if (err is CancellationException) throw err
            ReaderCrashLog.chapterStage = "page list failed (${err.javaClass.simpleName})"
            loadError = err
        }
        isLoading = false
    }

    var readingPage by rememberSaveable(work.id, chapter?.url) {
        mutableIntStateOf(if (chapter?.read == true) 0 else chapter?.lastPageRead ?: work.currentUnit)
    }
    val ready = remember(pages) { mutableStateMapOf<Int, Boolean>() }
    val startPage = if (pages.isEmpty()) 0 else readingPage.coerceIn(0, pages.lastIndex)

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when {
            isLoading -> KrillionLoadingSpinner(modifier = Modifier.align(Alignment.Center))
            loadError != null -> PageFailure(
                error = requireNotNull(loadError),
                modifier = Modifier.align(Alignment.Center),
                retry = { attempt++ },
            )
            pages.isNotEmpty() && mode == MangaReadingMode.WEBTOON -> {
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage)
                LaunchedEffect(listState, pages.size) {
                    snapshotFlow {
                        val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                        val first = listState.firstVisibleItemIndex
                        val atEnd = last == pages.lastIndex && !listState.canScrollForward &&
                            (first..pages.lastIndex).all { ready[it] == true }
                        val index = if (atEnd) pages.lastIndex else first
                        index.takeIf { ready[it] == true }
                    }.collect { idx ->
                        if (idx == null) return@collect
                        readingPage = idx
                        val done = idx >= pages.lastIndex
                        onProgressChanged(idx, pages.size, done)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { hudVisible = !hudVisible },
                ) {
                    itemsIndexed(
                        items = pages,
                        key = { idx, _ -> idx },
                    ) { idx, item ->
                        ChapterPageImage(
                            onReady = { if (it) ready[idx] = true else ready.remove(idx) },
                            item = item,
                            source = source,
                            fillWidthOnly = true,
                            enableZoom = false,
                        )
                    }
                }
            }
            pages.isNotEmpty() -> {
                val isRtl = mode == MangaReadingMode.RTL
                val pagerState = rememberPagerState(initialPage = startPage, pageCount = { pages.size })
                val settled = pagerState.settledPage
                LaunchedEffect(settled, ready[settled]) {
                    if (ready[settled] != true) return@LaunchedEffect
                    val idx = settled
                    readingPage = idx
                    val done = idx >= pages.lastIndex
                    onProgressChanged(idx, pages.size, done)
                }
                HorizontalPager(
                    state = pagerState,
                    reverseLayout = isRtl,
                    modifier = Modifier.fillMaxSize(),
                ) { pageIdx ->
                    ChapterPageImage(
                        item = pages[pageIdx],
                        onReady = { if (it) ready[pageIdx] = true else ready.remove(pageIdx) },
                        source = source,
                        fillWidthOnly = false,
                        enableZoom = true,
                        onCenterTap = { hudVisible = !hudVisible },
                        onSideTap = { isNext ->
                            val target = (pagerState.currentPage + if (isNext) 1 else -1).coerceIn(0, pages.lastIndex)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        },
                        isRtl = isRtl,
                    )
                }
                if (hudVisible) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${pages.size}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Slider(
                                value = pagerState.currentPage.toFloat(),
                                onValueChange = { v ->
                                    scope.launch { pagerState.scrollToPage(v.toInt().coerceIn(0, pages.lastIndex)) }
                                },
                                valueRange = 0f..(pages.lastIndex.coerceAtLeast(1)).toFloat(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        if (hudVisible) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close), tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = work.title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (chapter != null) {
                            Text(
                                text = if (pages.isEmpty()) chapter.name else
                                    appString(R.string.label_page_of, startPage + 1, pages.size) + " · " + chapter.name,
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = { showModeDialog = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = appString(R.string.label_reading_mode), tint = Color.White)
                    }
                }
            }
        }
    }

    if (showModeDialog) {
        AlertDialog(
            onDismissRequest = { showModeDialog = false },
            title = { Text(appString(R.string.label_reading_mode)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MangaReadingMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                onModeChange(m)
                                showModeDialog = false
                            },
                            label = {
                                Text(
                                    appString(
                                        when (m) {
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
            },
            confirmButton = {
                TextButton(onClick = { showModeDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}

@Composable
private fun ChapterPageImage(
    item: ChapterPageItem,
    onReady: (Boolean) -> Unit,
    source: HttpSource?,
    fillWidthOnly: Boolean,
    enableZoom: Boolean,
    isRtl: Boolean = true,
    onCenterTap: () -> Unit = {},
    onSideTap: (isNext: Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val targetWidth = context.resources.displayMetrics.widthPixels
    var bitmap by remember(item) { mutableStateOf<Bitmap?>(null) }
    var failure by remember(item) { mutableStateOf<Throwable?>(null) }
    var attempt by remember(item) { mutableIntStateOf(0) }

    LaunchedEffect(item, source, targetWidth, attempt) {
        failure = null
        bitmap = runCatching {
            withContext(Dispatchers.IO) {
                when (item) {
                    is ChapterPageItem.LocalFile -> ChapterPages.decode(item.file, targetWidth)
                    is ChapterPageItem.CbzEntry -> PdfAndCbzLoader.loadCbzImage(item.zipFile, item.entryName)
                    is ChapterPageItem.RemotePage -> ChapterPages.load(
                        requireNotNull(source), item.page, context.cacheDir, targetWidth,
                    )
                }
            } ?: error("Image decoding failed")
        }.onFailure {
            if (it is CancellationException) throw it
            failure = it
        }.getOrNull()
    }

    var zoom by remember(item) { mutableFloatStateOf(1f) }
    var pan by remember(item) { mutableStateOf(Offset.Zero) }
    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)

    val bmp = bitmap
    if (bmp != null) {
        DisposableEffect(item, bmp) {
            ReaderCrashLog.chapterStage = "displaying image ${bmp.width}x${bmp.height}"
            onReady(true)
            onDispose { onReady(false) }
        }
        val mod = if (fillWidthOnly) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxSize()
                .then(
                    if (enableZoom) {
                        Modifier
                            .pointerInput(item) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (latestZoom > 1.2f) {
                                            zoom = 1f
                                            pan = Offset.Zero
                                        } else {
                                            zoom = 2.3f
                                        }
                                    },
                                    onTap = { pos ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        when {
                                            pos.x < w * 0.28f -> onSideTap(isRtl)
                                            pos.x > w * 0.72f -> onSideTap(!isRtl)
                                            else -> onCenterTap()
                                        }
                                    },
                                )
                            }
                            .pointerInput(item) {
                                detectTransformGestures { _, panChange, zoomChange, _ ->
                                    val next = (latestZoom * zoomChange).coerceIn(1f, 4f)
                                    zoom = next
                                    pan = if (next <= 1.01f) {
                                        Offset.Zero
                                    } else {
                                        val maxOff = (next - 1f) * 900f
                                        Offset(
                                            x = (latestPan.x + panChange.x).coerceIn(-maxOff, maxOff),
                                            y = (latestPan.y + panChange.y).coerceIn(-maxOff, maxOff),
                                        )
                                    }
                                }
                            }
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = pan.x
                                translationY = pan.y
                            }
                    } else Modifier,
                )
        }
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = if (fillWidthOnly) ContentScale.FillWidth else ContentScale.Fit,
            modifier = mod,
        )
    } else {
        Box(
            modifier = if (fillWidthOnly) Modifier.fillMaxWidth().padding(vertical = 48.dp) else Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (failure != null) {
                PageFailure(requireNotNull(failure), retry = { attempt++ })
            } else {
                KrillionLoadingSpinner()
            }
        }
    }
}

@Composable
private fun PageFailure(error: Throwable, retry: () -> Unit, modifier: Modifier = Modifier) {
    val challenge = error.verification()
    var verifying by remember(error) { mutableStateOf(false) }
    Column(
        modifier = modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (challenge != null) appString(R.string.reader_verify)
                else appString(R.string.msg_load_error),
            color = Color.White,
        )
        if (challenge != null) {
            TextButton(onClick = { verifying = true }) {
                Text(appString(R.string.reader_open_site), color = Color.White)
            }
            if (verifying) {
                SourceWebViewDialog(challenge.url, challenge.userAgent) {
                    verifying = false
                    retry()
                }
            }
        }
        TextButton(onClick = retry) { Text(appString(R.string.btn_retry), color = Color.White) }
    }
}
