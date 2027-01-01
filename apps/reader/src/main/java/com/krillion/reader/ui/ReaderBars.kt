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
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import com.krillion.reader.data.ReaderRepository
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderWork
import com.krillion.reader.model.progressLabel
import com.krillion.reader.data.toSourceChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File

internal enum class ReaderPanel { SETTINGS, CHAPTERS, LAYOUT, ACTIONS, WEB, JUMP }

private val chrome = Color(0xF2151517)

@Composable
internal fun BoxScope.ReaderBars(
    work: ReaderWork, chapter: ReaderChapter?, page: Int, total: Int,
    previous: ReaderChapter?, next: ReaderChapter?, rtl: Boolean, vertical: Boolean, crop: ViewOption, landscape: Boolean,
    options: ViewerOptions, onSeek: (Int) -> Unit, onChapter: (ReaderChapter?) -> Unit, onBack: () -> Unit,
    onBookmark: () -> Unit, show: (ReaderPanel) -> Unit,
) {
    val marked = chapter?.bookmarked ?: work.bookmarks.any { it.positionIndex == page }
    val side = !options.enabled(HORIZONTAL) && (vertical || landscape && options.enabled(LANDSCAPE))
    Surface(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding(), color = chrome, contentColor = Color.White) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, appString(R.string.btn_close)) }
            Column(Modifier.weight(1f).clickable { show(ReaderPanel.CHAPTERS) }.padding(vertical = 6.dp)) {
                Text(work.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(chapter?.name ?: appString(R.string.label_page_of, page + 1, total), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { show(ReaderPanel.ACTIONS) }) { Icon(Icons.Outlined.ExpandMore, appString(R.string.rv_more)) }
            IconButton(onClick = onBookmark) {
                Icon(if (marked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    appString(if (marked) R.string.rv_remove else R.string.btn_add_bookmark))
            }
        }
    }
    if (side && total > 0) {
        Surface(Modifier.align(if (options.enabled(LEFT)) Alignment.CenterStart else Alignment.CenterEnd)
            .systemBarsPadding().padding(vertical = 64.dp, horizontal = 5.dp).width(48.dp).fillMaxHeight(),
            color = chrome, shape = MaterialTheme.shapes.extraLarge, contentColor = Color.White) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ChapterButton(previous, false, false, onChapter)
                PageSlider(page, total, false, onSeek, Modifier.weight(1f).fillMaxWidth().layout { measurable, c ->
                    val child = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(c.maxHeight, c.maxWidth))
                    layout(c.maxWidth, c.maxHeight) { child.place((c.maxWidth - child.width) / 2, (c.maxHeight - child.height) / 2) }
                }.rotate(90f))
                ChapterButton(next, true, false, onChapter)
            }
        }
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (!side && total > 0) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), color = chrome,
                shape = MaterialTheme.shapes.extraLarge, contentColor = Color.White) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChapterButton(if (rtl) next else previous, rtl, rtl, onChapter)
                    Text(if (rtl) total.toString() else "1", style = MaterialTheme.typography.labelMedium)
                    PageSlider(page, total, rtl, onSeek, Modifier.weight(1f).padding(horizontal = 8.dp))
                    Text(if (rtl) "1" else total.toString(), style = MaterialTheme.typography.labelMedium)
                    ChapterButton(if (rtl) previous else next, !rtl, rtl, onChapter)
                }
            }
        }
        Surface(Modifier.fillMaxWidth(), color = chrome, contentColor = Color.White) {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { show(ReaderPanel.CHAPTERS) }) { Icon(Icons.Outlined.FormatListNumbered, appString(R.string.sort_chapters)) }
                if (chapter != null) IconButton(onClick = { show(ReaderPanel.WEB) }) {
                    Icon(Icons.Outlined.Public, appString(R.string.reader_open_site))
                }
                IconToggleButton(checked = options.enabled(crop), onCheckedChange = { options.toggle(crop) }) {
                    Icon(Icons.Outlined.Crop, appString(crop.label), tint = if (options.enabled(crop)) MaterialTheme.colorScheme.primary else Color.White)
                }
                TextButton(onClick = { show(ReaderPanel.JUMP) }, enabled = total > 0, contentPadding = PaddingValues(2.dp)) {
                    Text("${page + 1}/$total", color = Color.White)
                }
                IconButton(onClick = { show(ReaderPanel.LAYOUT) }) { Icon(Icons.AutoMirrored.Outlined.MenuBook, appString(R.string.rv_layout)) }
                IconButton(onClick = { show(ReaderPanel.SETTINGS) }) { Icon(Icons.Outlined.Settings, appString(R.string.label_settings_reading)) }
            }
        }
    }
}

@Composable
private fun ChapterButton(target: ReaderChapter?, forward: Boolean, rtl: Boolean, select: (ReaderChapter?) -> Unit) {
    IconButton(onClick = { select(target) }, enabled = target != null) {
        Icon(if (forward.xor(rtl)) Icons.Outlined.SkipNext else Icons.Outlined.SkipPrevious,
            appString(if (forward) R.string.rv_next else R.string.rv_prev))
    }
}

@Composable
private fun PageSlider(page: Int, total: Int, rtl: Boolean, seek: (Int) -> Unit, modifier: Modifier) {
    var drag by remember { mutableStateOf<Float?>(null) }
    CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Slider(drag ?: page.toFloat(), onValueChange = { drag = it }, modifier = modifier, enabled = total > 1,
            valueRange = 0f..maxOf(1, total - 1).toFloat(), steps = if (total in 3..60) total - 2 else 0,
            onValueChangeFinished = { drag?.let { seek((it + .5f).toInt()) }; drag = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSheets(
    panel: ReaderPanel?, show: (ReaderPanel?) -> Unit, options: ViewerOptions, work: ReaderWork,
    chapter: ReaderChapter?, source: HttpSource?, chapters: List<ReaderChapter>,
    page: Int, total: Int, bitmap: Bitmap?, selectedMode: MangaReadingMode?, onMode: (MangaReadingMode?) -> Unit,
    onSeek: (Int) -> Unit, onSelect: (ReaderChapter) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val close = { show(null) }
    fun failed() = Toast.makeText(context, resources.getString(R.string.rv_failed), Toast.LENGTH_SHORT).show()
    fun launch(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure { failed() }
        close()
    }
    fun share(intent: Intent) = launch(Intent.createChooser(intent, null))
    var export by remember { mutableStateOf<Bitmap?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val image = export
        export = null
        if (uri != null && image != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { image.compress(Bitmap.CompressFormat.PNG, 100, it) } == true }.getOrDefault(false)
            }
            if (saved) Toast.makeText(context, resources.getString(R.string.rv_saved), Toast.LENGTH_SHORT).show() else failed()
        }
    }
    if (panel == null) return
    var resolving by remember(chapter?.url, source) { mutableStateOf(true) }
    val url by produceState<String?>(null, panel, chapter?.url, source) {
        if ((panel == ReaderPanel.WEB || panel == ReaderPanel.ACTIONS) && chapter != null && source != null) value = withContext(Dispatchers.IO) {
            runCatching { source.getChapterUrl(chapter.toSourceChapter()).toHttpUrlOrNull()?.toString() }.getOrNull()
                ?: chapter.url.toHttpUrlOrNull()?.toString()
                ?: runCatching { source.baseUrl.toHttpUrlOrNull()?.resolve(chapter.url)?.toString() }.getOrNull()
        }
        resolving = false
    }
    when (panel) {
        ReaderPanel.SETTINGS -> Unit // Kept outside the pager so changing modes preserves the sheet.
        ReaderPanel.WEB -> {
            if (url != null) SourceWebViewDialog(requireNotNull(url), onDismiss = close)
            else AlertDialog(onDismissRequest = close, text = { if (resolving) CircularProgressIndicator() else Text(appString(R.string.msg_load_error)) },
                confirmButton = { TextButton(onClick = close) { Text(appString(R.string.btn_close)) } })
        }
        ReaderPanel.JUMP -> {
            var input by remember { mutableStateOf("") }
            val to = input.toIntOrNull()
            AlertDialog(onDismissRequest = close, title = { Text(appString(R.string.rv_jump)) },
                text = { OutlinedTextField(input, { input = it.filter(Char::isDigit).take(7) },
                    placeholder = { Text("1 – $total") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) },
                confirmButton = { TextButton(enabled = to != null && to in 1..total, onClick = {
                    if (to != null) onSeek(to - 1)
                    close()
                }) { Text(appString(R.string.rv_go)) } },
                dismissButton = { TextButton(onClick = close) { Text(appString(R.string.btn_close)) } })
        }
        else -> ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            when (panel) {
                ReaderPanel.CHAPTERS -> {
                    val active = chapters.indexOfFirst { it.url == chapter?.url }.coerceAtLeast(0)
                    Text(appString(if (chapter == null) R.string.label_settings_reading else R.string.sort_chapters),
                        Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
                    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(.7f), state = rememberLazyListState(active)) {
                        if (chapter == null) {
                            items(total) { i ->
                                ListItem(headlineContent = { Text(appString(R.string.label_page_of, i + 1, total)) },
                                    trailingContent = { if (work.bookmarks.any { it.positionIndex == i }) Icon(Icons.Outlined.Bookmark, null) },
                                    modifier = Modifier.clickable { close(); onSeek(i) })
                            }
                        } else itemsIndexed(chapters) { i, item ->
                            ListItem(headlineContent = {
                                Text(item.name, color = if (i == active) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                            }, supportingContent = {
                                Text(if (i == active && total > 0) "${page + 1}/$total" else item.progressLabel(false))
                            }, trailingContent = {
                                if (item.bookmarked) Icon(Icons.Outlined.Bookmark, appString(R.string.btn_add_bookmark))
                            }, modifier = Modifier.clickable { close(); if (i != active) onSelect(item) })
                        }
                    }
                }
                ReaderPanel.LAYOUT -> Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
                    Text(appString(R.string.label_reading_mode), style = MaterialTheme.typography.titleMedium)
                    val modes = listOf(null) + MangaReadingMode.entries
                    Chips(modes.map { appString(it?.label() ?: R.string.rv_default_mode) }, modes.indexOf(selectedMode)) {
                        close()
                        onMode(modes[it])
                    }
                    options.choices(LAYOUT, ROTATION)
                    options.flags(SHIFT)
                }
                else -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Text(appString(R.string.rv_actions), style = MaterialTheme.typography.titleMedium)
                    if (bitmap != null) {
                        TextButton(onClick = {
                            scope.launch {
                                val ok = ReaderRepository.getInstance(context).setPageAsCover(work.id, bitmap)
                                if (ok) {
                                    Toast.makeText(context, resources.getString(R.string.rv_cover_saved), Toast.LENGTH_SHORT).show()
                                    close()
                                } else failed()
                            }
                        }) { Text(appString(R.string.rv_cover)) }
                        TextButton(onClick = {
                            export = bitmap
                            save.launch("Reader-${page + 1}.png")
                            close()
                        }) { Text(appString(R.string.rv_save)) }
                        TextButton(onClick = {
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val dir = File(context.cacheDir, "shared_pages").apply { mkdirs() }
                                        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
                                        val file = File.createTempFile("page-", ".png", dir)
                                        check(file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) })
                                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    }.getOrNull()
                                }
                                if (uri == null) failed() else share(Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                })
                            }
                        }) { Text(appString(R.string.rv_share)) }
                    }
                    url?.let { address ->
                        TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse(address))) }) { Text(appString(R.string.rv_browser)) }
                        TextButton(onClick = { share(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, address)
                        }) }) { Text(appString(R.string.rv_link)) }
                    }
                    if (total > 0) {
                        TextButton(onClick = { close(); onSeek(0) }) { Text(appString(R.string.rv_first)) }
                        TextButton(onClick = { close(); onSeek(total - 1) }) { Text(appString(R.string.rv_last)) }
                    }
                }
            }
        }
    }
}
