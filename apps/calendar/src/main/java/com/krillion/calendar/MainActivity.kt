package com.krillion.calendar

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
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * Activity principal do Krillion Calendar herdando splash, tema AMOLED/Claro e persistência local.
 */
class MainActivity : KrillionActivity() {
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
                onUpsertEvent = { event ->
                    coroutineScope.launch {
                        repository.upsertEvent(event)
                        val prefs = getSharedPreferences("krillion_calendar_prefs", MODE_PRIVATE)
                        if (prefs.getBoolean("write_device_calendar", false)) {
                            DeviceCalendarWriter.insertEvent(applicationContext, event)
                        }
                    }
                },
                onDeleteEvent = { id -> coroutineScope.launch { repository.deleteEvent(id) } },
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
