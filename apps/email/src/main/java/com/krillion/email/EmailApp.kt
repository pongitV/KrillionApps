package com.krillion.email

import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.email.data.DirectMailClient
import com.krillion.email.data.EmailRepository
import com.krillion.email.data.EmailSyncScheduler
import com.krillion.email.model.EmailAttachmentEngine
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailFilterEngine
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailPrivacyEngine
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import com.krillion.email.model.mailProviderPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EmailTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    INBOX(R.string.tab_inbox, Icons.Rounded.Email, Icons.Outlined.Email),
    ACCOUNTS(R.string.tab_accounts, Icons.Rounded.ManageAccounts, Icons.Outlined.ManageAccounts),
    PRIVACY(R.string.tab_privacy, Icons.Rounded.Shield, Icons.Outlined.Shield),
}

/**
 * Interface principal do Krillion Email (Caixa Unificada, Contas IMAP/SMTP, Privacidade e Backup JSON).
 */
@Composable
fun EmailApp(
    appState: KrillionAppState,
    repository: EmailRepository,
    database: EmailDatabase,
    selectedTab: EmailTab,
    onSelectTab: (EmailTab) -> Unit,
    selectedFolder: MailFolder,
    onSelectFolder: (MailFolder) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    openMessageId: String?,
    onOpenMessage: (String?) -> Unit,
    showComposeDialog: Boolean,
    replyDraftTo: String,
    replyDraftSubject: String,
    replyDraftBody: String = "",
    onStartCompose: (String, String) -> Unit,
    onCloseCompose: () -> Unit,
    showSettingsScreen: Boolean,
    onToggleSettings: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val scope = rememberCoroutineScope()
    var syncing by remember { mutableStateOf(false) }
    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "email") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = initialPrefs.gridColumns.coerceIn(1, 6),
                sortFieldId = initialPrefs.sortField.ifBlank { "date" },
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportSafeBackupJson() },
        onImportJson = { text -> repository.importJson(text) },
        onExportFinished = { ok ->
            if (ok) Toast.makeText(context, appRes.getString(R.string.backup_saved_msg), Toast.LENGTH_SHORT).show()
        },
        onImportFinished = { ok ->
            Toast.makeText(
                context,
                appRes.getString(if (ok) R.string.backup_restored_msg else R.string.backup_invalid_msg),
                Toast.LENGTH_SHORT,
            ).show()
        },
    )

    fun syncAccount(account: MailAccount) {
        if (syncing) return
        syncing = true
        scope.launch {
            val res = DirectMailClient.syncInbox(account)
            if (res.ok && res.messages.isNotEmpty()) {
                repository.addOrMergeMessages(res.messages)
            }
            Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
            syncing = false
        }
    }

    BackHandler(enabled = showSettingsScreen) { onToggleSettings(false) }

    val navItems = EmailTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(EmailTab.entries[idx]) },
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
                onOpenGridSort = if (selectedTab == EmailTab.INBOX) {
                    { showGridSortDialog = true }
                } else {
                    null
                },
                actions = {
                    if (!showSettingsScreen && database.accounts.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                database.accounts.firstOrNull()?.let { syncAccount(it) }
                            },
                            enabled = !syncing,
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.sync_all))
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen && !(selectedTab == EmailTab.INBOX && searchExpanded)) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(EmailTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        floatingActionButton = {
            if (!showSettingsScreen && !(selectedTab == EmailTab.INBOX && searchExpanded)) {
                KrillionPrimaryFab(
                    icon = Icons.Outlined.Edit,
                    contentDescription = appString(R.string.btn_compose),
                    onClick = { onStartCompose("", "") },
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
                defaultAppConfig = KrillionDefaultAppConfig(
                    title = "Default email app",
                    subtitle = "Choose Krillion Email in Android default apps",
                    fallbackSettingsAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                ),
                showBatteryOptimizationOption = true,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    var showGmailDialog by remember { mutableStateOf(false) }
                    val gmailAccounts = remember(database.accounts) {
                        database.accounts.filter { it.imapHost.equals("imap.gmail.com", ignoreCase = true) }
                    }
                    KrillionSectionHeader(title = appString(R.string.section_google_account))
                    KrillionBundledCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = appString(R.string.google_gmail_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (gmailAccounts.isEmpty()) {
                                Text(
                                    text = appString(R.string.google_gmail_not_linked),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                gmailAccounts.forEach { acc ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = appString(R.string.google_gmail_linked_fmt, acc.emailAddress.ifBlank { acc.username }),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = { syncAccount(acc) }) {
                                            Text(appString(R.string.btn_sync_now))
                                        }
                                        TextButton(onClick = { repository.deleteAccount(acc.id) }) {
                                            Text(appString(R.string.btn_unlink_gmail))
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = { showGmailDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(appString(R.string.btn_link_gmail))
                            }
                        }
                    }

                    if (showGmailDialog) {
                        var gmailAddr by remember { mutableStateOf("") }
                        var appPassword by remember { mutableStateOf("") }
                        var verifying by remember { mutableStateOf(false) }
                        var verifyError by remember { mutableStateOf<String?>(null) }
                        AlertDialog(
                            onDismissRequest = { if (!verifying) showGmailDialog = false },
                            title = { Text(appString(R.string.google_gmail_title), fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = appString(R.string.google_gmail_sec_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(
                                                        android.content.Intent.ACTION_VIEW,
                                                        android.net.Uri.parse("https://myaccount.google.com/apppasswords"),
                                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(appString(R.string.btn_open_app_passwords))
                                    }
                                    OutlinedTextField(
                                        value = gmailAddr,
                                        onValueChange = { gmailAddr = it; verifyError = null },
                                        label = { Text(appString(R.string.field_gmail_address)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = appPassword,
                                        onValueChange = { appPassword = it; verifyError = null },
                                        label = { Text(appString(R.string.field_gmail_app_password)) },
                                        singleLine = true,
                                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    verifyError?.let { err ->
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    enabled = !verifying && gmailAddr.contains("@") && appPassword.replace(" ", "").length >= 16,
                                    onClick = {
                                        val cleanEmail = gmailAddr.trim()
                                        val cleanPass = appPassword.replace(" ", "").trim()
                                        val candidate = MailAccount(
                                            id = java.util.UUID.randomUUID().toString(),
                                            displayName = cleanEmail.substringBefore('@'),
                                            emailAddress = cleanEmail,
                                            imapHost = "imap.gmail.com",
                                            imapPort = 993,
                                            smtpHost = "smtp.gmail.com",
                                            smtpPort = 465,
                                            smtpUseSsl = true,
                                            username = cleanEmail,
                                            password = cleanPass,
                                        )
                                        verifying = true
                                        verifyError = null
                                        scope.launch {
                                            val res = DirectMailClient.syncInbox(candidate, maxMessages = 10)
                                            verifying = false
                                            if (res.ok) {
                                                repository.saveAccount(candidate)
                                                repository.addOrMergeMessages(res.messages)
                                                showGmailDialog = false
                                                Toast.makeText(context, appRes.getString(R.string.msg_gmail_linked), Toast.LENGTH_SHORT).show()
                                            } else {
                                                verifyError = appRes.getString(R.string.msg_gmail_link_failed, res.statusMessage)
                                            }
                                        }
                                    },
                                ) {
                                    Text(if (verifying) "..." else appString(R.string.btn_verify_and_link))
                                }
                            },
                            dismissButton = {
                                TextButton(enabled = !verifying, onClick = { showGmailDialog = false }) {
                                    Text(appString(com.krillion.core.designsystem.R.string.krillion_btn_cancel))
                                }
                            },
                        )
                    }

                    var bgSyncEnabled by remember { mutableStateOf(EmailSyncScheduler.isScheduled(context)) }
                    KrillionBundledCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        KrillionSwitchRow(
                            title = appString(R.string.pref_email_bg_sync_title),
                            subtitle = appString(R.string.pref_email_bg_sync_sub),
                            checked = bgSyncEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    bgSyncEnabled = EmailSyncScheduler.schedulePeriodicSync(context, 30L)
                                } else {
                                    EmailSyncScheduler.cancelPeriodicSync(context)
                                    bgSyncEnabled = false
                                }
                            },
                        )
                    }
                    KrillionBackupSection(
                        onExportClick = { backupLaunchers.launchExport("krillion-email-safe-backup.json") },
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
                EmailTab.INBOX -> MailInboxTab(
                    database = database,
                    gridSort = gridSort,
                    selectedFolder = selectedFolder,
                    onSelectFolder = onSelectFolder,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    searchExpanded = searchExpanded,
                    onSearchExpandedChange = { searchExpanded = it },
                    searchQuery = searchQuery,
                    onSearchChange = onSearchChange,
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
                    onOpenMessage = { msg ->
                        repository.markRead(msg.id, true)
                        onOpenMessage(msg.id)
                    },
                    onToggleStar = repository::toggleStar,
                )

                EmailTab.ACCOUNTS -> AccountsTab(
                    accounts = database.accounts,
                    syncing = syncing,
                    onSaveAccount = repository::saveAccount,
                    onDeleteAccount = repository::deleteAccount,
                    onSyncAccount = ::syncAccount,
                )

                EmailTab.PRIVACY -> PrivacyAndBackupTab(
                    database = database,
                    onToggleBlockRemote = repository::setBlockRemoteImages,
                    onToggleStripTrackers = repository::setAutoStripUrlTrackers,
                )
            }
        }
        }
        }
    }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("date", "Date"),
                KrillionSortOption("sender", "Sender"),
                KrillionSortOption("subject", "Subject"),
            ),
            onApply = { next ->
                gridSort = next
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns, next.sortFieldId, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    if (showComposeDialog) {
        ComposeMailDialog(
            accounts = database.accounts,
            initialTo = replyDraftTo,
            initialSubject = replyDraftSubject,
            initialBody = replyDraftBody,
            onDismiss = onCloseCompose,
            onSaveDraft = { account, to, subject, body ->
                val fromAddr = account?.emailAddress?.ifBlank { account.username } ?: "local@krillion.local"
                repository.saveLocalMessage(
                    accountId = account?.id ?: "local",
                    folder = MailFolder.DRAFTS,
                    fromAddress = fromAddr,
                    toAddress = to,
                    subject = subject,
                    rawBody = body,
                )
                Toast.makeText(context, appRes.getString(R.string.draft_saved_msg), Toast.LENGTH_SHORT).show()
                onCloseCompose()
            },
            onSendMail = { account, to, subject, body ->
                if (account == null) {
                    repository.saveLocalMessage(
                        accountId = "local",
                        folder = MailFolder.DRAFTS,
                        fromAddress = "local@krillion.local",
                        toAddress = to,
                        subject = subject,
                        rawBody = body,
                    )
                    Toast.makeText(context, appRes.getString(R.string.draft_saved_msg), Toast.LENGTH_SHORT).show()
                    onCloseCompose()
                    return@ComposeMailDialog
                }
                scope.launch {
                    val res = DirectMailClient.sendEmail(account, to, subject, body)
                    if (res.ok) {
                        repository.saveLocalMessage(
                            accountId = account.id,
                            folder = MailFolder.SENT,
                            fromAddress = account.emailAddress.ifBlank { account.username },
                            toAddress = to,
                            subject = subject,
                            rawBody = body,
                        )
                        Toast.makeText(context, appRes.getString(R.string.mail_sent_msg), Toast.LENGTH_SHORT).show()
                        onCloseCompose()
                    } else {
                        Toast.makeText(
                            context,
                            appRes.getString(R.string.mail_send_failed_fmt, res.statusMessage),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )
    }

    val openMessage = database.messages.firstOrNull { it.id == openMessageId }
    if (openMessage != null) {
        MailReaderDialog(
            message = openMessage,
            stripTrackers = database.autoStripUrlTrackers,
            onDismiss = { onOpenMessage(null) },
            onReply = {
                onOpenMessage(null)
                val reSub = if (openMessage.subject.startsWith("Re:", ignoreCase = true)) {
                    openMessage.subject
                } else {
                    "Re: ${openMessage.subject}"
                }
                onStartCompose(openMessage.fromAddress, reSub)
            },
            onArchive = {
                repository.moveToFolder(openMessage.id, MailFolder.ARCHIVE)
                onOpenMessage(null)
            },
            onTrashOrDelete = {
                if (openMessage.folder == MailFolder.TRASH) {
                    repository.deletePermanently(openMessage.id)
                } else {
                    repository.moveToFolder(openMessage.id, MailFolder.TRASH)
                }
                onOpenMessage(null)
            },
            onShare = {
                val cleanBody = EmailPrivacyEngine.htmlToReadableText(openMessage.rawBody)
                KrillionShareHelper.sharePlainText(
                    context = context,
                    title = openMessage.subject,
                    body = "From: ${openMessage.fromAddress}\nSubject: ${openMessage.subject}\n\n$cleanBody",
                    chooserTitle = appRes.getString(R.string.share_notes_btn),
                )
            },
        )
    }
}

@Composable
private fun MailInboxTab(
    database: EmailDatabase,
    gridSort: KrillionGridSortConfig,
    selectedFolder: MailFolder,
    onSelectFolder: (MailFolder) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onAddFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onOpenMessage: (EmailMessage) -> Unit,
    onToggleStar: (String) -> Unit,
) {
    val activeFilter = database.filters.firstOrNull { it.id == selectedFilterId }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    val filteredMessages = remember(database.messages, selectedFolder, selectedAccountId, activeFilter, searchQuery, gridSort.sortFieldId, gridSort.sortAscending) {
        val q = searchQuery.trim().lowercase()
        val matched = database.messages.filter { msg ->
            msg.folder == selectedFolder &&
                (selectedAccountId == null || msg.accountId == selectedAccountId) &&
                (activeFilter == null || EmailFilterEngine.matches(msg, activeFilter)) &&
                (
                    q.isEmpty() ||
                        msg.subject.lowercase().contains(q) ||
                        msg.fromAddress.lowercase().contains(q) ||
                        msg.rawBody.lowercase().contains(q)
                    )
        }
        val sorted = when (gridSort.sortFieldId) {
            "sender" -> matched.sortedBy { it.fromAddress.lowercase() }
            "subject" -> matched.sortedBy { it.subject.lowercase() }
            else -> matched.sortedBy { it.timestampMillis }
        }
        if (gridSort.sortAscending) sorted else sorted.reversed()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { onSearchExpandedChange(true) },
                onClear = { onSearchChange("") },
            )

            if (database.accounts.size > 1) {
                val allLabel = appString(R.string.all_accounts_label)
                val acctOptions = listOf<Pair<String?, String>>(null to allLabel) +
                    database.accounts.map { it.id to it.displayName.ifBlank { it.emailAddress } }
                val selectedAcct = acctOptions.firstOrNull { it.first == selectedAccountId } ?: acctOptions.first()
                KrillionDropdownSelector(
                    items = acctOptions,
                    selectedItem = selectedAcct,
                    itemLabel = { it.second },
                    onSelect = { selectedAccountId = it.first },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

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
                ruleHint = appString(R.string.filter_rule_hint),
                allLabel = appString(R.string.filter_all),
                leadingContent = {
                    KrillionDropdownSelector(
                        items = MailFolder.entries,
                        selectedItem = selectedFolder,
                        itemLabel = { folder ->
                            when (folder) {
                                MailFolder.INBOX -> appString(R.string.folder_inbox)
                                MailFolder.SENT -> appString(R.string.folder_sent)
                                MailFolder.DRAFTS -> appString(R.string.folder_drafts)
                                MailFolder.ARCHIVE -> appString(R.string.folder_archive)
                                MailFolder.TRASH -> appString(R.string.folder_trash)
                            }
                        },
                        onSelect = onSelectFolder,
                        leadingIcon = Icons.Outlined.Email,
                    )
                },
            )

            if (filteredMessages.isEmpty()) {
                KrillionEmptyState(
                    icon = Icons.Outlined.Email,
                    title = appString(R.string.empty_mail_title),
                    subtitle = appString(R.string.empty_mail_body),
                )
            } else if (gridSort.isGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridSort.columns.coerceIn(1, 6)),
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gridItems(filteredMessages, key = { it.id }) { msg ->
                        Card(
                            modifier = Modifier.fillMaxWidth().krillionPressScale().clickable { onOpenMessage(msg) },
                            shape = RoundedCornerShape(KrillionTokens.CardRadius),
                            border = BorderStroke(
                                if (!msg.isRead) 1.5.dp else 1.dp,
                                if (!msg.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                            ),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(msg.fromAddress, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(msg.subject, style = MaterialTheme.typography.titleSmall, fontWeight = if (!msg.isRead) FontWeight.Bold else FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(formatMailDate(msg.timestampMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = krillionListPaddingWithDock(KrillionTokens.ListPaddingWithDualFab),
                    verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
                ) {
                items(filteredMessages, key = { it.id }) { msg ->
                    val sem = LocalKrillionSemanticColors.current
                    val trackerCount = remember(msg.rawBody) { EmailPrivacyEngine.detectTrackingPixels(msg.rawBody).size }
                    val snippet = remember(msg.rawBody) { EmailPrivacyEngine.htmlToReadableText(msg.rawBody) }

                    KrillionBundledCard(
                        onClick = { onOpenMessage(msg) },
                        selected = !msg.isRead,
                        accentStripeColor = if (!msg.isRead) MaterialTheme.colorScheme.primary else null,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                KrillionIconBadge(
                                    icon = Icons.Outlined.Email,
                                    tint = if (!msg.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 38.dp,
                                    iconSize = 18.dp,
                                )
                                Text(
                                    text = msg.fromAddress,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (!msg.isRead) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                KrillionLiquidToggleIcon(
                                    checked = msg.isStarred,
                                    onCheckedChange = { onToggleStar(msg.id) },
                                    checkedIcon = Icons.Rounded.Star,
                                    uncheckedIcon = Icons.Outlined.StarOutline,
                                    contentDescription = msg.subject,
                                    checkedTint = MaterialTheme.colorScheme.primary,
                                    uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = msg.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (!msg.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = snippet,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                KrillionBadge(
                                    text = if (trackerCount > 0) {
                                        appString(R.string.trackers_blocked_fmt, trackerCount)
                                    } else {
                                        appString(R.string.clean_badge)
                                    },
                                    accentColor = if (trackerCount > 0) sem.warning else sem.success,
                                    showDot = true,
                                )
                                Text(
                                    text = formatMailDate(msg.timestampMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
            placeholder = appString(R.string.search_hint),
            onExpandedChange = onSearchExpandedChange,
            onQueryChange = onSearchChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (searchExpanded) 0.dp else 16.dp,
                bottom = if (searchExpanded) 0.dp else 84.dp,
            ),
        )
    }
}

@Composable
private fun AccountsTab(
    accounts: List<MailAccount>,
    syncing: Boolean,
    onSaveAccount: (MailAccount) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSyncAccount: (MailAccount) -> Unit,
) {
    val presets = remember { mailProviderPresets() }
    var selectedPresetId by remember { mutableStateOf("fastmail") }
    var displayName by remember { mutableStateOf("") }
    var emailAddress by remember { mutableStateOf("") }
    var imapHost by remember { mutableStateOf(presets.first().imapHost) }
    var imapPort by remember { mutableStateOf(presets.first().imapPort.toString()) }
    var smtpHost by remember { mutableStateOf(presets.first().smtpHost) }
    var smtpPort by remember { mutableStateOf(presets.first().smtpPort.toString()) }
    var smtpUseSsl by remember { mutableStateOf(presets.first().smtpUseSsl) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var oauthToken by remember { mutableStateOf("") }
    var testingConnection by remember { mutableStateOf(false) }
    val testScope = rememberCoroutineScope()
    val testContext = LocalContext.current

    fun runConnectionTest(host: String, port: Int) {
        if (testingConnection || host.isBlank()) return
        testingConnection = true
        testScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host.trim(), port), 5000)
                    }
                }
            }
            val msg = if (result.isSuccess) {
                "Reachable: $host:$port"
            } else {
                "Connection failed: ${result.exceptionOrNull()?.message ?: host}"
            }
            Toast.makeText(testContext, msg, Toast.LENGTH_SHORT).show()
            testingConnection = false
        }
    }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { KrillionSectionHeader(title = appString(R.string.add_account_title)) }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "K-9 / FOSS Account Setup",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Choose your provider. IMAP/SMTP hosts and TLS ports auto-fill automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (presets.isNotEmpty()) {
                        val selectedPreset = presets.firstOrNull { it.id == selectedPresetId } ?: presets.first()
                        KrillionDropdownSelector(
                            items = presets,
                            selectedItem = selectedPreset,
                            itemLabel = { it.name },
                            onSelect = { preset ->
                                selectedPresetId = preset.id
                                if (preset.imapHost.isNotEmpty()) imapHost = preset.imapHost
                                imapPort = preset.imapPort.toString()
                                if (preset.smtpHost.isNotEmpty()) smtpHost = preset.smtpHost
                                smtpPort = preset.smtpPort.toString()
                                smtpUseSsl = preset.smtpUseSsl
                            },
                            prefixLabel = "Provider",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // Dica específica para contas Google / iCloud / Yahoo usando senha de app (FOSS sem OAuth)
                    if (selectedPresetId in setOf("gmail", "google", "icloud", "yahoo")) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = appString(R.string.tip_app_password),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(appString(R.string.display_name_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emailAddress, onValueChange = { emailAddress = it; if (username.isEmpty()) username = it }, label = { Text(appString(R.string.email_address_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = imapHost, onValueChange = { imapHost = it }, label = { Text(appString(R.string.imap_host_label)) }, singleLine = true, modifier = Modifier.weight(2f))
                        OutlinedTextField(value = imapPort, onValueChange = { imapPort = it.filter(Char::isDigit) }, label = { Text(appString(R.string.imap_port_label)) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = smtpHost, onValueChange = { smtpHost = it }, label = { Text(appString(R.string.smtp_host_label)) }, singleLine = true, modifier = Modifier.weight(2f))
                        OutlinedTextField(value = smtpPort, onValueChange = { smtpPort = it.filter(Char::isDigit) }, label = { Text(appString(R.string.smtp_port_label)) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(appString(R.string.smtp_ssl_label))
                        KrillionSwitch(checked = smtpUseSsl, onCheckedChange = { smtpUseSsl = it })
                    }
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(appString(R.string.username_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(appString(R.string.password_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = oauthToken, onValueChange = { oauthToken = it }, label = { Text(appString(R.string.oauth_token_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSaveAccount(
                                    MailAccount(
                                        id = "",
                                        displayName = displayName.trim().ifBlank { emailAddress.trim() },
                                        emailAddress = emailAddress.trim(),
                                        imapHost = imapHost.trim(),
                                        imapPort = imapPort.toIntOrNull() ?: 993,
                                        smtpHost = smtpHost.trim(),
                                        smtpPort = smtpPort.toIntOrNull() ?: 465,
                                        smtpUseSsl = smtpUseSsl,
                                        username = username.trim().ifBlank { emailAddress.trim() },
                                        password = password,
                                        oauthAccessToken = oauthToken.trim(),
                                    ),
                                )
                                displayName = ""
                                emailAddress = ""
                                username = ""
                                password = ""
                                oauthToken = ""
                            },
                            enabled = emailAddress.isNotBlank() && imapHost.isNotBlank() && smtpHost.isNotBlank(),
                        ) {
                            Text(appString(R.string.save_account))
                        }
                        OutlinedButton(
                            onClick = { runConnectionTest(imapHost, imapPort.toIntOrNull() ?: 993) },
                            enabled = imapHost.isNotBlank() && !testingConnection,
                        ) {
                            Text(if (testingConnection) "Testing..." else "Test Connection")
                        }
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.accounts_section)) }

        if (accounts.isEmpty()) {
            item {
                Text(
                    text = appString(R.string.no_accounts_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(accounts, key = { it.id }) { acc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(acc.displayName.ifBlank { acc.emailAddress }, fontWeight = FontWeight.Bold)
                        Text(acc.emailAddress, style = MaterialTheme.typography.bodySmall)
                        Text("IMAP ${acc.imapHost}:${acc.imapPort} / SMTP ${acc.smtpHost}:${acc.smtpPort}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSyncAccount(acc) }, enabled = !syncing) {
                                Text(if (syncing) appString(R.string.syncing_msg) else appString(R.string.sync_now))
                            }
                            IconButton(onClick = { onDeleteAccount(acc.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.delete_forever_btn))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndBackupTab(
    database: EmailDatabase,
    onToggleBlockRemote: (Boolean) -> Unit,
    onToggleStripTrackers: (Boolean) -> Unit,
) {
    var rawUrlInput by remember { mutableStateOf("https://example.org/item?id=9&utm_source=email&fbclid=xyz") }
    val cleanedUrl = remember(rawUrlInput) { EmailPrivacyEngine.cleanTrackingUrl(rawUrlInput) }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { KrillionSectionHeader(title = appString(R.string.privacy_controls_title)) }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(appString(R.string.block_remote_images), modifier = Modifier.weight(1f))
                        KrillionSwitch(checked = database.blockRemoteImages, onCheckedChange = onToggleBlockRemote)
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(appString(R.string.strip_url_trackers), modifier = Modifier.weight(1f))
                        KrillionSwitch(checked = database.autoStripUrlTrackers, onCheckedChange = onToggleStripTrackers)
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.url_cleaner_title)) }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rawUrlInput,
                        onValueChange = { rawUrlInput = it },
                        label = { Text(appString(R.string.url_cleaner_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = appString(R.string.cleaned_url_output, cleanedUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposeMailDialog(
    accounts: List<MailAccount>,
    initialTo: String,
    initialSubject: String,
    initialBody: String = "",
    onDismiss: () -> Unit,
    onSaveDraft: (MailAccount?, String, String, String) -> Unit,
    onSendMail: (MailAccount?, String, String, String) -> Unit,
) {
    val account = accounts.firstOrNull()
    var to by remember(initialTo) { mutableStateOf(initialTo) }
    var subject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var body by remember(initialBody) { mutableStateOf(initialBody) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.compose_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (account != null) {
                        appString(R.string.from_account_label, account.emailAddress)
                    } else {
                        appString(R.string.no_account_local)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text(appString(R.string.to_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(appString(R.string.subject_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(appString(R.string.body_label)) }, minLines = 4, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSaveDraft(account, to, subject, body) }) {
                    Text(appString(R.string.save_draft))
                }
                Button(
                    onClick = { onSendMail(account, to, subject, body) },
                    enabled = to.isNotBlank() && subject.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(appString(R.string.send_email))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_cancel)) }
        },
    )
}

@Composable
private fun MailReaderDialog(
    message: EmailMessage,
    stripTrackers: Boolean,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onArchive: () -> Unit,
    onTrashOrDelete: () -> Unit,
    onShare: () -> Unit,
) {
    val trackers = remember(message.rawBody) { EmailPrivacyEngine.detectTrackingPixels(message.rawBody) }
    val extractedAttachments = remember(message.rawBody, message.attachments) {
        (message.attachments + EmailAttachmentEngine.extractAttachmentNames(message.rawBody)).distinct()
    }
    val readableBody = remember(message.rawBody) { EmailPrivacyEngine.htmlToReadableText(message.rawBody) }
    val cleanLinks = remember(message.rawBody, stripTrackers) {
        EmailPrivacyEngine.extractCleanLinks(message.rawBody, stripTrackers)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(message.subject, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(message.fromAddress, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (trackers.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = appString(R.string.privacy_shield_banner_fmt, trackers.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
                item {
                    Text(readableBody, style = MaterialTheme.typography.bodyMedium)
                }
                if (extractedAttachments.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = appString(R.string.attachments_section_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            extractedAttachments.forEach { fileName ->
                                KrillionBadge(text = fileName, highlighted = true)
                            }
                        }
                    }
                }
                if (cleanLinks.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text(appString(R.string.cleaned_links_title), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    items(items = cleanLinks, key = { it }) { link ->
                        Text(link, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onArchive) {
                    Icon(Icons.Outlined.Archive, contentDescription = appString(R.string.archive_btn))
                }
                IconButton(onClick = onTrashOrDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = appString(if (message.folder == MailFolder.TRASH) R.string.delete_forever_btn else R.string.trash_btn),
                    )
                }
                Button(onClick = onReply) {
                    Text(appString(R.string.reply_btn))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

private fun formatMailDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))
}
