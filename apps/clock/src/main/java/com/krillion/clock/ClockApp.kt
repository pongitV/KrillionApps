package com.krillion.clock

import com.krillion.clock.ui.*

import android.Manifest
import android.content.Intent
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
import androidx.compose.material.icons.outlined.AlarmOn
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
import androidx.compose.material.icons.outlined.Palette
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
import androidx.compose.material3.HorizontalDivider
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
import com.krillion.clock.alarm.AlarmRingActivity
import com.krillion.clock.alarm.AlarmScheduler
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockEngine
import com.krillion.clock.model.CountdownTimerItem
import com.krillion.clock.model.IntervalPreset
import com.krillion.clock.model.StopwatchLap
import com.krillion.clock.ui.AnalogClockCanvas
import com.krillion.clock.ui.SleepingShrimpBedIcon
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionAppScaffold
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionModalSheet
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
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
    onSetAlarmScreenSolidBg: (Boolean) -> Unit,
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

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = onExportBackupJson,
        onImportJson = onImportBackupJson,
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.backup_exported else R.string.backup_failed))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.backup_imported else R.string.backup_failed))
        },
    )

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
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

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

    val navItems = ClockTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }
    KrillionAppScaffold(
        showNavigation = !showSettingsScreen,
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(ClockTab.entries[idx]) },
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
        floatingActionButton = {
            if (!showSettingsScreen && selectedTab != ClockTab.STOPWATCH) {
                KrillionPrimaryFab(
                    icon = Icons.Outlined.Add,
                    contentDescription = appString(R.string.cd_add_alarm),
                    onClick = {
                        when (selectedTab) {
                            ClockTab.CLOCK -> showTimezoneDialog = true
                            ClockTab.ALARMS -> editingAlarm = AlarmItem(hour = 7, minute = 0, groupId = selectedAlarmGroupId)
                            ClockTab.TIMER -> showCustomTimerDialog = true
                            ClockTab.STOPWATCH -> Unit
                        }
                    },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        KrillionTabTransition(
            targetState = if (showSettingsScreen) null else selectedTab,
            modifier = Modifier.fillMaxSize(),
        ) { activeTab ->
        if (activeTab == null) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                showBatteryOptimizationOption = true,
                extraSections = {
                    KrillionSettingsGroupRows(title = appString(R.string.section_clock_prefs)) {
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
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_alarm_solid_bg_title),
                            subtitle = appString(
                                if (database.alarmScreenSolidBg) R.string.pref_alarm_solid_bg_on else R.string.pref_alarm_solid_bg_off,
                            ),
                            icon = Icons.Outlined.Palette,
                            onClick = { onSetAlarmScreenSolidBg(!database.alarmScreenSolidBg) },
                            trailingContent = {
                                KrillionSwitch(
                                    checked = database.alarmScreenSolidBg,
                                    onCheckedChange = onSetAlarmScreenSolidBg,
                                )
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        KrillionPreferenceRow(
                            title = appString(R.string.pref_test_alarm_title),
                            subtitle = appString(R.string.pref_test_alarm_sub),
                            icon = Icons.Outlined.AlarmOn,
                            onClick = {
                                val testIntent = Intent(context, AlarmRingActivity::class.java).apply {
                                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, "preview_test")
                                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, appResources.getString(R.string.pref_test_alarm_label))
                                    putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, currentTime.hour)
                                    putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, false)
                                }
                                context.startActivity(testIntent)
                            },
                        )
                    }
                    KrillionBackupSection(
                        onExportClick = { backupLaunchers.launchExport("krillion-clock-backup.json") },
                        onImportClick = { backupLaunchers.launchImport() },
                    )
                    KrillionSettingsGroup(title = appString(R.string.tab_stopwatch)) {
                        OutlinedButton(
                            onClick = { exportLapsCsvLauncher.launch("krillion-stopwatch-laps.csv") },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_export_csv))
                        }
                    }
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())

            when (activeTab) {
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
                    onRoutine = { bed, wake ->
                        ensureAlarmNotificationPermission()
                        onUpsertAlarm(bed)
                        onUpsertAlarm(wake)
                    },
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
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp)),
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
    onRoutine: (AlarmItem, AlarmItem) -> Unit,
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
        var showRoutine by remember { mutableStateOf(false) }
        if (showRoutine) SleepRoutine(alarms, wakeHour, wakeMin, { showRoutine = false }) { bed, wake ->
            onRoutine(bed, wake)
            showRoutine = false
        }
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
                SleepingShrimpBedIcon(size = 52.dp)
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

        androidx.compose.material3.TextButton(onClick = { showRoutine = true }, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(appString(R.string.routine))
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
                contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp)),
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
            Text(appString(R.string.btn_create_custom_timer))
        }

        if (timers.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.HourglassEmpty,
                title = appString(R.string.empty_timers_title),
                subtitle = appString(R.string.empty_timers_sub),
            )
        } else {
            LazyColumn(
                contentPadding = krillionListPaddingWithDock(PaddingValues(bottom = 84.dp)),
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
