package com.krillion.messages

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateMapOf
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Quickreply
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.common.shizuku.ShizukuState
import com.krillion.core.common.shizuku.ShizukuStatus
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.messages.data.MessagesRepository
import com.krillion.messages.data.SmsStoreBridge
import com.krillion.messages.model.MessageFolder
import com.krillion.messages.model.MessagesDatabase
import com.krillion.messages.model.MessagesFilterEngine
import com.krillion.messages.model.OtpAndSpamEngine
import com.krillion.messages.model.ScheduledSmsItem
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsItem
import com.krillion.messages.model.SmsThreadSummary
import com.krillion.messages.wifi.KrillionWifiChatEngine
import com.krillion.messages.wifi.WifiChatStore
import com.krillion.messages.wifi.WifiChatTab
import com.krillion.messages.wifi.WifiConversationScreen
import com.krillion.messages.wifi.WifiRuntimeState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MessagesTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    INBOX(R.string.tab_inbox, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    WIFI(R.string.tab_wifi, Icons.Rounded.Wifi, Icons.Outlined.Wifi),
    SCHEDULED(R.string.tab_scheduled, Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    SPAM(R.string.tab_spam, Icons.Rounded.Shield, Icons.Outlined.Shield),
}

private sealed class PendingSystemDelete {
    data class Threads(val items: List<SmsThreadSummary>) : PendingSystemDelete()
    data class Messages(val ids: List<String>) : PendingSystemDelete()
}

@Composable
fun MessagesApp(
    appState: KrillionAppState,
    repository: MessagesRepository,
    database: MessagesDatabase,
    wifiEngine: KrillionWifiChatEngine,
    wifiStore: WifiChatStore,
    wifiRuntime: WifiRuntimeState,
    shizukuState: ShizukuState,
    allMessages: List<SmsItem>,
    threads: List<SmsThreadSummary>,
    contacts: List<SmsContactOption>,
    hasReadSmsPerm: Boolean,
    hasSendSmsPerm: Boolean,
    hasContactsPerm: Boolean,
    selectedTab: MessagesTab,
    onSelectTab: (MessagesTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    openThreadAddress: String?,
    onOpenThread: (String?) -> Unit,
    openWifiPeerId: String?,
    onOpenWifiPeer: (String?) -> Unit,
    showComposeDialog: Boolean,
    initialComposeRecipient: String = "",
    initialComposeBody: String = "",
    onToggleComposeDialog: (Boolean) -> Unit,
    onOpenComposeWith: (String, String) -> Unit,
    showSettingsScreen: Boolean,
    onToggleSettings: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchExpanded by remember { mutableStateOf(false) }
    var pendingSystemDelete by remember { mutableStateOf<PendingSystemDelete?>(null) }
    var selectedThreadKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { onRefresh() }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onRefresh() }

    fun executePendingDelete(target: PendingSystemDelete) {
        scope.launch {
            when (target) {
                is PendingSystemDelete.Threads -> {
                    val res = SmsStoreBridge.deleteThreads(context, target.items)
                    if (res.deletedFromSystem) {
                        val allTids = target.items.flatMap { it.threadIds }
                        val allAddrs = target.items.flatMap { it.addresses }
                        repository.clearDeletedMarker(allTids, allAddrs)
                        target.items.forEach { t ->
                            if (openThreadAddress != null && openThreadAddress in t.addresses) {
                                onOpenThread(null)
                            }
                        }
                        selectedThreadKeys = emptySet()
                        onRefresh()
                        Toast.makeText(
                            context,
                            context.getString(R.string.thread_deleted_msg, res.deletedRows),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else if (res.needsSystemPermission) {
                        pendingSystemDelete = target
                    } else {
                        target.items.forEach { t -> repository.markThreadDeleted(t.threadId, t.address) }
                        if (openThreadAddress != null && target.items.any { openThreadAddress in it.addresses }) {
                            onOpenThread(null)
                        }
                        selectedThreadKeys = emptySet()
                        onRefresh()
                        Toast.makeText(context, R.string.thread_removed_local_msg, Toast.LENGTH_SHORT).show()
                    }
                }

                is PendingSystemDelete.Messages -> {
                    val res = SmsStoreBridge.deleteMessagesByIds(context, target.ids)
                    if (res.deletedFromSystem) {
                        onRefresh()
                        Toast.makeText(
                            context,
                            context.getString(R.string.thread_deleted_msg, res.deletedRows),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else if (res.needsSystemPermission) {
                        pendingSystemDelete = target
                    }
                }
            }
        }
    }

    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val pending = pendingSystemDelete
        if (pending != null && SmsStoreBridge.isDefaultSmsApp(context)) {
            pendingSystemDelete = null
            executePendingDelete(pending)
        }
    }

    val backupLaunchers = com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportJson() },
        onImportJson = { text -> repository.importJson(text) },
        onExportFinished = { ok ->
            if (ok) Toast.makeText(context, R.string.backup_saved_msg, Toast.LENGTH_SHORT).show()
        },
        onImportFinished = { ok ->
            Toast.makeText(
                context,
                if (ok) R.string.backup_restored_msg else R.string.backup_invalid_msg,
                Toast.LENGTH_SHORT,
            ).show()
        },
    )

    fun copyOtpToClipboard(code: String) {
        com.krillion.core.common.KrillionClipboard.copyText(
            context = context,
            label = "OTP",
            text = code,
            toastMessage = context.getString(R.string.otp_copied_msg, code),
            sensitive = true,
        )
    }

    @Composable
    fun renderSystemDeleteDialog() {
        val pending = pendingSystemDelete ?: return
        val shizukuInstalled = shizukuState.status != ShizukuStatus.NOT_INSTALLED
        AlertDialog(
            onDismissRequest = { pendingSystemDelete = null },
            title = { Text(appString(R.string.system_delete_perm_title)) },
            text = { Text(appString(R.string.system_delete_perm_msg)) },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = {
                            val intent = SmsStoreBridge.createRequestDefaultSmsIntent(context)
                            if (intent != null) {
                                defaultSmsLauncher.launch(intent)
                            } else {
                                Toast.makeText(context, R.string.sms_failed_msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Text(appString(R.string.btn_set_default_sms))
                    }
                    if (shizukuInstalled) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    KrillionShizukuBridge.refresh(context)
                                    if (KrillionShizukuBridge.isReady()) {
                                        val granted = SmsStoreBridge.ensureWriteSmsViaShizuku(context)
                                        if (granted) {
                                            pendingSystemDelete = null
                                            executePendingDelete(pending)
                                        }
                                    } else {
                                        KrillionShizukuBridge.requestPermission()
                                    }
                                }
                            },
                        ) {
                            Text(appString(R.string.btn_authorize_shizuku))
                        }
                    }
                    if (pending is PendingSystemDelete.Threads) {
                        TextButton(
                            onClick = {
                                pending.items.forEach { repository.markThreadDeleted(it.threadId, it.address) }
                                if (openThreadAddress != null && pending.items.any { openThreadAddress in it.addresses }) {
                                    onOpenThread(null)
                                }
                                selectedThreadKeys = emptySet()
                                pendingSystemDelete = null
                                onRefresh()
                                Toast.makeText(context, R.string.thread_removed_local_msg, Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Text(appString(R.string.btn_hide_local_only))
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSystemDelete = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    // Tela de conversa Wi-Fi E2EE
    val activeWifiPeerId = openWifiPeerId
    if (activeWifiPeerId != null) {
        val peer = wifiStore.peers.firstOrNull { it.peerId == activeWifiPeerId }
        if (peer != null) {
            val peerMsgs = remember(wifiStore.messages, activeWifiPeerId) {
                wifiStore.messages.filter { it.peerId == activeWifiPeerId }.sortedBy { it.timestampMillis }
            }
            BackHandler { onOpenWifiPeer(null) }
            WifiConversationScreen(
                engine = wifiEngine,
                peer = peer,
                messages = peerMsgs,
                runtime = wifiRuntime,
                onBack = { onOpenWifiPeer(null) },
                onFallbackSms = { phone, body -> onOpenComposeWith(phone, body) },
            )
            return
        } else {
            LaunchedEffect(Unit) { onOpenWifiPeer(null) }
        }
    }

    // Tela completa de conversa SMS aberta
    val drafts = remember { mutableStateMapOf<String, String>() }
    val activeAddress = openThreadAddress
    if (activeAddress != null) {
        val threadSummary = threads.firstOrNull { activeAddress in it.addresses || it.address == activeAddress }
        val threadMessages = remember(allMessages, activeAddress, threadSummary) {
            val matchKey = threadSummary?.threadKey
            allMessages.filter {
                it.address == activeAddress ||
                    (matchKey != null && it.address.filter(Char::isDigit).takeLast(8) == matchKey)
            }.sortedBy { it.dateMillis }
        }
        val isPinned = activeAddress in database.pinnedAddresses
        BackHandler { onOpenThread(null) }
        ThreadDetailScreen(
            title = threadSummary?.displayName ?: activeAddress,
            address = activeAddress,
            drafts = drafts,
            messages = threadMessages,
            templates = database.quickTemplates,
            isPinned = isPinned,
            canDelete = threadSummary != null,
            onBack = { onOpenThread(null) },
            onTogglePin = { repository.togglePinned(activeAddress) },
            onDeleteThread = { threadSummary?.let { executePendingDelete(PendingSystemDelete.Threads(listOf(it))) } },
            onDeleteMessages = { ids -> executePendingDelete(PendingSystemDelete.Messages(ids)) },
            onCopyOtp = ::copyOtpToClipboard,
            onSendReply = { body ->
                val ok = SmsStoreBridge.sendSms(context, activeAddress, body, hasSendSmsPerm)
                Toast.makeText(
                    context,
                    if (ok) R.string.sms_sent_msg else R.string.sms_failed_msg,
                    Toast.LENGTH_SHORT,
                ).show()
                if (ok) onRefresh()
                ok
            },
            onShareThread = {
                val transcript = threadMessages.joinToString("\n") { m ->
                    val prefix = if (m.isIncoming) "<-" else "->"
                    "$prefix [${formatSmsDate(m.dateMillis)}] ${m.body}"
                }
                KrillionShareHelper.sharePlainText(
                    context = context,
                    title = threadSummary?.displayName ?: activeAddress,
                    body = transcript,
                    chooserTitle = context.getString(R.string.thread_export_notes),
                )
            },
        )
        renderSystemDeleteDialog()
        return
    }

    // Tela completa para compor/enviar novo SMS com seletor de contatos
    if (showComposeDialog) {
        BackHandler { onToggleComposeDialog(false) }
        ComposeSmsScreen(
            initialRecipient = initialComposeRecipient,
            initialBody = initialComposeBody,
            templates = database.quickTemplates,
            contacts = contacts,
            hasContactsPerm = hasContactsPerm,
            onRequestContactsPerm = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
            onBack = { onToggleComposeDialog(false) },
            onSendNow = { recipient, body ->
                val ok = SmsStoreBridge.sendSms(context, recipient, body, hasSendSmsPerm)
                Toast.makeText(
                    context,
                    if (ok) R.string.sms_sent_msg else R.string.sms_failed_msg,
                    Toast.LENGTH_SHORT,
                ).show()
                if (ok) {
                    onToggleComposeDialog(false)
                    onRefresh()
                }
            },
            onSchedule = { recipient, body, delayMinutes ->
                repository.addScheduledSms(recipient, body, delayMinutes)
                Toast.makeText(context, R.string.scheduled_added_msg, Toast.LENGTH_SHORT).show()
                onToggleComposeDialog(false)
            },
        )
        return
    }

    val isSelectingInbox = selectedTab == MessagesTab.INBOX && !showSettingsScreen && selectedThreadKeys.isNotEmpty()

    BackHandler(enabled = showSettingsScreen) { onToggleSettings(false) }
    BackHandler(enabled = isSelectingInbox) { selectedThreadKeys = emptySet() }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = {
            selectedThreadKeys = emptySet()
            onSelectTab(it)
        },
        enabled = !showSettingsScreen && !isSelectingInbox,
    )

    val navItems = MessagesTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    val visibleInboxThreads = remember(threads, database.deletedThreadIds, database.deletedAddresses) {
        threads.filterNot { thread ->
            (thread.threadId > 0L && thread.threadId in database.deletedThreadIds) ||
                (thread.threadId <= 0L && thread.address in database.deletedAddresses)
        }
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx ->
            selectedThreadKeys = emptySet()
            onSelectTab(MessagesTab.entries[idx])
        },
        showNavigation = !showSettingsScreen && !isSelectingInbox,
    ) { isExpandedWidth ->
        Scaffold(
            topBar = {
                if (isSelectingInbox) {
                    @OptIn(ExperimentalMaterial3Api::class)
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        navigationIcon = {
                            IconButton(onClick = { selectedThreadKeys = emptySet() }) {
                                Icon(Icons.Outlined.Close, contentDescription = appString(DesignR.string.krillion_btn_cancel))
                            }
                        },
                        title = { Text(appString(R.string.selected_count_fmt, selectedThreadKeys.size)) },
                        actions = {
                            IconButton(
                                onClick = {
                                    val allKeys = visibleInboxThreads.mapTo(HashSet()) { it.threadKey }
                                    selectedThreadKeys = if (selectedThreadKeys.size >= allKeys.size && allKeys.isNotEmpty()) {
                                        emptySet()
                                    } else {
                                        allKeys
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.SelectAll, contentDescription = appString(R.string.btn_select_all))
                            }
                        },
                    )
                } else {
                    KrillionTopAppBar(
                        title = appString(R.string.app_name),
                        showSettingsScreen = showSettingsScreen,
                        themeTransitionState = appState.themeTransitionState,
                        onOpenSettings = { onToggleSettings(true) },
                        onBackFromSettings = { onToggleSettings(false) },
                        actions = {
                            if (!showSettingsScreen) {
                                if (selectedTab == MessagesTab.INBOX && visibleInboxThreads.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            selectedThreadKeys = visibleInboxThreads.firstOrNull()?.let { setOf(it.threadKey) }.orEmpty()
                                        },
                                    ) {
                                        Icon(Icons.Outlined.Checklist, contentDescription = appString(R.string.btn_select_all))
                                    }
                                }
                                IconButton(onClick = onRefresh) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                                }
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!isExpandedWidth && !showSettingsScreen && !isSelectingInbox && !(selectedTab == MessagesTab.INBOX && searchExpanded)) {
                    KrillionGlideNavigationBar(
                        items = navItems,
                        selectedIndex = selectedTab.ordinal,
                        onSelect = { idx -> onSelectTab(MessagesTab.entries[idx]) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            },
            floatingActionButton = {
                if (!showSettingsScreen && !isSelectingInbox && selectedTab != MessagesTab.WIFI && !(selectedTab == MessagesTab.INBOX && searchExpanded)) {
                    KrillionPrimaryFab(
                        icon = Icons.Outlined.Edit,
                        contentDescription = appString(R.string.btn_compose),
                        onClick = { onToggleComposeDialog(true) },
                    )
                }
            },
        ) { innerPadding ->
            KrillionTabTransition(
                targetState = if (showSettingsScreen) null else selectedTab,
                modifier = Modifier.fillMaxSize(),
            ) { activeTab ->
                if (activeTab == null) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.settings_subtitle),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.padding(innerPadding),
                        defaultAppConfig = com.krillion.core.designsystem.components.KrillionDefaultAppConfig(
                            title = "Default SMS App",
                            subtitle = "Set Krillion Messages as your default SMS handler",
                            roleName = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                android.app.role.RoleManager.ROLE_SMS
                            } else null,
                        ),
                        showBatteryOptimizationOption = true,
                        extraSections = {
                            KrillionShizukuSettingsCard(
                                benefitDescription = appString(R.string.shizuku_messages_benefit),
                            )
                            KrillionBackupSection(
                                onExportClick = { backupLaunchers.launchExport("krillion-messages-rules.json") },
                                onImportClick = { backupLaunchers.launchImport() },
                            )
                        },
                    )
                    return@KrillionTabTransition
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding.withoutBottom()),
                    ) {
                        when (activeTab) {
                            MessagesTab.INBOX -> InboxTab(
                                database = database,
                                threads = visibleInboxThreads,
                                hasReadSmsPerm = hasReadSmsPerm,
                                selectedFilterId = selectedFilterId,
                                onSelectFilter = onSelectFilter,
                                selectedFolderId = selectedFolderId,
                                onSelectFolder = onSelectFolder,
                                selectedThreadKeys = selectedThreadKeys,
                                onSelectedThreadKeysChange = { selectedThreadKeys = it },
                                searchQuery = searchQuery,
                                onSearchChange = onSearchChange,
                                searchExpanded = searchExpanded,
                                onSearchExpandedChange = { searchExpanded = it },
                                onRequestPerms = {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_SMS,
                                            Manifest.permission.SEND_SMS,
                                            Manifest.permission.READ_CONTACTS,
                                        ),
                                    )
                                },
                                onAddFilter = repository::addFilter,
                                onUpdateFilter = repository::updateFilter,
                                onDeleteFilter = { id ->
                                    repository.deleteFilter(id)
                                    if (selectedFilterId == id) onSelectFilter(null)
                                },
                                onMoveFilter = repository::moveFilter,
                                onResetFilters = {
                                    repository.resetFilters()
                                    onSelectFilter(null)
                                },
                                onCreateFolder = repository::createFolder,
                                onRenameFolder = repository::renameFolder,
                                onDeleteFolder = { id ->
                                    repository.deleteFolder(id)
                                    if (selectedFolderId == id) onSelectFolder(null)
                                },
                                onAssignThreadsToFolder = { keys, folderId ->
                                    repository.assignThreadsToFolder(keys, folderId)
                                    Toast.makeText(
                                        context,
                                        if (folderId == null) R.string.msg_removed_from_folder else R.string.msg_moved_to_folder,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onOpenThread = onOpenThread,
                                onCopyOtp = ::copyOtpToClipboard,
                                onTogglePin = repository::togglePinned,
                                onSetPinnedBatch = repository::setPinnedBatch,
                                onToggleArchive = repository::toggleArchived,
                                onArchiveThreads = repository::archiveThreads,
                                onUnarchiveThreads = repository::unarchiveThreads,
                                onMarkThreadsRead = { tids ->
                                    scope.launch {
                                        SmsStoreBridge.markThreadsRead(context, tids)
                                        onRefresh()
                                        Toast.makeText(context, R.string.msg_marked_read, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onAddSpamSendersBatch = { addrs ->
                                    repository.addSpamSendersBatch(addrs)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.msg_spam_added_fmt, addrs.size),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onDeleteThreads = { list -> executePendingDelete(PendingSystemDelete.Threads(list)) },
                                onArchiveExpiredOtps = { ids ->
                                    repository.archiveThreads(ids)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.msg_otps_archived_fmt, ids.size),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )

                            MessagesTab.WIFI -> WifiChatTab(
                                engine = wifiEngine,
                                store = wifiStore,
                                runtime = wifiRuntime,
                                onOpenPeer = onOpenWifiPeer,
                            )

                            MessagesTab.SCHEDULED -> ScheduledAndTemplatesTab(
                                database = database,
                                onAddTemplate = repository::addTemplate,
                                onDeleteTemplate = repository::deleteTemplate,
                                onSendScheduledNow = { item ->
                                    val ok = SmsStoreBridge.sendSms(context, item.recipient, item.body, hasSendSmsPerm)
                                    Toast.makeText(
                                        context,
                                        if (ok) R.string.sms_sent_msg else R.string.sms_failed_msg,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    if (ok) repository.deleteScheduledSms(item.id)
                                },
                                onDeleteScheduled = repository::deleteScheduledSms,
                            )

                            MessagesTab.SPAM -> SpamBlockerTab(
                                database = database,
                                onAddRule = repository::addSpamRule,
                                onToggleRule = repository::toggleSpamRule,
                                onDeleteRule = repository::deleteSpamRule,
                            )
                        }
                    }
                }
            }
        }
    }

    renderSystemDeleteDialog()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InboxTab(
    database: MessagesDatabase,
    threads: List<SmsThreadSummary>,
    hasReadSmsPerm: Boolean,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    selectedThreadKeys: Set<String>,
    onSelectedThreadKeysChange: (Set<String>) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onRequestPerms: () -> Unit,
    onAddFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onCreateFolder: (String) -> MessageFolder?,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onAssignThreadsToFolder: (Collection<String>, String?) -> Unit,
    onOpenThread: (String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onSetPinnedBatch: (Collection<String>, Boolean) -> Unit,
    onToggleArchive: (Long) -> Unit,
    onArchiveThreads: (Collection<Long>) -> Unit,
    onUnarchiveThreads: (Collection<Long>) -> Unit,
    onMarkThreadsRead: (Collection<Long>) -> Unit,
    onAddSpamSendersBatch: (Collection<String>) -> Unit,
    onDeleteThreads: (List<SmsThreadSummary>) -> Unit,
    onArchiveExpiredOtps: (List<Long>) -> Unit,
) {
    val activeFilter = database.filters.firstOrNull { it.id == selectedFilterId }
    val foldersById = remember(database.folders) { database.folders.associateBy { it.id } }

    val expiredOtpIds = remember(threads, database.archivedThreads, database.pinnedAddresses) {
        OtpAndSpamEngine.findExpiredOtpThreadIds(
            threads = threads,
            archivedThreadIds = database.archivedThreads.toSet(),
            pinnedAddresses = database.pinnedAddresses.toSet(),
            nowMillis = System.currentTimeMillis(),
            maxAgeHours = 24,
        )
    }

    val filteredThreads = remember(threads, database, activeFilter, selectedFolderId, searchQuery, foldersById) {
        val q = searchQuery.trim().lowercase()
        threads.filter { thread ->
            val isPinned = thread.address in database.pinnedAddresses
            val isArchived = thread.threadId in database.archivedThreads
            val isSpam = OtpAndSpamEngine.matchesSpam(thread.address, thread.lastBody, database.spamRules) != null
            val assignedFolderId = database.threadFolderMap[thread.threadKey]
            val assignedFolderName = assignedFolderId?.let { foldersById[it]?.name }

            val matchesFolder = if (selectedFolderId == null) {
                true
            } else {
                assignedFolderId == selectedFolderId
            }

            val matchesFilter = if (activeFilter == null) {
                !isArchived && !isSpam
            } else {
                MessagesFilterEngine.matches(thread, isPinned, isArchived, isSpam, activeFilter, assignedFolderName)
            }
            val matchesSearch = q.isEmpty() ||
                thread.displayName.lowercase().contains(q) ||
                thread.address.lowercase().contains(q) ||
                thread.lastBody.lowercase().contains(q)
            matchesFolder && matchesFilter && matchesSearch
        }.sortedWith(
            compareByDescending<SmsThreadSummary> { it.address in database.pinnedAddresses }
                .thenByDescending { it.lastDateMillis },
        )
    }

    val selectedThreads = remember(threads, selectedThreadKeys) {
        threads.filter { it.threadKey in selectedThreadKeys }
    }
    val inSelectionMode = selectedThreadKeys.isNotEmpty()

    var confirmDeleteThreads by remember { mutableStateOf<List<SmsThreadSummary>?>(null) }
    var confirmSpamBatch by remember { mutableStateOf<List<SmsThreadSummary>?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var managingFolder by remember { mutableStateOf<MessageFolder?>(null) }
    var confirmDeleteFolder by remember { mutableStateOf<MessageFolder?>(null) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!hasReadSmsPerm) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.perm_card_title), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.perm_card_body), style = MaterialTheme.typography.bodySmall)
                        Button(onClick = onRequestPerms) { Text(stringResource(R.string.perm_grant)) }
                    }
                }
            }

            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { onSearchExpandedChange(true) },
                onClear = { onSearchChange("") },
            )

            KrillionEditableFilterBar(
                filters = database.filters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = onSelectFilter,
                onCreateFilter = onAddFilter,
                onUpdateFilter = onUpdateFilter,
                onDeleteFilter = onDeleteFilter,
                onMoveFilter = onMoveFilter,
                onResetDefaults = onResetFilters,
                showRuleField = true,
                ruleHint = stringResource(R.string.filter_rule_hint),
                allLabel = stringResource(R.string.filter_all),
            )

            // Pastas personalizadas para agrupar conversas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (database.folders.isNotEmpty()) {
                    FilterChip(
                        selected = selectedFolderId == null,
                        onClick = { onSelectFolder(null) },
                        label = { Text(appString(R.string.filter_all)) },
                    )
                }
                database.folders.forEach { folder ->
                    val count = threads.count { database.threadFolderMap[it.threadKey] == folder.id }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedFolderId == folder.id) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedFolderId == folder.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                onSelectFolder(if (selectedFolderId == folder.id) null else folder.id)
                            },
                            onLongClick = { managingFolder = folder },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selectedFolderId == folder.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${folder.name} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
                AssistChip(
                    onClick = { showCreateFolderDialog = true },
                    label = { Text(appString(R.string.folders_label_new)) },
                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }

            if (expiredOtpIds.isNotEmpty() && !inSelectionMode) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(KrillionTokens.CardRadius),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.otp_cleanup_banner_fmt, expiredOtpIds.size),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onArchiveExpiredOtps(expiredOtpIds) }) {
                            Text(stringResource(R.string.btn_archive_expired_otps))
                        }
                    }
                }
            }

            if (filteredThreads.isEmpty()) {
                KrillionEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = stringResource(R.string.empty_inbox_title),
                    subtitle = stringResource(R.string.empty_inbox_body),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = krillionListPaddingWithDock(
                        if (inSelectionMode) PaddingValues(horizontal = 16.dp, vertical = 8.dp) else KrillionTokens.ListPaddingWithDualFab,
                    ),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(filteredThreads, key = { it.threadKey }) { thread ->
                        val isPinned = thread.address in database.pinnedAddresses
                        val isArchived = thread.threadId in database.archivedThreads
                        val isOtp = thread.detectedOtp != null
                        val isSpam = OtpAndSpamEngine.matchesSpam(thread.address, thread.lastBody, database.spamRules) != null
                        val isSelected = thread.threadKey in selectedThreadKeys
                        val assignedFolder = database.threadFolderMap[thread.threadKey]?.let { foldersById[it] }

                        val sem = LocalKrillionSemanticColors.current
                        val stripeColor = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isSpam -> sem.danger
                            isOtp -> sem.otpHighlight
                            isPinned || thread.unreadCount > 0 -> MaterialTheme.colorScheme.primary
                            else -> null
                        }

                        Surface(
                            shape = RoundedCornerShape(KrillionTokens.CardRadius),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                if (isSelected || isOtp) 1.5.dp else 1.dp,
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isOtp -> sem.otpHighlight.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (inSelectionMode) {
                                            onSelectedThreadKeysChange(
                                                if (isSelected) selectedThreadKeys - thread.threadKey else selectedThreadKeys + thread.threadKey,
                                            )
                                        } else {
                                            onOpenThread(thread.address)
                                        }
                                    },
                                    onLongClick = {
                                        onSelectedThreadKeysChange(
                                            if (isSelected) selectedThreadKeys - thread.threadKey else selectedThreadKeys + thread.threadKey,
                                        )
                                    },
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    KrillionIconBadge(
                                        icon = if (isSelected) Icons.Outlined.Check else Icons.Outlined.ChatBubbleOutline,
                                        tint = stripeColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 38.dp,
                                        iconSize = 18.dp,
                                    )
                                    Text(
                                        text = thread.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = formatSmsDate(thread.lastDateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Text(
                                    text = thread.lastBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = stringResource(R.string.msgs_count_fmt, thread.messageCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (assignedFolder != null) BadgeChip(assignedFolder.name)
                                        if (isPinned) BadgeChip(stringResource(R.string.pinned_badge))
                                        if (isArchived) BadgeChip(stringResource(R.string.archived_badge))
                                        if (isSpam) BadgeChip(stringResource(R.string.spam_badge))
                                    }

                                    if (!inSelectionMode) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            thread.detectedOtp?.let { otp ->
                                                AssistChip(
                                                    onClick = { onCopyOtp(otp) },
                                                    label = { Text(stringResource(R.string.copy_otp_chip, otp)) },
                                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                )
                                            }
                                            KrillionLiquidToggleIcon(
                                                checked = isPinned,
                                                onCheckedChange = { onTogglePin(thread.address) },
                                                checkedIcon = Icons.Outlined.PushPin,
                                                uncheckedIcon = Icons.Outlined.PushPin,
                                                contentDescription = appString(if (isPinned) R.string.unpin_label else R.string.pin_label),
                                                checkedTint = MaterialTheme.colorScheme.primary,
                                                uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            IconButton(onClick = { confirmDeleteThreads = listOf(thread) }) {
                                                Icon(
                                                    Icons.Outlined.DeleteOutline,
                                                    contentDescription = appString(R.string.delete_thread_cd),
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                            IconButton(onClick = { onToggleArchive(thread.threadId) }) {
                                                Icon(
                                                    Icons.Outlined.Archive,
                                                    contentDescription = appString(if (isArchived) R.string.unarchive_label else R.string.archive_label),
                                                    tint = if (isArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Barra de ações em lote quando há conversas selecionadas
            if (inSelectionMode) {
                val allArchived = selectedThreads.isNotEmpty() && selectedThreads.all { it.threadId in database.archivedThreads }
                val allPinned = selectedThreads.isNotEmpty() && selectedThreads.all { it.address in database.pinnedAddresses }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BatchActionButton(
                            icon = Icons.Outlined.DeleteOutline,
                            label = appString(R.string.btn_delete),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { confirmDeleteThreads = selectedThreads },
                        )
                        BatchActionButton(
                            icon = if (allArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            label = appString(if (allArchived) R.string.unarchive_label else R.string.archive_label),
                            onClick = {
                                val ids = selectedThreads.flatMap { it.threadIds }
                                if (allArchived) onUnarchiveThreads(ids) else onArchiveThreads(ids)
                                onSelectedThreadKeysChange(emptySet())
                            },
                        )
                        BatchActionButton(
                            icon = Icons.Outlined.DriveFileMove,
                            label = appString(R.string.btn_folder),
                            onClick = { showMoveToFolderDialog = true },
                        )
                        BatchActionButton(
                            icon = Icons.Outlined.MarkEmailRead,
                            label = appString(R.string.btn_mark_read),
                            onClick = {
                                onMarkThreadsRead(selectedThreads.flatMap { it.threadIds })
                                onSelectedThreadKeysChange(emptySet())
                            },
                        )
                        BatchActionButton(
                            icon = Icons.Outlined.PushPin,
                            label = appString(if (allPinned) R.string.unpin_label else R.string.pin_label),
                            onClick = {
                                onSetPinnedBatch(selectedThreads.flatMap { it.addresses }, !allPinned)
                                onSelectedThreadKeysChange(emptySet())
                            },
                        )
                        BatchActionButton(
                            icon = Icons.Outlined.Shield,
                            label = appString(R.string.btn_spam),
                            onClick = { confirmSpamBatch = selectedThreads },
                        )
                    }
                }
            }
        }

        if (!inSelectionMode) {
            KrillionExpandableSearchFab(
                expanded = searchExpanded,
                query = searchQuery,
                placeholder = stringResource(R.string.search_hint),
                onExpandedChange = onSearchExpandedChange,
                onQueryChange = onSearchChange,
                modifier = Modifier.align(Alignment.BottomEnd).padding(
                    end = if (searchExpanded) 0.dp else 16.dp,
                    bottom = if (searchExpanded) 0.dp else 84.dp,
                ),
            )
        }
    }

    confirmDeleteThreads?.let { targets ->
        val isSingle = targets.size == 1
        val single = targets.firstOrNull()
        KrillionConfirmDialog(
            title = if (isSingle) appString(R.string.confirm_delete_thread_title) else appString(R.string.confirm_delete_selected_title, targets.size),
            message = if (isSingle && single != null) {
                appString(R.string.confirm_delete_thread_msg, single.displayName, single.messageCount)
            } else {
                appString(R.string.confirm_delete_selected_threads_body, targets.size)
            },
            onConfirm = {
                confirmDeleteThreads = null
                onDeleteThreads(targets)
            },
            onDismiss = { confirmDeleteThreads = null },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }

    confirmSpamBatch?.let { targets ->
        val addrs = targets.flatMap { it.addresses }.distinct()
        KrillionConfirmDialog(
            title = appString(R.string.confirm_spam_selected_title, addrs.size),
            message = appString(R.string.confirm_spam_selected_body),
            onConfirm = {
                confirmSpamBatch = null
                onAddSpamSendersBatch(addrs)
                onSelectedThreadKeysChange(emptySet())
            },
            onDismiss = { confirmSpamBatch = null },
            confirmLabel = appString(R.string.btn_spam),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
            confirmIcon = Icons.Outlined.Shield,
        )
    }

    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text(appString(R.string.folders_label_new)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appString(R.string.folder_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateFolder(name)
                        showCreateFolderDialog = false
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    managingFolder?.let { folder ->
        var newName by remember(folder.id) { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { managingFolder = null },
            title = { Text(appString(R.string.folder_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(appString(R.string.folder_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = {
                            managingFolder = null
                            confirmDeleteFolder = folder
                        },
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(appString(R.string.folder_delete_title), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onRenameFolder(folder.id, newName)
                        managingFolder = null
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { managingFolder = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    confirmDeleteFolder?.let { folder ->
        KrillionConfirmDialog(
            title = appString(R.string.folder_delete_title),
            message = appString(R.string.folder_delete_msg, folder.name),
            onConfirm = {
                onDeleteFolder(folder.id)
                confirmDeleteFolder = null
            },
            onDismiss = { confirmDeleteFolder = null },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }

    if (showMoveToFolderDialog) {
        var quickNewName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMoveToFolderDialog = false },
            title = { Text(appString(R.string.folder_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAssignThreadsToFolder(selectedThreadKeys, null)
                                onSelectedThreadKeysChange(emptySet())
                                showMoveToFolderDialog = false
                            },
                    ) {
                        Text(
                            text = appString(R.string.folder_none_option),
                            modifier = Modifier.padding(12.dp),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    database.folders.forEach { folder ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAssignThreadsToFolder(selectedThreadKeys, folder.id)
                                    onSelectedThreadKeysChange(emptySet())
                                    showMoveToFolderDialog = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(folder.name, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = quickNewName,
                            onValueChange = { quickNewName = it },
                            label = { Text(appString(R.string.folders_label_new)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            enabled = quickNewName.isNotBlank(),
                            onClick = {
                                val created = onCreateFolder(quickNewName)
                                if (created != null) {
                                    onAssignThreadsToFolder(selectedThreadKeys, created.id)
                                    onSelectedThreadKeysChange(emptySet())
                                }
                                showMoveToFolderDialog = false
                            },
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = appString(DesignR.string.krillion_btn_add))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveToFolderDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }
}

@Composable
private fun BatchActionButton(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun BadgeChip(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun ScheduledAndTemplatesTab(
    database: MessagesDatabase,
    onAddTemplate: (String) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onSendScheduledNow: (ScheduledSmsItem) -> Unit,
    onDeleteScheduled: (String) -> Unit,
) {
    var newTemplate by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KrillionSectionHeader(title = stringResource(R.string.scheduled_section))
        }
        if (database.scheduledMessages.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.empty_scheduled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(database.scheduledMessages, key = { it.id }) { item ->
                val remainingMin = ((item.scheduledAtMillis - System.currentTimeMillis()) / 60_000L).toInt()
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.recipient, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (remainingMin > 0) stringResource(R.string.schedule_due_fmt, remainingMin) else stringResource(R.string.schedule_ready),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(item.body, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSendScheduledNow(item) }) {
                                Text(stringResource(R.string.send_scheduled_now))
                            }
                            TextButton(onClick = { onDeleteScheduled(item.id) }) {
                                Text(stringResource(R.string.btn_delete))
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            KrillionSectionHeader(title = stringResource(R.string.templates_section))
        }

        item {
            KrillionActionInputBar(
                value = newTemplate,
                onValueChange = { newTemplate = it },
                placeholder = stringResource(R.string.new_template_hint),
                actionContentDescription = stringResource(R.string.add_template),
                onSubmit = {
                    onAddTemplate(newTemplate.trim())
                    newTemplate = ""
                },
            )
        }

        if (database.quickTemplates.isEmpty()) {
            item {
                Text(
                    text = appString(R.string.no_quick_replies),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(database.quickTemplates, key = { it }) { tpl ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Quickreply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tpl,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDeleteTemplate(tpl) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.btn_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpamBlockerTab(
    database: MessagesDatabase,
    onAddRule: (String, String, Boolean) -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
) {
    var ruleLabel by remember { mutableStateOf("") }
    var rulePattern by remember { mutableStateOf("") }
    var isRegex by remember { mutableStateOf(false) }

    var testSender by remember { mutableStateOf("") }
    var testBody by remember { mutableStateOf("") }

    val matchedRule = remember(testSender, testBody, database.spamRules) {
        if (testSender.isBlank() && testBody.isBlank()) null
        else OtpAndSpamEngine.matchesSpam(testSender, testBody, database.spamRules)
    }
    val detectedOtp = remember(testBody) { OtpAndSpamEngine.extractOtpCode(testBody) }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { KrillionSectionHeader(title = stringResource(R.string.spam_section_title)) }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ruleLabel,
                        onValueChange = { ruleLabel = it },
                        label = { Text(stringResource(R.string.spam_label_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = rulePattern,
                        onValueChange = { rulePattern = it },
                        label = { Text(stringResource(R.string.spam_pattern_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.spam_regex_switch))
                        KrillionSwitch(checked = isRegex, onCheckedChange = { isRegex = it })
                    }
                    Button(
                        onClick = {
                            onAddRule(ruleLabel, rulePattern, isRegex)
                            ruleLabel = ""
                            rulePattern = ""
                        },
                        enabled = rulePattern.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.spam_add_rule))
                    }
                }
            }
        }

        if (database.spamRules.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.empty_spam_rules),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(database.spamRules, key = { it.id }) { rule ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = (if (rule.isRegex) "regex: " else "text: ") + rule.pattern,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        KrillionSwitch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) })
                        IconButton(onClick = { onDeleteRule(rule.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.btn_delete))
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            KrillionSectionHeader(title = stringResource(R.string.spam_tester_title))
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = testSender,
                        onValueChange = { testSender = it },
                        label = { Text(stringResource(R.string.spam_tester_sender_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = testBody,
                        onValueChange = { testBody = it },
                        label = { Text(stringResource(R.string.spam_tester_body_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                    if (testSender.isNotBlank() || testBody.isNotBlank()) {
                        Text(
                            text = if (matchedRule != null) {
                                stringResource(R.string.spam_match_result, matchedRule.label)
                            } else {
                                stringResource(R.string.spam_clean_result)
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = if (matchedRule != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                        detectedOtp?.let { code ->
                            Text(
                                text = stringResource(R.string.otp_detected_result, code),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickRepliesMenuButton(
    templates: List<String>,
    onSelectTemplate: (String) -> Unit,
    showLabel: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        if (showLabel) {
            TextButton(onClick = { expanded = true }) {
                Icon(Icons.Outlined.Quickreply, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(R.string.quick_replies_btn))
            }
        } else {
            IconButton(onClick = { expanded = true }) {
                Icon(
                    imageVector = Icons.Outlined.Quickreply,
                    contentDescription = appString(R.string.quick_replies_btn),
                    tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        KrillionOriginMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            transformOrigin = TransformOrigin(0.1f, 0f),
        ) {
            if (templates.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(appString(R.string.no_quick_replies), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    enabled = false,
                    onClick = { expanded = false },
                )
            } else {
                templates.forEach { tpl ->
                    DropdownMenuItem(
                        text = { Text(tpl, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Outlined.Quickreply, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            onSelectTemplate(tpl)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeSmsScreen(
    initialRecipient: String = "",
    initialBody: String = "",
    templates: List<String>,
    contacts: List<SmsContactOption>,
    hasContactsPerm: Boolean,
    onRequestContactsPerm: () -> Unit,
    onBack: () -> Unit,
    onSendNow: (String, String) -> Unit,
    onSchedule: (String, String, Long) -> Unit,
) {
    var recipient by remember(initialRecipient) { mutableStateOf(initialRecipient) }
    var selectedContactName by remember { mutableStateOf<String?>(null) }
    var body by remember(initialBody) { mutableStateOf(initialBody) }
    var scheduleEnabled by remember { mutableStateOf(false) }
    var delayMinutes by remember { mutableStateOf("15") }
    var showContactPicker by remember { mutableStateOf(false) }

    val inlineMatches = remember(recipient, contacts, hasContactsPerm, selectedContactName) {
        if (!hasContactsPerm || recipient.isBlank() || selectedContactName != null) {
            emptyList()
        } else {
            MessagesFilterEngine.filterContacts(contacts, recipient).take(4)
        }
    }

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
                title = { Text(appString(R.string.compose_title)) },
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val canSubmit = recipient.isNotBlank() && body.isNotBlank()
                        if (scheduleEnabled) {
                            OutlinedButton(
                                onClick = { onSendNow(recipient, body) },
                                enabled = canSubmit,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(appString(R.string.send_now))
                            }
                            Button(
                                onClick = {
                                    val mins = delayMinutes.toLongOrNull() ?: 15L
                                    onSchedule(recipient, body, mins)
                                },
                                enabled = canSubmit,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(appString(R.string.schedule_later))
                            }
                        } else {
                            Button(
                                onClick = { onSendNow(recipient, body) },
                                enabled = canSubmit,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(appString(R.string.send_now))
                            }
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
                value = recipient,
                onValueChange = {
                    recipient = it
                    selectedContactName = null
                },
                label = {
                    Text(selectedContactName?.let { "${appString(R.string.recipient_label)} ($it)" } ?: appString(R.string.recipient_label))
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (recipient.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    recipient = ""
                                    selectedContactName = null
                                },
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = appString(DesignR.string.krillion_search_clear))
                            }
                        }
                        IconButton(
                            onClick = {
                                if (!hasContactsPerm) {
                                    onRequestContactsPerm()
                                } else {
                                    showContactPicker = true
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Contacts,
                                contentDescription = appString(R.string.choose_contact),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (inlineMatches.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        inlineMatches.forEachIndexed { idx, c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        recipient = c.number
                                        selectedContactName = c.name
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        c.number,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (idx < inlineMatches.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            if (!hasContactsPerm) {
                OutlinedButton(
                    onClick = onRequestContactsPerm,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(appString(R.string.grant_contacts_perm))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(R.string.message_body_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                QuickRepliesMenuButton(
                    templates = templates,
                    showLabel = true,
                    onSelectTemplate = { tpl ->
                        body = if (body.isBlank()) tpl else "$body $tpl"
                    },
                )
            }

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                placeholder = { Text(appString(R.string.message_body_label)) },
                minLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(appString(R.string.schedule_toggle), style = MaterialTheme.typography.bodyLarge)
                        }
                        KrillionSwitch(checked = scheduleEnabled, onCheckedChange = { scheduleEnabled = it })
                    }
                    if (scheduleEnabled) {
                        OutlinedTextField(
                            value = delayMinutes,
                            onValueChange = { delayMinutes = it.filter { ch -> ch.isDigit() } },
                            label = { Text(appString(R.string.delay_minutes_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showContactPicker) {
        ContactPickerDialog(
            contacts = contacts,
            onSelect = { c ->
                recipient = c.number
                selectedContactName = c.name
                showContactPicker = false
            },
            onDismiss = { showContactPicker = false },
        )
    }
}

@Composable
private fun ContactPickerDialog(
    contacts: List<SmsContactOption>,
    onSelect: (SmsContactOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        MessagesFilterEngine.filterContacts(contacts, query)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.choose_contact)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(appString(R.string.search_contacts_hint)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = appString(R.string.no_contacts_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(filtered, key = { "${it.name}_${it.number}" }) { contact ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(contact) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = contact.number,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.krillion_btn_close)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ThreadDetailScreen(
    title: String,
    address: String,
    messages: List<SmsItem>,
    templates: List<String>,
    isPinned: Boolean,
    canDelete: Boolean,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteThread: () -> Unit,
    onDeleteMessages: (List<String>) -> Unit,
    onCopyOtp: (String) -> Unit,
    drafts: MutableMap<String, String>,
    onSendReply: (String) -> Boolean,
    onShareThread: () -> Unit,
) {
    val context = LocalContext.current
    var replyBody by rememberSaveable(address) { mutableStateOf(drafts[address].orEmpty()) }
    androidx.compose.runtime.DisposableEffect(address) {
        onDispose { if (replyBody.isBlank()) drafts.remove(address) else drafts[address] = replyBody }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var selectedMessageIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    var lastId by rememberSaveable(address) { mutableStateOf<String?>(null) }
    var pending by rememberSaveable(address) { mutableStateOf(0) }
    val tail = messages.lastOrNull()?.id
    LaunchedEffect(address, tail) {
        val previous = lastId
        lastId = tail
        if (tail == null) { pending = 0; return@LaunchedEffect }
        if (previous == tail) return@LaunchedEffect
        val oldIndex = messages.indexOfLast { it.id == previous }
        val visible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        if (previous == null || (oldIndex >= 0 && visible >= oldIndex && selectedMessageIds.isEmpty())) {
            listState.scrollToItem(messages.lastIndex)
            pending = 0
        } else if (oldIndex >= 0) {
            pending += messages.lastIndex - oldIndex
        }
    }
    LaunchedEffect(listState.canScrollForward, tail) {
        if (!listState.canScrollForward) pending = 0
    }

    BackHandler(enabled = selectedMessageIds.isNotEmpty()) { selectedMessageIds = emptySet() }

    val threadScope = rememberCoroutineScope()
    Scaffold(
        floatingActionButton = {
            if (pending > 0 && messages.isNotEmpty()) {
                androidx.compose.material3.FilledTonalButton(onClick = {
                    threadScope.launch { listState.scrollToItem(messages.lastIndex); pending = 0 }
                }) { Text(appString(R.string.new_messages_count, pending)) }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (selectedMessageIds.isNotEmpty()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    navigationIcon = {
                        IconButton(onClick = { selectedMessageIds = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = appString(DesignR.string.krillion_btn_cancel))
                        }
                    },
                    title = { Text(appString(R.string.selected_count_fmt, selectedMessageIds.size)) },
                    actions = {
                        IconButton(
                            onClick = {
                                selectedMessageIds = if (selectedMessageIds.size == messages.size) emptySet() else messages.mapTo(HashSet()) { it.id }
                            },
                        ) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = appString(R.string.btn_select_all))
                        }
                        IconButton(
                            onClick = {
                                val text = messages.filter { it.id in selectedMessageIds }
                                    .sortedBy { it.dateMillis }
                                    .joinToString("\n") { it.body }
                                com.krillion.core.common.KrillionClipboard.copyText(
                                    context = context,
                                    label = "SMS",
                                    text = text,
                                    toastResId = R.string.copied_selected_msg,
                                    sensitive = true,
                                )
                                selectedMessageIds = emptySet()
                            },
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.btn_copy_selected))
                        }
                        IconButton(
                            onClick = {
                                val text = messages.filter { it.id in selectedMessageIds }
                                    .sortedBy { it.dateMillis }
                                    .joinToString("\n") { "${if (it.isIncoming) "<-" else "->"} [${formatSmsDate(it.dateMillis)}] ${it.body}" }
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = title,
                                    body = text,
                                    chooserTitle = context.getString(R.string.thread_export_notes),
                                )
                                selectedMessageIds = emptySet()
                            },
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(DesignR.string.krillion_cd_share))
                        }
                        IconButton(onClick = { confirmDeleteSelected = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = appString(R.string.btn_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_back))
                        }
                    },
                    title = {
                        Column {
                            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (address != title) {
                                Text(
                                    address,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        KrillionLiquidToggleIcon(
                            checked = isPinned,
                            onCheckedChange = { onTogglePin() },
                            checkedIcon = Icons.Outlined.PushPin,
                            uncheckedIcon = Icons.Outlined.PushPin,
                            contentDescription = appString(if (isPinned) R.string.unpin_label else R.string.pin_label),
                            checkedTint = MaterialTheme.colorScheme.primary,
                            uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (canDelete) {
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = appString(R.string.delete_thread_cd),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        IconButton(onClick = onShareThread) {
                            Icon(Icons.Outlined.Share, contentDescription = stringResource(DesignR.string.krillion_cd_share))
                        }
                    },
                )
            }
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        QuickRepliesMenuButton(
                            templates = templates,
                            showLabel = false,
                            onSelectTemplate = { tpl ->
                                replyBody = if (replyBody.isBlank()) tpl else "$replyBody $tpl"
                            },
                        )
                        OutlinedTextField(
                            value = replyBody,
                            onValueChange = { replyBody = it },
                            placeholder = { Text(appString(R.string.quick_reply_label)) },
                            maxLines = 4,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = replyBody.isNotBlank(),
                            onClick = {
                                if (replyBody.isNotBlank()) {
                                    if (onSendReply(replyBody)) replyBody = ""
                                }
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = appString(R.string.send_now),
                                tint = if (replyBody.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                KrillionEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = appString(R.string.empty_thread_messages),
                    subtitle = address,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                items(messages, key = { it.id }) { m ->
                    val isSelected = m.id in selectedMessageIds
                    val msgOtp = OtpAndSpamEngine.extractOtpCode(m.body)
                    val bubbleBg = when {
                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        m.isIncoming -> MaterialTheme.colorScheme.surfaceContainerLow
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val bubbleBorder = when {
                        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        msgOtp != null -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        m.isIncoming -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        else -> null
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (m.isIncoming) Arrangement.Start else Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bubbleBg,
                            border = bubbleBorder,
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .combinedClickable(
                                    onClick = {
                                        if (selectedMessageIds.isNotEmpty()) {
                                            selectedMessageIds = if (isSelected) selectedMessageIds - m.id else selectedMessageIds + m.id
                                        }
                                    },
                                    onLongClick = {
                                        selectedMessageIds = if (isSelected) selectedMessageIds - m.id else selectedMessageIds + m.id
                                    },
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(m.body, style = MaterialTheme.typography.bodyMedium)
                                if (msgOtp != null) {
                                    AssistChip(
                                        onClick = { onCopyOtp(msgOtp) },
                                        label = { Text(stringResource(R.string.copy_otp_chip, msgOtp)) },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    )
                                }
                                Text(
                                    text = formatSmsDate(m.dateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.End),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_thread_title),
            message = appString(R.string.confirm_delete_thread_msg, title, messages.size),
            onConfirm = {
                confirmDelete = false
                onDeleteThread()
            },
            onDismiss = { confirmDelete = false },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }

    if (confirmDeleteSelected) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_selected_title, selectedMessageIds.size),
            message = appString(R.string.confirm_delete_selected_msgs_body, selectedMessageIds.size),
            onConfirm = {
                val ids = selectedMessageIds.toList()
                selectedMessageIds = emptySet()
                confirmDeleteSelected = false
                onDeleteMessages(ids)
            },
            onDismiss = { confirmDeleteSelected = false },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }
}

private fun formatSmsDate(millis: Long): String {
    if (millis <= 0L) return ""
    return com.krillion.core.common.KrillionFormatters.formatShortDateTime(millis)
}
