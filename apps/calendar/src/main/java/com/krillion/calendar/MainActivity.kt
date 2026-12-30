package com.krillion.calendar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.calendar.alarm.CalendarReminderScheduler
import com.krillion.calendar.data.CalendarRepository
import com.krillion.calendar.data.DeviceCalendarWriter
import com.krillion.calendar.data.DeviceDeleteOutcome
import com.krillion.calendar.model.CalendarEvent
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Activity principal do Krillion Calendar herdando splash, tema AMOLED/Claro e persistência local.
 */
class MainActivity : KrillionActivity() {
    companion object {
        const val EXTRA_OPEN_DATE_EPOCH_DAY = "com.krillion.calendar.EXTRA_OPEN_DATE_EPOCH_DAY"
        const val EXTRA_CREATE_EVENT = "com.krillion.calendar.EXTRA_CREATE_EVENT"
    }

    private var pendingOpenDateEpoch by mutableStateOf<Long?>(null)
    private var pendingCreateEvent by mutableStateOf(false)
    private var pendingIcsUri by mutableStateOf<Uri?>(null)
    private var pendingPrefillEvent by mutableStateOf<CalendarEvent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        extractWidgetExtras(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractWidgetExtras(intent)
    }

    private fun extractWidgetExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.hasExtra(EXTRA_OPEN_DATE_EPOCH_DAY)) {
            pendingOpenDateEpoch = intent.getLongExtra(EXTRA_OPEN_DATE_EPOCH_DAY, LocalDate.now().toEpochDay())
        }
        if (intent.getBooleanExtra(EXTRA_CREATE_EVENT, false)) {
            pendingCreateEvent = true
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.data?.let { pendingIcsUri = it }
            }
            Intent.ACTION_INSERT -> {
                val beginMs = intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1L)
                val allDay = intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)
                val zone = ZoneId.systemDefault()
                val zdt = if (beginMs > 0L) {
                    Instant.ofEpochMilli(beginMs).atZone(zone)
                } else {
                    LocalDate.now().atTime(9, 0).atZone(zone)
                }
                pendingPrefillEvent = CalendarEvent(
                    title = intent.getStringExtra(CalendarContract.Events.TITLE).orEmpty(),
                    description = intent.getStringExtra(CalendarContract.Events.DESCRIPTION).orEmpty(),
                    location = intent.getStringExtra(CalendarContract.Events.EVENT_LOCATION).orEmpty(),
                    dateEpochDay = zdt.toLocalDate().toEpochDay(),
                    startMinute = zdt.hour * 60 + zdt.minute,
                    endMinute = (zdt.hour * 60 + zdt.minute + 60).coerceAtMost(23 * 60 + 59),
                    allDay = allDay,
                    categoryId = "personal",
                )
            }
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { CalendarRepository(applicationContext) }
        val database by repository.database.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()

        val initialDate = remember { LocalDate.now() }
        var selectedTab by rememberSaveable { mutableStateOf(CalendarTab.MONTH) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var currentMonthEpoch by rememberSaveable { mutableStateOf(initialDate.withDayOfMonth(1).toEpochDay()) }
        var selectedDateEpoch by rememberSaveable { mutableStateOf(initialDate.toEpochDay()) }
        var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
        var showWeekNumbers by rememberSaveable { mutableStateOf(false) }
        var agendaQuery by rememberSaveable { mutableStateOf("") }

        val visibleMonth = remember(currentMonthEpoch) {
            val d = LocalDate.ofEpochDay(currentMonthEpoch)
            YearMonth.of(d.year, d.monthValue)
        }
        val selectedDate = remember(selectedDateEpoch) { LocalDate.ofEpochDay(selectedDateEpoch) }

        LaunchedEffect(Unit) {
            CalendarReminderScheduler.rescheduleAll(applicationContext, database.events)
        }

        LaunchedEffect(pendingOpenDateEpoch) {
            val epoch = pendingOpenDateEpoch ?: return@LaunchedEffect
            val date = LocalDate.ofEpochDay(epoch)
            selectedDateEpoch = epoch
            currentMonthEpoch = date.withDayOfMonth(1).toEpochDay()
            showSettingsScreen = false
            pendingOpenDateEpoch = null
        }

        hostContent {
            CalendarApp(
                appState = appState,
                database = database,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                visibleMonth = visibleMonth,
                onChangeMonth = { ym -> currentMonthEpoch = ym.atDay(1).toEpochDay() },
                selectedDate = selectedDate,
                onSelectDate = { d -> selectedDateEpoch = d.toEpochDay() },
                selectedCategoryId = selectedCategoryId,
                onSelectCategoryId = { selectedCategoryId = it },
                showWeekNumbers = showWeekNumbers,
                onToggleWeekNumbers = { showWeekNumbers = !showWeekNumbers },
                agendaQuery = agendaQuery,
                onAgendaQueryChange = { agendaQuery = it },
                openNewEventRequest = pendingCreateEvent,
                onConsumeNewEventRequest = { pendingCreateEvent = false },
                pendingIcsUri = pendingIcsUri,
                onConsumePendingIcsUri = { pendingIcsUri = null },
                pendingPrefillEvent = pendingPrefillEvent,
                onConsumePendingPrefillEvent = { pendingPrefillEvent = null },
                onUpsertEvent = { event ->
                    val hasWrite = androidx.core.content.ContextCompat.checkSelfPermission(
                        applicationContext,
                        android.Manifest.permission.WRITE_CALENDAR,
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                    if (event.id.startsWith("gcal_")) {
                        if (!hasWrite || event.deviceEventId == null) {
                            false
                        } else {
                            val ok = DeviceCalendarWriter.updateEvent(applicationContext, event.deviceEventId, event)
                            com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                            ok
                        }
                    } else if (event.deviceCalendarId != null) {
                        if (!hasWrite) {
                            false
                        } else if (event.deviceEventId != null) {
                            DeviceCalendarWriter.updateEvent(applicationContext, event.deviceEventId, event)
                            repository.upsertEvent(event)
                            com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                            true
                        } else {
                            val res = DeviceCalendarWriter.insertEvent(
                                context = applicationContext,
                                event = event,
                                preferredCalendarId = event.deviceCalendarId,
                            )
                            if (res == null) {
                                false
                            } else {
                                repository.upsertEvent(
                                    event.copy(
                                        deviceEventId = res.eventId,
                                        deviceCalendarId = res.calendarId,
                                        sourceAccountKey = "${res.accountType}|${res.accountName}",
                                    ),
                                )
                                com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                                true
                            }
                        }
                    } else {
                        repository.upsertEvent(
                            event.copy(
                                deviceEventId = null,
                                deviceCalendarId = null,
                                sourceAccountKey = "",
                            ),
                        )
                        com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                        true
                    }
                },
                onDeleteEvent = { event ->
                    val hasWrite = androidx.core.content.ContextCompat.checkSelfPermission(
                        applicationContext,
                        android.Manifest.permission.WRITE_CALENDAR,
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                    if (event.id.startsWith("gcal_")) {
                        when {
                            event.isReadOnly -> CalendarDeleteResult.READ_ONLY
                            !hasWrite -> CalendarDeleteResult.NEED_WRITE_PERMISSION
                            event.deviceEventId == null -> CalendarDeleteResult.FAILED
                            else -> when (DeviceCalendarWriter.deleteEvent(applicationContext, event.deviceEventId)) {
                                DeviceDeleteOutcome.DELETED -> {
                                    com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                                    CalendarDeleteResult.DELETED
                                }
                                DeviceDeleteOutcome.READ_ONLY -> CalendarDeleteResult.READ_ONLY
                                DeviceDeleteOutcome.FAILED -> CalendarDeleteResult.FAILED
                            }
                        }
                    } else {
                        if (hasWrite && event.deviceEventId != null) {
                            DeviceCalendarWriter.deleteEvent(applicationContext, event.deviceEventId)
                        }
                        repository.deleteEvent(event.id)
                        com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(applicationContext)
                        CalendarDeleteResult.DELETED
                    }
                },
                onCreateFilter = { label, rule -> coroutineScope.launch { repository.createFilter(label, rule) } },
                onUpdateFilter = { id, label, rule -> coroutineScope.launch { repository.updateFilter(id, label, rule) } },
                onDeleteFilter = { id -> coroutineScope.launch { repository.deleteFilter(id) } },
                onMoveFilter = { id, delta -> coroutineScope.launch { repository.moveFilter(id, delta) } },
                onResetDefaultFilters = { coroutineScope.launch { repository.resetDefaultFilters() } },
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { raw -> repository.importBackupJson(raw) },
                onExportIcs = { repository.exportAllIcs() },
                onImportIcs = { raw -> repository.importIcs(raw) },
            )
        }
    }
}
