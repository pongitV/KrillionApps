package com.krillion.reader.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.ui.ViewOption.*

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.reader.ReaderCrashLog
import com.krillion.reader.data.ChapterDownloadManager
import com.krillion.reader.data.ChapterPages
import com.krillion.reader.data.PdfAndCbzLoader
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.network.interceptor.verification
import kotlinx.coroutines.*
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
    onModeChange: (MangaReadingMode?) -> Unit,
    onProgressChanged: (pageIndex: Int, totalPages: Int, markRead: Boolean) -> Unit,
    onBack: () -> Unit,
    onSelectChapter: (ReaderChapter) -> Unit = {},
    onBookmark: (Int) -> Unit = {},
    volumeKeys: Boolean = false,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val o = remember(work.id) { ViewerOptions(context.applicationContext, work.id) }
    var custom by remember(work.id) { mutableStateOf(work.preferredReadingMode) }
    ReaderWindow(o)
    val autoStrip = o.enabled(AUTO) && (work.genres + work.sourceName).any {
        it.contains("webtoon", true) || it.equals("long strip", true) || it.equals("manhwa", true)
    }
    val mode = custom ?: if (autoStrip) MangaReadingMode.WEBTOON else initialMode
    val strip = mode == MangaReadingMode.WEBTOON || mode == MangaReadingMode.GAPPED
    val crop = when (mode) {
        MangaReadingMode.GAPPED -> GAPPED_CROP
        MangaReadingMode.WEBTOON -> STRIP_CROP
        else -> CROP
    }
    val rtl = mode == MangaReadingMode.RTL
    val vertical = mode == MangaReadingMode.SINGLE_VERTICAL
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val pair = !strip && !vertical && (o[LAYOUT] == 1 || o[LAYOUT] == 2 && landscape)
    val background = when (o[BACKGROUND]) {
        1 -> Color(0xff575757)
        2 -> Color.White
        3 -> if (isSystemInDarkTheme()) Color.Black else Color.White
        else -> Color.Black
    }
    var hudVisible by remember { mutableStateOf(false) }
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
    val ready = remember(pages) { mutableStateMapOf<Int, Bitmap>() }
    val start = readingPage.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
    val chapters = remember(work.chapters) { orderedReaderChapters(work.chapters) }
    val current = remember(chapters, chapter?.url) { chapters.indexOfFirst { it.url == chapter?.url } }
    val previous = chapters.getOrNull(current - 1)
    val next = if (current >= 0) chapters.getOrNull(current + 1) else null
    var sheet by remember { mutableStateOf<ReaderPanel?>(null) }
    var pending by remember { mutableStateOf<ReaderChapter?>(null) }
    var held by remember { mutableStateOf<Pair<Int, Bitmap>?>(null) }
    var flash by remember { mutableStateOf<Color?>(null) }
    var lastFlash by remember { mutableIntStateOf(start) }
    fun change(target: ReaderChapter?) {
        if (target == null) { hudVisible = true; return }
        if (o.enabled(TRANSITION)) pending = target else onSelectChapter(target)
    }
    fun record(index: Int) {
        if (index !in pages.indices) return
        readingPage = index
        onProgressChanged(index, pages.size, index == pages.lastIndex)
    }
    LaunchedEffect(start) {
        flash = null
        val changed = lastFlash != start
        lastFlash = start
        if (changed && o.enabled(FLASH) && (start + 1) % o[INTERVAL] == 0) {
            val style = o[FLASH_STYLE]
            val delayMs = o[DURATION].toLong()
            flash = if (style == 1) Color.Black else Color.White
            if (style == 2) { delay(delayMs / 2); flash = Color.Black }
            delay(if (style == 2) delayMs / 2 else delayMs)
            flash = null
        }
    }

    Box(Modifier.fillMaxSize().background(background)
        .then(if (o.enabled(FULLSCREEN)) Modifier else Modifier.systemBarsPadding())
        .then(if (o.enabled(CUTOUT)) Modifier else Modifier.displayCutoutPadding())) {
        key(mode, pair, o[SHIFT], pages) {
            val groups = remember { spreads(pages.size, pair, o.enabled(SHIFT)) }
            val group = groups.indexOfFirst { start in it }.coerceAtLeast(0)
            val list = rememberLazyListState(initialFirstVisibleItemIndex = start)
            val pager = rememberPagerState(initialPage = group) { groups.size }
            fun seek(page: Int, animate: Boolean) {
                if (pages.isEmpty()) return
                val to = page.coerceIn(pages.indices)
                scope.launch {
                    if (strip) {
                        if (animate && o.enabled(STRIP_ANIMATE)) list.animateScrollToItem(to) else list.scrollToItem(to)
                    } else {
                        val target = groups.indexOfFirst { to in it }
                        if (target < 0) return@launch
                        if (animate && o.enabled(ANIMATE)) pager.animateScrollToPage(target) else pager.scrollToPage(target)
                    }
                }
            }
            fun move(delta: Int) {
                when {
                    delta == 0 -> hudVisible = !hudVisible
                    strip && (if (delta > 0) list.canScrollForward else list.canScrollBackward) -> scope.launch {
                        val step = delta * list.layoutInfo.viewportSize.height * .83f
                        if (o.enabled(SMOOTH) && o.enabled(STRIP_ANIMATE)) list.animateScrollBy(step) else list.scrollBy(step)
                    }
                    !strip && pager.currentPage + delta in groups.indices -> seek(groups[pager.currentPage + delta].first, true)
                    else -> change(if (delta > 0) next else previous)
                }
            }
            ReaderVolumeKeys(volumeKeys && sheet == null && pending == null && pages.isNotEmpty(), ::move)

            val navigate by rememberUpdatedState<(Int) -> Unit> { delta ->
                change(if (delta > 0) next else previous)
            }
            val threshold = with(LocalDensity.current) { 64.dp.toPx() }
            val chapterEdge = remember(threshold) {
                object : NestedScrollConnection {
                    var distance = 0f
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput) {
                            val delta = if (vertical || strip) -available.y else if (rtl) available.x else -available.x
                            if (delta * distance < 0f || consumed.getDistance() > 1f) distance = 0f
                            distance += delta
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        val delta = boundaryTurn(distance, threshold)
                        distance = 0f
                        if (delta != 0 && pages.isNotEmpty()) {
                            val canMove = if (strip) {
                                if (delta > 0) list.canScrollForward else list.canScrollBackward
                            } else if (delta > 0) pager.canScrollForward else pager.canScrollBackward
                            if (!canMove) navigate(delta)
                        }
                        return Velocity.Zero
                    }
                }
            }
            val readerArea = Modifier.fillMaxSize().nestedScroll(chapterEdge)

            @Composable
            fun page(index: Int) {
                ChapterPageImage(
                    item = pages[index], source = source, options = o, crop = crop, strip = strip, rtl = rtl, vertical = vertical || strip,
                    onReady = { if (it == null) ready.remove(index) else ready[index] = it },
                    onTap = ::move,
                    onHold = { held = ready[index]?.let { index to it }; sheet = ReaderPanel.ACTIONS },
                )
            }

            when {
                isLoading -> KrillionLoadingSpinner(Modifier.align(Alignment.Center))
                loadError != null -> PageFailure(requireNotNull(loadError), retry = { attempt++ },
                    modifier = Modifier.align(Alignment.Center).background(Color.Black))
                pages.isNotEmpty() && strip -> {
                    LaunchedEffect(list) {
                        snapshotFlow {
                            val first = list.firstVisibleItemIndex
                            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                            val end = last == pages.lastIndex && !list.canScrollForward &&
                                (first..pages.lastIndex).all { ready.containsKey(it) }
                            (if (end) pages.lastIndex else first).takeIf { ready.containsKey(it) }
                        }.collect { if (it != null) record(it) }
                    }
                    val screen = LocalConfiguration.current
                    val inset = stripInset(screen.screenWidthDp, screen.screenHeightDp, o[STRIP_SCALE], o[PADDING])
                    LazyColumn(readerArea, state = list, contentPadding = PaddingValues(horizontal = inset.dp),
                        verticalArrangement = Arrangement.spacedBy(if (mode == MangaReadingMode.GAPPED) o[GAP].dp else 0.dp)) {
                        items(pages.size) { index -> page(index) }
                    }
                }
                pages.isNotEmpty() -> {
                    val visible = groups.getOrNull(pager.settledPage)
                    val loaded = visible?.all { ready.containsKey(it) } == true
                    LaunchedEffect(visible, loaded) {
                        if (loaded) record(visible.last)
                    }
                    val content: @Composable PagerScope.(Int) -> Unit = { i ->
                        val indices = groups[i]
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy((o[MARGIN] * 6).dp)) {
                            val order = if (rtl.xor(o.enabled(REVERSE_PAIR))) indices.reversed() else indices
                            for (index in order) key(index) {
                                Box(Modifier.weight(1f).fillMaxHeight()) { page(index) }
                            }
                        }
                    }
                    if (vertical) VerticalPager(pager, readerArea, pageContent = content)
                    else HorizontalPager(pager, readerArea, reverseLayout = rtl, pageContent = content)
                }
            }
            flash?.let { Box(Modifier.fillMaxSize().background(it)) }
            if (hudVisible || loadError != null) {
                ReaderBars(
                    work, chapter, start, pages.size, previous, next, rtl, vertical || strip, crop, landscape, o,
                    onSeek = { seek(it, false) }, onChapter = ::change, onBack = onBack,
                    onBookmark = { onBookmark(start) }, show = { sheet = it },
                )
            } else if (pages.isNotEmpty() && o.enabled(NUMBER)) {
                Text("${start + 1} / ${pages.size}", style = MaterialTheme.typography.labelSmall, color = Color.White,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp)
                        .background(Color.Black.copy(alpha = .65f), MaterialTheme.shapes.extraLarge).padding(horizontal = 10.dp, vertical = 3.dp))
            }
            ReaderSheets(
                panel = sheet, show = { sheet = it; if (it == null) held = null },
                options = o, work = work, chapter = chapter, source = source, chapters = chapters,
                page = held?.first ?: start, total = pages.size, bitmap = held?.second ?: ready[start], selectedMode = custom,
                onMode = { custom = it; onModeChange(it) },
                onSeek = { seek(it, false) }, onSelect = onSelectChapter,
            )
        }
    }
    if (sheet == ReaderPanel.SETTINGS) {
        ReaderSettingsSheet(o, custom, { custom = it; onModeChange(it) }, { sheet = null })
    }
    pending?.let { target ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text(target.name) },
            text = { Text(work.title) },
            confirmButton = { TextButton(onClick = { pending = null; onSelectChapter(target) }) { Text(appString(R.string.rv_go)) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(appString(R.string.btn_close)) } })
    }
}

internal fun stripInset(width: Int, height: Int, scale: Int, padding: Int): Float {
    val ratio = when (scale) {
        2 -> 3f / 4
        3 -> 2f / 3
        4 -> 9f / 16
        5 -> 9f / 20
        else -> Float.POSITIVE_INFINITY
    }
    val content = minOf(width.toFloat(), height * ratio) * (1 - padding / 50f)
    return (width - content) / 2f
}

internal fun boundaryTurn(distance: Float, threshold: Float) = when {
    distance >= threshold -> 1
    distance <= -threshold -> -1
    else -> 0
}

internal fun orderedReaderChapters(chapters: List<ReaderChapter>) =
    chapters.sortedBy { it.chapterNumber.takeIf { n -> n >= 0f } ?: -it.sourceOrder.toFloat() }

internal fun spreads(count: Int, pair: Boolean, shift: Boolean): List<IntRange> = buildList {
    var i = 0
    while (i < count) {
        val end = if (pair && (!shift || i > 0)) minOf(i + 1, count - 1) else i
        add(i..end)
        i = end + 1
    }
}

@Composable
private fun ChapterPageImage(
    item: ChapterPageItem,
    source: HttpSource?,
    options: ViewerOptions,
    crop: ViewOption, strip: Boolean, rtl: Boolean, vertical: Boolean,
    onReady: (Bitmap?) -> Unit,
    onTap: (Int) -> Unit,
    onHold: () -> Unit,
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

    val bmp = bitmap
    if (bmp != null) {
        DisposableEffect(item, bmp) {
            ReaderCrashLog.chapterStage = "displaying image ${bmp.width}x${bmp.height}"
            onReady(bmp)
            onDispose { onReady(null) }
        }
        ReaderPicture(bmp, options, options.enabled(crop), strip, rtl, vertical, onTap, onHold)
    } else {
        Box(
            modifier = (if (strip) Modifier.fillMaxWidth().padding(vertical = 48.dp) else Modifier.fillMaxSize()).background(Color.Black).clickable { onTap(0) },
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
