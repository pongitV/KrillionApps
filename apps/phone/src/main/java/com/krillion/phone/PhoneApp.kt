package com.krillion.phone

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallMissed
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.data.PhoneSystemBridge
import com.krillion.phone.data.SimSlotInfo
import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.CallBlockerEngine
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry
import com.krillion.phone.model.PhoneDatabase
import com.krillion.phone.model.PhoneFilterEngine
import com.krillion.phone.model.SpamListCodec
import com.krillion.phone.model.T9DialerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

enum class PhoneTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    KEYPAD(R.string.tab_keypad, Icons.Rounded.Dialpad, Icons.Outlined.Dialpad),
    RECENTS(R.string.tab_recents, Icons.Rounded.History, Icons.Outlined.History),
    BLOCKER(R.string.tab_blocker, Icons.Rounded.Block, Icons.Outlined.Block),
    SPEED_DIAL(R.string.tab_speed_dial, Icons.Rounded.Speed, Icons.Outlined.Speed),
}

/**
 * Interface principal do Krillion Phone com teclado T9, histórico com filtros editáveis, bloqueador e discagem rápida.
 */
@Composable
fun PhoneApp(
    appState: KrillionAppState,
    database: PhoneDatabase,
    callLogs: List<CallLogEntry>,
    contacts: List<DialContactEntry>,
    sims: List<SimSlotInfo>,
    hasPermissions: Boolean,
    hasCallPermission: Boolean,
    selectedTab: PhoneTab,
    onSelectTab: (PhoneTab) -> Unit,
    dialInput: String,
    onDialInputChange: (String) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedSimSlot: Int?,
    onSelectSimSlot: (Int?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    repository: PhoneRepository,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { onRefresh() }

    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(repository.exportJson().toByteArray(Charsets.UTF_8))
            } ?: error("Stream")
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
    }

    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val ok = raw != null && repository.importJson(raw)
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        }
    }

    val importSpamList = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            } ?: return@launch
            val parsed = SpamListCodec.parseSpamBlocklist(raw)
            parsed.forEach { rule ->
                repository.addBlockRule(rule.pattern, rule.kind, rule.label)
            }
            showMessage(appResources.getString(R.string.msg_spam_imported_fmt, parsed.size))
        }
    }

    fun requestAllPhonePerms() {
        permLauncher.launch(
            arrayOf(
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
            ),
        )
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
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    PhoneTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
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
                        onExportClick = { exportBackup.launch("krillion-phone-backup.json") },
                        onImportClick = { importBackup.launch(arrayOf("application/json", "*/*")) },
                    )
                    OutlinedButton(
                        onClick = { importSpamList.launch(arrayOf("text/*", "text/csv", "*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(appString(R.string.btn_import_spam_list))
                    }
                },
            )
        } else {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when (selectedTab) {
                PhoneTab.KEYPAD -> KeypadScreen(
                    dialInput = dialInput,
                    onDialInputChange = onDialInputChange,
                    contacts = contacts,
                    sims = sims,
                    selectedSimSlot = selectedSimSlot,
                    onSelectSimSlot = onSelectSimSlot,
                    database = database,
                    onPlaceCall = { number -> PhoneSystemBridge.placeCall(context, number, hasCallPermission, selectedSimSlot) },
                    modifier = contentModifier,
                )

                PhoneTab.RECENTS -> RecentsScreen(
                    database = database,
                    callLogs = callLogs,
                    hasPermissions = hasPermissions,
                    onRequestPerms = ::requestAllPhonePerms,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    onCreateFilter = repository::addFilter,
                    onUpdateFilter = repository::updateFilter,
                    onDeleteFilter = { id ->
                        if (selectedFilterId == id) onSelectFilter(null)
                        repository.deleteFilter(id)
                    },
                    onMoveFilter = repository::moveFilter,
                    onResetFilters = {
                        onSelectFilter(null)
                        repository.resetFilters()
                    },
                    onCallNumber = { num -> PhoneSystemBridge.placeCall(context, num, hasCallPermission, selectedSimSlot) },
                    onBlockNumber = { entry ->
                        repository.addBlockRule(entry.number, BlockRuleKind.EXACT, entry.cachedName.ifBlank { entry.number })
                        showMessage(appResources.getString(R.string.msg_blocked_added))
                    },
                    modifier = contentModifier,
                )

                PhoneTab.BLOCKER -> BlockerScreen(
                    database = database,
                    onSetBlockUnknown = repository::setBlockUnknown,
                    onAddRule = repository::addBlockRule,
                    onToggleRule = repository::toggleBlockRule,
                    onDeleteRule = repository::deleteBlockRule,
                    modifier = contentModifier,
                )

                PhoneTab.SPEED_DIAL -> SpeedDialScreen(
                    database = database,
                    onSaveSlot = repository::setSpeedDial,
                    onDialSlot = { num -> PhoneSystemBridge.placeCall(context, num, hasCallPermission, selectedSimSlot) },
                    modifier = contentModifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadScreen(
    dialInput: String,
    onDialInputChange: (String) -> Unit,
    contacts: List<DialContactEntry>,
    sims: List<SimSlotInfo>,
    selectedSimSlot: Int?,
    onSelectSimSlot: (Int?) -> Unit,
    database: PhoneDatabase,
    onPlaceCall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t9Matches = remember(dialInput, contacts) { T9DialerEngine.matchContacts(dialInput, contacts) }
    val keys = remember {
        listOf(
            listOf('1' to "", '2' to "ABC", '3' to "DEF"),
            listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
            listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
            listOf('*' to "", '0' to "+", '#' to ""),
        )
    }

    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(items = t9Matches.take(20), key = { "${it.name}_${it.number}" }) { contact ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clickable { onPlaceCall(contact.number) },
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contact.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(contact.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (sims.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sims.forEach { sim ->
                    FilterChip(
                        selected = selectedSimSlot == sim.slotIndex,
                        onClick = { onSelectSimSlot(if (selectedSimSlot == sim.slotIndex) null else sim.slotIndex) },
                        label = { Text(sim.displayName) },
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = dialInput,
                onValueChange = onDialInputChange,
                placeholder = { Text(appString(R.string.hint_dial_number)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                enabled = dialInput.isNotEmpty(),
                onClick = { onDialInputChange(dialInput.dropLast(1)) },
            ) {
                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = null)
            }
        }

        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (digit, sub) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = {
                                    PhoneSystemBridge.playDtmfKey(digit)
                                    onDialInputChange(dialInput + digit)
                                },
                                onLongClick = {
                                    val digitInt = digit.digitToIntOrNull()
                                    if (digitInt != null) {
                                        database.speedDials.firstOrNull { it.digit == digitInt }?.let { slot ->
                                            onPlaceCall(slot.number)
                                        }
                                    } else if (digit == '0') {
                                        onDialInputChange("$dialInput+")
                                    }
                                },
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(digit.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(sub.ifBlank { " " }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Button(
            enabled = dialInput.isNotBlank(),
            onClick = { onPlaceCall(dialInput) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Outlined.Call, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(appString(R.string.btn_call))
        }
    }
}

@Composable
private fun RecentsScreen(
    database: PhoneDatabase,
    callLogs: List<CallLogEntry>,
    hasPermissions: Boolean,
    onRequestPerms: () -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onCallNumber: (String) -> Unit,
    onBlockNumber: (CallLogEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val filtered = remember(callLogs, activeFilter, database.blockRules, database.blockUnknownNumbers) {
        callLogs.filter { entry ->
            val blocked = CallBlockerEngine.findMatchingRule(entry.number, database.blockRules, database.blockUnknownNumbers) != null
            activeFilter == null || PhoneFilterEngine.matches(entry, blocked, activeFilter)
        }
    }

    Column(modifier = modifier) {
        if (!hasPermissions) {
            KrillionPermissionCard(
                title = appString(R.string.perm_title),
                subtitle = appString(R.string.perm_sub),
                buttonLabel = appString(R.string.btn_grant_perm),
                onRequestPermission = onRequestPerms,
            )
        }

        KrillionEditableFilterBar(
            filters = database.filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetFilters,
            showRuleField = true,
            ruleHint = appString(R.string.phone_filter_rule_hint),
        )

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = filtered, key = { "${it.id}_${it.dateMillis}" }) { entry ->
                val icon = when (entry.direction) {
                    CallDirection.MISSED -> Icons.AutoMirrored.Outlined.CallMissed
                    CallDirection.OUTGOING -> Icons.AutoMirrored.Outlined.CallMade
                    CallDirection.BLOCKED -> Icons.Outlined.Block
                    else -> Icons.AutoMirrored.Outlined.CallReceived
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { onCallNumber(entry.number) },
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.cachedName.ifBlank { entry.number.ifBlank { "Unknown" } }, fontWeight = FontWeight.SemiBold)
                            Text("${entry.number} • ${dateFormat.format(Date(entry.dateMillis))} • ${entry.durationSec}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (entry.number.isNotBlank()) {
                            IconButton(onClick = { onBlockNumber(entry) }) { Icon(Icons.Outlined.Block, contentDescription = appString(R.string.btn_block)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockerScreen(
    database: PhoneDatabase,
    onSetBlockUnknown: (Boolean) -> Unit,
    onAddRule: (String, BlockRuleKind, String) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var pattern by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(BlockRuleKind.WILDCARD) }
    var testInput by remember { mutableStateOf("") }
    val testMatch = remember(testInput, database.blockRules, database.blockUnknownNumbers) {
        if (testInput.isBlank()) null else CallBlockerEngine.findMatchingRule(testInput, database.blockRules, database.blockUnknownNumbers)
    }

    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(appString(R.string.block_unknown_label), modifier = Modifier.weight(1f))
                Switch(checked = database.blockUnknownNumbers, onCheckedChange = onSetBlockUnknown)
            }
        }
        item {
            OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text(appString(R.string.hint_block_pattern)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(appString(R.string.hint_block_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BlockRuleKind.entries.forEach { k ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.name) })
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(enabled = pattern.isNotBlank(), onClick = { onAddRule(pattern, kind, label); pattern = ""; label = "" }) {
                    Text(appString(R.string.btn_add_rule))
                }
            }
        }
        item {
            OutlinedTextField(value = testInput, onValueChange = { testInput = it }, label = { Text(appString(R.string.hint_test_number)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (testInput.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (testMatch != null) appResources.getString(R.string.test_blocked_by, testMatch.label) else appString(R.string.test_allowed),
                    color = if (testMatch != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        items(items = database.blockRules, key = { it.id }) { rule ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.label, fontWeight = FontWeight.SemiBold)
                        Text("${rule.kind.name}: ${rule.pattern}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) })
                    IconButton(onClick = { onDeleteRule(rule.id) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialScreen(
    database: PhoneDatabase,
    onSaveSlot: (Int, String, String) -> Unit,
    onDialSlot: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    var editingDigit by remember { mutableStateOf<Int?>(null) }

    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items = (1..9).toList()) { digit ->
            val slot = database.speedDials.firstOrNull { it.digit == digit }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable {
                    if (slot != null) onDialSlot(slot.number) else editingDigit = digit
                },
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(digit.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(36.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot?.label ?: appResources.getString(R.string.speed_dial_slot, digit), fontWeight = FontWeight.SemiBold)
                        Text(slot?.number ?: appString(R.string.speed_dial_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { editingDigit = digit }) { Text(appString(DesignR.string.krillion_filter_edit)) }
                }
            }
        }
    }

    editingDigit?.let { digit ->
        val existing = database.speedDials.firstOrNull { it.digit == digit }
        var label by remember(digit) { mutableStateOf(existing?.label.orEmpty()) }
        var number by remember(digit) { mutableStateOf(existing?.number.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingDigit = null },
            title = { Text(appResources.getString(R.string.dialog_speed_dial_title, digit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(appString(R.string.hint_contact_label)) }, singleLine = true)
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text(appString(R.string.hint_phone_number)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { onSaveSlot(digit, label, number); editingDigit = null }) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = { TextButton(onClick = { editingDigit = null }) { Text(appString(DesignR.string.krillion_btn_cancel)) } },
        )
    }
}
