package com.krillion.cleaner.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.krillion.cleaner.R
import com.krillion.cleaner.data.CleanerFileOpener
import com.krillion.cleaner.data.CleanerScanner
import com.krillion.cleaner.data.MediaSwipeRepository
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.MediaSwipeFilterMode
import com.krillion.cleaner.model.MediaSwipeProgressEngine
import com.krillion.cleaner.model.MediaSwipeProgressState
import com.krillion.cleaner.model.SwipeMediaItem
import com.krillion.cleaner.model.SwipeMonthGroup
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SwipeActionKind {
    KEEP,
    DELETE,
    SKIP,
}

private data class SwipeDecision(
    val item: SwipeMediaItem,
    val action: SwipeActionKind,
    val wasPreviouslyReviewed: Boolean,
)

@Composable
fun MediaSwipeScreen(
    refreshNonce: Int,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()

    fun checkMediaPermission(): Boolean {
        if (CleanerScanner.hasAllFilesAccess()) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    var hasMediaPerm by remember { mutableStateOf(checkMediaPermission()) }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasMediaPerm = checkMediaPermission()
    }

    val initialProgress = remember { MediaSwipeRepository.loadProgress(context) }
    var allMedia by remember { mutableStateOf<List<SwipeMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var reviewedUris by remember { mutableStateOf(initialProgress.reviewedUris) }
    var pendingTrashUris by remember { mutableStateOf(initialProgress.pendingTrashUris) }
    var skippedUris by remember { mutableStateOf(initialProgress.skippedUris) }
    var filterMode by remember { mutableStateOf(initialProgress.filterMode) }
    var openedMonth by remember {
        mutableStateOf(
            initialProgress.openedMonthKey?.let { key -> runCatching { YearMonth.parse(key) }.getOrNull() },
        )
    }
    var onlyRemaining by remember { mutableStateOf(initialProgress.onlyRemaining) }
    var showTrashConfirm by remember { mutableStateOf(false) }

    fun persistProgress(
        nextReviewed: Set<String> = reviewedUris,
        nextPendingTrash: Set<String> = pendingTrashUris,
        nextSkipped: Set<String> = skippedUris,
        nextFilterMode: MediaSwipeFilterMode = filterMode,
        nextOpenedMonth: YearMonth? = openedMonth,
        nextOnlyRemaining: Boolean = onlyRemaining,
    ) {
        val snapshot = MediaSwipeProgressState(
            reviewedUris = nextReviewed,
            pendingTrashUris = nextPendingTrash,
            skippedUris = nextSkipped,
            filterMode = nextFilterMode,
            openedMonthKey = nextOpenedMonth?.toString(),
            onlyRemaining = nextOnlyRemaining,
        )
        scope.launch(Dispatchers.IO) {
            MediaSwipeRepository.saveProgress(context, snapshot)
        }
    }

    fun reloadMedia() {
        if (!hasMediaPerm) return
        scope.launch {
            isLoading = true
            val loaded = MediaSwipeRepository.queryAllMedia(context)
            allMedia = loaded
            if (loaded.isNotEmpty()) {
                val alive = loaded.mapTo(HashSet()) { it.uriString }
                val nextReviewed = reviewedUris.intersect(alive)
                val nextPending = pendingTrashUris.intersect(alive)
                val nextSkipped = skippedUris.intersect(alive)
                if (nextReviewed != reviewedUris || nextPending != pendingTrashUris || nextSkipped != skippedUris) {
                    reviewedUris = nextReviewed
                    pendingTrashUris = nextPending
                    skippedUris = nextSkipped
                    persistProgress(
                        nextReviewed = nextReviewed,
                        nextPendingTrash = nextPending,
                        nextSkipped = nextSkipped,
                    )
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(hasMediaPerm, refreshNonce) {
        reloadMedia()
    }

    val monthGroups = remember(allMedia, reviewedUris, pendingTrashUris) {
        MediaSwipeProgressEngine.groupByMonth(allMedia, reviewedUris, pendingTrashUris)
    }
    val overview = remember(allMedia, reviewedUris, pendingTrashUris) {
        MediaSwipeProgressEngine.computeOverview(allMedia, reviewedUris, pendingTrashUris)
    }
    val visibleGroups = remember(monthGroups, filterMode) {
        when (filterMode) {
            MediaSwipeFilterMode.ALL -> monthGroups
            MediaSwipeFilterMode.PENDING -> monthGroups.filter { !it.isCompleted }
            MediaSwipeFilterMode.COMPLETED -> monthGroups.filter { it.isCompleted }
        }
    }

    fun executeEmptyTrash() {
        val toDelete = allMedia.filter { it.uriString in pendingTrashUris }
        if (toDelete.isEmpty()) {
            showTrashConfirm = false
            return
        }
        scope.launch {
            val (count, freed) = MediaSwipeRepository.deleteMediaItems(context, toDelete)
            val deletedSet = toDelete.mapTo(HashSet()) { it.uriString }
            val nextReviewed = reviewedUris - deletedSet
            val nextSkipped = skippedUris - deletedSet
            val nextPending = emptySet<String>()
            reviewedUris = nextReviewed
            skippedUris = nextSkipped
            pendingTrashUris = nextPending
            persistProgress(
                nextReviewed = nextReviewed,
                nextPendingTrash = nextPending,
                nextSkipped = nextSkipped,
            )
            showTrashConfirm = false
            onShowMessage(
                appResources.getString(R.string.msg_cleaned_fmt, CleanerRulesEngine.formatBytes(freed), count),
            )
            reloadMedia()
        }
    }

    val activeMonthYm = openedMonth
    val activeMonthGroup = activeMonthYm?.let { ym -> monthGroups.firstOrNull { it.yearMonth == ym } }
    if (activeMonthYm != null && isLoading && allMedia.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KrillionLoadingSpinner(size = 40.dp)
                Text(appString(R.string.media_loading), style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else if (activeMonthYm != null && activeMonthGroup != null) {
        val group = activeMonthGroup
        MonthSwipeSessionScreen(
            group = group,
            reviewedUris = reviewedUris,
            pendingTrashUris = pendingTrashUris,
            skippedUris = skippedUris,
            onlyRemaining = onlyRemaining,
            onOnlyRemainingChange = { nextOnly ->
                onlyRemaining = nextOnly
                persistProgress(nextOnlyRemaining = nextOnly)
            },
            onBack = {
                openedMonth = null
                persistProgress(nextOpenedMonth = null)
            },
            onMarkKeep = { item ->
                val nextReviewed = reviewedUris + item.uriString
                val nextPending = pendingTrashUris - item.uriString
                val nextSkipped = skippedUris - item.uriString
                reviewedUris = nextReviewed
                pendingTrashUris = nextPending
                skippedUris = nextSkipped
                persistProgress(
                    nextReviewed = nextReviewed,
                    nextPendingTrash = nextPending,
                    nextSkipped = nextSkipped,
                )
            },
            onMarkDelete = { item ->
                val nextPending = pendingTrashUris + item.uriString
                val nextReviewed = reviewedUris - item.uriString
                val nextSkipped = skippedUris - item.uriString
                pendingTrashUris = nextPending
                reviewedUris = nextReviewed
                skippedUris = nextSkipped
                persistProgress(
                    nextReviewed = nextReviewed,
                    nextPendingTrash = nextPending,
                    nextSkipped = nextSkipped,
                )
            },
            onMarkSkip = { item ->
                val nextSkipped = skippedUris + item.uriString
                skippedUris = nextSkipped
                persistProgress(nextSkipped = nextSkipped)
            },
            onUnmarkSkip = { item ->
                val nextSkipped = skippedUris - item.uriString
                skippedUris = nextSkipped
                persistProgress(nextSkipped = nextSkipped)
            },
            onClearSkippedInMonth = { monthUris ->
                val nextSkipped = skippedUris - monthUris
                skippedUris = nextSkipped
                persistProgress(nextSkipped = nextSkipped)
            },
            onUndo = { decision ->
                if (decision.action != SwipeActionKind.SKIP) {
                    val nextReviewed = if (decision.wasPreviouslyReviewed) {
                        reviewedUris + decision.item.uriString
                    } else {
                        reviewedUris - decision.item.uriString
                    }
                    val nextPending = pendingTrashUris - decision.item.uriString
                    reviewedUris = nextReviewed
                    pendingTrashUris = nextPending
                    persistProgress(
                        nextReviewed = nextReviewed,
                        nextPendingTrash = nextPending,
                    )
                }
            },
            onOpenTrashConfirm = { showTrashConfirm = true },
            onShowMessage = onShowMessage,
            modifier = modifier,
        )
    } else {
        LaunchedEffect(activeMonthYm, isLoading, allMedia.size) {
            if (activeMonthYm != null && !isLoading && activeMonthGroup == null) {
                openedMonth = null
                persistProgress(nextOpenedMonth = null)
            }
        }
        Column(modifier = modifier.fillMaxSize()) {
            if (!hasMediaPerm) {
                KrillionPermissionCard(
                    title = appString(R.string.media_perm_title),
                    subtitle = appString(R.string.media_perm_sub),
                    buttonLabel = appString(R.string.media_btn_grant_perm),
                    onRequestPermission = {
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        permLauncher.launch(perms)
                    },
                )
            }

            if (isLoading && allMedia.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KrillionLoadingSpinner(size = 40.dp)
                        Text(appString(R.string.media_loading), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (monthGroups.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Image,
                        title = appString(R.string.media_empty_title),
                        subtitle = appString(R.string.media_empty_sub),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "overview_card") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = appString(R.string.media_progress_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "${(overview.progressFraction * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { overview.progressFraction },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                                Text(
                                    text = appResources.getString(
                                        R.string.media_progress_summary_fmt,
                                        overview.reviewedItems + overview.queuedTrashItems,
                                        overview.totalItems,
                                        overview.remainingItems,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (overview.queuedTrashItems > 0) {
                                    Button(
                                        onClick = { showTrashConfirm = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            appResources.getString(
                                                R.string.media_empty_trash_btn,
                                                overview.queuedTrashItems,
                                                CleanerRulesEngine.formatBytes(overview.queuedTrashBytes),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "filter_chips") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = filterMode == MediaSwipeFilterMode.ALL,
                                onClick = {
                                    filterMode = MediaSwipeFilterMode.ALL
                                    persistProgress(nextFilterMode = MediaSwipeFilterMode.ALL)
                                },
                                label = { Text(appString(R.string.media_filter_all)) },
                            )
                            FilterChip(
                                selected = filterMode == MediaSwipeFilterMode.PENDING,
                                onClick = {
                                    filterMode = MediaSwipeFilterMode.PENDING
                                    persistProgress(nextFilterMode = MediaSwipeFilterMode.PENDING)
                                },
                                label = { Text(appString(R.string.media_filter_pending)) },
                            )
                            FilterChip(
                                selected = filterMode == MediaSwipeFilterMode.COMPLETED,
                                onClick = {
                                    filterMode = MediaSwipeFilterMode.COMPLETED
                                    persistProgress(nextFilterMode = MediaSwipeFilterMode.COMPLETED)
                                },
                                label = { Text(appString(R.string.media_filter_completed)) },
                            )
                        }
                    }

                    items(items = visibleGroups, key = { it.yearMonth.toString() }) { group ->
                        MonthGroupCard(
                            group = group,
                            onOpen = {
                                openedMonth = group.yearMonth
                                persistProgress(nextOpenedMonth = group.yearMonth)
                            },
                            onResetMonth = {
                                val uris = group.items.mapTo(HashSet()) { it.uriString }
                                val nextReviewed = reviewedUris - uris
                                val nextPending = pendingTrashUris - uris
                                val nextSkipped = skippedUris - uris
                                reviewedUris = nextReviewed
                                pendingTrashUris = nextPending
                                skippedUris = nextSkipped
                                persistProgress(
                                    nextReviewed = nextReviewed,
                                    nextPendingTrash = nextPending,
                                    nextSkipped = nextSkipped,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (showTrashConfirm && pendingTrashUris.isNotEmpty()) {
        val trashItems = allMedia.filter { it.uriString in pendingTrashUris }
        val totalBytes = trashItems.sumOf { it.sizeBytes }
        KrillionConfirmDialog(
            title = appString(R.string.confirm_clean_title),
            message = appResources.getString(
                R.string.confirm_clean_msg,
                trashItems.size,
                CleanerRulesEngine.formatBytes(totalBytes),
            ),
            confirmLabel = appString(R.string.swiper_delete),
            onConfirm = ::executeEmptyTrash,
            onDismiss = { showTrashConfirm = false },
        )
    }
}

@Composable
private fun MonthGroupCard(
    group: SwipeMonthGroup,
    onOpen: () -> Unit,
    onResetMonth: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val monthTitle = group.yearMonth.format(monthFmt).replaceFirstChar { it.titlecase(Locale.getDefault()) }
    val cover = group.items.firstOrNull()
    var thumb by remember(cover?.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cover?.uriString) {
        if (cover != null) {
            thumb = if (cover.isVideo) {
                MediaSwipeRepository.loadVideoThumbnail(context, cover.uriString)
            } else {
                MediaSwipeRepository.loadPhotoPreview(context, cover.uriString, maxDim = 240)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (group.isCompleted) Color(0xFF10B981).copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = monthTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = if (cover?.isVideo == true) Icons.Outlined.Videocam else Icons.Outlined.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (group.isCompleted) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = "${group.photoCount} foto(s) • ${group.videoCount} vídeo(s) • ${CleanerRulesEngine.formatBytes(group.totalSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { group.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
                Text(
                    text = appResources.getString(
                        R.string.media_month_progress_fmt,
                        group.verifiedOrQueuedCount,
                        group.totalCount,
                        group.remainingCount,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (group.isCompleted) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                )
            }

            if (group.verifiedOrQueuedCount > 0) {
                IconButton(onClick = onResetMonth) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = appString(R.string.media_reset_month),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthSwipeSessionScreen(
    group: SwipeMonthGroup,
    reviewedUris: Set<String>,
    pendingTrashUris: Set<String>,
    skippedUris: Set<String>,
    onlyRemaining: Boolean,
    onOnlyRemainingChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onMarkKeep: (SwipeMediaItem) -> Unit,
    onMarkDelete: (SwipeMediaItem) -> Unit,
    onMarkSkip: (SwipeMediaItem) -> Unit,
    onUnmarkSkip: (SwipeMediaItem) -> Unit,
    onClearSkippedInMonth: (Set<String>) -> Unit,
    onUndo: (SwipeDecision) -> Unit,
    onOpenTrashConfirm: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val dockBottom = LocalKrillionDockBottomPadding.current

    var allModeCursor by remember(group.yearMonth, onlyRemaining) { mutableStateOf(0) }
    val history = remember(group.yearMonth) { mutableStateListOf<SwipeDecision>() }
    val monthUris = remember(group.items) { group.items.mapTo(HashSet()) { it.uriString } }
    val monthSkippedUris = remember(monthUris, skippedUris) { skippedUris.intersect(monthUris) }

    val remainingItems = remember(group.items, reviewedUris, pendingTrashUris, monthSkippedUris) {
        group.items.filter {
            it.uriString !in pendingTrashUris &&
                it.uriString !in reviewedUris &&
                it.uriString !in monthSkippedUris
        }
    }
    val allModeItems = remember(group.items, pendingTrashUris) {
        group.items.filter { it.uriString !in pendingTrashUris }
    }
    val current = if (onlyRemaining) {
        remainingItems.firstOrNull()
    } else {
        allModeItems.getOrNull(allModeCursor)
    }
    val canGoBack = history.isNotEmpty() || (!onlyRemaining && allModeCursor > 0)

    val offsetX = remember { Animatable(0f) }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm", Locale.getDefault()) }
    val monthTitle = group.yearMonth.format(monthFmt).replaceFirstChar { it.titlecase(Locale.getDefault()) }

    BackHandler { onBack() }

    LaunchedEffect(current?.uriString) {
        offsetX.snapTo(0f)
    }

    fun triggerDecision(item: SwipeMediaItem, delete: Boolean) {
        scope.launch {
            val targetX = if (delete) -1100f else 1100f
            offsetX.animateTo(targetX, animationSpec = tween(durationMillis = 180))
            val wasReviewed = item.uriString in reviewedUris
            history.add(SwipeDecision(item, if (delete) SwipeActionKind.DELETE else SwipeActionKind.KEEP, wasReviewed))
            if (delete) onMarkDelete(item) else onMarkKeep(item)
            if (!onlyRemaining && !delete) {
                allModeCursor = (allModeCursor + 1).coerceAtMost(allModeItems.size)
            }
            offsetX.snapTo(0f)
        }
    }

    fun triggerSkip(item: SwipeMediaItem) {
        val wasReviewed = item.uriString in reviewedUris
        history.add(SwipeDecision(item, SwipeActionKind.SKIP, wasReviewed))
        if (onlyRemaining) {
            if (item.uriString !in monthSkippedUris) {
                onMarkSkip(item)
            }
        } else {
            allModeCursor = (allModeCursor + 1).coerceAtMost(allModeItems.size)
        }
    }

    fun goPrevious() {
        if (history.isNotEmpty()) {
            val last = history.removeAt(history.lastIndex)
            if (last.action == SwipeActionKind.SKIP) {
                onUnmarkSkip(last.item)
            } else {
                onUndo(last)
            }
            if (!onlyRemaining) {
                allModeCursor = (allModeCursor - 1).coerceAtLeast(0)
            }
        } else if (!onlyRemaining && allModeCursor > 0) {
            allModeCursor--
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val cardHeight = (maxHeight - dockBottom - 236.dp).coerceIn(280.dp, 500.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = dockBottom + 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header with back, previous/undo, progress and trash button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(monthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    appResources.getString(
                        R.string.media_month_progress_fmt,
                        group.verifiedOrQueuedCount,
                        group.totalCount,
                        group.remainingCount,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                enabled = canGoBack,
                onClick = ::goPrevious,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = appString(R.string.media_previous),
                    tint = if (canGoBack) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
            if (pendingTrashUris.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.clickable(onClick = onOpenTrashConfirm),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            "${pendingTrashUris.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { group.progressFraction },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = onlyRemaining,
                onClick = { onOnlyRemainingChange(true) },
                label = { Text(appString(R.string.media_only_remaining)) },
            )
            FilterChip(
                selected = !onlyRemaining,
                onClick = { onOnlyRemainingChange(false) },
                label = { Text(appString(R.string.media_all_in_month)) },
            )
        }

        if (current == null) {
            Box(
                modifier = Modifier
                    .height(cardHeight)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(56.dp),
                    )
                    Text(appString(R.string.media_month_done_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (onlyRemaining && monthSkippedUris.isNotEmpty()) {
                            appResources.getString(R.string.media_skipped_pending_sub, monthSkippedUris.size)
                        } else {
                            appString(R.string.media_month_done_sub)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onlyRemaining && monthSkippedUris.isNotEmpty()) {
                        Button(onClick = { onClearSkippedInMonth(monthUris) }) {
                            Icon(Icons.Outlined.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appResources.getString(R.string.media_review_skipped_fmt, monthSkippedUris.size))
                        }
                    }
                    if (canGoBack) {
                        OutlinedButton(onClick = ::goPrevious) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(R.string.media_back_to_previous))
                        }
                    }
                    if (pendingTrashUris.isNotEmpty()) {
                        Button(
                            onClick = onOpenTrashConfirm,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) {
                            Text(appString(R.string.swiper_delete) + " (${pendingTrashUris.size})")
                        }
                    }
                    OutlinedButton(onClick = onBack) {
                        Text(appString(DesignR.string.krillion_cd_back))
                    }
                }
            }
        } else {
            // Draggable media card (one-by-one photo/video viewer)
            val swipeThreshold = 190f
            Box(
                modifier = Modifier
                    .height(cardHeight)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                        .graphicsLayer {
                            rotationZ = (offsetX.value / 42f).coerceIn(-14f, 14f)
                        }
                        .pointerInput(current.uriString) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    when {
                                        offsetX.value <= -swipeThreshold -> triggerDecision(current, delete = true)
                                        offsetX.value >= swipeThreshold -> triggerDecision(current, delete = false)
                                        else -> scope.launch { offsetX.animateTo(0f, tween(160)) }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { offsetX.animateTo(0f, tween(160)) }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                                },
                            )
                        },
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Color.Black),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (current.isVideo) {
                                InlineVideoSwipePreview(
                                    uriString = current.uriString,
                                    durationMs = current.durationMs,
                                )
                            } else {
                                var bitmap by remember(current.uriString) { mutableStateOf<Bitmap?>(null) }
                                LaunchedEffect(current.uriString) {
                                    bitmap = MediaSwipeRepository.loadPhotoPreview(context, current.uriString, maxDim = 1080)
                                }
                                val bmp = bitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = current.displayName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    KrillionLoadingSpinner(size = 36.dp)
                                }
                            }

                            // Swipe left / right visual feedback overlays
                            val alpha = (abs(offsetX.value) / 220f).coerceIn(0f, 1f)
                            if (offsetX.value > 25f) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(16.dp)
                                        .alpha(alpha),
                                ) {
                                    Text(
                                        text = appString(R.string.swiper_keep).uppercase(Locale.getDefault()),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            } else if (offsetX.value < -25f) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFEF4444).copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(16.dp)
                                        .alpha(alpha),
                                ) {
                                    Text(
                                        text = appString(R.string.swiper_delete).uppercase(Locale.getDefault()),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }

                        // Metadata footer with external viewer open button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = current.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val dateStr = remember(current.dateTakenMs) {
                                    Instant.ofEpochMilli(current.dateTakenMs)
                                        .atZone(ZoneId.systemDefault())
                                        .format(dateFmt)
                                }
                                val resPart = if (current.width > 0 && current.height > 0) " • ${current.width}x${current.height}" else ""
                                val durPart = if (current.isVideo && current.durationMs > 0L) {
                                    " • ${KrillionFormatters.formatDurationMs(current.durationMs, includeHours = false)}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "$dateStr • ${CleanerRulesEngine.formatBytes(current.sizeBytes)}$resPart$durPart",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val opened = (current.filePath.isNotBlank() &&
                                        CleanerFileOpener.openFileWithViewer(context, current.filePath, current.displayName)) ||
                                        CleanerFileOpener.openContentUriWithViewer(context, current.uriString, current.displayName)
                                    if (!opened) {
                                        onShowMessage(appResources.getString(R.string.msg_no_viewer))
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = appString(R.string.btn_open_file),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Swipe Action Buttons: Delete | Previous | Skip | Keep
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFEF4444).copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                    modifier = Modifier
                        .size(56.dp)
                        .clickable { triggerDecision(current, delete = true) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = appString(R.string.swiper_delete),
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(enabled = canGoBack, onClick = ::goPrevious),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = appString(R.string.media_previous),
                            tint = if (canGoBack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .height(46.dp)
                        .clickable { triggerSkip(current) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.SkipNext,
                            contentDescription = appString(R.string.media_skip),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = appString(R.string.media_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                    modifier = Modifier
                        .size(56.dp)
                        .clickable { triggerDecision(current, delete = false) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = appString(R.string.swiper_keep),
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun InlineVideoSwipePreview(
    uriString: String,
    durationMs: Long,
) {
    val context = LocalContext.current
    var playing by remember(uriString) { mutableStateOf(false) }
    var muted by remember(uriString) { mutableStateOf(false) }
    var thumb by remember(uriString) { mutableStateOf<Bitmap?>(null) }
    var videoRef by remember(uriString) { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(uriString) {
        thumb = MediaSwipeRepository.loadVideoThumbnail(context, uriString)
    }

    DisposableEffect(uriString) {
        onDispose {
            runCatching { videoRef?.stopPlayback() }
            videoRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable {
                val vv = videoRef
                if (!playing) {
                    playing = true
                } else if (vv != null) {
                    runCatching {
                        if (vv.isPlaying) {
                            vv.pause()
                            playing = false
                        } else {
                            vv.start()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (playing) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(uriString))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            val vol = if (muted) 0f else 1f
                            mp.setVolume(vol, vol)
                            start()
                        }
                        videoRef = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            IconButton(
                onClick = { muted = !muted },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
            ) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                )
            }
        } else {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            if (durationMs > 0L) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = KrillionFormatters.formatDurationMs(durationMs, includeHours = false),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
