package com.krillion.files.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.files.R
import com.krillion.files.model.DocBlock
import com.krillion.files.model.FilesEngine
import com.krillion.files.model.OfficeDocumentParser
import com.krillion.files.model.ParsedOfficeDocument
import com.krillion.files.model.SlideItem
import com.krillion.files.model.SpreadsheetSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Visualizador nativo de documentos (PDF, XLSX, ODS, CSV, TSV, DOCX, ODT, RTF, PPTX, ODP)
 * dentro do Krillion Files, totalmente local e sem bibliotecas externas.
 */
@Composable
fun NativeDocumentViewerDialog(
    displayName: String,
    localFile: File?,
    contentUri: Uri?,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val isPdf = remember(displayName) { FilesEngine.isPdfFile(displayName) }
    val formatBadge = remember(displayName) {
        displayName.substringAfterLast('.', "DOC").uppercase().take(5)
    }

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var invertPdfDark by remember { mutableStateOf(false) }
    var docFontSizeSp by remember { mutableIntStateOf(15) }

    var isLoading by remember(displayName, localFile, contentUri) { mutableStateOf(true) }
    var loadError by remember(displayName, localFile, contentUri) { mutableStateOf(false) }
    var parsedDoc by remember(displayName, localFile, contentUri) { mutableStateOf<ParsedOfficeDocument?>(null) }

    // Estado de PDF com cópia temporária para URIs não-seekable
    var pdfTempFile by remember(displayName, localFile, contentUri) { mutableStateOf<File?>(null) }
    var pdfPageCount by remember(displayName, localFile, contentUri) { mutableIntStateOf(0) }
    var pdfPageIndex by remember(displayName, localFile, contentUri) { mutableIntStateOf(0) }
    var pdfBitmap by remember(displayName, localFile, contentUri) { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(pdfTempFile) {
        val temp = pdfTempFile
        onDispose {
            runCatching { temp?.delete() }
        }
    }

    LaunchedEffect(displayName, localFile, contentUri) {
        isLoading = true
        loadError = false
        withContext(Dispatchers.IO) {
            runCatching {
                if (isPdf) {
                    val targetFile = when {
                        localFile != null && localFile.isFile -> localFile
                        contentUri != null -> {
                            val tmp = File(context.cacheDir, "viewer_${System.currentTimeMillis()}.pdf")
                            context.contentResolver.openInputStream(contentUri)?.use { input ->
                                tmp.outputStream().use { out -> input.copyTo(out) }
                            } ?: error("Cannot read URI")
                            pdfTempFile = tmp
                            tmp
                        }
                        else -> error("No PDF source")
                    }
                    ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            pdfPageCount = renderer.pageCount
                        }
                    }
                    if (pdfPageCount <= 0) error("Empty PDF")
                } else {
                    val bytes = when {
                        localFile != null && localFile.isFile -> localFile.inputStream().use { com.krillion.core.common.KrillionDocumentIO.readLimited(it, 32 * 1024 * 1024) }
                        contentUri != null -> context.contentResolver.openInputStream(contentUri)?.use { com.krillion.core.common.KrillionDocumentIO.readLimited(it, 32 * 1024 * 1024) }
                            ?: error("Cannot read URI")
                        else -> error("No document source")
                    }
                    parsedDoc = OfficeDocumentParser.parse(displayName, bytes) ?: error("Parse failed")
                }
            }.onFailure {
                loadError = true
            }
        }
        isLoading = false
    }

    LaunchedEffect(isPdf, pdfPageIndex, pdfPageCount, localFile, pdfTempFile) {
        if (!isPdf || pdfPageCount <= 0) return@LaunchedEffect
        val targetFile = localFile?.takeIf { it.isFile } ?: pdfTempFile ?: return@LaunchedEffect
        val safeIdx = pdfPageIndex.coerceIn(0, pdfPageCount - 1)
        pdfBitmap = withContext(Dispatchers.IO) {
            renderPdfPage(targetFile, safeIdx)
        }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Barra superior
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(DesignR.string.krillion_cd_back),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = formatBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isPdf) {
                        IconButton(onClick = { invertPdfDark = !invertPdfDark }) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = appString(R.string.viewer_invert_colors),
                                tint = if (invertPdfDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        IconButton(onClick = { searchVisible = !searchVisible }) {
                            Icon(
                                imageVector = if (searchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                                contentDescription = appString(R.string.viewer_search),
                            )
                        }
                    }
                    IconButton(onClick = onOpenExternal) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = appString(R.string.menu_open_with),
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = appString(DesignR.string.krillion_cd_share),
                        )
                    }
                }

                if (searchVisible && !isPdf) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text(appString(R.string.viewer_search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = null)
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        loadError -> Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = appString(R.string.viewer_error),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        isPdf -> PdfPageBody(
                            bitmap = pdfBitmap,
                            pageIndex = pdfPageIndex,
                            pageCount = pdfPageCount,
                            invertColors = invertPdfDark,
                            onPageChange = { pdfPageIndex = it.coerceIn(0, (pdfPageCount - 1).coerceAtLeast(0)) },
                        )
                        parsedDoc is ParsedOfficeDocument.SpreadsheetDoc -> SpreadsheetBody(
                            doc = parsedDoc as ParsedOfficeDocument.SpreadsheetDoc,
                            searchQuery = searchQuery,
                            onCopyCell = { text ->
                                copyToClipboard(context, text)
                                onShowMessage(appResources.getString(R.string.viewer_copied))
                            },
                        )
                        parsedDoc is ParsedOfficeDocument.RichTextDoc -> RichTextBody(
                            doc = parsedDoc as ParsedOfficeDocument.RichTextDoc,
                            searchQuery = searchQuery,
                            fontSizeSp = docFontSizeSp,
                            onFontSizeChange = { docFontSizeSp = it.coerceIn(11, 26) },
                            onCopyAll = {
                                val text = (parsedDoc as ParsedOfficeDocument.RichTextDoc).blocks.joinToString("\n\n") { block ->
                                    when (block) {
                                        is DocBlock.Heading -> block.text
                                        is DocBlock.Paragraph -> block.text
                                        is DocBlock.BulletItem -> "- ${block.text}"
                                        is DocBlock.Table -> block.rows.joinToString("\n") { it.joinToString(" | ") }
                                    }
                                }
                                copyToClipboard(context, text)
                                onShowMessage(appResources.getString(R.string.viewer_copied))
                            },
                        )
                        parsedDoc is ParsedOfficeDocument.PresentationDoc -> PresentationBody(
                            doc = parsedDoc as ParsedOfficeDocument.PresentationDoc,
                            searchQuery = searchQuery,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageBody(
    bitmap: Bitmap?,
    pageIndex: Int,
    pageCount: Int,
    invertColors: Boolean,
    onPageChange: (Int) -> Unit,
) {
    var zoom by remember(pageIndex) { mutableFloatStateOf(1f) }
    var pan by remember(pageIndex) { mutableStateOf(Offset.Zero) }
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

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (invertColors) Color.Black else Color(0xFF202124))
                .pointerInput(pageIndex) {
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
                .pointerInput(pageIndex) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val nextZoom = (latestZoom * zoomChange).coerceIn(1f, 4f)
                        zoom = nextZoom
                        pan = if (nextZoom <= 1.01f) {
                            Offset.Zero
                        } else {
                            val maxOffset = (nextZoom - 1f) * 800f
                            Offset(
                                x = (latestPan.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                y = (latestPan.y + panChange.y).coerceIn(-maxOffset, maxOffset),
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (invertColors) ColorFilter.colorMatrix(invertMatrix) else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        },
                )
            } else {
                CircularProgressIndicator()
            }
        }

        Surface(tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(enabled = pageIndex > 0, onClick = { onPageChange(pageIndex - 1) }) {
                    Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = null)
                }
                Text(
                    text = appString(R.string.viewer_page_of, pageIndex + 1, pageCount),
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = pageIndex.toFloat(),
                    onValueChange = { onPageChange(it.toInt()) },
                    valueRange = 0f..(pageCount - 1).coerceAtLeast(1).toFloat(),
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                )
                IconButton(enabled = pageIndex < pageCount - 1, onClick = { onPageChange(pageIndex + 1) }) {
                    Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun SpreadsheetBody(
    doc: ParsedOfficeDocument.SpreadsheetDoc,
    searchQuery: String,
    onCopyCell: (String) -> Unit,
) {
    var selectedSheetIndex by remember(doc) { mutableIntStateOf(0) }
    val sheet: SpreadsheetSheet = doc.sheets.getOrNull(selectedSheetIndex.coerceIn(0, (doc.sheets.size - 1).coerceAtLeast(0)))
        ?: return
    var selectedCell by remember(selectedSheetIndex) { mutableStateOf<Triple<Int, Int, String>?>(null) }
    val hScroll = rememberScrollState()
    val q = searchQuery.trim().lowercase()
    val colCount = sheet.maxCols.coerceAtLeast(1)
    val cellWidth = 116.dp
    val rowNumWidth = 44.dp

    Column(modifier = Modifier.fillMaxSize()) {
        if (doc.sheets.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(doc.sheets) { idx, s ->
                    FilterChip(
                        selected = idx == selectedSheetIndex,
                        onClick = { selectedSheetIndex = idx },
                        label = { Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
        if (doc.truncated) {
            Text(
                text = appString(R.string.viewer_truncated_warning),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        // Barra fixa de coluna (A, B, C...) sincronizada com o scroll horizontal das células
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .horizontalScroll(hScroll),
        ) {
            Box(
                modifier = Modifier
                    .width(rowNumWidth)
                    .height(34.dp)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            for (c in 0 until colCount) {
                Box(
                    modifier = Modifier
                        .width(cellWidth)
                        .height(34.dp)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = OfficeDocumentParser.columnLabel(c),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(sheet.rows) { rIdx, row ->
                val rowMatches = q.isEmpty() || row.any { it.lowercase().contains(q) }
                if (!rowMatches) return@itemsIndexed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScroll)
                        .background(
                            if (rIdx % 2 == 0) MaterialTheme.colorScheme.background
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .width(rowNumWidth)
                            .height(38.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${rIdx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    for (c in 0 until colCount) {
                        val value = row.getOrNull(c).orEmpty()
                        val isMatch = q.isNotEmpty() && value.lowercase().contains(q)
                        val isSelected = selectedCell?.first == rIdx && selectedCell?.second == c
                        Box(
                            modifier = Modifier
                                .width(cellWidth)
                                .height(38.dp)
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        isMatch -> MaterialTheme.colorScheme.tertiaryContainer
                                        else -> Color.Transparent
                                    },
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                )
                                .clickable { selectedCell = Triple(rIdx, c, value) }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        selectedCell?.let { (r, c, value) ->
            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${OfficeDocumentParser.columnLabel(c)}${r + 1}:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = value.ifEmpty { "-" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = { onCopyCell(value) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.viewer_copy))
                    }
                }
            }
        }
    }
}

@Composable
private fun RichTextBody(
    doc: ParsedOfficeDocument.RichTextDoc,
    searchQuery: String,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    onCopyAll: () -> Unit,
) {
    val q = searchQuery.trim().lowercase()
    val filtered = remember(doc, q) {
        if (q.isEmpty()) doc.blocks
        else doc.blocks.filter { block ->
            when (block) {
                is DocBlock.Heading -> block.text.lowercase().contains(q)
                is DocBlock.Paragraph -> block.text.lowercase().contains(q)
                is DocBlock.BulletItem -> block.text.lowercase().contains(q)
                is DocBlock.Table -> block.rows.any { row -> row.any { it.lowercase().contains(q) } }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filtered) { block ->
                when (block) {
                    is DocBlock.Heading -> Text(
                        text = block.text,
                        fontSize = (fontSizeSp + (8 - block.level).coerceAtLeast(2)).sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    is DocBlock.Paragraph -> Text(
                        text = block.text,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.48f).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    is DocBlock.BulletItem -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 10.dp),
                    ) {
                        Text("•", fontSize = fontSizeSp.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = block.text,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.45f).sp,
                        )
                    }
                    is DocBlock.Table -> {
                        val tableScroll = rememberScrollState()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(modifier = Modifier.horizontalScroll(tableScroll)) {
                                block.rows.forEachIndexed { rIdx, row ->
                                    Row(
                                        modifier = Modifier.background(
                                            if (rIdx == 0) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                                        ),
                                    ) {
                                        row.forEach { cell ->
                                            Box(
                                                modifier = Modifier
                                                    .width(128.dp)
                                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                    .padding(8.dp),
                                            ) {
                                                Text(
                                                    text = cell,
                                                    fontSize = (fontSizeSp - 2).coerceAtLeast(11).sp,
                                                    fontWeight = if (rIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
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
        Surface(tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onFontSizeChange(fontSizeSp - 1) }) {
                        Icon(Icons.Outlined.Remove, contentDescription = null)
                    }
                    Text("${fontSizeSp}sp", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                    IconButton(onClick = { onFontSizeChange(fontSizeSp + 1) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
                IconButton(onClick = onCopyAll) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.viewer_copy))
                }
            }
        }
    }
}

@Composable
private fun PresentationBody(
    doc: ParsedOfficeDocument.PresentationDoc,
    searchQuery: String,
) {
    val q = searchQuery.trim().lowercase()
    val slides: List<SlideItem> = remember(doc, q) {
        if (q.isEmpty()) doc.slides
        else doc.slides.filter { s ->
            s.title.lowercase().contains(q) || s.bullets.any { it.lowercase().contains(q) }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(slides, key = { it.number }) { slide ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = appString(R.string.viewer_slide_num, slide.number),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (slide.title.isNotBlank()) {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    slide.bullets.forEach { bullet ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(text = bullet, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun renderPdfPage(file: File, pageIndex: Int, targetWidthPx: Int = 1440): Bitmap? {
    return runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) return null
                renderer.openPage(pageIndex).use { page ->
                    val scale = (targetWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.6f, 3.0f)
                    val w = (page.width * scale).toInt().coerceAtLeast(1)
                    val h = (page.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }.getOrNull()
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Krillion Files", text))
}
