package com.krillion.reader.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSuiteAppearance
import com.krillion.reader.R
import com.krillion.reader.data.CoverImageLoader
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.LibraryDisplayMode
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.LibrarySortOrder
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.source.online.HttpSource

@Composable
fun WorkCoverImage(
    work: ReaderWork,
    source: HttpSource? = null,
    modifier: Modifier = Modifier,
    reqWidth: Int = 420,
) {
    val context = LocalContext.current
    var bitmap by remember(work.id, work.localCoverFile, work.coverUrl, reqWidth) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(work.id, work.localCoverFile, work.coverUrl, source, reqWidth) {
        bitmap = CoverImageLoader.loadCover(context, work, source, reqWidth = reqWidth)
    }

    val bmp = bitmap
    if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = work.title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        val hue = (work.title.hashCode() and 0x7FFFFFFF) % 360
        val gradTop = Color.hsl(hue.toFloat(), 0.35f, 0.24f)
        val gradBot = Color.hsl(((hue + 32) % 360).toFloat(), 0.40f, 0.14f)
        Box(
            modifier = modifier.background(Brush.verticalGradient(listOf(gradTop, gradBot))),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(6.dp),
            ) {
                Icon(
                    imageVector = when {
                        work.format == DocumentFormat.PDF -> Icons.Outlined.PictureAsPdf
                        work.type == LibraryItemType.LOCAL_BOOK || work.type == LibraryItemType.OPDS_BOOK -> Icons.Outlined.MenuBook
                        else -> Icons.Outlined.AutoStories
                    },
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun RemoteCoverImage(
    url: String?,
    title: String,
    source: HttpSource? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url, source) {
        bitmap = if (!url.isNullOrBlank()) {
            CoverImageLoader.loadRemoteCover(context, url, source)
        } else null
    }

    val bmp = bitmap
    if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        val hue = (title.hashCode() and 0x7FFFFFFF) % 360
        Box(
            modifier = modifier.background(Color.hsl(hue.toFloat(), 0.30f, 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title.take(16),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 2,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(4.dp),
            )
        }
    }
}

fun sortWorks(works: List<ReaderWork>, sortOrder: LibrarySortOrder): List<ReaderWork> = when (sortOrder) {
    LibrarySortOrder.LAST_READ -> works.sortedByDescending { it.lastOpenedMillis }
    LibrarySortOrder.TITLE_ASC -> works.sortedBy { it.title.lowercase() }
    LibrarySortOrder.UNREAD_DESC -> works.sortedByDescending { it.unreadCount }
    LibrarySortOrder.DATE_ADDED -> works.sortedByDescending { it.dateAddedMillis }
    LibrarySortOrder.TOTAL_CHAPTERS -> works.sortedByDescending { maxOf(it.chapters.size, it.totalUnits) }
}

@Composable
fun WorkCollectionView(
    works: List<ReaderWork>,
    displayMode: LibraryDisplayMode,
    columns: Int,
    sourceProvider: (Long) -> HttpSource?,
    onOpenWork: (ReaderWork) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uniqueWorks = remember(works) { works.distinctBy { it.id } }
    if (displayMode == LibraryDisplayMode.LIST) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = krillionListPaddingWithDock(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(uniqueWorks, key = { it.id }) { work ->
                WorkListRow(
                    work = work,
                    source = sourceProvider(work.sourceId),
                    onClick = { onOpenWork(work) },
                )
            }
        }
    } else {
        val safeCols = columns.coerceIn(2, 5)
        key(safeCols) {
            val gridState = rememberLazyGridState()
            LazyVerticalGrid(
                columns = GridCells.Fixed(safeCols),
                state = gridState,
                modifier = modifier.fillMaxSize(),
                contentPadding = krillionListPaddingWithDock(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uniqueWorks, key = { it.id }) { work ->
                    WorkGridCard(
                        work = work,
                        displayMode = displayMode,
                        source = sourceProvider(work.sourceId),
                        onClick = { onOpenWork(work) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkGridCard(
    work: ReaderWork,
    displayMode: LibraryDisplayMode,
    source: HttpSource?,
    onClick: () -> Unit,
) {
    val cardRadius = LocalKrillionSuiteAppearance.current.cardCornerRadiusDp.dp
    val coverShape = RoundedCornerShape((cardRadius - 4.dp).coerceAtLeast(10.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .krillionPressScale()
            .clip(coverShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(coverShape),
        ) {
            WorkCoverImage(
                work = work,
                source = source,
                modifier = Modifier.fillMaxSize(),
            )
            // Badge superior esquerdo: não lidos ou formato
            val unread = work.unreadCount
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (unread > 0) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = "$unread",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                } else if (work.format != null) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                    ) {
                        Text(
                            text = work.format.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            // Título sobreposto no modo COMPACT_GRID
            if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                            ),
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = work.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // Título abaixo da capa no modo COMFORTABLE_GRID
        if (displayMode == LibraryDisplayMode.COMFORTABLE_GRID) {
            Text(
                text = work.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}

@Composable
private fun WorkListRow(
    work: ReaderWork,
    source: HttpSource?,
    onClick: () -> Unit,
) {
    KrillionBundledCard(
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WorkCoverImage(
                work = work,
                source = source,
                modifier = Modifier.width(50.dp).height(72.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = work.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    if (work.sourceName.isNotBlank()) append(work.sourceName)
                    else if (work.format != null) append(work.format.label)
                    if (work.author.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(work.author)
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (work.unreadCount > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${work.unreadCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DisplayModeSortDialog(
    displayMode: LibraryDisplayMode,
    columns: Int,
    sortOrder: LibrarySortOrder,
    onDisplayModeChange: (LibraryDisplayMode) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onSortOrderChange: (LibrarySortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.label_display_settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(appString(R.string.label_display_mode), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = displayMode == LibraryDisplayMode.COMFORTABLE_GRID,
                        onClick = { onDisplayModeChange(LibraryDisplayMode.COMFORTABLE_GRID) },
                        label = { Text(appString(R.string.display_comfortable)) },
                    )
                    FilterChip(
                        selected = displayMode == LibraryDisplayMode.COMPACT_GRID,
                        onClick = { onDisplayModeChange(LibraryDisplayMode.COMPACT_GRID) },
                        label = { Text(appString(R.string.display_compact)) },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = displayMode == LibraryDisplayMode.COVER_ONLY_GRID,
                        onClick = { onDisplayModeChange(LibraryDisplayMode.COVER_ONLY_GRID) },
                        label = { Text(appString(R.string.display_cover_only)) },
                    )
                    FilterChip(
                        selected = displayMode == LibraryDisplayMode.LIST,
                        onClick = { onDisplayModeChange(LibraryDisplayMode.LIST) },
                        label = { Text(appString(R.string.display_list)) },
                    )
                }
                if (displayMode != LibraryDisplayMode.LIST) {
                    Text(appString(R.string.label_grid_columns, columns))
                    Slider(
                        value = columns.toFloat(),
                        onValueChange = { raw ->
                            val next = raw.roundToInt().coerceIn(2, 5)
                            if (next != columns) onColumnsChange(next)
                        },
                        valueRange = 2f..5f,
                        steps = 2,
                    )
                }
                Text(appString(R.string.label_sort_by), style = MaterialTheme.typography.labelLarge)
                LibrarySortOrder.entries.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { order ->
                            FilterChip(
                                selected = sortOrder == order,
                                onClick = { onSortOrderChange(order) },
                                label = {
                                    Text(
                                        appString(
                                            when (order) {
                                                LibrarySortOrder.LAST_READ -> R.string.sort_last_read
                                                LibrarySortOrder.TITLE_ASC -> R.string.sort_title
                                                LibrarySortOrder.UNREAD_DESC -> R.string.sort_unread
                                                LibrarySortOrder.DATE_ADDED -> R.string.sort_date_added
                                                LibrarySortOrder.TOTAL_CHAPTERS -> R.string.sort_chapters
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_close)) }
        },
    )
}
