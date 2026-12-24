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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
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
import com.krillion.core.designsystem.locale.appString
import com.krillion.messages.data.MessagesRepository
import com.krillion.messages.data.SmsStoreBridge
import com.krillion.messages.model.MessagesDatabase
import com.krillion.messages.model.MessagesFilterEngine
import com.krillion.messages.model.OtpAndSpamEngine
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
 * Interface principal do Krillion Messages (Caixa SMS, OTP, Agendados, Modelos e Anti-Spam).
 */
@Composable
fun MessagesApp(
    appState: KrillionAppState,
    repository: MessagesRepository,
    database: MessagesDatabase,
    allMessages: List<SmsItem>,
    threads: List<SmsThreadSummary>,
    hasReadSmsPerm: Boolean,
    hasSendSmsPerm: Boolean,
    selectedTab: MessagesTab,
    onSelectTab: (MessagesTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    openThreadAddress: String?,
    onOpenThread: (String?) -> Unit,
    showComposeDialog: Boolean,
    onToggleComposeDialog: (Boolean) -> Unit,
    showSettingsScreen: Boolean,
    onToggleSettings: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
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

    BackHandler(enabled = showSettingsScreen) { onToggleSettings(false) }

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
            if (!showSettingsScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    MessagesTab.entries.forEach { tab ->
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
                FloatingActionButton(onClick = { onToggleComposeDialog(true) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.btn_compose))
                }
            }
        },
    ) { innerPadding ->
        if (showSettingsScreen) {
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
                extraSections = {
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-messages-rules.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                    )
                },
            )
            return@Scaffold
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                MessagesTab.INBOX -> InboxTab(
                    database = database,
                    threads = threads,
                    hasReadSmsPerm = hasReadSmsPerm,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    searchQuery = searchQuery,
                    onSearchChange = onSearchChange,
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
                    onCopyOtp = { code ->
                        val cb = context.getSystemService(ClipboardManager::class.java)
                        cb?.setPrimaryClip(ClipData.newPlainText("OTP", code))
                        Toast.makeText(context, context.getString(R.string.otp_copied_msg, code), Toast.LENGTH_SHORT).show()
                    },
                    onTogglePin = repository::togglePinned,
                    onToggleArchive = repository::toggleArchived,
                    onDeleteThread = { thread ->
                        val removedFromSystem = SmsStoreBridge.deleteThread(context, thread.threadId, thread.address)
                        repository.markThreadDeleted(thread.threadId, thread.address)
                        if (openThreadAddress == thread.address) onOpenThread(null)
                        onRefresh()
                        Toast.makeText(
                            context,
                            if (removedFromSystem) R.string.thread_deleted_msg else R.string.thread_removed_local_msg,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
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

    if (showComposeDialog) {
        ComposeSmsDialog(
            templates = database.quickTemplates,
            onDismiss = { onToggleComposeDialog(false) },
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
    }

    val activeAddress = openThreadAddress
    if (activeAddress != null) {
        val threadSummary = threads.firstOrNull { it.address == activeAddress }
        val threadMessages = remember(allMessages, activeAddress) {
            allMessages.filter { it.address == activeAddress }.sortedBy { it.dateMillis }
        }
        ThreadDetailDialog(
            title = threadSummary?.displayName ?: activeAddress,
            address = activeAddress,
            messages = threadMessages,
            templates = database.quickTemplates,
            onDismiss = { onOpenThread(null) },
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

    var showSearchDialog by remember { mutableStateOf(false) }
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
            onOpenSearch = { showSearchDialog = true },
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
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
                contentPadding = KrillionTokens.ListPaddingWithDualFab,
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(filteredThreads, key = { "${it.threadId}_${it.address}" }) { thread ->
                    val isPinned = thread.address in database.pinnedAddresses
                    val isArchived = thread.threadId in database.archivedThreads
                    val isSpam = OtpAndSpamEngine.matchesSpam(thread.address, thread.lastBody, database.spamRules) != null

                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenThread(thread.address) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(
                            if (isPinned) 1.5.dp else 1.dp,
                            if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = thread.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (thread.unreadCount > 0) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatSmsDate(thread.lastDateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = thread.lastBody,
                                style = MaterialTheme.typography.bodyMedium,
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
                                    IconButton(onClick = { onTogglePin(thread.address) }) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = appString(if (isPinned) R.string.unpin_label else R.string.pin_label),
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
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
        KrillionFloatingSearchFab(
            hasActiveQuery = searchQuery.isNotBlank(),
            onClick = { showSearchDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 84.dp),
        )
    }

    if (showSearchDialog) {
        KrillionSearchDialog(
            query = searchQuery,
            onQueryChange = onSearchChange,
            placeholder = stringResource(R.string.search_hint),
            onDismiss = { showSearchDialog = false },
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
                Button(
                    onClick = {
                        confirmDeleteThread = null
                        onDeleteThread(targetDelete)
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

@OptIn(ExperimentalLayoutApi::class)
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
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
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

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                database.quickTemplates.forEach { tpl ->
                    AssistChip(
                        onClick = { onDeleteTemplate(tpl) },
                        label = { Text(tpl) },
                        trailingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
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
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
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
                        Switch(checked = isRegex, onCheckedChange = { isRegex = it })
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
                        Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) })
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComposeSmsDialog(
    templates: List<String>,
    onDismiss: () -> Unit,
    onSendNow: (String, String) -> Unit,
    onSchedule: (String, String, Long) -> Unit,
) {
    var recipient by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var delayMinutes by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.compose_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text(stringResource(R.string.recipient_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(stringResource(R.string.message_body_label)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (templates.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        templates.take(4).forEach { tpl ->
                            AssistChip(onClick = { body = tpl }, label = { Text(tpl, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                        }
                    }
                }
                OutlinedTextField(
                    value = delayMinutes,
                    onValueChange = { delayMinutes = it.filter { ch -> ch.isDigit() } },
                    label = { Text(stringResource(R.string.delay_minutes_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val mins = delayMinutes.toLongOrNull() ?: 15L
                        onSchedule(recipient, body, mins)
                    },
                    enabled = recipient.isNotBlank() && body.isNotBlank(),
                ) {
                    Text(stringResource(R.string.schedule_later))
                }
                Button(
                    onClick = { onSendNow(recipient, body) },
                    enabled = recipient.isNotBlank() && body.isNotBlank(),
                ) {
                    Text(stringResource(R.string.send_now))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.krillion_btn_cancel)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreadDetailDialog(
    title: String,
    address: String,
    messages: List<SmsItem>,
    templates: List<String>,
    onDismiss: () -> Unit,
    onSendReply: (String) -> Unit,
    onShareThread: () -> Unit,
) {
    var replyBody by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShareThread) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(DesignR.string.krillion_cd_share))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(messages, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (m.isIncoming) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(m.body, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatSmsDate(m.dateMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (templates.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        templates.take(3).forEach { tpl ->
                            AssistChip(onClick = { replyBody = tpl }, label = { Text(tpl, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                        }
                    }
                }
                OutlinedTextField(
                    value = replyBody,
                    onValueChange = { replyBody = it },
                    label = { Text(stringResource(R.string.quick_reply_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (replyBody.isNotBlank()) {
                                    onSendReply(replyBody)
                                    replyBody = ""
                                }
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.send_now))
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.krillion_btn_close)) }
        },
    )
}

private fun formatSmsDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))
}
