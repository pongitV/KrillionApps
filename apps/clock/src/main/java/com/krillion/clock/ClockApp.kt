package com.krillion.clock

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockEngine
import com.krillion.clock.model.CountdownTimerItem
import com.krillion.clock.model.StopwatchLap
import com.krillion.clock.ui.AnalogClockCanvas
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class ClockTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CLOCK(R.string.tab_clock, Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    ALARMS(R.string.tab_alarms, Icons.Rounded.Alarm, Icons.Outlined.Alarm),
    TIMER(R.string.tab_timer, Icons.Rounded.HourglassEmpty, Icons.Outlined.HourglassEmpty),
    STOPWATCH(R.string.tab_stopwatch, Icons.Rounded.Timer, Icons.Outlined.Timer),
}

/**
 * Interface principal do Krillion Clock com quatro abas offline e suporte a tema completo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockApp(
    appState: KrillionAppState,
    database: ClockDatabase,
    currentTime: ZonedDateTime,
    selectedTab: ClockTab,
    onSelectTab: (ClockTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    timers: List<CountdownTimerItem>,
    stopwatchRunning: Boolean,
    stopwatchElapsedMs: Long,
    stopwatchLaps: List<StopwatchLap>,
    onUpsertAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (String) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onAddWorldClock: (String, String) -> Unit,
    onRemoveWorldClock: (String) -> Unit,
    onAddTimer: (Long, String) -> Unit,
    onToggleTimer: (String) -> Unit,
    onResetTimer: (String) -> Unit,
    onPlusOneMinuteTimer: (String) -> Unit,
    onDeleteTimer: (String) -> Unit,
    onStartPauseStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var showTimezoneDialog by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var pendingDeleteAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.backup_exported else R.string.backup_failed))
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            val ok = if (raw != null) onImportBackupJson(raw) else false
            showMessage(appResources.getString(if (ok) R.string.backup_imported else R.string.backup_failed))
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    ClockTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab != ClockTab.STOPWATCH) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            ClockTab.CLOCK -> showTimezoneDialog = true
                            ClockTab.ALARMS -> editingAlarm = AlarmItem(hour = 7, minute = 0)
                            ClockTab.TIMER -> showCustomTimerDialog = true
                            ClockTab.STOPWATCH -> Unit
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = appString(R.string.cd_add_alarm),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-clock-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                },
            )
        } else {
            val modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (selectedTab) {
                ClockTab.CLOCK -> ClockHomeTab(
                    currentTime = currentTime,
                    worldClocks = database.worldClocks,
                    onAddTimezoneClick = { showTimezoneDialog = true },
                    onRemoveWorldClock = onRemoveWorldClock,
                    modifier = modifier,
                )

                ClockTab.ALARMS -> AlarmsTab(
                    alarms = database.alarms,
                    currentTime = currentTime,
                    onEditAlarm = { editingAlarm = it },
                    onToggleAlarm = onToggleAlarm,
                    onRequestDelete = { pendingDeleteAlarm = it },
                    modifier = modifier,
                )

                ClockTab.TIMER -> TimerTab(
                    timers = timers,
                    onQuickStart = onAddTimer,
                    onOpenCustom = { showCustomTimerDialog = true },
                    onToggle = onToggleTimer,
                    onReset = onResetTimer,
                    onPlusMinute = onPlusOneMinuteTimer,
                    onDelete = onDeleteTimer,
                    modifier = modifier,
                )

                ClockTab.STOPWATCH -> StopwatchTab(
                    running = stopwatchRunning,
                    elapsedMs = stopwatchElapsedMs,
                    laps = stopwatchLaps,
                    onStartPause = onStartPauseStopwatch,
                    onLap = onLapStopwatch,
                    onReset = onResetStopwatch,
                    onShareLaps = {
                        val md = ClockEngine.exportLapsToMarkdown(stopwatchElapsedMs, stopwatchLaps)
                        KrillionShareHelper.sharePlainText(
                            context = context,
                            title = appResources.getString(R.string.tab_stopwatch),
                            body = md,
                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                        )
                    },
                    modifier = modifier,
                )
            }
        }
    }

    if (showTimezoneDialog) {
        TimezonePickerDialog(
            onDismiss = { showTimezoneDialog = false },
            onSelectZone = { zoneId, label ->
                onAddWorldClock(zoneId, label)
                showTimezoneDialog = false
            },
        )
    }

    editingAlarm?.let { alarm ->
        AlarmEditorDialog(
            initialAlarm = alarm,
            isNew = database.alarms.none { it.id == alarm.id },
            onDismiss = { editingAlarm = null },
            onSave = { updated ->
                onUpsertAlarm(updated)
                editingAlarm = null
            },
        )
    }

    pendingDeleteAlarm?.let { alarm ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_alarm_title),
            message = appString(R.string.confirm_delete_alarm_msg),
            onConfirm = {
                onDeleteAlarm(alarm.id)
                pendingDeleteAlarm = null
            },
            onDismiss = { pendingDeleteAlarm = null },
        )
    }

    if (showCustomTimerDialog) {
        CustomTimerDialog(
            onDismiss = { showCustomTimerDialog = false },
            onStart = { totalMs, label ->
                onAddTimer(totalMs, label)
                showCustomTimerDialog = false
            },
        )
    }
}

@Composable
private fun ClockHomeTab(
    currentTime: ZonedDateTime,
    worldClocks: List<com.krillion.clock.model.WorldClockEntry>,
    onAddTimezoneClick: () -> Unit,
    onRemoveWorldClock: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeText = remember(currentTime) {
        currentTime.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }
    val dateText = remember(currentTime) {
        currentTime.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault()))
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnalogClockCanvas(time = currentTime)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionSectionHeader(
                    title = appString(R.string.world_clocks_title),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onAddTimezoneClick) {
                    Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_add_timezone))
                }
            }
        }

        items(items = worldClocks, key = { it.id }) { entry ->
            val (cityTime, offset) = ClockEngine.formatWorldClockSummary(entry.zoneId, currentTime)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.cityLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = offset,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = cityTime,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    IconButton(onClick = { onRemoveWorldClock(entry.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = appString(R.string.cd_remove),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmsTab(
    alarms: List<AlarmItem>,
    currentTime: ZonedDateTime,
    onEditAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (String) -> Unit,
    onRequestDelete: (AlarmItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    if (alarms.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.Alarm,
            title = appString(R.string.empty_alarms_title),
            subtitle = appString(R.string.empty_alarms_sub),
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items = alarms, key = { it.id }) { alarm ->
            val nextTrigger = remember(alarm, currentTime.minute) {
                ClockEngine.computeNextAlarmTrigger(alarm, currentTime)
            }
            val subtitle = when {
                !alarm.enabled -> appString(R.string.alarm_disabled)
                nextTrigger != null -> appResources.getString(
                    R.string.alarm_next_in,
                    ClockEngine.formatCountdownToAlarm(currentTime, nextTrigger),
                )
                else -> appString(R.string.alarm_once)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditAlarm(alarm) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "%02d:%02d".format(alarm.hour, alarm.minute),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = if (alarm.enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        val desc = if (alarm.label.isNotBlank()) "${alarm.label} • $subtitle" else subtitle
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = { onToggleAlarm(alarm.id) },
                    )
                    IconButton(onClick = { onRequestDelete(alarm) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = appString(R.string.cd_remove),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerTab(
    timers: List<CountdownTimerItem>,
    onQuickStart: (Long, String) -> Unit,
    onOpenCustom: () -> Unit,
    onToggle: (String) -> Unit,
    onReset: (String) -> Unit,
    onPlusMinute: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = appString(R.string.timer_presets_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 5, 10, 15, 25).forEach { mins ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickStart(mins * 60_000L, "${mins}m") },
                    label = { Text("${mins}m") },
                )
            }
            FilterChip(
                selected = false,
                onClick = onOpenCustom,
                label = { Text(appString(R.string.timer_custom)) },
            )
        }

        if (timers.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.HourglassEmpty,
                title = appString(R.string.empty_timers_title),
                subtitle = appString(R.string.empty_timers_sub),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = timers, key = { it.id }) { timer ->
                    val progress = if (timer.totalMillis > 0L) {
                        (timer.remainingMillis.toFloat() / timer.totalMillis.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val finished = timer.remainingMillis <= 0L

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = timer.label.ifBlank { ClockEngine.formatTimerMillis(timer.totalMillis) },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                IconButton(onClick = { onDelete(timer.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.cd_remove),
                                    )
                                }
                            }
                            Text(
                                text = if (finished) {
                                    appString(R.string.timer_finished)
                                } else {
                                    ClockEngine.formatTimerMillis(timer.remainingMillis)
                                },
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onToggle(timer.id) },
                                    enabled = !finished,
                                ) {
                                    Icon(
                                        imageVector = if (timer.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        appString(
                                            if (timer.isRunning) R.string.btn_pause else R.string.btn_resume,
                                        ),
                                    )
                                }
                                OutlinedButton(onClick = { onPlusMinute(timer.id) }) {
                                    Text(appString(R.string.btn_plus_minute))
                                }
                                OutlinedButton(onClick = { onReset(timer.id) }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopwatchTab(
    running: Boolean,
    elapsedMs: Long,
    laps: List<StopwatchLap>,
    onStartPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    onShareLaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (fastestIdx, slowestIdx) = remember(laps.toList()) {
        ClockEngine.findFastestAndSlowestLapIndices(laps)
    }

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = ClockEngine.formatStopwatchMillis(elapsedMs),
            style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onStartPause) {
                Icon(
                    imageVector = if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(if (running) R.string.btn_pause else R.string.btn_start))
            }
            OutlinedButton(onClick = onLap, enabled = elapsedMs > 0L) {
                Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(R.string.btn_lap))
            }
            OutlinedButton(onClick = onReset, enabled = elapsedMs > 0L && !running) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(R.string.btn_reset))
            }
        }

        if (laps.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onShareLaps) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_share_laps))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = laps, key = { it.index }) { lap ->
                    val badge = when (lap.index) {
                        fastestIdx -> appString(R.string.lap_fastest)
                        slowestIdx -> appString(R.string.lap_slowest)
                        else -> null
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${lap.index}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (badge != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (lap.index == fastestIdx) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "+${ClockEngine.formatStopwatchMillis(lap.lapMillis)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = ClockEngine.formatStopwatchMillis(lap.totalMillis),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = appString(R.string.stopwatch_no_laps),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TimezonePickerDialog(
    onDismiss: () -> Unit,
    onSelectZone: (String, String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val allZones = remember { ZoneId.getAvailableZoneIds().sorted() }
    val matches = remember(query) {
        val q = query.trim().lowercase()
        allZones.filter { q.isEmpty() || it.lowercase().contains(q) }.take(40)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_pick_timezone)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(appString(R.string.hint_search_timezone)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(items = matches, key = { it }) { zoneId ->
                        val city = zoneId.substringAfterLast('/').replace('_', ' ')
                        Text(
                            text = "$city ($zoneId)",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectZone(zoneId, city) }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorDialog(
    initialAlarm: AlarmItem,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit,
) {
    var hourText by remember { mutableStateOf(initialAlarm.hour.toString()) }
    var minuteText by remember { mutableStateOf("%02d".format(initialAlarm.minute)) }
    var label by remember { mutableStateOf(initialAlarm.label) }
    var repeatDays by remember { mutableStateOf(initialAlarm.repeatDays) }

    val locale = Locale.getDefault()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (isNew) R.string.dialog_new_alarm else R.string.dialog_edit_alarm)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_hour)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_minute)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(appString(R.string.field_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = appString(R.string.field_repeat_days),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { dow ->
                        val active = dow.value in repeatDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                repeatDays = if (active) repeatDays - dow.value else repeatDays + dow.value
                            },
                            label = {
                                Text(dow.getDisplayName(TextStyle.SHORT, locale))
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSave(
                        initialAlarm.copy(
                            hour = h,
                            minute = m,
                            label = label.trim(),
                            repeatDays = repeatDays,
                            enabled = true,
                        ),
                    )
                },
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}

@Composable
private fun CustomTimerDialog(
    onDismiss: () -> Unit,
    onStart: (Long, String) -> Unit,
) {
    var minutesText by remember { mutableStateOf("5") }
    var secondsText by remember { mutableStateOf("0") }
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_custom_timer)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { if (it.length <= 3) minutesText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_minutes)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { if (it.length <= 2) secondsText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_seconds)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(appString(R.string.field_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val totalSeconds = ((minutesText.toLongOrNull() ?: 0L) * 60L) +
                (secondsText.toLongOrNull() ?: 0L).coerceAtMost(59L)
            Button(
                onClick = { onStart(totalSeconds * 1000L, label.trim()) },
                enabled = totalSeconds > 0L,
            ) {
                Text(appString(R.string.btn_start))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}
