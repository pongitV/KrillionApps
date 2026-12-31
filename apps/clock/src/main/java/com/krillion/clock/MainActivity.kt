package com.krillion.clock

import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.AlarmClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.clock.alarm.AlarmScheduler
import com.krillion.clock.data.ClockRepository
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.CountdownTimerItem
import com.krillion.clock.model.StopwatchLap
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/**
 * Activity principal do Krillion Clock com relógios mundiais, alarmes reais, múltiplos timers e cronômetro.
 */
class MainActivity : KrillionActivity() {
    private var pendingClockIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        if (isAssistantClockIntent(intent)) {
            pendingClockIntent = intent
        }
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (isAssistantClockIntent(intent)) {
            pendingClockIntent = intent
        }
    }

    private fun isAssistantClockIntent(intent: Intent?): Boolean {
        return when (intent?.action) {
            AlarmClock.ACTION_SET_ALARM,
            AlarmClock.ACTION_SET_TIMER,
            AlarmClock.ACTION_SHOW_ALARMS,
            AlarmClock.ACTION_SHOW_TIMERS,
            -> true
            else -> false
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { ClockRepository(applicationContext) }
        val database by repository.database.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()

        // Estados elevados acima do hostContent para sincronizar as camadas da transição líquida
        var selectedTab by rememberSaveable { mutableStateOf(ClockTab.CLOCK) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var selectedAlarmGroupId by rememberSaveable { mutableStateOf<String?>(null) }

        var currentTime by remember { mutableStateOf(ZonedDateTime.now()) }
        val timers = rememberSaveable(
            saver = listSaver<SnapshotStateList<CountdownTimerItem>, Any>(
                save = { items ->
                    listOf(SystemClock.elapsedRealtime()) + items.flatMap {
                        listOf(it.id, it.label, it.totalMillis, it.remainingMillis, it.isRunning)
                    }
                },
                restore = { values ->
                    val elapsed = (SystemClock.elapsedRealtime() - values.first() as Long).coerceAtLeast(0L)
                    mutableStateListOf<CountdownTimerItem>().apply {
                        values.drop(1).chunked(5).forEach { row ->
                            val running = row[4] as Boolean
                            val remaining = row[3] as Long
                            // Um último tick entrega o aviso de um timer que venceu na rotação.
                            add(CountdownTimerItem(row[0] as String, row[1] as String, row[2] as Long,
                                if (running) (remaining - elapsed).coerceAtLeast(1L) else remaining, running))
                        }
                    }
                },
            ),
        ) { mutableStateListOf<CountdownTimerItem>() }
        var finishedTimerAlert by remember { mutableStateOf<CountdownTimerItem?>(null) }

        var stopwatchRunning by rememberSaveable { mutableStateOf(false) }
        var stopwatchAccumulatedMs by rememberSaveable { mutableLongStateOf(0L) }
        var stopwatchStartElapsedMs by rememberSaveable { mutableLongStateOf(0L) }
        var stopwatchDisplayMs by rememberSaveable { mutableLongStateOf(0L) }
        val stopwatchLaps = rememberSaveable(
            saver = listSaver<SnapshotStateList<StopwatchLap>, Long>(
                save = { laps -> laps.flatMap { listOf(it.index.toLong(), it.lapMillis, it.totalMillis) } },
                restore = { values ->
                    mutableStateListOf<StopwatchLap>().apply {
                        values.chunked(3).forEach { add(StopwatchLap(it[0].toInt(), it[1], it[2])) }
                    }
                },
            ),
        ) { mutableStateListOf<StopwatchLap>() }

        // Sincroniza alarmes agendados ao abrir o aplicativo
        LaunchedEffect(Unit) {
            AlarmScheduler.rescheduleAll(applicationContext, database.alarms)
        }

        // Trata intents de assistente (SET_ALARM, SET_TIMER, SHOW_ALARMS, SHOW_TIMERS)
        LaunchedEffect(pendingClockIntent) {
            val req = pendingClockIntent ?: return@LaunchedEffect
            pendingClockIntent = null
            when (req.action) {
                AlarmClock.ACTION_SET_ALARM -> {
                    val hour = req.getIntExtra(AlarmClock.EXTRA_HOUR, -1)
                    val minute = req.getIntExtra(AlarmClock.EXTRA_MINUTES, 0).coerceIn(0, 59)
                    val label = req.getStringExtra(AlarmClock.EXTRA_MESSAGE).orEmpty()
                    val vibrate = req.getBooleanExtra(AlarmClock.EXTRA_VIBRATE, true)
                    val skipUi = req.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    if (hour in 0..23) {
                        repository.upsertAlarm(
                            AlarmItem(
                                hour = hour,
                                minute = minute,
                                label = label,
                                vibrate = vibrate,
                                enabled = true,
                            ),
                        )
                    }
                    selectedTab = ClockTab.ALARMS
                    if (skipUi) finish()
                }

                AlarmClock.ACTION_SHOW_ALARMS -> selectedTab = ClockTab.ALARMS

                AlarmClock.ACTION_SET_TIMER -> {
                    val seconds = req.getIntExtra(AlarmClock.EXTRA_LENGTH, -1)
                    val label = req.getStringExtra(AlarmClock.EXTRA_MESSAGE).orEmpty().ifBlank { "Timer" }
                    val skipUi = req.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    if (seconds > 0) {
                        val totalMs = seconds.toLong() * 1000L
                        timers.add(
                            0,
                            CountdownTimerItem(
                                label = label,
                                totalMillis = totalMs,
                                remainingMillis = totalMs,
                                isRunning = true,
                            ),
                        )
                    }
                    selectedTab = ClockTab.TIMER
                    if (skipUi) finish()
                }

                AlarmClock.ACTION_SHOW_TIMERS -> selectedTab = ClockTab.TIMER
            }
        }

        // Relógio principal atualizado uma vez por segundo para digital, analógico e fuso mundial
        LaunchedEffect(Unit) {
            while (true) {
                currentTime = ZonedDateTime.now()
                delay(1000L)
            }
        }

        // Tick de múltiplos temporizadores ativos em memória com alerta sonoro ao concluir
        val anyTimerRunning = timers.any { it.isRunning && it.remainingMillis > 0L }
        LaunchedEffect(anyTimerRunning) {
            if (!anyTimerRunning) return@LaunchedEffect
            var lastTick = SystemClock.elapsedRealtime()
            while (true) {
                delay(100L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastTick).coerceAtLeast(0L)
                lastTick = now
                for (index in timers.indices) {
                    val item = timers[index]
                    if (item.isRunning && item.remainingMillis > 0L) {
                        val next = (item.remainingMillis - delta).coerceAtLeast(0L)
                        val updated = item.copy(
                            remainingMillis = next,
                            isRunning = next > 0L,
                        )
                        timers[index] = updated
                        if (next == 0L) {
                            finishedTimerAlert = updated
                        }
                    }
                }
                if (timers.none { it.isRunning }) break
            }
        }

        // Tick de alta precisão do cronômetro usando SystemClock.elapsedRealtime
        LaunchedEffect(stopwatchRunning) {
            if (!stopwatchRunning) {
                stopwatchDisplayMs = stopwatchAccumulatedMs
                return@LaunchedEffect
            }
            while (stopwatchRunning) {
                stopwatchDisplayMs = stopwatchAccumulatedMs +
                    (SystemClock.elapsedRealtime() - stopwatchStartElapsedMs).coerceAtLeast(0L)
                delay(40L)
            }
        }

        hostContent {
            ClockApp(
                appState = appState,
                database = database,
                currentTime = currentTime,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                selectedAlarmGroupId = selectedAlarmGroupId,
                onSelectAlarmGroupId = { selectedAlarmGroupId = it },
                timers = timers,
                finishedTimerAlert = finishedTimerAlert,
                onDismissTimerAlert = { finishedTimerAlert = null },
                stopwatchRunning = stopwatchRunning,
                stopwatchElapsedMs = stopwatchDisplayMs,
                stopwatchLaps = stopwatchLaps,
                onUpsertAlarm = { alarm -> coroutineScope.launch { repository.upsertAlarm(alarm) } },
                onToggleAlarm = { id -> coroutineScope.launch { repository.toggleAlarm(id) } },
                onDeleteAlarm = { id -> coroutineScope.launch { repository.deleteAlarm(id) } },
                onSetUse24HourFormat = { use24h ->
                    coroutineScope.launch { repository.setUse24HourFormat(use24h) }
                },
                onSetAlarmScreenSolidBg = { solid ->
                    coroutineScope.launch { repository.setAlarmScreenSolidBg(solid) }
                },
                onAddWorldClock = { zoneId, label ->
                    coroutineScope.launch { repository.addWorldClock(zoneId, label) }
                },
                onRemoveWorldClock = { id ->
                    coroutineScope.launch { repository.removeWorldClock(id) }
                },
                onCreateAlarmGroup = { label, rule ->
                    coroutineScope.launch { repository.createAlarmGroup(label, rule) }
                },
                onUpdateAlarmGroup = { id, label, rule ->
                    coroutineScope.launch { repository.updateAlarmGroup(id, label, rule) }
                },
                onDeleteAlarmGroup = { id ->
                    if (selectedAlarmGroupId == id) selectedAlarmGroupId = null
                    coroutineScope.launch { repository.deleteAlarmGroup(id) }
                },
                onMoveAlarmGroup = { id, delta ->
                    coroutineScope.launch { repository.moveAlarmGroup(id, delta) }
                },
                onResetDefaultAlarmGroups = {
                    coroutineScope.launch { repository.resetDefaultAlarmGroups() }
                },
                onToggleGroupAlarms = { groupId, enabled ->
                    coroutineScope.launch { repository.toggleGroupAlarms(groupId, enabled) }
                },
                onUpsertIntervalPreset = { preset ->
                    coroutineScope.launch { repository.upsertIntervalPreset(preset) }
                },
                onDeleteIntervalPreset = { id ->
                    coroutineScope.launch { repository.deleteIntervalPreset(id) }
                },
                onAddTimer = { totalMs, label ->
                    timers.add(
                        0,
                        CountdownTimerItem(
                            label = label,
                            totalMillis = totalMs,
                            remainingMillis = totalMs,
                            isRunning = true,
                        ),
                    )
                },
                onToggleTimer = { id ->
                    val idx = timers.indexOfFirst { it.id == id }
                    if (idx >= 0) {
                        val item = timers[idx]
                        if (item.remainingMillis > 0L) {
                            timers[idx] = item.copy(isRunning = !item.isRunning)
                        }
                    }
                },
                onResetTimer = { id ->
                    val idx = timers.indexOfFirst { it.id == id }
                    if (idx >= 0) {
                        val item = timers[idx]
                        timers[idx] = item.copy(remainingMillis = item.totalMillis, isRunning = false)
                    }
                },
                onPlusOneMinuteTimer = { id ->
                    val idx = timers.indexOfFirst { it.id == id }
                    if (idx >= 0) {
                        val item = timers[idx]
                        val wasFinished = item.remainingMillis <= 0L
                        timers[idx] = item.copy(
                            totalMillis = item.totalMillis + 60_000L,
                            remainingMillis = item.remainingMillis + 60_000L,
                            isRunning = item.isRunning || wasFinished,
                        )
                    }
                },
                onDeleteTimer = { id -> timers.removeAll { it.id == id } },
                onStartPauseStopwatch = {
                    if (stopwatchRunning) {
                        val total = stopwatchAccumulatedMs +
                            (SystemClock.elapsedRealtime() - stopwatchStartElapsedMs).coerceAtLeast(0L)
                        stopwatchAccumulatedMs = total
                        stopwatchDisplayMs = total
                        stopwatchRunning = false
                    } else {
                        stopwatchStartElapsedMs = SystemClock.elapsedRealtime()
                        stopwatchRunning = true
                    }
                },
                onLapStopwatch = {
                    val total = if (stopwatchRunning) {
                        stopwatchAccumulatedMs +
                            (SystemClock.elapsedRealtime() - stopwatchStartElapsedMs).coerceAtLeast(0L)
                    } else {
                        stopwatchAccumulatedMs
                    }
                    val prevTotal = stopwatchLaps.firstOrNull()?.totalMillis ?: 0L
                    val lapMs = (total - prevTotal).coerceAtLeast(0L)
                    stopwatchLaps.add(
                        0,
                        StopwatchLap(
                            index = stopwatchLaps.size + 1,
                            lapMillis = lapMs,
                            totalMillis = total,
                        ),
                    )
                },
                onResetStopwatch = {
                    stopwatchRunning = false
                    stopwatchAccumulatedMs = 0L
                    stopwatchStartElapsedMs = 0L
                    stopwatchDisplayMs = 0L
                    stopwatchLaps.clear()
                },
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { raw -> repository.importBackupJson(raw) },
            )
        }
    }
}
