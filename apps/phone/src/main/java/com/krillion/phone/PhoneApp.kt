package com.krillion.phone

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallMissed
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneDisabled
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.data.PhoneSystemBridge
import com.krillion.phone.data.RichContactEntry
import com.krillion.phone.data.SimSlotInfo
import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.CallBlockerEngine
import com.krillion.phone.model.CallDirection
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry
import com.krillion.phone.model.PhoneDatabase
import com.krillion.phone.model.PhoneFilterEngine
import com.krillion.phone.model.SpamBlockSuggestion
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
    CONTACTS(R.string.tab_contacts, Icons.Rounded.Contacts, Icons.Outlined.Contacts),
    BLOCKER(R.string.tab_blocker, Icons.Rounded.Block, Icons.Outlined.Block),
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
    richContacts: List<RichContactEntry>,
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
    viewPrefsRepo: KrillionViewPrefsRepository,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns,
                sortFieldId = initialPrefs.sortField.ifBlank { "name" },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var showSpamSuggestionsScreen by rememberSaveable { mutableStateOf(false) }
    var showAddContactScreen by rememberSaveable { mutableStateOf(false) }

    val savedContactNumbers = remember(richContacts) {
        richContacts.flatMap { rc -> rc.phones.map { it.first } }.toSet()
    }
    val spamSuggestions = remember(
        callLogs,
        database.blockRules,
        database.blockUnknownNumbers,
        savedContactNumbers,
        database.dismissedSpamNumbers,
    ) {
        CallBlockerEngine.suggestSpamBlockList(
            callLogs = callLogs,
            existingRules = database.blockRules,
            blockUnknownNumbers = database.blockUnknownNumbers,
            savedContactNumbers = savedContactNumbers,
            dismissedKeys = database.dismissedSpamNumbers.toSet(),
        )
    }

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
                Manifest.permission.WRITE_CONTACTS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.RECORD_AUDIO,
            ),
        )
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    if (showAddContactScreen && !showSettingsScreen) {
        BackHandler { showAddContactScreen = false }
        AddContactScreen(
            snackbarHostState = snackbarHostState,
            onBack = { showAddContactScreen = false },
            onContactSaved = { contactId, displayName, phones, email, note ->
                if (note.isNotBlank()) {
                    if (contactId.isNotBlank()) {
                        viewPrefsRepo.putString("note_$contactId", note)
                    }
                    PhoneSystemBridge.writeContactNoteToNotesVault(
                        context = context,
                        contactName = displayName,
                        phones = phones,
                        emails = if (email.isNotBlank()) listOf(email) else emptyList(),
                        noteBody = note,
                    )
                }
                showAddContactScreen = false
                onRefresh()
                showMessage(appResources.getString(R.string.msg_contact_saved))
            },
            onSaveFailed = {
                showMessage(appResources.getString(R.string.msg_contact_save_failed))
            },
        )
        return
    }

    if (showSpamSuggestionsScreen && !showSettingsScreen) {
        BackHandler { showSpamSuggestionsScreen = false }
        SpamSuggestionsScreen(
            suggestions = spamSuggestions,
            hasPermissions = hasPermissions,
            hasDismissed = database.dismissedSpamNumbers.isNotEmpty(),
            snackbarHostState = snackbarHostState,
            onBack = { showSpamSuggestionsScreen = false },
            onRefresh = onRefresh,
            onRequestPerms = ::requestAllPhonePerms,
            onBlockExact = { item ->
                val ruleLabel = "Auto Spam: ${item.displayName.ifBlank { item.number }}"
                repository.addBlockRule(item.number, BlockRuleKind.EXACT, ruleLabel)
                showMessage(appResources.getString(R.string.msg_blocked_added))
            },
            onBlockPrefix = { prefix ->
                repository.addBlockRule(prefix, BlockRuleKind.WILDCARD, "Auto Prefix: $prefix")
                showMessage(appResources.getString(R.string.msg_blocked_added))
            },
            onBlockAll = { items ->
                val batch = items.map { s ->
                    Triple(s.number, BlockRuleKind.EXACT, "Auto Spam: ${s.displayName.ifBlank { s.number }}")
                }
                val added = repository.addBlockRulesBatch(batch)
                showMessage(appResources.getString(R.string.msg_block_all_added_fmt, added))
            },
            onDismissSuggestion = repository::dismissSpamSuggestion,
            onRestoreDismissed = repository::clearDismissedSpamSuggestions,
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
                onOpenGridSort = if (selectedTab == PhoneTab.CONTACTS || selectedTab == PhoneTab.RECENTS) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh), modifier = Modifier.size(22.dp))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = PhoneTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(PhoneTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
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
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = appString(R.string.default_app_phone_title),
                    subtitle = appString(R.string.default_app_phone_sub),
                    roleName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RoleManager.ROLE_DIALER else null,
                ),
                secondaryDefaultAppConfig = KrillionDefaultAppConfig(
                    title = appString(R.string.default_app_screening_title),
                    subtitle = appString(R.string.default_app_screening_sub),
                    roleName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RoleManager.ROLE_CALL_SCREENING else null,
                ),
                showBatteryOptimizationOption = true,
                extraSections = {
                    var hasReadContacts by remember {
                        mutableStateOf(
                            androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.READ_CONTACTS,
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED,
                        )
                    }
                    var googleContactAccounts by remember { mutableStateOf<List<com.krillion.phone.data.GoogleContactsAccountInfo>>(emptyList()) }
                    var googleSyncTick by remember { mutableStateOf(0) }
                    val readContactsLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission(),
                    ) { granted ->
                        hasReadContacts = granted
                        googleSyncTick++
                    }
                    LaunchedEffect(hasReadContacts, googleSyncTick) {
                        googleContactAccounts = if (hasReadContacts) {
                            PhoneSystemBridge.queryGoogleContactsAccounts(context)
                        } else {
                            emptyList()
                        }
                    }
                    KrillionSettingsGroup(title = appString(R.string.section_call_recorder)) {
                        val formats = remember {
                            com.krillion.phone.model.CallRecordingFormat.availableFormats(Build.VERSION.SDK_INT)
                        }
                        com.krillion.core.designsystem.components.KrillionSwitchRow(
                            title = appString(R.string.call_rec_auto_title),
                            subtitle = appString(R.string.call_rec_auto_sub),
                            checked = database.autoRecordCalls,
                            onCheckedChange = { repository.setAutoRecordCalls(it) },
                        )
                        Text(
                            text = appString(R.string.call_rec_format_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            formats.forEach { fmt ->
                                androidx.compose.material3.FilterChip(
                                    selected = database.callRecordFormat == fmt,
                                    onClick = { repository.setCallRecordFormat(fmt) },
                                    label = { Text(fmt.label) },
                                )
                            }
                        }
                        Text(
                            text = appString(R.string.call_rec_rate_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.krillion.phone.model.PhoneJsonCodec.SUPPORTED_SAMPLE_RATES.sorted().forEach { rate ->
                                androidx.compose.material3.FilterChip(
                                    selected = database.callRecordSampleRateHz == rate,
                                    onClick = { repository.setCallRecordSampleRate(rate) },
                                    label = { Text("${rate / 1000} kHz") },
                                )
                            }
                        }
                        Text(
                            text = "${appString(R.string.call_rec_gain_label)}: ${String.format(java.util.Locale.US, "%.1fx", database.callRecordGainMultiplier)}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        androidx.compose.material3.Slider(
                            value = database.callRecordGainMultiplier,
                            onValueChange = { repository.setCallRecordGain(it) },
                            valueRange = 0.5f..3.0f,
                        )
                        OutlinedButton(
                            onClick = {
                                val launchIntent = context.packageManager.getLaunchIntentForPackage(
                                    com.krillion.core.common.KrillionCallRecorderContract.RECORDER_PACKAGE,
                                )
                                if (launchIntent != null) {
                                    context.startActivity(launchIntent)
                                } else {
                                    showMessage(appResources.getString(R.string.call_rec_recorder_missing))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.call_rec_open_recorder_fmt, database.callRecordings.size))
                        }
                    }

                    KrillionSettingsGroup(title = appString(R.string.section_google_account)) {
                        Text(
                            text = appString(R.string.google_contacts_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                            when {
                                !hasReadContacts -> {
                                    Text(
                                        text = appString(R.string.google_contacts_perm_needed),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                googleContactAccounts.isEmpty() -> {
                                    Text(
                                        text = appString(R.string.google_contacts_not_linked),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                else -> {
                                    googleContactAccounts.forEach { acc ->
                                        Text(
                                            text = appString(R.string.google_contacts_linked_fmt, acc.accountName, acc.contactCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (!hasReadContacts) {
                                            readContactsLauncher.launch(android.Manifest.permission.READ_CONTACTS)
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
                                if (googleContactAccounts.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            googleContactAccounts.forEach { acc ->
                                                PhoneSystemBridge.requestGoogleContactsSync(acc.accountName)
                                            }
                                            googleSyncTick++
                                            com.krillion.phone.widget.PhoneWidgetProvider.requestUpdate(context)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    appResources.getString(R.string.msg_google_sync_requested),
                                                )
                                            }
                                        },
                                    ) {
                                        Text(appString(R.string.btn_sync_google_now), maxLines = 1)
                                    }
                                }
                            }
                        }
                    KrillionBackupSection(
                        onExportClick = { exportBackup.launch("krillion-phone-backup.json") },
                        onImportClick = { importBackup.launch(arrayOf("application/json", "*/*")) },
                    )
                    KrillionSettingsGroup(title = appString(R.string.btn_import_spam_list)) {
                        OutlinedButton(
                            onClick = { importSpamList.launch(arrayOf("text/*", "text/csv", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appString(R.string.btn_import_spam_list))
                        }
                    }
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())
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
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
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

                PhoneTab.CONTACTS -> ContactsMergedScreen(
                    richContacts = richContacts,
                    hasPermissions = hasPermissions,
                    onRequestPerms = ::requestAllPhonePerms,
                    gridSort = gridSort,
                    viewPrefsRepo = viewPrefsRepo,
                    onCallNumber = { num -> PhoneSystemBridge.placeCall(context, num, hasCallPermission, selectedSimSlot) },
                    onAddContact = { showAddContactScreen = true },
                    onMessage = ::showMessage,
                    modifier = contentModifier,
                )

                PhoneTab.BLOCKER -> BlockerScreen(
                    database = database,
                    suggestionCount = spamSuggestions.size,
                    onOpenSpamSuggestions = { showSpamSuggestionsScreen = true },
                    onSetBlockUnknown = repository::setBlockUnknown,
                    onAddRule = repository::addBlockRule,
                    onToggleRule = repository::toggleBlockRule,
                    onDeleteRule = repository::deleteBlockRule,
                    modifier = contentModifier,
                )
            }
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("name", "Name"),
                KrillionSortOption("date", "Recent"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
            },
            onDismiss = { showGridSortDialog = false },
        )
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
    val context = LocalContext.current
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
                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = appString(DesignR.string.krillion_search_clear))
            }
        }

        keys.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (digit, sub) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .krillionPressScale(pressedScale = 0.96f)
                            .combinedClickable(
                                onClick = {
                                    PhoneSystemBridge.playDtmfKey(context, digit)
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
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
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

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items = filtered, key = { "${it.id}_${it.dateMillis}" }) { entry ->
                val icon = when (entry.direction) {
                    CallDirection.MISSED -> Icons.AutoMirrored.Outlined.CallMissed
                    CallDirection.REJECTED -> Icons.Outlined.PhoneDisabled
                    CallDirection.OUTGOING -> Icons.AutoMirrored.Outlined.CallMade
                    CallDirection.BLOCKED -> Icons.Outlined.Block
                    else -> Icons.AutoMirrored.Outlined.CallReceived
                }
                val iconTint = if (entry.direction == CallDirection.REJECTED || entry.direction == CallDirection.BLOCKED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
                KrillionBundledCard(
                    onClick = { onCallNumber(entry.number) },
                    accentStripeColor = if (entry.direction == CallDirection.REJECTED || entry.direction == CallDirection.BLOCKED) MaterialTheme.colorScheme.error else null,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KrillionIconBadge(
                            icon = icon,
                            tint = iconTint,
                            size = 38.dp,
                            iconSize = 18.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.cachedName.ifBlank { entry.number.ifBlank { "Unknown" } }, fontWeight = FontWeight.Bold)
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
    suggestionCount: Int,
    onOpenSpamSuggestions: () -> Unit,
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
    var pendingDeleteId by remember { mutableStateOf<Pair<String, String>?>(null) }

    val testMatch = remember(testInput, database.blockRules, database.blockUnknownNumbers) {
        if (testInput.isBlank()) null else CallBlockerEngine.findMatchingRule(testInput, database.blockRules, database.blockUnknownNumbers)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(appString(R.string.block_unknown_label), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(end = 12.dp))
                    KrillionSwitch(checked = database.blockUnknownNumbers, onCheckedChange = onSetBlockUnknown)
                }
            }
        }
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSpamSuggestions),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (suggestionCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GppMaybe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.spam_suggestions_title),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (suggestionCount > 0) {
                                appResources.getString(R.string.spam_suggestions_count_fmt, suggestionCount)
                            } else {
                                appString(R.string.spam_suggestions_sub)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (suggestionCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = suggestionCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(appString(R.string.btn_add_rule), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = { Text(appString(R.string.hint_block_pattern)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(appString(R.string.hint_block_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionDropdownSelector(
                        items = BlockRuleKind.entries,
                        selectedItem = kind,
                        itemLabel = { it.name },
                        onSelect = { kind = it },
                        prefixLabel = appString(R.string.label_rule_kind),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        enabled = pattern.isNotBlank(),
                        onClick = {
                            onAddRule(pattern, kind, label.ifBlank { pattern })
                            pattern = ""
                            label = ""
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Text(appString(R.string.btn_add_rule))
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        label = { Text(appString(R.string.hint_test_number)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (testInput.isNotBlank()) {
                        Text(
                            text = if (testMatch != null) appResources.getString(R.string.test_blocked_by, testMatch.label) else appString(R.string.test_allowed),
                            color = if (testMatch != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
        items(items = database.blockRules, key = { it.id }) { rule ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${rule.kind.name}: ${rule.pattern}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    KrillionSwitch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) })
                    IconButton(onClick = { pendingDeleteId = rule.id to rule.label }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { (id, ruleLabel) ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_rule_title),
            message = appResources.getString(R.string.confirm_delete_rule_msg, ruleLabel),
            onConfirm = {
                onDeleteRule(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null },
        )
    }
}

/**
 * Tela dedicada para revisar e bloquear números suspeitos detectados pelas recusas frequentes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpamSuggestionsScreen(
    suggestions: List<SpamBlockSuggestion>,
    hasPermissions: Boolean,
    hasDismissed: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPerms: () -> Unit,
    onBlockExact: (SpamBlockSuggestion) -> Unit,
    onBlockPrefix: (String) -> Unit,
    onBlockAll: (List<SpamBlockSuggestion>) -> Unit,
    onDismissSuggestion: (String) -> Unit,
    onRestoreDismissed: () -> Unit,
) {
    val appResources = LocalAppResources.current
    var confirmBlockAll by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_back))
                    }
                },
                title = { Text(appString(R.string.spam_suggestions_title)) },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!hasPermissions) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KrillionPermissionCard(
                        title = appString(R.string.perm_title),
                        subtitle = appString(R.string.spam_suggestions_sub),
                        buttonLabel = appString(R.string.btn_grant_perm),
                        onRequestPermission = onRequestPerms,
                    )
                }
            } else if (suggestions.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.GppMaybe,
                        title = appString(R.string.spam_suggestions_title),
                        subtitle = appString(R.string.spam_suggestions_empty),
                    )
                    if (hasDismissed) {
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = onRestoreDismissed) {
                            Text(appString(R.string.btn_restore_dismissed))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            text = appString(R.string.spam_suggestions_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (suggestions.size >= 2) {
                        item {
                            OutlinedButton(
                                onClick = { confirmBlockAll = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(appResources.getString(R.string.btn_block_all_fmt, suggestions.size))
                            }
                        }
                    }
                    items(items = suggestions, key = { it.normalizedKey }) { item ->
                        SpamSuggestionRow(
                            suggestion = item,
                            onBlockExact = { onBlockExact(item) },
                            onBlockPrefix = onBlockPrefix,
                            onDismiss = { onDismissSuggestion(item.normalizedKey) },
                        )
                    }
                    if (hasDismissed) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = onRestoreDismissed,
                                    modifier = Modifier.align(Alignment.Center),
                                ) {
                                    Text(appString(R.string.btn_restore_dismissed))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmBlockAll) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_block_all_title),
            message = appResources.getString(R.string.confirm_block_all_msg, suggestions.size),
            onConfirm = {
                onBlockAll(suggestions)
                confirmBlockAll = false
            },
            onDismiss = { confirmBlockAll = false },
        )
    }
}

@Composable
private fun SpamSuggestionRow(
    suggestion: SpamBlockSuggestion,
    onBlockExact: () -> Unit,
    onBlockPrefix: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val appResources = LocalAppResources.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhoneDisabled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    val primaryTitle = suggestion.displayName.ifBlank { suggestion.number }
                    Text(
                        text = primaryTitle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (suggestion.displayName.isNotBlank() && suggestion.displayName != suggestion.number) {
                        Text(
                            text = suggestion.number,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = appResources.getString(R.string.spam_stats_fmt, suggestion.rejectedCount, suggestion.missedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = appString(R.string.cd_dismiss_suggestion),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onBlockExact,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_block), maxLines = 1)
                }
                suggestion.suggestedPrefix?.let { prefix ->
                    OutlinedButton(
                        onClick = { onBlockPrefix(prefix) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = appResources.getString(R.string.btn_block_prefix_fmt, prefix),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsMergedScreen(
    richContacts: List<RichContactEntry>,
    hasPermissions: Boolean,
    onRequestPerms: () -> Unit,
    gridSort: KrillionGridSortConfig,
    viewPrefsRepo: KrillionViewPrefsRepository,
    onCallNumber: (String) -> Unit,
    onAddContact: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var selectedFilterId by remember { mutableStateOf<String?>(null) }
    var filters by remember {
        mutableStateOf(
            listOf(
                KrillionFilterItem("pinned", "Pinned", "state:pinned"),
                KrillionFilterItem("has_notes", "With Notes", "state:notes"),
                KrillionFilterItem("has_email", "With Email", "state:email"),
            ),
        )
    }
    var pinnedIds by remember {
        mutableStateOf(
            viewPrefsRepo.getString("pinned_contacts", "")
                .split(',')
                .filter { it.isNotBlank() }
                .toSet(),
        )
    }
    var detailContact by remember { mutableStateOf<RichContactEntry?>(null) }

    fun togglePin(contactId: String) {
        pinnedIds = if (contactId in pinnedIds) pinnedIds - contactId else pinnedIds + contactId
        viewPrefsRepo.putString("pinned_contacts", pinnedIds.joinToString(","))
    }

    val filtered = remember(richContacts, searchQuery, selectedFilterId, pinnedIds, gridSort) {
        val q = searchQuery.trim().lowercase()
        val list = richContacts.filter { c ->
            val okSearch = q.isEmpty() ||
                c.displayName.lowercase().contains(q) ||
                c.phones.any { it.first.contains(q) }
            val note = viewPrefsRepo.getString("note_${c.contactId}", "")
            val okFilter = when (selectedFilterId) {
                "pinned" -> c.contactId in pinnedIds
                "has_notes" -> note.isNotBlank()
                "has_email" -> c.emails.isNotEmpty()
                else -> true
            }
            okSearch && okFilter
        }
        val sorted = list.sortedBy { it.displayName.lowercase() }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }
    val pinnedList = filtered.filter { it.contactId in pinnedIds }
    val regularList = filtered.filter { it.contactId !in pinnedIds }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!hasPermissions) {
                KrillionPermissionCard(
                    title = appString(R.string.perm_title),
                    subtitle = appString(R.string.perm_sub),
                    buttonLabel = appString(R.string.btn_grant_perm),
                    onRequestPermission = onRequestPerms,
                )
            }
            KrillionEditableFilterBar(
                filters = filters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                onCreateFilter = { l, r -> filters = KrillionFilterMutations.addFilter(filters, l, r) },
                onUpdateFilter = { id, l, r -> filters = KrillionFilterMutations.updateFilter(filters, id, l, r) },
                onDeleteFilter = { id -> filters = KrillionFilterMutations.deleteFilter(filters, id) },
                onMoveFilter = { id, d -> filters = KrillionFilterMutations.moveFilter(filters, id, d) },
                showRuleField = true,
            )
            KrillionActiveSearchChip(query = searchQuery, onOpenSearch = { showSearchDialog = true }, onClear = { searchQuery = "" })

            if (filtered.isEmpty()) {
                KrillionEmptyState(
                    icon = Icons.Outlined.Contacts,
                    title = appString(R.string.empty_contacts),
                    subtitle = appString(R.string.perm_sub),
                )
            } else if (gridSort.isGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 5)),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = pinnedList + regularList, key = { it.contactId }) { c ->
                        val isPinned = c.contactId in pinnedIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable { c.phones.firstOrNull()?.first?.let(onCallNumber) },
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { detailContact = c }, modifier = Modifier.size(44.dp)) {
                                        Icon(Icons.Outlined.Info, contentDescription = c.displayName, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(c.phones.firstOrNull()?.first.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (pinnedList.isNotEmpty()) {
                        item { KrillionSectionHeader(title = appString(R.string.section_pinned_contacts)) }
                        items(items = pinnedList, key = { "pin_${it.contactId}" }) { c ->
                            ContactRowItem(
                                contact = c,
                                isPinned = true,
                                onCall = { c.phones.firstOrNull()?.first?.let(onCallNumber) },
                                onTogglePin = { togglePin(c.contactId) },
                                onOpenInfo = { detailContact = c },
                            )
                        }
                    }
                    if (regularList.isNotEmpty()) {
                        item { KrillionSectionHeader(title = appString(R.string.section_all_contacts)) }
                        items(items = regularList, key = { it.contactId }) { c ->
                            ContactRowItem(
                                contact = c,
                                isPinned = false,
                                onCall = { c.phones.firstOrNull()?.first?.let(onCallNumber) },
                                onTogglePin = { togglePin(c.contactId) },
                                onOpenInfo = { detailContact = c },
                            )
                        }
                    }
                }
            }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = searchQuery,
            placeholder = appString(R.string.tab_contacts),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = { searchQuery = it },
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (showSearchDialog) 0.dp else 16.dp,
                bottom = if (showSearchDialog) 0.dp else 84.dp,
            ),
        )
        if (!showSearchDialog) {
            KrillionPrimaryFab(
                icon = Icons.Outlined.Add,
                contentDescription = appString(R.string.cd_add_contact),
                onClick = onAddContact,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding.current + 16.dp,
                    ),
            )
        }
    }

    detailContact?.let { contact ->
        val isPinned = contact.contactId in pinnedIds
        var noteText by remember(contact.contactId) {
            mutableStateOf(viewPrefsRepo.getString("note_${contact.contactId}", ""))
        }
        AlertDialog(
            onDismissRequest = { detailContact = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(contact.displayName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    KrillionLiquidToggleIcon(
                        checked = isPinned,
                        onCheckedChange = { togglePin(contact.contactId) },
                        checkedIcon = Icons.Rounded.PushPin,
                        uncheckedIcon = Icons.Outlined.PushPin,
                        contentDescription = appString(if (isPinned) R.string.btn_unpin else R.string.btn_pin),
                        checkedTint = MaterialTheme.colorScheme.primary,
                        uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    contact.phones.forEach { (num, typeLabel) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(num, fontWeight = FontWeight.Medium)
                                    Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onCallNumber(num) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Outlined.Call, contentDescription = num, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { PhoneSystemBridge.openSmsForNumber(context, num) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Outlined.Sms, contentDescription = appString(R.string.btn_sms), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText(contact.displayName, num))
                                    },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.btn_copy), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (contact.emails.isNotEmpty()) {
                        HorizontalDivider()
                        contact.emails.forEach { mail ->
                            Text(mail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(appString(R.string.contact_notes_label)) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewPrefsRepo.putString("note_${contact.contactId}", noteText)
                        PhoneSystemBridge.writeContactNoteToNotesVault(
                            context = context,
                            contactName = contact.displayName,
                            phones = contact.phones,
                            emails = contact.emails,
                            noteBody = noteText,
                        )
                        onMessage(appResources.getString(R.string.msg_contact_note_saved))
                        detailContact = null
                    },
                ) {
                    Text(appString(R.string.btn_save_note))
                }
            },
            dismissButton = {
                TextButton(onClick = { detailContact = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }
}

@Composable
private fun ContactRowItem(
    contact: RichContactEntry,
    isPinned: Boolean,
    onCall: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenInfo: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onCall),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KrillionLiquidToggleIcon(
                checked = isPinned,
                onCheckedChange = { onTogglePin() },
                checkedIcon = Icons.Rounded.PushPin,
                uncheckedIcon = Icons.Outlined.PushPin,
                contentDescription = contact.displayName,
                checkedTint = MaterialTheme.colorScheme.primary,
                uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                iconSize = 18.dp,
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val primaryPhone = contact.phones.firstOrNull()?.first.orEmpty()
                val extraCount = (contact.phones.size - 1).coerceAtLeast(0)
                Text(
                    text = if (extraCount > 0) "$primaryPhone (+$extraCount)" else primaryPhone,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onOpenInfo) {
                Icon(Icons.Outlined.Info, contentDescription = appString(DesignR.string.krillion_cd_info), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * Tela completa para criar um novo contato diretamente no dispositivo (com fallback via Intent).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddContactScreen(
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onContactSaved: (
        contactId: String,
        displayName: String,
        phones: List<Pair<String, String>>,
        email: String,
        note: String,
    ) -> Unit,
    onSaveFailed: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appResources = LocalAppResources.current

    var displayName by remember { mutableStateOf("") }
    var phoneRows by remember { mutableStateOf(listOf("" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)) }
    var email by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val phoneTypes = remember {
        listOf(
            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE to R.string.phone_type_mobile,
            ContactsContract.CommonDataKinds.Phone.TYPE_HOME to R.string.phone_type_home,
            ContactsContract.CommonDataKinds.Phone.TYPE_WORK to R.string.phone_type_work,
            ContactsContract.CommonDataKinds.Phone.TYPE_OTHER to R.string.phone_type_other,
        )
    }

    fun performSave() {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || saving) return
        val validPhones = phoneRows.filter { it.first.isNotBlank() }
        saving = true
        scope.launch {
            val insertedId = PhoneSystemBridge.insertContact(
                context = context,
                displayName = cleanName,
                phones = validPhones,
                email = email.trim(),
            )
            saving = false
            if (insertedId != null) {
                val labeledPhones = validPhones.map { (num, typeInt) ->
                    val labelRes = phoneTypes.firstOrNull { it.first == typeInt }?.second ?: R.string.phone_type_other
                    num.trim() to appResources.getString(labelRes)
                }
                onContactSaved(insertedId, cleanName, labeledPhones, email.trim(), note.trim())
            } else {
                onSaveFailed()
            }
        }
    }

    val writeContactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            performSave()
        } else {
            PhoneSystemBridge.openSystemInsertContact(
                context = context,
                displayName = displayName,
                phone = phoneRows.firstOrNull()?.first.orEmpty(),
                email = email,
            )
            onBack()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_back))
                    }
                },
                title = { Text(appString(R.string.add_contact_title)) },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Button(
                            enabled = displayName.isNotBlank() && !saving,
                            onClick = {
                                val hasWrite = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_CONTACTS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasWrite) {
                                    performSave()
                                } else {
                                    writeContactsLauncher.launch(Manifest.permission.WRITE_CONTACTS)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(appString(R.string.btn_save_contact))
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text(appString(R.string.field_contact_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            phoneRows.forEachIndexed { idx, (number, typeInt) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = number,
                                onValueChange = { updated ->
                                    phoneRows = phoneRows.toMutableList().apply {
                                        this[idx] = updated to typeInt
                                    }
                                },
                                label = { Text(appString(R.string.hint_phone_number)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f),
                            )
                            if (phoneRows.size > 1) {
                                IconButton(
                                    onClick = {
                                        phoneRows = phoneRows.toMutableList().apply { removeAt(idx) }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(DesignR.string.krillion_cd_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                        KrillionDropdownSelector(
                            items = phoneTypes.map { it.first },
                            selectedItem = typeInt,
                            itemLabel = { t ->
                                val res = phoneTypes.firstOrNull { it.first == t }?.second ?: R.string.phone_type_other
                                appResources.getString(res)
                            },
                            onSelect = { newType ->
                                phoneRows = phoneRows.toMutableList().apply {
                                    this[idx] = number to newType
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            TextButton(
                onClick = {
                    phoneRows = phoneRows + ("" to ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                },
            ) {
                Text(appString(R.string.btn_add_phone))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(appString(R.string.field_contact_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(appString(R.string.contact_notes_label)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
