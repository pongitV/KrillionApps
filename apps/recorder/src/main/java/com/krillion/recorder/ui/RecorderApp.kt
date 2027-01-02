package com.krillion.recorder.ui

import com.krillion.core.designsystem.components.rememberKrillionUndo
import com.krillion.core.designsystem.components.KrillionPlaybackSlider
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.recorder.BuildConfig
import com.krillion.recorder.R
import com.krillion.recorder.data.RecorderRepository
import com.krillion.recorder.model.AudioTranscoder
import com.krillion.recorder.model.CapturePhase
import com.krillion.recorder.model.LiveRecordingState
import com.krillion.recorder.model.RecorderDatabase
import com.krillion.recorder.model.RecorderJsonCodec
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.service.RecorderService
import com.krillion.recorder.widget.RecorderWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RecorderTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    RECORD(R.string.tab_record, Icons.Rounded.Mic, Icons.Outlined.Mic),
    RECORDINGS(R.string.tab_recordings, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    TRASH(R.string.tab_trash, Icons.Rounded.Delete, Icons.Outlined.DeleteOutline),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecorderApp(
    appState: KrillionAppState,
    repository: RecorderRepository,
    database: RecorderDatabase,
    liveState: LiveRecordingState,
    selectedTab: RecorderTab,
    onSelectTab: (RecorderTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val offerUndo = rememberKrillionUndo(snackbarHostState)
    val supportedFormats = remember { RecordingFormat.availableFormats(Build.VERSION.SDK_INT) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasMicPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(liveState.lastError) {
        liveState.lastError?.let { showMessage(it) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var renamingEntry by remember { mutableStateOf<RecordingEntry?>(null) }
    var transcript by remember { mutableStateOf<RecordingEntry?>(null) }
    if (android.os.Build.VERSION.SDK_INT >= 33) transcript?.let {
        TranscriptDialog(repository.fileFor(it), it) { transcript = null }
    }
    var trimmingEntry by remember { mutableStateOf<RecordingEntry?>(null) }
    var deletingForeverEntry by remember { mutableStateOf<RecordingEntry?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var exportChooserEntry by remember { mutableStateOf<RecordingEntry?>(null) }
    var pendingExportEntry by remember { mutableStateOf<RecordingEntry?>(null) }
    var pendingExportFormat by remember { mutableStateOf<RecordingFormat?>(null) }

    val exportAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/*"),
    ) { uri ->
        val entry = pendingExportEntry
        val targetFmt = pendingExportFormat ?: entry?.format
        pendingExportEntry = null
        pendingExportFormat = null
        if (uri == null || entry == null || targetFmt == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val src = repository.fileFor(entry)
                    val fileToCopy = if (entry.format == RecordingFormat.WAV && targetFmt == RecordingFormat.M4A) {
                        val tmp = File(context.cacheDir, "export_${System.currentTimeMillis()}.m4a")
                        if (AudioTranscoder.wavToM4a(src, tmp)) tmp else error("Transcode failed")
                    } else {
                        src
                    }
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            fileToCopy.inputStream().use { input -> input.copyTo(out) }
                        } ?: error("Cannot open output")
                    } finally {
                        if (fileToCopy !== src) runCatching { fileToCopy.delete() }
                    }
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.msg_exported else R.string.msg_export_error))
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportMetadataJson() },
        onImportJson = { repository.importMetadataJson(it) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
    )

    // Estado do reprodutor local
    var playingEntryId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackPositionMs by remember { mutableLongStateOf(0L) }
    var playbackDurationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember(database.settings.playbackSpeed) {
        mutableFloatStateOf(database.settings.playbackSpeed)
    }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun releasePlayer() {
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        playingEntryId = null
        isPlaying = false
        playbackPositionMs = 0L
        playbackDurationMs = 0L
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayer() }
    }

    LaunchedEffect(isPlaying, playingEntryId) {
        while (isPlaying && mediaPlayer != null) {
            playbackPositionMs = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
            delay(150L)
        }
    }

    fun applySpeed(speed: Float) {
        playbackSpeed = speed
        repository.updateSettings { it.copy(playbackSpeed = speed) }
        runCatching {
            mediaPlayer?.let { mp ->
                mp.playbackParams = PlaybackParams().setSpeed(speed)
            }
        }
    }

    fun togglePlay(entry: RecordingEntry) {
        if (playingEntryId == entry.id && mediaPlayer != null) {
            runCatching {
                if (isPlaying) mediaPlayer?.pause() else mediaPlayer?.start()
                isPlaying = !isPlaying
            }.onFailure { releasePlayer(); showMessage(appResources.getString(R.string.playback_error)) }
            return
        }
        releasePlayer()
        val file = repository.fileFor(entry)
        val mp = MediaPlayer()
        mediaPlayer = mp
        mp.setOnErrorListener { player, _, _ ->
            if (player === mediaPlayer) {
                releasePlayer()
                showMessage(appResources.getString(R.string.playback_error))
            }
            true
        }
        mp.setOnCompletionListener { player ->
            if (player === mediaPlayer) {
                isPlaying = false
                playbackPositionMs = player.duration.toLong()
            }
        }
        mp.setOnPreparedListener { player ->
            if (player !== mediaPlayer) return@setOnPreparedListener
            playingEntryId = entry.id
            playbackDurationMs = player.duration.toLong().coerceAtLeast(1L)
            runCatching {
                player.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
                player.start()
                isPlaying = true
            }.onFailure { releasePlayer(); showMessage(appResources.getString(R.string.playback_error)) }
        }
        runCatching {
            mp.setDataSource(file.absolutePath)
            mp.prepareAsync()
        }.onFailure { releasePlayer(); showMessage(appResources.getString(R.string.playback_error)) }
    }

    fun shareEntry(entry: RecordingEntry) {
        val file = repository.fileFor(entry)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = entry.format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, entry.title)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, entry.title))
    }

    androidx.activity.compose.BackHandler(enabled = showSettingsScreen) {
        onShowSettingsScreen(false)
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val activeEntries = remember(database.entries) { database.entries.filter { it.trashedAtMillis == null } }
    val trashedEntries = remember(database.entries) { database.entries.filter { it.trashedAtMillis != null } }

    val navItems = listOf(
        KrillionNavItem(appString(R.string.tab_record), Icons.Outlined.Mic, Icons.Rounded.Mic),
        KrillionNavItem(
            appString(R.string.tab_recordings),
            Icons.Outlined.GraphicEq,
            Icons.Rounded.GraphicEq,
            badgeCount = activeEntries.size,
        ),
        KrillionNavItem(
            appString(R.string.tab_trash),
            Icons.Outlined.DeleteOutline,
            Icons.Rounded.Delete,
            badgeCount = trashedEntries.size,
        ),
    )

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = {
            onShowSettingsScreen(false)
            onSelectTab(RecorderTab.entries[it])
        },
        showNavigation = !showSettingsScreen,
    ) { isExpanded ->
        val dockReserve = if (!showSettingsScreen && !isExpanded) 86.dp else 0.dp
        CompositionLocalProvider(LocalKrillionDockBottomPadding provides dockReserve) {
            Scaffold(
                topBar = {
                    KrillionTopAppBar(
                        title = appString(R.string.app_name),
                        showSettingsScreen = showSettingsScreen,
                        themeTransitionState = appState.themeTransitionState,
                        onOpenSettings = { onShowSettingsScreen(true) },
                        onBackFromSettings = { onShowSettingsScreen(false) },
                    )
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = dockReserve),
                    )
                },
                bottomBar = {
                    if (!showSettingsScreen && !isExpanded) {
                        KrillionGlideNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab.ordinal,
                            onSelect = { onSelectTab(RecorderTab.entries[it]) },
                        )
                    }
                },
            ) { innerPadding ->
                val contentModifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding.withoutBottom())

                if (showSettingsScreen) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.privacy_summary),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        extraSections = {
                            if (remember { android.media.audiofx.NoiseSuppressor.isAvailable() }) {
                                val prefs = context.getSharedPreferences("audio", 0)
                                var on by remember { mutableStateOf(prefs.getBoolean("suppress", false)) }
                                FilterChip(on, {
                                    on = !on
                                    prefs.edit().putBoolean("suppress", on).apply()
                                }, label = { Text(appString(R.string.noise)) })
                            }
                            KrillionSettingsGroup(title = appString(R.string.label_settings_audio)) {
                                Text(
                                    text = appString(R.string.label_format),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    supportedFormats.forEach { fmt ->
                                        FilterChip(
                                            selected = database.settings.format == fmt,
                                            onClick = { repository.updateSettings { it.copy(format = fmt) } },
                                            label = { Text(fmt.label) },
                                        )
                                    }
                                }
                                Text(
                                    text = appString(formatDescRes(database.settings.format)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = appString(R.string.label_sample_rate),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RecorderJsonCodec.SUPPORTED_SAMPLE_RATES.sorted().forEach { rate ->
                                        FilterChip(
                                            selected = database.settings.sampleRateHz == rate,
                                            onClick = { repository.updateSettings { it.copy(sampleRateHz = rate) } },
                                            label = { Text("${rate / 1000} kHz") },
                                        )
                                    }
                                }
                                Text(
                                    text = "${appString(R.string.label_gain)}: ${String.format(Locale.US, "%.1fx", database.settings.gainMultiplier)}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Slider(
                                    value = database.settings.gainMultiplier,
                                    onValueChange = { v -> repository.updateSettings { it.copy(gainMultiplier = v) } },
                                    valueRange = 0.5f..3.0f,
                                )
                            }
                            KrillionBackupSection(
                                onExportClick = { backupLaunchers.launchExport("krillion-recorder-backup.json") },
                                onImportClick = { backupLaunchers.launchImport() },
                            )
                        },
                    )
                } else {
                    when (selectedTab) {
                        RecorderTab.RECORD -> RecordTabContent(
                            modifier = contentModifier,
                            hasMicPermission = hasMicPermission,
                            database = database,
                            supportedFormats = supportedFormats,
                            liveState = liveState,
                            onRequestPermission = {
                                val perms = buildList {
                                    add(Manifest.permission.RECORD_AUDIO)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }.toTypedArray()
                                permLauncher.launch(perms)
                            },
                            onStart = {
                                releasePlayer()
                                RecorderService.sendAction(context, RecorderService.ACTION_START)
                            },
                            onPause = { RecorderService.sendAction(context, RecorderService.ACTION_PAUSE) },
                            onResume = { RecorderService.sendAction(context, RecorderService.ACTION_RESUME) },
                            onBookmark = {
                                RecorderService.sendAction(context, RecorderService.ACTION_BOOKMARK)
                                showMessage(appResources.getString(R.string.msg_bookmark_added))
                            },
                            onStop = {
                                if (liveState.phase == CapturePhase.RECORDING) {
                                    RecorderService.sendAction(context, RecorderService.ACTION_PAUSE)
                                }
                                showSaveDialog = true
                            },
                            onDiscard = {
                                confirmDiscard = true
                            },
                            onFormatChange = { fmt -> repository.updateSettings { it.copy(format = fmt) } },
                        )

                        RecorderTab.RECORDINGS -> RecordingsTabContent(
                            modifier = contentModifier,
                            entries = activeEntries,
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            playingEntryId = playingEntryId,
                            isPlaying = isPlaying,
                            playbackPositionMs = playbackPositionMs,
                            playbackDurationMs = playbackDurationMs,
                            playbackSpeed = playbackSpeed,
                            onTogglePlay = ::togglePlay,
                            onSeek = { ms ->
                                playbackPositionMs = ms
                                runCatching { mediaPlayer?.seekTo(ms.toInt()) }
                            },
                            onSpeedChange = ::applySpeed,
                            onRename = { renamingEntry = it },
                            onTrim = { trimmingEntry = it },
                            onTranscribe = { releasePlayer(); transcript = it },
                            onShare = ::shareEntry,
                            onExport = { entry ->
                                if (entry.format == RecordingFormat.WAV) {
                                    exportChooserEntry = entry
                                } else {
                                    pendingExportEntry = entry
                                    pendingExportFormat = entry.format
                                    exportAudioLauncher.launch("${entry.title}.${entry.format.extension}")
                                }
                            },
                            onDelete = { entry ->
                                if (playingEntryId == entry.id) releasePlayer()
                                repository.moveToTrash(entry.id)
                                RecorderWidgetProvider.requestUpdate(context)
                                offerUndo {
                                    repository.restoreFromTrash(entry.id)
                                    RecorderWidgetProvider.requestUpdate(context)
                                }
                            },
                        )

                        RecorderTab.TRASH -> TrashTabContent(
                            modifier = contentModifier,
                            entries = trashedEntries,
                            onRestore = { entry ->
                                repository.restoreFromTrash(entry.id)
                                RecorderWidgetProvider.requestUpdate(context)
                                showMessage(appResources.getString(R.string.msg_restored))
                            },
                            onDeleteForever = { deletingForeverEntry = it },
                            onEmptyTrash = { confirmEmptyTrash = true },
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        val defaultStamp = remember(showSaveDialog) {
            SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date())
        }
        val defaultTitle = appString(R.string.label_default_recording_name, defaultStamp)
        var titleInput by remember(showSaveDialog) { mutableStateOf(defaultTitle) }
        var chosenFormat by remember(showSaveDialog, liveState.activeFormat) {
            mutableStateOf(liveState.activeFormat)
        }
        val canChooseM4a = liveState.activeFormat == RecordingFormat.WAV

        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(appString(R.string.save_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(appString(R.string.label_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = appString(R.string.save_dialog_format_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (canChooseM4a) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(RecordingFormat.WAV, RecordingFormat.M4A).forEach { fmt ->
                                FilterChip(
                                    selected = chosenFormat == fmt,
                                    onClick = { chosenFormat = fmt },
                                    label = { Text(fmt.label) },
                                )
                            }
                        }
                        Text(
                            text = appString(formatDescRes(chosenFormat)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        KrillionBadge(text = "${liveState.activeFormat.label}  •  ${appString(formatDescRes(liveState.activeFormat))}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        RecorderService.sendStopAndSave(
                            context = context,
                            customTitle = titleInput.trim().ifBlank { defaultTitle },
                            targetFormat = chosenFormat,
                        )
                        showMessage(appResources.getString(R.string.msg_saved))
                    },
                ) {
                    Text(appString(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(appString(R.string.btn_cancel))
                }
            },
        )
    }

    if (confirmDiscard) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_discard_title),
            message = appString(R.string.confirm_discard_sub, KrillionFormatters.formatDurationMs(liveState.elapsedMs)),
            onConfirm = {
                confirmDiscard = false
                RecorderService.sendAction(context, RecorderService.ACTION_DISCARD)
                showMessage(appResources.getString(R.string.msg_discarded))
            },
            onDismiss = { confirmDiscard = false },
        )
    }

    exportChooserEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { exportChooserEntry = null },
            title = { Text(appString(R.string.export_format_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.export_format_sub), style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            exportChooserEntry = null
                            pendingExportEntry = entry
                            pendingExportFormat = RecordingFormat.WAV
                            exportAudioLauncher.launch("${entry.title}.wav")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(R.string.export_as_wav))
                    }
                    OutlinedButton(
                        onClick = {
                            exportChooserEntry = null
                            pendingExportEntry = entry
                            pendingExportFormat = RecordingFormat.M4A
                            exportAudioLauncher.launch("${entry.title}.m4a")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(R.string.export_as_m4a))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { exportChooserEntry = null }) {
                    Text(appString(R.string.btn_cancel))
                }
            },
        )
    }

    renamingEntry?.let { entry ->
        var text by remember(entry.id) { mutableStateOf(entry.title) }
        AlertDialog(
            onDismissRequest = { renamingEntry = null },
            title = { Text(appString(R.string.label_rename_title)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(appString(R.string.label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    repository.renameEntry(entry.id, text)
                    renamingEntry = null
                }) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renamingEntry = null }) { Text(appString(R.string.btn_cancel)) }
            },
        )
    }

    trimmingEntry?.let { entry ->
        val totalSec = (entry.durationMs / 1000f).coerceAtLeast(1f)
        var startText by remember(entry.id) { mutableStateOf("0") }
        var endText by remember(entry.id) { mutableStateOf(String.format(Locale.US, "%.1f", totalSec)) }
        AlertDialog(
            onDismissRequest = { trimmingEntry = null },
            title = { Text(appString(R.string.label_trim_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text(appString(R.string.label_trim_start)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text(appString(R.string.label_trim_end)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val startMs = ((startText.replace(',', '.').toFloatOrNull() ?: 0f) * 1000f).toLong()
                    val endMs = ((endText.replace(',', '.').toFloatOrNull() ?: totalSec) * 1000f).toLong()
                    trimmingEntry = null
                    scope.launch {
                        val copy = withContext(Dispatchers.IO) {
                            repository.trimEntry(entry, startMs, endMs, "${entry.title} (trim)")
                        }
                        showMessage(appResources.getString(if (copy != null) R.string.msg_trimmed else R.string.msg_trim_error))
                    }
                }) { Text(appString(R.string.btn_save)) }
            },
            dismissButton = {
                TextButton(onClick = { trimmingEntry = null }) { Text(appString(R.string.btn_cancel)) }
            },
        )
    }

    deletingForeverEntry?.let { entry ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_title),
            message = appString(R.string.confirm_delete_sub),
            onConfirm = {
                repository.deleteForever(entry.id)
                deletingForeverEntry = null
            },
            onDismiss = { deletingForeverEntry = null },
        )
    }

    if (confirmEmptyTrash) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_empty_trash_title),
            message = appString(R.string.confirm_empty_trash_sub),
            onConfirm = {
                repository.emptyTrash()
                confirmEmptyTrash = false
            },
            onDismiss = { confirmEmptyTrash = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordTabContent(
    modifier: Modifier,
    hasMicPermission: Boolean,
    database: RecorderDatabase,
    supportedFormats: List<RecordingFormat>,
    liveState: LiveRecordingState,
    onRequestPermission: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onBookmark: () -> Unit,
    onStop: () -> Unit,
    onDiscard: () -> Unit,
    onFormatChange: (RecordingFormat) -> Unit,
) {
    val listPad = krillionListPaddingWithDock()
    val statusText = when (liveState.phase) {
        CapturePhase.IDLE -> appString(R.string.status_idle)
        CapturePhase.RECORDING -> appString(R.string.status_recording)
        CapturePhase.PAUSED -> appString(R.string.status_paused)
    }
    val peakText = String.format(Locale.US, "%.1f", liveState.peakDb)
    val waveformDesc = appString(R.string.label_waveform_cd)
    val waveformState = appString(R.string.label_waveform_state, statusText, peakText)
    val barColor = if (liveState.phase == CapturePhase.RECORDING) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = listPad,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!hasMicPermission) {
            item {
                KrillionPermissionCard(
                    title = appString(R.string.perm_mic_title),
                    subtitle = appString(R.string.perm_mic_sub),
                    buttonLabel = appString(R.string.btn_grant_mic),
                    onRequestPermission = onRequestPermission,
                )
            }
        }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(18.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KrillionBadge(
                            text = statusText,
                            highlighted = liveState.phase == CapturePhase.RECORDING,
                            showDot = liveState.phase == CapturePhase.RECORDING,
                        )
                        KrillionBadge(
                            text = "${database.settings.format.label} ${database.settings.sampleRateHz / 1000} kHz",
                        )
                    }

                    Text(
                        text = KrillionFormatters.formatDurationMs(liveState.elapsedMs),
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )

                    Text(
                        text = appString(R.string.label_peak_db, peakText),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .krillionCanvasSemantics(waveformDesc, waveformState),
                    ) {
                        val bars = liveState.waveformBars
                        val barCount = 56
                        val step = size.width / barCount
                        val barW = (step * 0.62f).coerceAtLeast(2f)
                        val midY = size.height / 2f
                        for (i in 0 until barCount) {
                            val sampleIdx = bars.size - barCount + i
                            val amp = if (sampleIdx >= 0 && sampleIdx < bars.size) bars[sampleIdx] else 0.05f
                            val h = (amp * size.height * 0.9f).coerceAtLeast(4f)
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(i * step + (step - barW) / 2f, midY - h / 2f),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }

                    if (liveState.phase == CapturePhase.IDLE) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            supportedFormats.forEach { fmt ->
                                FilterChip(
                                    selected = database.settings.format == fmt,
                                    onClick = { onFormatChange(fmt) },
                                    label = { Text(fmt.label) },
                                )
                            }
                        }
                        Text(
                            text = appString(formatDescRes(database.settings.format)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onStart,
                            enabled = hasMicPermission,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(appString(R.string.btn_record), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = if (liveState.phase == CapturePhase.PAUSED) onResume else onPause,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Icon(
                                    if (liveState.phase == CapturePhase.PAUSED) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                    contentDescription = null,
                                )
                                Text(
                                    text = " " + appString(
                                        if (liveState.phase == CapturePhase.PAUSED) R.string.btn_resume else R.string.btn_pause,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = onBookmark,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = appString(R.string.btn_bookmark))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDiscard,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(appString(R.string.btn_discard))
                            }
                            Button(
                                onClick = onStop,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null)
                                Text(" " + appString(R.string.btn_stop))
                            }
                        }
                    }

                    if (liveState.liveChapters.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = appString(R.string.label_chapters, liveState.liveChapters.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            liveState.liveChapters.forEach { bm ->
                                Text(
                                    text = "${KrillionFormatters.formatDurationMs(bm.positionMs)} ${bm.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordingsTabContent(
    modifier: Modifier,
    entries: List<RecordingEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    playingEntryId: String?,
    isPlaying: Boolean,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    playbackSpeed: Float,
    onTogglePlay: (RecordingEntry) -> Unit,
    onSeek: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRename: (RecordingEntry) -> Unit,
    onTrim: (RecordingEntry) -> Unit,
    onTranscribe: (RecordingEntry) -> Unit,
    onShare: (RecordingEntry) -> Unit,
    onExport: (RecordingEntry) -> Unit,
    onDelete: (RecordingEntry) -> Unit,
) {
    val filtered = remember(entries, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) entries else entries.filter { it.title.lowercase(Locale.US).contains(q) }
    }
    if (entries.isEmpty()) {
        Box(modifier = modifier) {
            KrillionEmptyState(
                icon = Icons.Outlined.GraphicEq,
                title = appString(R.string.empty_recordings_title),
                subtitle = appString(R.string.empty_recordings_sub),
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text(appString(R.string.label_search_recordings)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(filtered, key = { it.id }) { entry ->
            val active = playingEntryId == entry.id
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = { onTogglePlay(entry) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (active && isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = appString(R.string.btn_play),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (entry.isCallRecording) {
                                    KrillionBadge(
                                        text = appString(R.string.badge_call_recording),
                                        highlighted = true,
                                    )
                                }
                            }
                            Text(
                                text = "${entry.format.label} ${entry.sampleRateHz / 1000} kHz  " +
                                    "${KrillionFormatters.formatDurationMs(entry.durationMs)}  " +
                                    KrillionFormatters.formatBytes(entry.sizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        IconButton(onClick = { onDelete(entry) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_delete))
                        }
                    }

                    if (active) {
                        KrillionPlaybackSlider(
                            playbackPositionMs, playbackDurationMs, onSeek,
                            interpolateMs = if (isPlaying) 150 else 0,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${KrillionFormatters.formatDurationMs(playbackPositionMs)} / ${KrillionFormatters.formatDurationMs(playbackDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(0.75f, 1.0f, 1.5f, 2.0f).forEach { speed ->
                                    FilterChip(
                                        selected = kotlin.math.abs(playbackSpeed - speed) < 0.05f,
                                        onClick = { onSpeedChange(speed) },
                                        label = { Text("${speed}x") },
                                    )
                                }
                            }
                        }
                    }

                    if (entry.chapters.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            entry.chapters.forEach { bm ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (!active) onTogglePlay(entry)
                                        onSeek(bm.positionMs)
                                    },
                                    label = {
                                        Text("${KrillionFormatters.formatDurationMs(bm.positionMs)} ${bm.label}")
                                    },
                                )
                            }
                        }
                    }

                    if (android.os.Build.VERSION.SDK_INT >= 33 && entry.format == RecordingFormat.WAV && entry.channels == 1) {
                        TextButton({ onTranscribe(entry) }) { Text(appString(R.string.transcribe)) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(onClick = { onRename(entry) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.btn_rename))
                        }
                        if (entry.format == RecordingFormat.WAV) {
                            IconButton(onClick = { onTrim(entry) }) {
                                Icon(Icons.Outlined.ContentCut, contentDescription = appString(R.string.btn_trim))
                            }
                        }
                        IconButton(onClick = { onExport(entry) }) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = appString(R.string.btn_export_audio))
                        }
                        IconButton(onClick = { onShare(entry) }) {
                            Icon(Icons.Outlined.Share, contentDescription = appString(R.string.btn_share))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashTabContent(
    modifier: Modifier,
    entries: List<RecordingEntry>,
    onRestore: (RecordingEntry) -> Unit,
    onDeleteForever: (RecordingEntry) -> Unit,
    onEmptyTrash: () -> Unit,
) {
    if (entries.isEmpty()) {
        Box(modifier = modifier) {
            KrillionEmptyState(
                icon = Icons.Outlined.DeleteOutline,
                title = appString(R.string.empty_trash_title),
                subtitle = appString(R.string.empty_trash_sub),
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedButton(
                onClick = onEmptyTrash,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(appString(R.string.btn_empty_trash))
            }
        }
        items(entries, key = { it.id }) { entry ->
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${entry.format.label}  ${KrillionFormatters.formatDurationMs(entry.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onRestore(entry) }) {
                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = appString(R.string.btn_restore))
                    }
                    IconButton(onClick = { onDeleteForever(entry) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_delete_forever))
                    }
                }
            }
        }
    }
}

@StringRes
private fun formatDescRes(format: RecordingFormat): Int = when (format) {
    RecordingFormat.WAV -> R.string.format_desc_wav
    RecordingFormat.M4A -> R.string.format_desc_m4a
    RecordingFormat.OGG -> R.string.format_desc_ogg
    RecordingFormat.AAC -> R.string.format_desc_aac
}
