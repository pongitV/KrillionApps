package com.krillion.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.krillion.calendar.data.DeviceCalendarAccountInfo
import com.krillion.calendar.data.DeviceCalendarInfo
import com.krillion.calendar.data.DeviceCalendarReader
import com.krillion.calendar.data.KrillionTasksCalendarReader
import com.krillion.calendar.model.WorldHolidayEngine
import com.krillion.core.common.KrillionTasksCalendarContract
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionPermissionCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.calendar.model.CalendarDatabase
import com.krillion.calendar.model.CalendarEngine
import com.krillion.calendar.model.CalendarEvent
import com.krillion.calendar.model.CalendarOccurrence
import com.krillion.calendar.model.CalendarSearchEngine
import com.krillion.calendar.model.EventRecurrence
import com.krillion.calendar.model.TimelineGridEngine
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionToggleRow
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.KrillionModalSheet
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class CalendarDeleteResult {
    DELETED,
    NEED_WRITE_PERMISSION,
    READ_ONLY,
    FAILED,
}

enum class CalendarTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    MONTH(R.string.tab_month, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    WEEK(R.string.tab_week, Icons.Rounded.ViewWeek, Icons.Outlined.ViewWeek),
    AGENDA(R.string.tab_agenda, Icons.Rounded.ViewAgenda, Icons.Outlined.ViewAgenda),
}

/**
 * Interface principal do Krillion Calendar com visão mensal, semanal, agenda, filtros e `.ics`.
 */
@Composable
fun CalendarApp(
    appState: KrillionAppState,
    database: CalendarDatabase,
    selectedTab: CalendarTab,
    onSelectTab: (CalendarTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    visibleMonth: YearMonth,
    onChangeMonth: (YearMonth) -> Unit,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    selectedCategoryId: String?,
    onSelectCategoryId: (String?) -> Unit,
    showWeekNumbers: Boolean,
    onToggleWeekNumbers: () -> Unit,
    agendaQuery: String,
    onAgendaQueryChange: (String) -> Unit,
    openNewEventRequest: Boolean = false,
    onConsumeNewEventRequest: () -> Unit = {},
    pendingIcsUri: Uri? = null,
    onConsumePendingIcsUri: () -> Unit = {},
    pendingPrefillEvent: CalendarEvent? = null,
    onConsumePendingPrefillEvent: () -> Unit = {},
    onUpsertEvent: suspend (CalendarEvent) -> Boolean,
    onDeleteEvent: suspend (CalendarEvent) -> CalendarDeleteResult,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
    onExportIcs: suspend () -> String,
    onImportIcs: suspend (String) -> Int,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    LaunchedEffect(openNewEventRequest) {
        if (openNewEventRequest) {
            editingEvent = CalendarEvent(
                title = "",
                dateEpochDay = selectedDate.toEpochDay(),
                categoryId = selectedCategoryId ?: database.filters.firstOrNull()?.id ?: "personal",
            )
            onConsumeNewEventRequest()
        }
    }
    LaunchedEffect(pendingPrefillEvent) {
        val prefill = pendingPrefillEvent ?: return@LaunchedEffect
        editingEvent = prefill
        onSelectDate(LocalDate.ofEpochDay(prefill.dateEpochDay))
        onShowSettingsScreen(false)
        onConsumePendingPrefillEvent()
    }
    var searchExpanded by remember { mutableStateOf(false) }
    var pendingDeleteEvent by remember { mutableStateOf<CalendarEvent?>(null) }
    var threeDayView by remember { mutableStateOf(false) }

    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "calendar") }
    var holidayCountry by remember { mutableStateOf(viewPrefsRepo.getString("holiday_country", "BR").ifBlank { "BR" }) }
    var holidayBrState by remember { mutableStateOf(viewPrefsRepo.getString("holiday_br_state", "ALL").ifBlank { "ALL" }) }

    val calPrefs = remember { context.getSharedPreferences("krillion_calendar_prefs", android.content.Context.MODE_PRIVATE) }
    var disabledAccounts by remember { mutableStateOf(DeviceCalendarReader.readDisabledAccountKeys(context)) }
    var disabledCalendarIds by remember { mutableStateOf(DeviceCalendarReader.readDisabledCalendarIds(context)) }
    var showBuiltinHolidays by remember { mutableStateOf(calPrefs.getBoolean("show_builtin_holidays", true)) }
    var pendingDeleteAfterPerm by remember { mutableStateOf<CalendarEvent?>(null) }
    var pendingSaveAfterPerm by remember { mutableStateOf<CalendarEvent?>(null) }
    var selectedAccountForSheet by remember { mutableStateOf<DeviceCalendarAccountInfo?>(null) }
    var deviceSyncTick by remember { mutableStateOf(0) }
    var tasksSyncTick by remember { mutableStateOf(0) }

    var hasCalendarPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val readOk = result[Manifest.permission.READ_CALENDAR] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        val writeOk = result[Manifest.permission.WRITE_CALENDAR] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
        hasCalendarPerm = readOk
        if (writeOk && !calPrefs.getBoolean("write_device_calendar_user_set", false)) {
            calPrefs.edit().putBoolean("write_device_calendar", true).apply()
        }
        deviceSyncTick++
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasCalendarPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        disabledAccounts = DeviceCalendarReader.readDisabledAccountKeys(context)
        disabledCalendarIds = DeviceCalendarReader.readDisabledCalendarIds(context)
        deviceSyncTick++
        tasksSyncTick++
    }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                tasksSyncTick++
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                KrillionTasksCalendarContract.CONTENT_URI,
                true,
                observer,
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    var allCalAccounts by remember { mutableStateOf<List<DeviceCalendarAccountInfo>>(emptyList()) }
    LaunchedEffect(hasCalendarPerm, deviceSyncTick) {
        allCalAccounts = if (hasCalendarPerm) {
            DeviceCalendarReader.queryAllAccounts(context)
        } else {
            emptyList()
        }
    }
    val writableCalendars = remember(allCalAccounts) {
        allCalAccounts.flatMap { it.calendars }.filter { it.isWritable }
    }

    var googleEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
    LaunchedEffect(hasCalendarPerm, visibleMonth, disabledAccounts, disabledCalendarIds, deviceSyncTick) {
        if (hasCalendarPerm) {
            val start = visibleMonth.minusMonths(1).atDay(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val end = visibleMonth.plusMonths(2).atEndOfMonth().atTime(23, 59).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            googleEvents = DeviceCalendarReader.readInstances(context, start, end, disabledAccounts, disabledCalendarIds)
        } else {
            googleEvents = emptyList()
        }
    }

    var taskEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
    LaunchedEffect(tasksSyncTick) {
        taskEvents = KrillionTasksCalendarReader.readScheduledTasks(context)
    }

    val holidayEvents = remember(visibleMonth.year, holidayCountry, holidayBrState, showBuiltinHolidays) {
        if (!showBuiltinHolidays) {
            emptyList()
        } else {
            WorldHolidayEngine.holidaysForYear(visibleMonth.year, holidayCountry, holidayBrState).map { h ->
                CalendarEvent(
                    id = "holiday_${h.scope}_${h.date}",
                    title = h.title,
                    description = "${h.scope} holiday",
                    dateEpochDay = h.date.toEpochDay(),
                    allDay = true,
                    categoryId = "holiday",
                )
            }
        }
    }

    val allEvents = remember(database.events, googleEvents, taskEvents, holidayEvents) {
        val linkedDeviceIds = database.events.mapNotNull { it.deviceEventId }.toSet()
        val visibleGoogle = googleEvents.filterNot { it.deviceEventId != null && it.deviceEventId in linkedDeviceIds }
        database.events + visibleGoogle + taskEvents + holidayEvents
    }

    val filteredEvents = remember(allEvents, selectedCategoryId) {
        CalendarEngine.filterByCategory(allEvents, selectedCategoryId)
    }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    suspend fun runDeleteEvent(event: CalendarEvent): CalendarDeleteResult {
        val result = onDeleteEvent(event)
        when (result) {
            CalendarDeleteResult.DELETED -> {
                if (event.deviceEventId != null) {
                    googleEvents = googleEvents.filterNot { it.deviceEventId == event.deviceEventId }
                }
                deviceSyncTick++
                showMessage(appResources.getString(R.string.msg_event_deleted))
            }
            CalendarDeleteResult.READ_ONLY -> {
                showMessage(appResources.getString(R.string.msg_event_readonly_calendar))
            }
            CalendarDeleteResult.FAILED -> {
                showMessage(appResources.getString(R.string.msg_event_delete_failed))
            }
            CalendarDeleteResult.NEED_WRITE_PERMISSION -> Unit
        }
        return result
    }

    val writePermForActionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val deleteTarget = pendingDeleteAfterPerm
        val saveTarget = pendingSaveAfterPerm
        pendingDeleteAfterPerm = null
        pendingSaveAfterPerm = null
        if (granted) {
            if (!calPrefs.getBoolean("write_device_calendar_user_set", false)) {
                calPrefs.edit().putBoolean("write_device_calendar", true).apply()
            }
            coroutineScope.launch {
                if (deleteTarget != null) {
                    runDeleteEvent(deleteTarget)
                }
                if (saveTarget != null) {
                    val ok = onUpsertEvent(saveTarget)
                    deviceSyncTick++
                    if (!ok) {
                        showMessage(appResources.getString(R.string.msg_event_save_failed))
                    }
                }
            }
        } else if (deleteTarget != null || saveTarget != null) {
            showMessage(appResources.getString(R.string.msg_write_perm_needed_delete))
        }
    }

    fun executeDelete(event: CalendarEvent) {
        coroutineScope.launch {
            val result = runDeleteEvent(event)
            if (result == CalendarDeleteResult.NEED_WRITE_PERMISSION) {
                pendingDeleteAfterPerm = event
                writePermForActionLauncher.launch(Manifest.permission.WRITE_CALENDAR)
            }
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

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val ics = onExportIcs()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(ics.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.ics_exported else R.string.ics_failed))
        }
    }

    val importIcsLauncher = rememberLauncherForActivityResult(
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
            val count = if (raw != null) onImportIcs(raw) else 0
            showMessage(
                if (count > 0) {
                    appResources.getString(R.string.ics_imported, count)
                } else {
                    appResources.getString(R.string.ics_failed)
                },
            )
        }
    }

    LaunchedEffect(pendingIcsUri) {
        val uri = pendingIcsUri ?: return@LaunchedEffect
        onConsumePendingIcsUri()
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
            }.getOrNull()
        }
        val count = if (raw != null) onImportIcs(raw) else 0
        showMessage(
            if (count > 0) {
                appResources.getString(R.string.ics_imported, count)
            } else {
                appResources.getString(R.string.ics_failed)
            },
        )
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    if (selectedTab == CalendarTab.MONTH) {
                        IconButton(onClick = { threeDayView = !threeDayView }) {
                            Icon(
                                imageVector = Icons.Outlined.ViewDay,
                                contentDescription = appString(if (threeDayView) R.string.view_month else R.string.view_three_day),
                                tint = if (threeDayView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = onToggleWeekNumbers) {
                            Icon(
                                imageVector = Icons.Outlined.FormatListNumbered,
                                contentDescription = appString(R.string.cd_toggle_week_numbers),
                                tint = if (showWeekNumbers) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = { onSelectTab(CalendarTab.AGENDA) }) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = appString(R.string.search_agenda_hint),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen && !(selectedTab == CalendarTab.AGENDA && searchExpanded)) {
                val navItems = CalendarTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(CalendarTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && !(selectedTab == CalendarTab.AGENDA && searchExpanded)) {
                KrillionPrimaryFab(
                    icon = Icons.Outlined.Add,
                    contentDescription = appString(R.string.cd_add_event),
                    onClick = {
                        editingEvent = CalendarEvent(
                            title = "",
                            dateEpochDay = selectedDate.toEpochDay(),
                            categoryId = selectedCategoryId ?: database.filters.firstOrNull()?.id ?: "personal",
                        )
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
                    var writeDeviceCal by remember { mutableStateOf(calPrefs.getBoolean("write_device_calendar", false)) }
                    var hasReadCal by remember {
                        mutableStateOf(
                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED,
                        )
                    }
                    val readCalPermLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions(),
                    ) { result ->
                        val granted = result[Manifest.permission.READ_CALENDAR] == true ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                        val writeGranted = result[Manifest.permission.WRITE_CALENDAR] == true ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
                        hasReadCal = granted
                        hasCalendarPerm = granted
                        if (writeGranted && !calPrefs.getBoolean("write_device_calendar_user_set", false)) {
                            writeDeviceCal = true
                            calPrefs.edit().putBoolean("write_device_calendar", true).apply()
                        }
                        deviceSyncTick++
                    }
                    val googleCalAccounts = remember(allCalAccounts) {
                        allCalAccounts.filter { it.accountType == "com.google" }
                    }
                    KrillionSettingsGroup(title = appString(R.string.section_calendar_accounts)) {
                        Text(
                            text = appString(R.string.google_cal_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                            when {
                                !hasReadCal -> {
                                    Text(
                                        text = appString(R.string.google_cal_perm_needed),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                allCalAccounts.isEmpty() -> {
                                    Text(
                                        text = appString(R.string.google_cal_not_linked),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                else -> {
                                    Text(
                                        text = appString(R.string.calendar_accounts_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    allCalAccounts.forEach { acc ->
                                        val enabled = acc.key !in disabledAccounts
                                        val activeCount = if (!enabled) 0 else acc.calendars.count { it.id !in disabledCalendarIds }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { selectedAccountForSheet = acc },
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = acc.accountName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = appString(R.string.calendar_account_sub_fmt, activeCount, acc.calendars.size),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                KrillionSwitch(
                                                    checked = enabled,
                                                    onCheckedChange = { checked ->
                                                        DeviceCalendarReader.setAccountEnabled(context, acc.key, checked)
                                                        disabledAccounts = DeviceCalendarReader.readDisabledAccountKeys(context)
                                                        deviceSyncTick++
                                                        com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(context)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (!hasReadCal) {
                                            readCalPermLauncher.launch(
                                                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR),
                                            )
                                        } else {
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(android.provider.Settings.ACTION_ADD_ACCOUNT).apply {
                                                        putExtra(android.provider.Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    },
                                                )
                                            }.onFailure {
                                                runCatching {
                                                    context.startActivity(
                                                        android.content.Intent(android.provider.Settings.ACTION_SYNC_SETTINGS)
                                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(appString(R.string.btn_link_google), maxLines = 1)
                                }
                                if (googleCalAccounts.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            googleCalAccounts.filter { "com.google|${it.accountName}" !in disabledAccounts }.forEach { acc ->
                                                DeviceCalendarReader.requestGoogleCalendarSync(acc.accountName, acc.accountType)
                                            }
                                            deviceSyncTick++
                                            com.krillion.calendar.widget.CalendarWidgetProvider.requestUpdate(context)
                                            showMessage(appResources.getString(R.string.msg_google_sync_requested))
                                        },
                                    ) {
                                        Text(appString(R.string.btn_sync_google_now), maxLines = 1)
                                    }
                                }
                            }
                        }
                    val writeCalPermLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        writeDeviceCal = granted
                        calPrefs.edit()
                            .putBoolean("write_device_calendar", granted)
                            .putBoolean("write_device_calendar_user_set", true)
                            .apply()
                    }
                    KrillionSettingsGroup(title = appString(R.string.pref_write_device_cal_title)) {
                        KrillionToggleRow(
                            label = appString(R.string.pref_write_device_cal_title),
                            subtitle = appString(R.string.pref_write_device_cal_sub),
                            checked = writeDeviceCal,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    writeDeviceCal = false
                                    calPrefs.edit()
                                        .putBoolean("write_device_calendar", false)
                                        .putBoolean("write_device_calendar_user_set", true)
                                        .apply()
                                } else {
                                    val hasWrite = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.WRITE_CALENDAR,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasWrite) {
                                        writeDeviceCal = true
                                        calPrefs.edit()
                                            .putBoolean("write_device_calendar", true)
                                            .putBoolean("write_device_calendar_user_set", true)
                                            .apply()
                                    } else {
                                        writeCalPermLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                                    }
                                }
                            },
                        )
                    }
                    KrillionSettingsGroup(title = appString(R.string.section_holidays)) {
                        KrillionToggleRow(
                            label = appString(R.string.pref_show_builtin_holidays),
                            subtitle = appString(R.string.pref_show_builtin_holidays_sub),
                            checked = showBuiltinHolidays,
                            onCheckedChange = { enabled ->
                                showBuiltinHolidays = enabled
                                calPrefs.edit().putBoolean("show_builtin_holidays", enabled).apply()
                            },
                        )
                        if (showBuiltinHolidays) {
                            if (holidayCountry == "BR") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    KrillionDropdownSelector(
                                        items = WorldHolidayEngine.SUPPORTED_COUNTRIES,
                                        selectedItem = WorldHolidayEngine.SUPPORTED_COUNTRIES.firstOrNull { it.first == holidayCountry }
                                            ?: WorldHolidayEngine.SUPPORTED_COUNTRIES.first(),
                                        itemLabel = { "${it.second} (${it.first})" },
                                        onSelect = {
                                            holidayCountry = it.first
                                            viewPrefsRepo.putString("holiday_country", it.first)
                                        },
                                        prefixLabel = appString(R.string.label_holiday_country),
                                        fillWidth = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    KrillionDropdownSelector(
                                        items = WorldHolidayEngine.BRAZIL_STATES,
                                        selectedItem = WorldHolidayEngine.BRAZIL_STATES.firstOrNull { it.first == holidayBrState }
                                            ?: WorldHolidayEngine.BRAZIL_STATES.first(),
                                        itemLabel = { "${it.second} (${it.first})" },
                                        onSelect = {
                                            holidayBrState = it.first
                                            viewPrefsRepo.putString("holiday_br_state", it.first)
                                        },
                                        prefixLabel = appString(R.string.label_holiday_state),
                                        fillWidth = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else {
                                KrillionDropdownSelector(
                                    items = WorldHolidayEngine.SUPPORTED_COUNTRIES,
                                    selectedItem = WorldHolidayEngine.SUPPORTED_COUNTRIES.firstOrNull { it.first == holidayCountry }
                                        ?: WorldHolidayEngine.SUPPORTED_COUNTRIES.first(),
                                    itemLabel = { "${it.second} (${it.first})" },
                                    onSelect = {
                                        holidayCountry = it.first
                                        viewPrefsRepo.putString("holiday_country", it.first)
                                    },
                                    prefixLabel = appString(R.string.label_holiday_country),
                                    fillWidth = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                    KrillionBackupSection(
                        sectionTitle = appString(R.string.section_ics),
                        subtitle = appString(R.string.ics_sub),
                        exportLabel = appString(R.string.btn_export_ics),
                        importLabel = appString(R.string.btn_import_ics),
                        onExportClick = { exportIcsLauncher.launch("krillion-calendar.ics") },
                        onImportClick = { importIcsLauncher.launch(arrayOf("text/calendar", "text/plain", "*/*")) },
                    )
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-calendar-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())

            Column(modifier = contentModifier) {
                if (!hasCalendarPerm) {
                    KrillionPermissionCard(
                        title = "Sync Google Calendar & Birthdays",
                        subtitle = "Allow calendar access to display and edit your Google events alongside local events.",
                        buttonLabel = "Allow Calendar Access",
                        onRequestPermission = {
                            calendarPermLauncher.launch(
                                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR),
                            )
                        },
                    )
                }

                KrillionEditableFilterBar(
                    filters = database.filters,
                    selectedFilterId = selectedCategoryId,
                    onSelectFilter = onSelectCategoryId,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetDefaults = onResetDefaultFilters,
                    allLabel = appString(R.string.filter_all_categories),
                )

                val tabModifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)

                when (activeTab) {
                    CalendarTab.MONTH -> if (threeDayView) {
                        Column(modifier = tabModifier) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = appString(R.string.view_three_day),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                TextButton(onClick = { threeDayView = false }) {
                                    Text(appString(R.string.view_month))
                                }
                            }
                            val blocks = remember(filteredEvents, selectedDate) {
                                TimelineGridEngine.buildThreeDayBlocks(filteredEvents, selectedDate.toEpochDay())
                            }
                            val locale = Locale.getDefault()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Spacer(modifier = Modifier.width(42.dp))
                                (0..2).forEach { offset ->
                                    val d = selectedDate.plusDays(offset.toLong())
                                    Text(
                                        text = "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} ${d.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (offset == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                (6..22).forEach { hour ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(54.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Text(
                                            text = "%02d:00".format(hour),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(42.dp),
                                        )
                                        (0..2).forEach { offset ->
                                            val matching = blocks.filter {
                                                it.dayOffset == offset && (it.startMinute / 60) == hour
                                            }
                                            Surface(
                                                modifier = Modifier.weight(1f).height(50.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (matching.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                            ) {
                                                Column(modifier = Modifier.padding(4.dp)) {
                                                    matching.take(2).forEach { blk ->
                                                        Text(
                                                            text = blk.event.title,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.clickable {
                                                                if (blk.event.isReadOnly) {
                                                                    showMessage(appResources.getString(R.string.msg_event_readonly_calendar))
                                                                } else {
                                                                    editingEvent = blk.event
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        MonthTab(
                            events = filteredEvents,
                            categories = database.filters,
                            visibleMonth = visibleMonth,
                            selectedDate = selectedDate,
                            showWeekNumbers = showWeekNumbers,
                            onChangeMonth = onChangeMonth,
                            onSelectDate = onSelectDate,
                            onEditEvent = { ev ->
                                if (ev.id.startsWith("task_")) {
                                    val launch = context.packageManager.getLaunchIntentForPackage(KrillionTasksCalendarContract.TASKS_PACKAGE)
                                    if (launch != null) {
                                        context.startActivity(launch)
                                    } else {
                                        showMessage(appResources.getString(R.string.msg_task_event_hint))
                                    }
                                } else if (ev.isReadOnly) {
                                    showMessage(appResources.getString(R.string.msg_event_readonly_calendar))
                                } else if (!ev.id.startsWith("holiday_")) {
                                    editingEvent = ev
                                }
                            },
                            onShareEvent = { event ->
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = event.title,
                                    body = CalendarEngine.toMarkdown(event, appResources.getString(R.string.all_day_label)),
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                            onRequestDelete = { pendingDeleteEvent = it },
                            modifier = tabModifier,
                        )
                    }

                    CalendarTab.WEEK -> WeekTab(
                        events = filteredEvents,
                        categories = database.filters,
                        selectedDate = selectedDate,
                        onSelectDate = onSelectDate,
                        onEditEvent = { ev ->
                            if (ev.id.startsWith("task_")) {
                                val launch = context.packageManager.getLaunchIntentForPackage(KrillionTasksCalendarContract.TASKS_PACKAGE)
                                if (launch != null) {
                                    context.startActivity(launch)
                                } else {
                                    showMessage(appResources.getString(R.string.msg_task_event_hint))
                                }
                            } else if (ev.isReadOnly) {
                                showMessage(appResources.getString(R.string.msg_event_readonly_calendar))
                            } else if (!ev.id.startsWith("holiday_")) {
                                editingEvent = ev
                            }
                        },
                        onShareEvent = { event ->
                            KrillionShareHelper.sharePlainText(
                                context = context,
                                title = event.title,
                                body = CalendarEngine.toMarkdown(event, appResources.getString(R.string.all_day_label)),
                                chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                            )
                        },
                        onRequestDelete = { pendingDeleteEvent = it },
                        modifier = tabModifier,
                    )

                    CalendarTab.AGENDA -> AgendaTab(
                        events = filteredEvents,
                        categories = database.filters,
                        query = agendaQuery,
                        onQueryChange = onAgendaQueryChange,
                        searchExpanded = searchExpanded,
                        onSearchExpandedChange = { searchExpanded = it },
                        onEditEvent = { ev ->
                            if (ev.id.startsWith("task_")) {
                                val launch = context.packageManager.getLaunchIntentForPackage(KrillionTasksCalendarContract.TASKS_PACKAGE)
                                if (launch != null) {
                                    context.startActivity(launch)
                                } else {
                                    showMessage(appResources.getString(R.string.msg_task_event_hint))
                                }
                            } else if (ev.isReadOnly) {
                                showMessage(appResources.getString(R.string.msg_event_readonly_calendar))
                            } else if (!ev.id.startsWith("holiday_")) {
                                editingEvent = ev
                            }
                        },
                        onShareEvent = { event ->
                            KrillionShareHelper.sharePlainText(
                                context = context,
                                title = event.title,
                                body = CalendarEngine.toMarkdown(event, appResources.getString(R.string.all_day_label)),
                                chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                            )
                        },
                        onRequestDelete = { pendingDeleteEvent = it },
                        modifier = tabModifier,
                    )
                }
            }
            }
        }
        }
    }

    editingEvent?.let { event ->
        val isNewEvent = !event.id.startsWith("gcal_") && database.events.none { it.id == event.id }
        val defaultTargetCalId = remember(writableCalendars, disabledCalendarIds, deviceSyncTick) {
            DeviceCalendarReader.resolveDefaultTargetCalendarId(
                savedTargetCalendarId = calPrefs.getLong("last_event_target_calendar_id", Long.MIN_VALUE),
                defaultToDeviceCalendar = calPrefs.getBoolean("write_device_calendar", false),
                writableCalendarIds = writableCalendars.map { it.id },
                disabledCalendarIds = disabledCalendarIds,
            )
        }
        EventEditorDialog(
            initialEvent = event,
            categories = database.filters,
            writableCalendars = writableCalendars,
            defaultTargetCalendarId = defaultTargetCalId,
            isNew = isNewEvent,
            onDismiss = { editingEvent = null },
            onSave = { saved ->
                if (isNewEvent) {
                    calPrefs.edit().putLong("last_event_target_calendar_id", saved.deviceCalendarId ?: -1L).apply()
                }
                if (saved.deviceCalendarId != null) {
                    DeviceCalendarReader.setCalendarEnabled(context, saved.deviceCalendarId, true)
                    if (saved.sourceAccountKey.isNotBlank()) {
                        DeviceCalendarReader.setAccountEnabled(context, saved.sourceAccountKey, true)
                    }
                    disabledAccounts = DeviceCalendarReader.readDisabledAccountKeys(context)
                    disabledCalendarIds = DeviceCalendarReader.readDisabledCalendarIds(context)
                }
                val hasWrite = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_CALENDAR,
                ) == PackageManager.PERMISSION_GRANTED
                val needsWrite = saved.id.startsWith("gcal_") || saved.deviceCalendarId != null
                if (needsWrite && !hasWrite) {
                    pendingSaveAfterPerm = saved
                    editingEvent = null
                    writePermForActionLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                } else {
                    editingEvent = null
                    coroutineScope.launch {
                        val ok = onUpsertEvent(saved)
                        deviceSyncTick++
                        if (!ok) {
                            showMessage(appResources.getString(R.string.msg_event_save_failed))
                        }
                    }
                }
            },
        )
    }

    pendingDeleteEvent?.let { event ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_event_title),
            message = appString(R.string.confirm_delete_event_msg),
            onConfirm = {
                val target = event
                pendingDeleteEvent = null
                executeDelete(target)
            },
            onDismiss = { pendingDeleteEvent = null },
        )
    }

    selectedAccountForSheet?.let { acc ->
        val accEnabled = acc.key !in disabledAccounts
        KrillionModalSheet(
            title = acc.accountName,
            onDismiss = { selectedAccountForSheet = null },
            actions = {
                Button(onClick = { selectedAccountForSheet = null }) {
                    Text(appString(R.string.btn_done))
                }
            },
        ) {
            Text(
                text = appString(R.string.calendar_account_sheet_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            KrillionToggleRow(
                label = appString(R.string.pref_enable_account),
                checked = accEnabled,
                onCheckedChange = { checked ->
                    DeviceCalendarReader.setAccountEnabled(context, acc.key, checked)
                    disabledAccounts = DeviceCalendarReader.readDisabledAccountKeys(context)
                    deviceSyncTick++
                    com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(context)
                },
            )
            HorizontalDivider()
            acc.calendars.forEach { cal ->
                val calEnabled = accEnabled && cal.id !in disabledCalendarIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                if (cal.color != 0) Color(cal.color) else MaterialTheme.colorScheme.primary,
                            ),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = cal.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (accEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!cal.isWritable) {
                            Text(
                                text = appString(R.string.label_calendar_readonly),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    KrillionSwitch(
                        checked = calEnabled,
                        enabled = accEnabled,
                        onCheckedChange = { isChecked ->
                            DeviceCalendarReader.setCalendarEnabled(context, cal.id, isChecked)
                            disabledCalendarIds = DeviceCalendarReader.readDisabledCalendarIds(context)
                            deviceSyncTick++
                            com.krillion.calendar.widget.CalendarWidgetUpdater.updateAll(context)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthTab(
    events: List<CalendarEvent>,
    categories: List<KrillionFilterItem>,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    showWeekNumbers: Boolean,
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
    onShareEvent: (CalendarEvent) -> Unit,
    onRequestDelete: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val locale = Locale.getDefault()
    val today = remember { LocalDate.now() }
    val gridDates = remember(visibleMonth) { CalendarEngine.buildMonthGrid(visibleMonth) }
    val dayEvents = remember(events, selectedDate) { CalendarEngine.eventsForDate(events, selectedDate) }
    val monthHeader = remember(visibleMonth, locale) {
        visibleMonth.month.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.uppercase(locale) } + " ${visibleMonth.year}"
    }
    val orderedWeekDays = remember {
        listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            KrillionBundledCard(
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onChangeMonth(visibleMonth.minusMonths(1)) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = appString(R.string.cd_prev_month),
                        )
                    }
                    Text(
                        text = monthHeader,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { onChangeMonth(visibleMonth.plusMonths(1)) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = appString(R.string.cd_next_month),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    if (showWeekNumbers) {
                        Text(
                            text = appString(R.string.week_col_header),
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    orderedWeekDays.forEach { dow ->
                        Text(
                            text = dow.getDisplayName(TextStyle.NARROW, locale),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    gridDates.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showWeekNumbers) {
                                Text(
                                    text = CalendarEngine.isoWeekNumber(week[3]).toString(),
                                    modifier = Modifier.width(28.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            week.forEach { day ->
                                val inCurrentMonth = day.monthValue == visibleMonth.monthValue &&
                                    day.year == visibleMonth.year
                                val isSelected = day == selectedDate
                                val isToday = day == today
                                val hasEvents = events.any { CalendarEngine.occursOnDate(it, day) }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                isToday -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                else -> Color.Transparent
                                            },
                                        )
                                        .clickable { onSelectDate(day) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = day.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                !inCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                        if (hasEvents) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            KrillionSectionHeader(
                title = appResources.getString(
                    R.string.events_on_day,
                    selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                ),
            )
        }

        if (dayEvents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(vertical = 18.dp),
                ) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Event,
                        title = appString(R.string.empty_day_title),
                        subtitle = appString(R.string.empty_day_sub),
                    )
                }
            }
        } else {
            items(items = dayEvents, key = { it.id }) { event ->
                val catLabel = when {
                    event.id.startsWith("task_") -> appString(R.string.label_task_badge)
                    else -> categories.firstOrNull { it.id == event.categoryId }?.label
                }
                EventCard(
                    event = event,
                    dateBadge = null,
                    categoryLabel = catLabel,
                    countdownBadge = null,
                    onClick = { onEditEvent(event) },
                    onShare = { onShareEvent(event) },
                    onDelete = { onRequestDelete(event) },
                )
            }
        }
    }
}

@Composable
private fun WeekTab(
    events: List<CalendarEvent>,
    categories: List<KrillionFilterItem>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
    onShareEvent: (CalendarEvent) -> Unit,
    onRequestDelete: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val weekDays = remember(selectedDate) { CalendarEngine.buildWeekDays(selectedDate) }
    val dayEvents = remember(events, selectedDate) { CalendarEngine.eventsForDate(events, selectedDate) }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onSelectDate(selectedDate.minusWeeks(1)) }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = appString(R.string.cd_prev_month))
                }
                Text(
                    text = "${appString(R.string.week_col_header)} ${CalendarEngine.isoWeekNumber(selectedDate)} • ${selectedDate.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { onSelectDate(selectedDate.plusWeeks(1)) }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = appString(R.string.cd_next_month))
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weekDays.forEach { day ->
                    val isSel = day == selectedDate
                    val count = events.count { CalendarEngine.occursOnDate(it, day) }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectDate(day) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (dayEvents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(vertical = 18.dp),
                ) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Event,
                        title = appString(R.string.empty_day_title),
                        subtitle = appString(R.string.empty_day_sub),
                    )
                }
            }
        } else {
            items(items = dayEvents, key = { it.id }) { event ->
                val catLabel = when {
                    event.id.startsWith("task_") -> appString(R.string.label_task_badge)
                    else -> categories.firstOrNull { it.id == event.categoryId }?.label
                }
                EventCard(
                    event = event,
                    dateBadge = null,
                    categoryLabel = catLabel,
                    countdownBadge = null,
                    onClick = { onEditEvent(event) },
                    onShare = { onShareEvent(event) },
                    onDelete = { onRequestDelete(event) },
                )
            }
        }
    }
}

@Composable
private fun FreeSlotsCard(slots: List<Pair<Int, Int>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Schedule, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(appString(R.string.section_free_slots), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            if (slots.isEmpty()) {
                Text(appString(R.string.free_slots_none), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    text = slots.joinToString("  |  ") { (s, e) -> "${CalendarEngine.formatMinutes(s)} - ${CalendarEngine.formatMinutes(e)}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AgendaTab(
    events: List<CalendarEvent>,
    categories: List<KrillionFilterItem>,
    query: String,
    onQueryChange: (String) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
    onShareEvent: (CalendarEvent) -> Unit,
    onRequestDelete: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val todayEpoch = remember(today) { today.toEpochDay() }
    val occurrences = remember(events, query, today, todayEpoch) {
        if (query.isNotBlank()) {
            CalendarSearchEngine.searchAcrossRecurrences(
                events = events,
                query = query,
                startEpochDay = todayEpoch,
                windowDays = 180,
                maxResults = 50,
            ).map { hit ->
                CalendarOccurrence(event = hit.event, date = LocalDate.ofEpochDay(hit.occurrenceEpochDay))
            }
        } else {
            CalendarEngine.upcomingAgenda(events, fromDate = today, daysAhead = 45, query = "")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = query,
                onOpenSearch = { onSearchExpandedChange(true) },
                onClear = { onQueryChange("") },
            )

            if (occurrences.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Event,
                title = appString(R.string.empty_agenda_title),
                subtitle = appString(R.string.empty_agenda_sub),
            )
        } else {
            LazyColumn(
                contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp)),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = occurrences,
                    key = { "${it.event.id}_${it.date.toEpochDay()}" },
                ) { occ ->
                    val delta = CalendarEngine.daysUntil(occ.date.toEpochDay(), todayEpoch).toInt()
                    val countdown = when (delta) {
                        0 -> appString(R.string.countdown_today)
                        1 -> appString(R.string.countdown_tomorrow)
                        else -> appString(R.string.countdown_in_days, delta)
                    }
                    val catLabel = when {
                        occ.event.id.startsWith("task_") -> appString(R.string.label_task_badge)
                        else -> categories.firstOrNull { it.id == occ.event.categoryId }?.label
                    }
                    EventCard(
                        event = occ.event,
                        dateBadge = occ.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        categoryLabel = catLabel,
                        countdownBadge = countdown,
                        onClick = { onEditEvent(occ.event) },
                        onShare = { onShareEvent(occ.event) },
                        onDelete = { onRequestDelete(occ.event) },
                    )
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = searchExpanded,
            query = query,
            placeholder = appString(R.string.search_agenda_hint),
            onExpandedChange = onSearchExpandedChange,
            onQueryChange = onQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (searchExpanded) 0.dp else 16.dp,
                bottom = if (searchExpanded) 0.dp else 84.dp,
            ),
        )
    }
}

@Composable
private fun EventCard(
    event: CalendarEvent,
    dateBadge: String?,
    categoryLabel: String?,
    countdownBadge: String?,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val allDayText = appString(R.string.all_day_label)
    val timeText = if (event.allDay || event.timeZoneId.isBlank()) {
        CalendarEngine.formatTimeRange(event, allDayText)
    } else {
        "${TimelineGridEngine.formatTimeInZone(event.dateEpochDay, event.startMinute, event.timeZoneId)} - ${CalendarEngine.formatMinutes(event.endMinute)}"
    }
    val header = listOfNotNull(dateBadge, timeText, countdownBadge, categoryLabel).joinToString(" • ")

    val isReadOnly = event.id.startsWith("task_") || event.id.startsWith("holiday_") || event.isReadOnly
    KrillionBundledCard(
        onClick = onClick,
        accentStripeColor = MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KrillionBadge(
                    text = header,
                    highlighted = true,
                    showDot = true,
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (event.location.isNotBlank()) {
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = appString(DesignR.string.krillion_cd_share),
                    modifier = Modifier.size(20.dp),
                )
            }
            if (!isReadOnly) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = appString(R.string.cd_delete),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorDialog(
    initialEvent: CalendarEvent,
    categories: List<KrillionFilterItem>,
    writableCalendars: List<DeviceCalendarInfo>,
    defaultTargetCalendarId: Long?,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
) {
    var title by remember { mutableStateOf(initialEvent.title) }
    var location by remember { mutableStateOf(initialEvent.location) }
    var description by remember { mutableStateOf(initialEvent.description) }
    var dateEpochDay by remember { mutableStateOf(initialEvent.dateEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var allDay by remember { mutableStateOf(initialEvent.allDay) }
    var startText by remember { mutableStateOf(CalendarEngine.formatMinutes(initialEvent.startMinute)) }
    var endText by remember { mutableStateOf(CalendarEngine.formatMinutes(initialEvent.endMinute)) }
    var recurrence by remember { mutableStateOf(initialEvent.recurrence) }
    var customDaysText by remember { mutableStateOf(initialEvent.customRecurrenceDays.coerceAtLeast(1).toString()) }
    var categoryId by remember { mutableStateOf(initialEvent.categoryId) }
    var reminderMinutes by remember { mutableStateOf(initialEvent.reminderMinutesBefore) }
    var timeZoneId by remember { mutableStateOf(initialEvent.timeZoneId) }

    val canChooseTarget = isNew || initialEvent.deviceEventId == null
    val targetOptions = remember(writableCalendars) {
        buildList<DeviceCalendarInfo?> {
            add(null)
            addAll(writableCalendars)
        }
    }
    val initialTargetId = when {
        initialEvent.deviceCalendarId != null -> initialEvent.deviceCalendarId
        isNew -> defaultTargetCalendarId
        else -> null
    }
    var targetCalendarId by remember { mutableStateOf(initialTargetId) }
    val localTargetLabel = appString(R.string.calendar_target_local)
    val localTzLabel = appString(R.string.tz_local)

    fun parseMinutes(text: String, fallback: Int): Int {
        val parts = text.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h * 60 + m
    }

    KrillionModalSheet(
        title = appString(if (isNew) R.string.dialog_new_event else R.string.dialog_edit_event),
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
            Button(
                onClick = {
                    val startMin = parseMinutes(startText, 9 * 60)
                    val endMin = parseMinutes(endText, (startMin + 60).coerceAtMost(23 * 60 + 59))
                        .coerceAtLeast(startMin)
                    val chosenCal = writableCalendars.firstOrNull { it.id == targetCalendarId }
                    onSave(
                        initialEvent.copy(
                            title = title.trim(),
                            location = location.trim(),
                            description = description.trim(),
                            dateEpochDay = dateEpochDay,
                            allDay = allDay,
                            startMinute = startMin,
                            endMinute = endMin,
                            recurrence = recurrence,
                            customRecurrenceDays = customDaysText.toIntOrNull()?.coerceIn(1, 365) ?: 1,
                            categoryId = categoryId,
                            reminderMinutesBefore = reminderMinutes,
                            timeZoneId = timeZoneId,
                            deviceCalendarId = if (canChooseTarget) chosenCal?.id else initialEvent.deviceCalendarId,
                            sourceAccountKey = if (canChooseTarget) chosenCal?.accountKey.orEmpty() else initialEvent.sourceAccountKey,
                        ),
                    )
                },
                enabled = title.isNotBlank(),
            ) {
                Text(appString(R.string.btn_save))
            }
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(appString(R.string.field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canChooseTarget) {
                    KrillionDropdownSelector(
                        items = targetOptions,
                        selectedItem = targetOptions.firstOrNull { it?.id == targetCalendarId },
                        itemLabel = { cal ->
                            if (cal == null) {
                                localTargetLabel
                            } else {
                                DeviceCalendarReader.formatCalendarTargetLabel(cal.displayName, cal.accountName)
                            }
                        },
                        onSelect = { targetCalendarId = it?.id },
                        leadingIcon = Icons.Outlined.AccountCircle,
                        prefixLabel = appString(R.string.field_calendar_target),
                        fillWidth = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val syncedCal = writableCalendars.firstOrNull { it.id == initialEvent.deviceCalendarId }
                    val syncedLabel = if (syncedCal != null) {
                        DeviceCalendarReader.formatCalendarTargetLabel(syncedCal.displayName, syncedCal.accountName)
                    } else {
                        initialEvent.sourceAccountKey.substringAfter('|').ifBlank { localTargetLabel }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${appString(R.string.field_calendar_target)}: $syncedLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = LocalDate.ofEpochDay(dateEpochDay).format(DateTimeFormatter.ISO_LOCAL_DATE),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = { allDay = !allDay },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 42.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = appString(R.string.field_all_day),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                            KrillionSwitch(checked = allDay, onCheckedChange = { allDay = it })
                        }
                    }
                }

                if (!allDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = startText,
                            onValueChange = { if (it.length <= 5) startText = it },
                            label = { Text(appString(R.string.field_start_hour)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = endText,
                            onValueChange = { if (it.length <= 5) endText = it },
                            label = { Text(appString(R.string.field_end_hour)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KrillionDropdownSelector(
                        items = EventRecurrence.entries,
                        selectedItem = recurrence,
                        itemLabel = { rec ->
                            val res = when (rec) {
                                EventRecurrence.NONE -> R.string.recurrence_none
                                EventRecurrence.DAILY -> R.string.recurrence_daily
                                EventRecurrence.WEEKLY -> R.string.recurrence_weekly
                                EventRecurrence.MONTHLY -> R.string.recurrence_monthly
                                EventRecurrence.YEARLY -> R.string.recurrence_yearly
                                EventRecurrence.CUSTOM_DAYS -> R.string.recurrence_custom_days
                            }
                            appString(res)
                        },
                        onSelect = { recurrence = it },
                        leadingIcon = Icons.Outlined.Repeat,
                        fillWidth = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (categories.isNotEmpty()) {
                        val selectedCat = categories.firstOrNull { it.id == categoryId } ?: categories.first()
                        KrillionDropdownSelector(
                            items = categories,
                            selectedItem = selectedCat,
                            itemLabel = { it.label },
                            onSelect = { categoryId = it.id },
                            leadingIcon = Icons.Outlined.Label,
                            fillWidth = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (recurrence == EventRecurrence.CUSTOM_DAYS) {
                    OutlinedTextField(
                        value = customDaysText,
                        onValueChange = { next -> customDaysText = next.filter { it.isDigit() }.take(3) },
                        label = { Text(appString(R.string.field_custom_days)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val reminderOptions = listOf<Int?>(null, 0, 10, 30, 60)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KrillionDropdownSelector(
                        items = reminderOptions,
                        selectedItem = reminderMinutes,
                        itemLabel = { mins ->
                            when (mins) {
                                null -> appString(R.string.reminder_none)
                                0 -> appString(R.string.reminder_at_time)
                                else -> appString(R.string.reminder_min_before, mins)
                            }
                        },
                        onSelect = { reminderMinutes = it },
                        leadingIcon = Icons.Outlined.NotificationsNone,
                        fillWidth = true,
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDropdownSelector(
                        items = TimelineGridEngine.commonTimeZones,
                        selectedItem = timeZoneId,
                        itemLabel = { tz -> if (tz.isBlank()) localTzLabel else tz.substringAfter('/').replace('_', ' ') },
                        onSelect = { timeZoneId = it },
                        leadingIcon = Icons.Outlined.Public,
                        fillWidth = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text(appString(R.string.field_location)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(appString(R.string.field_description)) },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(dateEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(appString(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
