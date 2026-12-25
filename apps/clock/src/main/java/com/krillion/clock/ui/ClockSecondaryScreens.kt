package com.krillion.clock.ui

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
import com.krillion.core.designsystem.components.KrillionModalSheet
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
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
import com.krillion.clock.*
import com.krillion.clock.R

@Composable
internal fun IntervalRunnerDialog(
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
internal fun IntervalPresetEditorDialog(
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
internal fun StopwatchTab(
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
internal fun TimezonePickerDialog(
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
internal fun AlarmEditorDialog(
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

    KrillionModalSheet(
        title = appString(if (isNew) R.string.dialog_new_alarm else R.string.dialog_edit_alarm),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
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
    ) {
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
}

@Composable
internal fun CustomTimerDialog(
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
internal fun SleepCycleGuideScreen(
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
