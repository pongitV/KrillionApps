package com.krillion.clock

import android.Manifest
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.outlined.AccessTime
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NoDrinks
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockEngine
import com.krillion.clock.model.CountdownTimerItem
import com.krillion.clock.model.IntervalPreset
import com.krillion.clock.model.StopwatchLap
import com.krillion.clock.ui.AnalogClockCanvas
import com.krillion.clock.ui.SunMoonAnimatedIcon
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    selectedAlarmGroupId: String?,
    onSelectAlarmGroupId: (String?) -> Unit,
    timers: List<CountdownTimerItem>,
    finishedTimerAlert: CountdownTimerItem?,
    onDismissTimerAlert: () -> Unit,
    stopwatchRunning: Boolean,
    stopwatchElapsedMs: Long,
    stopwatchLaps: List<StopwatchLap>,
    onUpsertAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (String) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onSetUse24HourFormat: (Boolean) -> Unit,
    onAddWorldClock: (String, String) -> Unit,
    onRemoveWorldClock: (String) -> Unit,
    onCreateAlarmGroup: (String, String) -> Unit,
    onUpdateAlarmGroup: (String, String, String) -> Unit,
    onDeleteAlarmGroup: (String) -> Unit,
    onMoveAlarmGroup: (String, Int) -> Unit,
    onResetDefaultAlarmGroups: () -> Unit,
    onToggleGroupAlarms: (String, Boolean) -> Unit,
    onUpsertIntervalPreset: (IntervalPreset) -> Unit,
    onDeleteIntervalPreset: (String) -> Unit,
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
    var sleepGuideTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun ensureAlarmNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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

    val exportLapsCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = ClockEngine.exportLapsToCsv(stopwatchElapsedMs, stopwatchLaps)
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.msg_csv_exported else R.string.backup_failed))
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }

    val guideTarget = sleepGuideTarget
    if (guideTarget != null && !showSettingsScreen) {
        BackHandler { sleepGuideTarget = null }
        SleepCycleGuideScreen(
            wakeHour = guideTarget.first,
            wakeMinute = guideTarget.second,
            onBack = { sleepGuideTarget = null },
        )
        return
    }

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
                val navItems = ClockTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(ClockTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab != ClockTab.STOPWATCH) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            ClockTab.CLOCK -> showTimezoneDialog = true
                            ClockTab.ALARMS -> editingAlarm = AlarmItem(hour = 7, minute = 0, groupId = selectedAlarmGroupId)
                            ClockTab.TIMER -> showCustomTimerDialog = true
                            ClockTab.STOPWATCH -> Unit
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.krillionMagneticPress(maxPullDp = 5.dp),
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
                    KrillionSectionHeader(title = appString(R.string.section_clock_prefs))
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_24h_title),
                        subtitle = appString(
                            if (database.use24HourFormat) R.string.pref_24h_sub_on else R.string.pref_24h_sub_off,
                        ),
                        icon = Icons.Outlined.AccessTime,
                        onClick = { onSetUse24HourFormat(!database.use24HourFormat) },
                        trailingContent = {
                            KrillionSwitch(
                                checked = database.use24HourFormat,
                                onCheckedChange = onSetUse24HourFormat,
                            )
                        },
                    )
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-clock-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                    OutlinedButton(
                        onClick = { exportLapsCsvLauncher.launch("krillion-stopwatch-laps.csv") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(appString(R.string.btn_export_csv))
                    }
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
                    use24HourFormat = database.use24HourFormat,
                    onAddTimezoneClick = { showTimezoneDialog = true },
                    onRemoveWorldClock = onRemoveWorldClock,
                    modifier = modifier,
                )

                ClockTab.ALARMS -> AlarmsTab(
                    alarms = database.alarms,
                    alarmGroups = database.alarmGroups,
                    selectedGroupId = selectedAlarmGroupId,
                    onSelectGroupId = onSelectAlarmGroupId,
                    onCreateGroup = onCreateAlarmGroup,
                    onUpdateGroup = onUpdateAlarmGroup,
                    onDeleteGroup = onDeleteAlarmGroup,
                    onMoveGroup = onMoveAlarmGroup,
                    onResetDefaultGroups = onResetDefaultAlarmGroups,
                    onToggleGroupAlarms = onToggleGroupAlarms,
                    currentTime = currentTime,
                    use24HourFormat = database.use24HourFormat,
                    onEditAlarm = { editingAlarm = it },
                    onToggleAlarm = { alarmId ->
                        val target = database.alarms.find { it.id == alarmId }
                        if (target != null && !target.enabled) {
                            ensureAlarmNotificationPermission()
                        }
                        onToggleAlarm(alarmId)
                    },
                    onRequestDelete = { pendingDeleteAlarm = it },
                    onOpenSleepGuide = { h, m -> sleepGuideTarget = h to m },
                    modifier = modifier,
                )

                ClockTab.TIMER -> TimerTab(
                    timers = timers,
                    intervalPresets = database.intervalPresets,
                    onQuickStart = onAddTimer,
                    onOpenCustom = { showCustomTimerDialog = true },
                    onToggle = onToggleTimer,
                    onReset = onResetTimer,
                    onPlusMinute = onPlusOneMinuteTimer,
                    onDelete = onDeleteTimer,
                    onUpsertIntervalPreset = onUpsertIntervalPreset,
                    onDeleteIntervalPreset = onDeleteIntervalPreset,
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
            alarmGroups = database.alarmGroups,
            isNew = database.alarms.none { it.id == alarm.id },
            onDismiss = { editingAlarm = null },
            onSave = { updated ->
                if (updated.enabled) {
                    ensureAlarmNotificationPermission()
                }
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

    finishedTimerAlert?.let { alertTimer ->
        DisposableEffect(alertTimer.id) {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = runCatching { RingtoneManager.getRingtone(context, uri) }.getOrNull()
            runCatching { ringtone?.play() }
            onDispose {
                runCatching { if (ringtone?.isPlaying == true) ringtone.stop() }
            }
        }
        AlertDialog(
            onDismissRequest = onDismissTimerAlert,
            title = { Text(appString(R.string.timer_finished)) },
            text = {
                Text(
                    text = alertTimer.label.ifBlank { ClockEngine.formatTimerMillis(alertTimer.totalMillis) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            confirmButton = {
                Button(onClick = onDismissTimerAlert) {
                    Text(appString(R.string.btn_stop_alert))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onPlusOneMinuteTimer(alertTimer.id)
                        onDismissTimerAlert()
                    },
                ) {
                    Text(appString(R.string.btn_plus_minute))
                }
            },
        )
    }
}

@Composable
private fun ClockHomeTab(
    currentTime: ZonedDateTime,
    worldClocks: List<com.krillion.clock.model.WorldClockEntry>,
    use24HourFormat: Boolean,
    onAddTimezoneClick: () -> Unit,
    onRemoveWorldClock: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var meetingMinuteOverride by remember { mutableStateOf<Int?>(null) }
    var timeInputText by remember { mutableStateOf("") }

    val displayZonedTime = remember(currentTime, meetingMinuteOverride) {
        val m = meetingMinuteOverride ?: return@remember currentTime
        currentTime.withHour(m / 60).withMinute(m % 60).withSecond(0)
    }
    val pattern = if (use24HourFormat) "HH:mm:ss" else "hh:mm:ss a"
    val timeText = remember(currentTime, use24HourFormat) {
        currentTime.format(DateTimeFormatter.ofPattern(pattern))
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

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appString(R.string.section_meeting_slider),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (meetingMinuteOverride != null || timeInputText.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    timeInputText = ""
                                    meetingMinuteOverride = null
                                },
                            ) {
                                Text(appString(R.string.btn_reset_now))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = timeInputText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == ':' }.take(5)
                            timeInputText = filtered
                            meetingMinuteOverride = if (filtered.isBlank()) {
                                null
                            } else {
                                ClockEngine.parseMeetingTimeMinutes(filtered)
                            }
                        },
                        label = { Text(appString(R.string.hint_meeting_time)) },
                        placeholder = { Text("%02d:%02d".format(currentTime.hour, currentTime.minute)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = if (timeInputText.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = {
                                        timeInputText = ""
                                        meetingMinuteOverride = null
                                    },
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = appString(R.string.cd_clear))
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        items(items = worldClocks, key = { it.id }) { entry ->
            val (cityTime, offset) = ClockEngine.formatWorldClockSummary(
                zoneId = entry.zoneId,
                now = displayZonedTime,
                use24HourFormat = use24HourFormat,
            )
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

        // Sleep Cycle movido para o topo da aba Alarmes
    }
}

@Composable
private fun AlarmsTab(
    alarms: List<AlarmItem>,
    alarmGroups: List<KrillionFilterItem>,
    selectedGroupId: String?,
    onSelectGroupId: (String?) -> Unit,
    onCreateGroup: (String, String) -> Unit,
    onUpdateGroup: (String, String, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onResetDefaultGroups: () -> Unit,
    onToggleGroupAlarms: (String, Boolean) -> Unit,
    currentTime: ZonedDateTime,
    use24HourFormat: Boolean,
    onEditAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (String) -> Unit,
    onRequestDelete: (AlarmItem) -> Unit,
    onOpenSleepGuide: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val context = LocalContext.current
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "clock") }
    var challengeAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var wakeHourText by remember { mutableStateOf(viewPrefsRepo.getString("wake_hour", "07")) }
    var wakeMinText by remember { mutableStateOf(viewPrefsRepo.getString("wake_min", "00")) }

    val wakeHour = (wakeHourText.toIntOrNull() ?: 7).coerceIn(0, 23)
    val wakeMin = (wakeMinText.toIntOrNull() ?: 0).coerceIn(0, 59)

    val filteredAlarms = remember(alarms, selectedGroupId) {
        if (selectedGroupId == null) alarms else alarms.filter { it.groupId == selectedGroupId }
    }

    Column(modifier = modifier) {
        // Sleep Cycle no topo da aba Alarmes com ícone animado Sol/Lua + horário custom + botão Ciclos
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SunMoonAnimatedIcon(hour = wakeHour, size = 46.dp)
                KrillionDirectNumberInput(
                    value = wakeHourText,
                    onValueChange = {
                        wakeHourText = it.filter(Char::isDigit).take(2)
                        viewPrefsRepo.putString("wake_hour", wakeHourText)
                    },
                    label = "HH",
                    modifier = Modifier.weight(1f),
                )
                KrillionDirectNumberInput(
                    value = wakeMinText,
                    onValueChange = {
                        wakeMinText = it.filter(Char::isDigit).take(2)
                        viewPrefsRepo.putString("wake_min", wakeMinText)
                    },
                    label = "MM",
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onOpenSleepGuide(wakeHour, wakeMin) }) {
                    Text(appString(R.string.btn_sleep_cycles))
                }
            }
        }

        KrillionEditableFilterBar(
            filters = alarmGroups,
            selectedFilterId = selectedGroupId,
            onSelectFilter = onSelectGroupId,
            onCreateFilter = onCreateGroup,
            onUpdateFilter = onUpdateGroup,
            onDeleteFilter = onDeleteGroup,
            onMoveFilter = onMoveGroup,
            onResetDefaults = onResetDefaultGroups,
            allLabel = appString(R.string.filter_all_alarms),
        )

        if (selectedGroupId != null && filteredAlarms.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onToggleGroupAlarms(selectedGroupId, true) },
                    modifier = Modifier.weight(1f),
                ) { Text(appString(R.string.btn_enable_group)) }
                OutlinedButton(
                    onClick = { onToggleGroupAlarms(selectedGroupId, false) },
                    modifier = Modifier.weight(1f),
                ) { Text(appString(R.string.btn_disable_group)) }
            }
        }

        if (filteredAlarms.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Alarm,
                title = appString(R.string.empty_alarms_title),
                subtitle = appString(R.string.empty_alarms_sub),
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items = filteredAlarms, key = { it.id }) { alarm ->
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
                                val alarmTimeText = if (use24HourFormat) {
                                    "%02d:%02d".format(alarm.hour, alarm.minute)
                                } else {
                                    val h12 = when {
                                        alarm.hour == 0 -> 12
                                        alarm.hour > 12 -> alarm.hour - 12
                                        else -> alarm.hour
                                    }
                                    val amPm = if (alarm.hour < 12) "AM" else "PM"
                                    "%02d:%02d %s".format(h12, alarm.minute, amPm)
                                }
                                Text(
                                    text = alarmTimeText,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Bold,
                                    color = if (alarm.enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                val groupName = alarmGroups.firstOrNull { it.id == alarm.groupId }?.label
                                val desc = listOfNotNull(
                                    alarm.label.takeIf { it.isNotBlank() },
                                    groupName,
                                    subtitle,
                                ).joinToString(" • ")
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (alarm.requireMathChallenge) {
                                IconButton(onClick = { challengeAlarm = alarm }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Calculate,
                                        contentDescription = appString(R.string.btn_test_challenge),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            KrillionSwitch(
                                checked = alarm.enabled,
                                onCheckedChange = {
                                    if (alarm.enabled && alarm.requireMathChallenge) {
                                        challengeAlarm = alarm
                                    } else {
                                        onToggleAlarm(alarm.id)
                                    }
                                },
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
    }

    challengeAlarm?.let { target ->
        val (expr, expected) = remember(target.id) {
            ClockEngine.generateMathChallenge(System.currentTimeMillis() + target.hour * 31L + target.minute)
        }
        var answerInput by remember { mutableStateOf("") }
        var errorFlag by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { challengeAlarm = null },
            title = { Text(appString(R.string.dialog_math_challenge_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "$expr = ?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it.filter { ch -> ch.isDigit() || ch == '-' }
                            errorFlag = false
                        },
                        singleLine = true,
                        isError = errorFlag,
                        label = { Text(appString(R.string.field_answer)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (errorFlag) {
                        Text(
                            text = appString(R.string.msg_challenge_wrong),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (answerInput.toIntOrNull() == expected) {
                            if (target.enabled) onToggleAlarm(target.id)
                            challengeAlarm = null
                            android.widget.Toast.makeText(
                                context,
                                appResources.getString(R.string.msg_challenge_solved),
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            errorFlag = true
                        }
                    },
                ) {
                    Text(appString(R.string.btn_dismiss_alarm))
                }
            },
            dismissButton = {
                TextButton(onClick = { challengeAlarm = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerTab(
    timers: List<CountdownTimerItem>,
    intervalPresets: List<IntervalPreset>,
    onQuickStart: (Long, String) -> Unit,
    onOpenCustom: () -> Unit,
    onToggle: (String) -> Unit,
    onReset: (String) -> Unit,
    onPlusMinute: (String) -> Unit,
    onDelete: (String) -> Unit,
    onUpsertIntervalPreset: (IntervalPreset) -> Unit,
    onDeleteIntervalPreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var runningInterval by remember { mutableStateOf<IntervalPreset?>(null) }
    var editingPreset by remember { mutableStateOf<IntervalPreset?>(null) }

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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1, 5, 10, 15, 25, 30, 45, 60).forEach { mins ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickStart(mins * 60_000L, "${mins}m") },
                    label = { Text("${mins}m") },
                )
            }
        }

        // Removidos Interval, Pomodoro e HIIT; foco em timers definidos diretamente pelo usuário
        OutlinedButton(
            onClick = onOpenCustom,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Create Custom Timer")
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

    runningInterval?.let { preset ->
        IntervalRunnerDialog(
            preset = preset,
            onDismiss = { runningInterval = null },
        )
    }

    editingPreset?.let { preset ->
        IntervalPresetEditorDialog(
            initialPreset = preset,
            onSave = { saved ->
                onUpsertIntervalPreset(saved)
                editingPreset = null
            },
            onDismiss = { editingPreset = null },
        )
    }
}

@Composable
private fun IntervalRunnerDialog(
    preset: IntervalPreset,
    onDismiss: () -> Unit,
) {
    var currentRound by remember(preset.id) { mutableIntStateOf(1) }
    var isWork by remember(preset.id) { mutableStateOf(true) }
    var secondsLeft by remember(preset.id) { mutableIntStateOf(preset.workSeconds) }
    var running by remember(preset.id) { mutableStateOf(true) }
    var finished by remember(preset.id) { mutableStateOf(false) }

    LaunchedEffect(running, isWork, currentRound, finished) {
        if (!running || finished) return@LaunchedEffect
        while (running && !finished) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft--
            } else if (isWork) {
                if (preset.restSeconds > 0 && currentRound < preset.rounds) {
                    isWork = false
                    secondsLeft = preset.restSeconds
                } else if (currentRound < preset.rounds) {
                    currentRound++
                    secondsLeft = preset.workSeconds
                } else {
                    finished = true
                    running = false
                    secondsLeft = 0
                }
            } else {
                if (currentRound < preset.rounds) {
                    currentRound++
                    isWork = true
                    secondsLeft = preset.workSeconds
                } else {
                    finished = true
                    running = false
                    secondsLeft = 0
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(preset.name) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = when {
                        finished -> appString(R.string.interval_done)
                        isWork -> appString(R.string.interval_phase_work, currentRound, preset.rounds)
                        else -> appString(R.string.interval_phase_rest, currentRound, preset.rounds)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isWork) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = ClockEngine.formatTimerMillis(secondsLeft * 1000L),
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        confirmButton = {
            if (!finished) {
                Button(onClick = { running = !running }) {
                    Text(appString(if (running) R.string.btn_pause else R.string.btn_resume))
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            }
        },
        dismissButton = {
            if (!finished) {
                TextButton(onClick = onDismiss) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            }
        },
    )
}

@Composable
private fun IntervalPresetEditorDialog(
    initialPreset: IntervalPreset,
    onSave: (IntervalPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialPreset.name) }
    var workText by remember { mutableStateOf(initialPreset.workSeconds.toString()) }
    var restText by remember { mutableStateOf(initialPreset.restSeconds.toString()) }
    var roundsText by remember { mutableStateOf(initialPreset.rounds.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_interval_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appString(R.string.field_interval_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workText,
                        onValueChange = { workText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_work_sec)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.field_rest_sec)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = roundsText,
                    onValueChange = { roundsText = it.filter(Char::isDigit) },
                    label = { Text(appString(R.string.field_rounds)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialPreset.copy(
                            name = name.trim(),
                            workSeconds = (workText.toIntOrNull() ?: 45).coerceIn(5, 7200),
                            restSeconds = (restText.toIntOrNull() ?: 15).coerceIn(0, 3600),
                            rounds = (roundsText.toIntOrNull() ?: 4).coerceIn(1, 30),
                        ),
                    )
                },
                enabled = name.isNotBlank(),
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
    alarmGroups: List<KrillionFilterItem>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit,
) {
    var hourText by remember { mutableStateOf(initialAlarm.hour.toString()) }
    var minuteText by remember { mutableStateOf("%02d".format(initialAlarm.minute)) }
    var label by remember { mutableStateOf(initialAlarm.label) }
    var repeatDays by remember { mutableStateOf(initialAlarm.repeatDays) }
    var groupId by remember { mutableStateOf(initialAlarm.groupId) }
    var requireMathChallenge by remember { mutableStateOf(initialAlarm.requireMathChallenge) }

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
                if (alarmGroups.isNotEmpty()) {
                    Text(
                        text = appString(R.string.field_alarm_group),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = groupId == null,
                            onClick = { groupId = null },
                            label = { Text(appString(R.string.group_none)) },
                        )
                        alarmGroups.forEach { grp ->
                            FilterChip(
                                selected = groupId == grp.id,
                                onClick = { groupId = grp.id },
                                label = { Text(grp.label) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(appString(R.string.field_math_challenge), modifier = Modifier.weight(1f))
                    KrillionSwitch(checked = requireMathChallenge, onCheckedChange = { requireMathChallenge = it })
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
                            groupId = groupId,
                            requireMathChallenge = requireMathChallenge,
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

/**
 * Tela completa do Guia de Ciclos do Sono com horários calculados, recomendações por faixa
 * etária baseadas em consenso científico e dicas práticas com referências de estudos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepCycleGuideScreen(
    wakeHour: Int,
    wakeMinute: Int,
    onBack: () -> Unit,
) {
    val appResources = LocalAppResources.current
    val sleepCycles = remember(wakeHour, wakeMinute) {
        ClockEngine.calculateSleepCycles(wakeHour, wakeMinute)
    }
    val wakeText = "%02d:%02d".format(wakeHour, wakeMinute)

    val ageBrackets = listOf(
        R.string.sleep_age_children_title to R.string.sleep_age_children_range,
        R.string.sleep_age_teens_title to R.string.sleep_age_teens_range,
        R.string.sleep_age_young_title to R.string.sleep_age_young_range,
        R.string.sleep_age_adults_title to R.string.sleep_age_adults_range,
        R.string.sleep_age_older_title to R.string.sleep_age_older_range,
    )

    val tips = listOf(
        Triple(Icons.Outlined.Thermostat, R.string.sleep_tip_1_title, R.string.sleep_tip_1_body),
        Triple(Icons.Outlined.WbSunny, R.string.sleep_tip_2_title, R.string.sleep_tip_2_body),
        Triple(Icons.Outlined.Coffee, R.string.sleep_tip_3_title, R.string.sleep_tip_3_body),
        Triple(Icons.Outlined.Schedule, R.string.sleep_tip_4_title, R.string.sleep_tip_4_body),
        Triple(Icons.Outlined.EditNote, R.string.sleep_tip_5_title, R.string.sleep_tip_5_body),
        Triple(Icons.Outlined.Bedtime, R.string.sleep_tip_6_title, R.string.sleep_tip_6_body),
        Triple(Icons.Outlined.NoDrinks, R.string.sleep_tip_7_title, R.string.sleep_tip_7_body),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_back))
                    }
                },
                title = { Text(appString(R.string.section_sleep_cycles)) },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Card principal com horários de deitar calculados
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SunMoonAnimatedIcon(hour = wakeHour, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appResources.getString(R.string.sleep_wake_target, wakeText),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = appString(R.string.sleep_intro_science),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        sleepCycles.forEach { (cycles, h, m) ->
                            val isOptimal = cycles == 5 || cycles == 6
                            val totalHoursText = if ((cycles * 90) % 60 == 0) {
                                "${(cycles * 90) / 60}h"
                            } else {
                                "${(cycles * 90) / 60}h30"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isOptimal) 1.5.dp else 1.dp,
                                    color = if (isOptimal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = appResources.getString(
                                                R.string.sleep_cycle_row_detail,
                                                cycles,
                                                totalHoursText,
                                                "%02d:%02d".format(h, m),
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (isOptimal) {
                                            Text(
                                                text = appString(R.string.sleep_cycle_optimal),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Bedtime,
                                        contentDescription = null,
                                        tint = if (isOptimal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sono recomendado por faixa etária (consenso científico)
            item {
                KrillionSectionHeader(title = appString(R.string.sleep_age_section_title))
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = appString(R.string.sleep_age_science_source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ageBrackets.forEach { (titleRes, rangeRes) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = appString(titleRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = appString(rangeRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = appString(R.string.sleep_meta_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Dicas baseadas em evidência para dormir melhor e mais rápido
            item {
                KrillionSectionHeader(title = appString(R.string.sleep_tips_section_title))
            }
            items(items = tips, key = { it.second }) { (icon, titleRes, bodyRes) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp).padding(top = 2.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = appString(titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(bodyRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
