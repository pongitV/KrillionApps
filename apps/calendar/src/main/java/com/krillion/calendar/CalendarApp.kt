package com.krillion.calendar

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import com.krillion.calendar.model.EventRecurrence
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
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class CalendarTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    MONTH(R.string.tab_month, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    AGENDA(R.string.tab_agenda, Icons.Rounded.ViewAgenda, Icons.Outlined.ViewAgenda),
}

/**
 * Interface principal do Krillion Calendar com visão mensal, agenda futura, recorrência e .ics.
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
    agendaQuery: String,
    onAgendaQueryChange: (String) -> Unit,
    onUpsertEvent: (CalendarEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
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
    var pendingDeleteEvent by remember { mutableStateOf<CalendarEvent?>(null) }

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
                actions = {
                    TextButton(
                        onClick = {
                            val today = LocalDate.now()
                            onSelectDate(today)
                            onChangeMonth(YearMonth.of(today.year, today.monthValue))
                        },
                    ) {
                        Text(appString(R.string.btn_today))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    CalendarTab.entries.forEach { tab ->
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
            if (!showSettingsScreen) {
                FloatingActionButton(
                    onClick = {
                        editingEvent = CalendarEvent(
                            title = "",
                            dateEpochDay = selectedDate.toEpochDay(),
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = appString(R.string.cd_add_event),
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
                        sectionTitle = appString(R.string.section_ics),
                        subtitle = appString(R.string.ics_sub),
                        exportLabel = appString(R.string.btn_export_ics),
                        importLabel = appString(R.string.btn_import_ics),
                        onExportClick = { exportIcsLauncher.launch("krillion-calendar.ics") },
                        onImportClick = { importIcsLauncher.launch(arrayOf("text/calendar", "text/plain", "*/*")) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-calendar-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                },
            )
        } else {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (selectedTab) {
                CalendarTab.MONTH -> MonthTab(
                    events = database.events,
                    visibleMonth = visibleMonth,
                    selectedDate = selectedDate,
                    onChangeMonth = onChangeMonth,
                    onSelectDate = onSelectDate,
                    onEditEvent = { editingEvent = it },
                    onShareEvent = { event ->
                        KrillionShareHelper.sharePlainText(
                            context = context,
                            title = event.title,
                            body = CalendarEngine.toMarkdown(event, appResources.getString(R.string.all_day_label)),
                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                        )
                    },
                    onRequestDelete = { pendingDeleteEvent = it },
                    modifier = contentModifier,
                )

                CalendarTab.AGENDA -> AgendaTab(
                    events = database.events,
                    query = agendaQuery,
                    onQueryChange = onAgendaQueryChange,
                    onEditEvent = { editingEvent = it },
                    onShareEvent = { event ->
                        KrillionShareHelper.sharePlainText(
                            context = context,
                            title = event.title,
                            body = CalendarEngine.toMarkdown(event, appResources.getString(R.string.all_day_label)),
                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                        )
                    },
                    onRequestDelete = { pendingDeleteEvent = it },
                    modifier = contentModifier,
                )
            }
        }
    }

    editingEvent?.let { event ->
        EventEditorDialog(
            initialEvent = event,
            isNew = database.events.none { it.id == event.id },
            onDismiss = { editingEvent = null },
            onSave = { saved ->
                onUpsertEvent(saved)
                editingEvent = null
            },
        )
    }

    pendingDeleteEvent?.let { event ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_event_title),
            message = appString(R.string.confirm_delete_event_msg),
            onConfirm = {
                onDeleteEvent(event.id)
                pendingDeleteEvent = null
            },
            onDismiss = { pendingDeleteEvent = null },
        )
    }
}

@Composable
private fun MonthTab(
    events: List<CalendarEvent>,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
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
        }

        item {
            Row(modifier = Modifier.fillMaxWidth()) {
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
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                gridDates.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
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
                Box(modifier = Modifier.height(180.dp)) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.Event,
                        title = appString(R.string.empty_day_title),
                        subtitle = appString(R.string.empty_day_sub),
                    )
                }
            }
        } else {
            items(items = dayEvents, key = { it.id }) { event ->
                EventCard(
                    event = event,
                    dateBadge = null,
                    onClick = { onEditEvent(event) },
                    onShare = { onShareEvent(event) },
                    onDelete = { onRequestDelete(event) },
                )
            }
        }
    }
}

@Composable
private fun AgendaTab(
    events: List<CalendarEvent>,
    query: String,
    onQueryChange: (String) -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
    onShareEvent: (CalendarEvent) -> Unit,
    onRequestDelete: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val occurrences = remember(events, query, today) {
        CalendarEngine.upcomingAgenda(events, fromDate = today, daysAhead = 45, query = query)
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(appString(R.string.search_agenda_hint)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        if (occurrences.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Event,
                title = appString(R.string.empty_agenda_title),
                subtitle = appString(R.string.empty_agenda_sub),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = occurrences,
                    key = { "${it.event.id}_${it.date.toEpochDay()}" },
                ) { occ ->
                    EventCard(
                        event = occ.event,
                        dateBadge = occ.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        onClick = { onEditEvent(occ.event) },
                        onShare = { onShareEvent(occ.event) },
                        onDelete = { onRequestDelete(occ.event) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCard(
    event: CalendarEvent,
    dateBadge: String?,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val allDayText = appString(R.string.all_day_label)
    val timeText = CalendarEngine.formatTimeRange(event, allDayText)
    val header = if (dateBadge != null) "$dateBadge • $timeText" else timeText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventEditorDialog(
    initialEvent: CalendarEvent,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
) {
    var title by remember { mutableStateOf(initialEvent.title) }
    var location by remember { mutableStateOf(initialEvent.location) }
    var description by remember { mutableStateOf(initialEvent.description) }
    var allDay by remember { mutableStateOf(initialEvent.allDay) }
    var startText by remember { mutableStateOf(CalendarEngine.formatMinutes(initialEvent.startMinute)) }
    var endText by remember { mutableStateOf(CalendarEngine.formatMinutes(initialEvent.endMinute)) }
    var recurrence by remember { mutableStateOf(initialEvent.recurrence) }

    fun parseMinutes(text: String, fallback: Int): Int {
        val parts = text.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return h * 60 + m
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (isNew) R.string.dialog_new_event else R.string.dialog_edit_event)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(appString(R.string.field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(appString(R.string.field_all_day))
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
                if (!allDay) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Text(
                    text = appString(R.string.field_recurrence),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventRecurrence.entries.forEach { rec ->
                        val res = when (rec) {
                            EventRecurrence.NONE -> R.string.recurrence_none
                            EventRecurrence.DAILY -> R.string.recurrence_daily
                            EventRecurrence.WEEKLY -> R.string.recurrence_weekly
                            EventRecurrence.MONTHLY -> R.string.recurrence_monthly
                            EventRecurrence.YEARLY -> R.string.recurrence_yearly
                        }
                        FilterChip(
                            selected = recurrence == rec,
                            onClick = { recurrence = rec },
                            label = { Text(appString(res)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startMin = parseMinutes(startText, 9 * 60)
                    val endMin = parseMinutes(endText, (startMin + 60).coerceAtMost(23 * 60 + 59))
                        .coerceAtLeast(startMin)
                    onSave(
                        initialEvent.copy(
                            title = title.trim(),
                            location = location.trim(),
                            description = description.trim(),
                            allDay = allDay,
                            startMinute = startMin,
                            endMinute = endMin,
                            recurrence = recurrence,
                        ),
                    )
                },
                enabled = title.isNotBlank(),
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
