package com.krillion.messages

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Quickreply
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.locale.appString
import com.krillion.messages.data.MessagesRepository
import com.krillion.messages.data.SmsStoreBridge
import com.krillion.messages.model.MessagesDatabase
import com.krillion.messages.model.MessagesFilterEngine
import com.krillion.messages.model.OtpAndSpamEngine
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsItem
import com.krillion.messages.model.SmsThreadSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MessagesTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    INBOX(R.string.tab_inbox, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    SCHEDULED(R.string.tab_scheduled, Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    SPAM(R.string.tab_spam, Icons.Rounded.Shield, Icons.Outlined.Shield),
}

/**
 * Interface principal do Krillion Messages (Caixa SMS com telas completas de conversa e envio,
 * seletor de contatos, menu de respostas rápidas e destaque OTP na cor do tema).
 */
@Composable
fun MessagesApp(
    appState: KrillionAppState,
    repository: MessagesRepository,
    database: MessagesDatabase,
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
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    openThreadAddress: String?,
    onOpenThread: (String?) -> Unit,
    showComposeDialog: Boolean,
    initialComposeRecipient: String = "",
    initialComposeBody: String = "",
    onToggleComposeDialog: (Boolean) -> Unit,
    showSettingsScreen: Boolean,
    onToggleSettings: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    var searchExpanded by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { onRefresh() }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { onRefresh() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(repository.exportJson().toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, R.string.backup_saved_msg, Toast.LENGTH_SHORT).show()
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        }.getOrNull().orEmpty()
        val ok = repository.importJson(text)
        Toast.makeText(
            context,
            if (ok) R.string.backup_restored_msg else R.string.backup_invalid_msg,
            Toast.LENGTH_SHORT,
        ).show()
    }

    fun copyOtpToClipboard(code: String) {
        val cb = context.getSystemService(ClipboardManager::class.java)
        cb?.setPrimaryClip(ClipData.newPlainText("OTP", code))
        Toast.makeText(context, context.getString(R.string.otp_copied_msg, code), Toast.LENGTH_SHORT).show()
    }

    fun handleDeleteThread(thread: SmsThreadSummary) {
        val removedFromSystem = SmsStoreBridge.deleteThread(context, thread.threadId, thread.address)
        repository.markThreadDeleted(thread.threadId, thread.address)
        if (openThreadAddress == thread.address) onOpenThread(null)
        onRefresh()
        Toast.makeText(
            context,
            if (removedFromSystem) R.string.thread_deleted_msg else R.string.thread_removed_local_msg,
            Toast.LENGTH_SHORT,
        ).show()
    }

    // Tela completa de conversa aberta
    val activeAddress = openThreadAddress
    if (activeAddress != null) {
        val threadSummary = threads.firstOrNull { it.address == activeAddress }
        val threadMessages = remember(allMessages, activeAddress) {
            allMessages.filter { it.address == activeAddress }.sortedBy { it.dateMillis }
        }
        val isPinned = activeAddress in database.pinnedAddresses
        BackHandler { onOpenThread(null) }
        ThreadDetailScreen(
            title = threadSummary?.displayName ?: activeAddress,
            address = activeAddress,
            messages = threadMessages,
            templates = database.quickTemplates,
            isPinned = isPinned,
            canDelete = threadSummary != null,
            onBack = { onOpenThread(null) },
            onTogglePin = { repository.togglePinned(activeAddress) },
            onDeleteThread = { threadSummary?.let(::handleDeleteThread) },
            onCopyOtp = ::copyOtpToClipboard,
            onSendReply = { body ->
                val ok = SmsStoreBridge.sendSms(context, activeAddress, body, hasSendSmsPerm)
                Toast.makeText(
                    context,
                    if (ok) R.string.sms_sent_msg else R.string.sms_failed_msg,
                    Toast.LENGTH_SHORT,
                ).show()
                if (ok) onRefresh()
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

    BackHandler(enabled = showSettingsScreen) { onToggleSettings(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = MessagesTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(MessagesTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
    Scaffold(
        topBar = {
            KrillionTopAppBar(
                title = appString(R.string.app_name),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onToggleSettings(true) },
                onBackFromSettings = { onToggleSettings(false) },
                actions = {
                    if (!showSettingsScreen) {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen && !(selectedTab == MessagesTab.INBOX && searchExpanded)) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(MessagesTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && !(selectedTab == MessagesTab.INBOX && searchExpanded)) {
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
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-messages-rules.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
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
                    threads = threads,
                    hasReadSmsPerm = hasReadSmsPerm,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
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
                    onOpenThread = onOpenThread,
                    onCopyOtp = ::copyOtpToClipboard,
                    onTogglePin = repository::togglePinned,
                    onToggleArchive = repository::toggleArchived,
                    onDeleteThread = ::handleDeleteThread,
                    onArchiveExpiredOtps = { ids ->
                        repository.archiveThreads(ids)
                        Toast.makeText(
                            context,
                            context.getString(R.string.msg_otps_archived_fmt, ids.size),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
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
}

@Composable
private fun InboxTab(
    database: MessagesDatabase,
    threads: List<SmsThreadSummary>,
    hasReadSmsPerm: Boolean,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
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
    onOpenThread: (String) -> Unit,
    onCopyOtp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleArchive: (Long) -> Unit,
    onDeleteThread: (SmsThreadSummary) -> Unit,
    onArchiveExpiredOtps: (List<Long>) -> Unit,
) {
    val activeFilter = database.filters.firstOrNull { it.id == selectedFilterId }
    val visibleThreads = remember(threads, database.deletedThreadIds, database.deletedAddresses) {
        threads.filterNot { thread ->
            (thread.threadId > 0L && thread.threadId in database.deletedThreadIds) ||
                (thread.threadId <= 0L && thread.address in database.deletedAddresses)
        }
    }
    val expiredOtpIds = remember(visibleThreads, database.archivedThreads, database.pinnedAddresses) {
        OtpAndSpamEngine.findExpiredOtpThreadIds(
            threads = visibleThreads,
            archivedThreadIds = database.archivedThreads.toSet(),
            pinnedAddresses = database.pinnedAddresses.toSet(),
            nowMillis = System.currentTimeMillis(),
            maxAgeHours = 24,
        )
    }
    val filteredThreads = remember(visibleThreads, database, activeFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        visibleThreads.filter { thread ->
            val isPinned = thread.address in database.pinnedAddresses
            val isArchived = thread.threadId in database.archivedThreads
            val isSpam = OtpAndSpamEngine.matchesSpam(thread.address, thread.lastBody, database.spamRules) != null
            val matchesFilter = if (activeFilter == null) {
                !isArchived && !isSpam
            } else {
                MessagesFilterEngine.matches(thread, isPinned, isArchived, isSpam, activeFilter)
            }
            val matchesSearch = q.isEmpty() ||
                thread.displayName.lowercase().contains(q) ||
                thread.address.lowercase().contains(q) ||
                thread.lastBody.lowercase().contains(q)
            matchesFilter && matchesSearch
        }.sortedWith(
            compareByDescending<SmsThreadSummary> { it.address in database.pinnedAddresses }
                .thenByDescending { it.lastDateMillis },
        )
    }

    var confirmDeleteThread by remember { mutableStateOf<SmsThreadSummary?>(null) }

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

            if (expiredOtpIds.isNotEmpty()) {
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
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                    items(filteredThreads, key = { "${it.threadId}_${it.address}" }) { thread ->
                        val isPinned = thread.address in database.pinnedAddresses
                        val isArchived = thread.threadId in database.archivedThreads
                        val isOtp = thread.detectedOtp != null
                        val isSpam = OtpAndSpamEngine.matchesSpam(thread.address, thread.lastBody, database.spamRules) != null

                        val sem = LocalKrillionSemanticColors.current
                        val stripeColor = when {
                            isSpam -> sem.danger
                            isOtp -> sem.otpHighlight
                            isPinned || thread.unreadCount > 0 -> MaterialTheme.colorScheme.primary
                            else -> null
                        }
                        KrillionBundledCard(
                            onClick = { onOpenThread(thread.address) },
                            selected = isOtp || isPinned,
                            accentColor = if (isOtp) sem.otpHighlight else MaterialTheme.colorScheme.primary,
                            accentStripeColor = stripeColor,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    KrillionIconBadge(
                                        icon = Icons.Outlined.ChatBubbleOutline,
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
                                        if (isPinned) BadgeChip(stringResource(R.string.pinned_badge))
                                        if (isArchived) BadgeChip(stringResource(R.string.archived_badge))
                                        if (isSpam) BadgeChip(stringResource(R.string.spam_badge))
                                    }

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
                                        IconButton(onClick = { confirmDeleteThread = thread }) {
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

    val targetDelete = confirmDeleteThread
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteThread = null },
            title = { Text(appString(R.string.confirm_delete_thread_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.confirm_delete_thread_msg,
                        targetDelete.displayName,
                        targetDelete.messageCount,
                    ),
                )
            },
            confirmButton = {
                KrillionHoldToConfirmButton(
                    label = appString(R.string.btn_delete),
                    onConfirmed = {
                        confirmDeleteThread = null
                        onDeleteThread(targetDelete)
                    },
                    icon = Icons.Outlined.DeleteOutline,
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteThread = null }) {
                    Text(stringResource(DesignR.string.krillion_btn_cancel))
                }
            },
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
    onSendScheduledNow: (com.krillion.messages.model.ScheduledSmsItem) -> Unit,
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

/**
 * Botão compacto que abre uma lista vertical de respostas rápidas (sem chips soltos na tela).
 */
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

/**
 * Tela completa para envio de novo SMS com seletor de contatos, menu de respostas rápidas e agendamento.
 */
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

            // Sugestões verticais ao vivo de contatos correspondentes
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

            // Seção de mensagem com botão de menu para respostas rápidas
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

            // Opção de agendamento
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

/**
 * Tela completa de visualização e resposta de uma conversa SMS, com destaque de borda na cor
 * do tema em mensagens OTP e respostas rápidas agrupadas em um único botão de menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onCopyOtp: (String) -> Unit,
    onSendReply: (String) -> Unit,
    onShareThread: () -> Unit,
) {
    var replyBody by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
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
                                    onSendReply(replyBody)
                                    replyBody = ""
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
                    val msgOtp = OtpAndSpamEngine.extractOtpCode(m.body)
                    val bubbleBg = if (m.isIncoming) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                    val bubbleBorder = when {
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
                            modifier = Modifier.widthIn(max = 300.dp),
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
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(appString(R.string.confirm_delete_thread_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.confirm_delete_thread_msg,
                        title,
                        messages.size,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeleteThread()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(appString(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

private fun formatSmsDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))
}
