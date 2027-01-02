package com.krillion.reader.ui
import androidx.compose.material.icons.outlined.VolumeUp

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.data.PdfAndCbzLoader
import com.krillion.reader.data.ReaderRepository
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.EpubParser
import com.krillion.reader.model.ParsedBook
import com.krillion.reader.model.ReaderFontFamily
import com.krillion.reader.model.ReaderSettings
import com.krillion.reader.model.ReaderThemeMode
import com.krillion.reader.model.ReaderWork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DocumentViewerScreen(
    book: ReaderWork,
    repository: ReaderRepository,
    settings: ReaderSettings,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onProgressChanged: (unitIndex: Int, totalUnits: Int) -> Unit,
    onAddBookmark: (unitIndex: Int, label: String) -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    val bgColor = Color(settings.themeMode.bgHex)
    val fgColor = Color(settings.themeMode.fgHex)
    val mutedColor = Color(settings.themeMode.mutedHex)
    val composeFont = when (settings.fontFamily) {
        ReaderFontFamily.SERIF -> FontFamily.Serif
        ReaderFontFamily.SANS -> FontFamily.SansSerif
        ReaderFontFamily.MONO -> FontFamily.Monospace
    }

    var currentUnit by remember(book.id) { mutableIntStateOf(book.currentUnit.coerceAtLeast(0)) }
    var totalUnits by remember(book.id) { mutableIntStateOf(book.totalUnits.coerceAtLeast(1)) }
    var parsedBook by remember(book.id) { mutableStateOf<ParsedBook?>(null) }
    var cbzNames by remember(book.id) { mutableStateOf<List<String>>(emptyList()) }
    var renderedBitmap by remember(book.id) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(book.id) { mutableStateOf(true) }
    var loadError by remember(book.id) { mutableStateOf(false) }

    var showTocDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var tools by remember { mutableStateOf(false) }
    var showStyleDialog by remember { mutableStateOf(false) }
    var invertPdfDark by remember { mutableStateOf(false) }
    val fmt = book.format ?: DocumentFormat.TXT

    val file = remember(book.id) { repository.fileFor(book) }

    LaunchedEffect(book.id) {
        isLoading = true
        loadError = false
        withContext(Dispatchers.IO) {
            runCatching {
                when (fmt) {
                    DocumentFormat.EPUB -> {
                        val pb = EpubParser.parseEpubFile(file, book.title)
                        parsedBook = pb
                        totalUnits = pb.chapters.size.coerceAtLeast(1)
                    }
                    DocumentFormat.TXT, DocumentFormat.MARKDOWN -> {
                        val pb = EpubParser.parsePlainText(
                            file.readText(Charsets.UTF_8),
                            book.title,
                            isMarkdown = fmt == DocumentFormat.MARKDOWN,
                        )
                        parsedBook = pb
                        totalUnits = pb.chapters.size.coerceAtLeast(1)
                    }
                    DocumentFormat.PDF -> {
                        totalUnits = PdfAndCbzLoader.countPdfPages(file).coerceAtLeast(1)
                    }
                    DocumentFormat.CBZ -> {
                        val list = PdfAndCbzLoader.listCbzImageNames(file)
                        cbzNames = list
                        totalUnits = list.size.coerceAtLeast(1)
                    }
                }
            }.onFailure { loadError = true }
        }
        currentUnit = currentUnit.coerceIn(0, (totalUnits - 1).coerceAtLeast(0))
        isLoading = false
    }

    LaunchedEffect(book.id, currentUnit, fmt, cbzNames) {
        if (fmt == DocumentFormat.PDF) {
            renderedBitmap = withContext(Dispatchers.IO) {
                PdfAndCbzLoader.renderPdfPage(file, currentUnit, targetWidthPx = 1440)
            }
        } else if (fmt == DocumentFormat.CBZ && cbzNames.isNotEmpty()) {
            val name = cbzNames[currentUnit.coerceIn(0, cbzNames.lastIndex)]
            renderedBitmap = withContext(Dispatchers.IO) {
                PdfAndCbzLoader.loadCbzImage(file, name)
            }
        }
    }

    fun jumpTo(index: Int) {
        val safe = index.coerceIn(0, (totalUnits - 1).coerceAtLeast(0))
        currentUnit = safe
        onProgressChanged(safe, totalUnits)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Surface(color = bgColor.copy(alpha = 0.96f), tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.btn_close), tint = fgColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = fgColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = appString(
                            if (book.format == DocumentFormat.PDF || book.format == DocumentFormat.CBZ) {
                                R.string.label_page_of
                            } else {
                                R.string.label_chapter_of
                            },
                            currentUnit + 1,
                            totalUnits,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor,
                    )
                }
                if (fmt == DocumentFormat.PDF) {
                    IconButton(onClick = { invertPdfDark = !invertPdfDark }) {
                        Icon(
                            Icons.Outlined.DarkMode,
                            contentDescription = appString(R.string.btn_invert_pdf),
                            tint = if (invertPdfDark) MaterialTheme.colorScheme.primary else fgColor,
                        )
                    }
                }
                if (parsedBook != null) {
                    IconButton(onClick = { tools = true }) {
                        Icon(Icons.Outlined.VolumeUp, appString(R.string.listen), tint = fgColor)
                    }
                    IconButton(onClick = { showSearchDialog = true }) {
                        Icon(Icons.Outlined.Search, contentDescription = appString(R.string.btn_search), tint = fgColor)
                    }
                    IconButton(onClick = { showTocDialog = true }) {
                        Icon(Icons.AutoMirrored.Outlined.List, contentDescription = appString(R.string.label_toc), tint = fgColor)
                    }
                }
                IconButton(onClick = {
                    val label = parsedBook?.chapters?.getOrNull(currentUnit)?.title ?: "#${currentUnit + 1}"
                    onAddBookmark(currentUnit, label)
                }) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = appString(R.string.btn_add_bookmark), tint = fgColor)
                }
                IconButton(onClick = { showStyleDialog = true }) {
                    Icon(Icons.Outlined.Palette, contentDescription = appString(R.string.btn_theme), tint = fgColor)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                loadError -> Text(
                    text = appString(R.string.msg_load_error),
                    color = fgColor,
                    modifier = Modifier.align(Alignment.Center),
                )
                book.format == DocumentFormat.PDF || book.format == DocumentFormat.CBZ -> {
                    val bmp = renderedBitmap
                    if (bmp != null) {
                        var zoom by remember(currentUnit) { mutableFloatStateOf(1f) }
                        var pan by remember(currentUnit) { mutableStateOf(Offset.Zero) }
                        val latestZoom by rememberUpdatedState(zoom)
                        val latestPan by rememberUpdatedState(pan)
                        val invertMatrix = remember {
                            ColorMatrix(
                                floatArrayOf(
                                    -1f, 0f, 0f, 0f, 255f,
                                    0f, -1f, 0f, 0f, 255f,
                                    0f, 0f, -1f, 0f, 255f,
                                    0f, 0f, 0f, 1f, 0f,
                                ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(currentUnit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (latestZoom > 1.2f) {
                                                zoom = 1f
                                                pan = Offset.Zero
                                            } else {
                                                zoom = 2.2f
                                            }
                                        },
                                    )
                                }
                                .pointerInput(currentUnit) {
                                    detectTransformGestures { _, panChange, zoomChange, _ ->
                                        val next = (latestZoom * zoomChange).coerceIn(1f, 4f)
                                        zoom = next
                                        pan = if (next <= 1.01f) {
                                            Offset.Zero
                                        } else {
                                            val maxOff = (next - 1f) * 800f
                                            Offset(
                                                x = (latestPan.x + panChange.x).coerceIn(-maxOff, maxOff),
                                                y = (latestPan.y + panChange.y).coerceIn(-maxOff, maxOff),
                                            )
                                        }
                                    }
                                },
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = book.title,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (invertPdfDark && fmt == DocumentFormat.PDF) {
                                    ColorFilter.colorMatrix(invertMatrix)
                                } else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = pan.x
                                        translationY = pan.y
                                    },
                            )
                        }
                    } else {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }
                else -> {
                    val chapter = parsedBook?.chapters?.getOrNull(currentUnit)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState(0))
                            .padding(horizontal = settings.marginDp.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (chapter != null) {
                            Text(
                                text = chapter.title,
                                color = fgColor,
                                fontFamily = composeFont,
                                fontSize = (settings.fontSizeSp + 4).sp,
                                fontWeight = FontWeight.Bold,
                            )
                            androidx.compose.foundation.text.selection.SelectionContainer { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            chapter.paragraphs.forEach { para ->
                                Text(
                                    text = para,
                                    color = fgColor,
                                    fontFamily = composeFont,
                                    fontSize = settings.fontSizeSp.sp,
                                    lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                )
                            }
                            } }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }

        Surface(color = bgColor.copy(alpha = 0.96f), tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TextButton(
                    onClick = { jumpTo(currentUnit - 1) },
                    enabled = currentUnit > 0,
                ) { Text(appString(R.string.btn_prev), color = if (currentUnit > 0) fgColor else mutedColor) }

                Slider(
                    value = currentUnit.toFloat(),
                    onValueChange = { jumpTo(it.toInt()) },
                    valueRange = 0f..(totalUnits - 1).coerceAtLeast(1).toFloat(),
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = { jumpTo(currentUnit + 1) },
                    enabled = currentUnit < totalUnits - 1,
                ) {
                    Text(
                        appString(R.string.btn_next),
                        color = if (currentUnit < totalUnits - 1) fgColor else mutedColor,
                    )
                }
            }
        }
    }

    if (tools) ReadAloud(parsedBook?.chapters?.getOrNull(currentUnit)?.paragraphs.orEmpty()) { tools = false }
    if (showTocDialog && parsedBook != null) {
        AlertDialog(
            onDismissRequest = { showTocDialog = false },
            title = { Text(appString(R.string.label_toc)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    items(parsedBook!!.chapters) { ch ->
                        Text(
                            text = "${ch.index + 1}. ${ch.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (ch.index == currentUnit) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    jumpTo(ch.index)
                                    showTocDialog = false
                                }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTocDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }

    if (showSearchDialog && parsedBook != null) {
        var query by remember { mutableStateOf("") }
        val hits = remember(query, parsedBook) { EpubParser.search(parsedBook!!, query) }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text(appString(R.string.btn_search)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(appString(R.string.label_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = appString(R.string.label_search_results, hits.size),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(240.dp)) {
                        items(hits) { hit ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        jumpTo(hit.chapterIndex)
                                        showSearchDialog = false
                                    }
                                    .padding(vertical = 6.dp),
                            ) {
                                Text(hit.chapterTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(hit.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }

    if (showStyleDialog) {
        AlertDialog(
            onDismissRequest = { showStyleDialog = false },
            title = { Text(appString(R.string.label_settings_reading)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReaderThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReaderFontFamily.entries.forEach { fam ->
                            FilterChip(
                                selected = settings.fontFamily == fam,
                                onClick = { onUpdateSettings { it.copy(fontFamily = fam) } },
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
                    Text(appString(R.string.label_font_size, settings.fontSizeSp))
                    Slider(
                        value = settings.fontSizeSp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(fontSizeSp = v.toInt()) } },
                        valueRange = 12f..32f,
                    )
                    Text(appString(R.string.label_margins, settings.marginDp))
                    Slider(
                        value = settings.marginDp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(marginDp = v.toInt()) } },
                        valueRange = 8f..48f,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showStyleDialog = false }) { Text(appString(R.string.btn_close)) }
            },
        )
    }
}
