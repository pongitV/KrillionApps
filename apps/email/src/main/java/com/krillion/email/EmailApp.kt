package com.krillion.email

import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unsubscribe
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTabBackStackHandler
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.krillionPressScale
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.email.data.DirectMailClient
import com.krillion.email.data.EmailRepository
import com.krillion.email.data.EmailSyncScheduler
import com.krillion.email.model.ALL_ACCOUNTS_SCOPE
import com.krillion.email.model.EmailAttachmentEngine
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailFilterEngine
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailPrivacyEngine
import com.krillion.email.model.EmailSpamEngine
import com.krillion.email.model.EmailSubscriptionEngine
import com.krillion.email.model.LOCAL_ACCOUNT_SCOPE
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import com.krillion.email.ui.AccountConnectWizardDialog
import com.krillion.email.ui.AccountHubScreen
import com.krillion.email.ui.AntiSpamTab
import com.krillion.email.ui.PrivacyTab
import com.krillion.email.ui.SubscriptionsView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EmailTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    ACCOUNTS(R.string.tab_accounts, Icons.Rounded.ManageAccounts, Icons.Outlined.ManageAccounts),
    SPAM(R.string.tab_spam, Icons.Rounded.Report, Icons.Outlined.Report),
    PRIVACY(R.string.tab_privacy, Icons.Rounded.Shield, Icons.Outlined.Shield),
}

private enum class MailboxSubView {
    MAIL,
    SUBSCRIPTIONS,
    SPAM,
}

/**
 * Interface principal do Krillion Email (Hub de Contas -> Caixa / Inscrições / Spam, Anti-Spam, Privacidade e Backup JSON).
 */
@Composable
fun EmailApp(
    appState: KrillionAppState,
    repository: EmailRepository,
    database: EmailDatabase,
    selectedTab: EmailTab,
    onSelectTab: (EmailTab) -> Unit,
    activeAccountScope: String?,
    onSelectAccountScope: (String?) -> Unit,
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
    var showConnectWizard by remember { mutableStateOf(false) }
    var subView by rememberSaveable(activeAccountScope) { mutableStateOf(MailboxSubView.MAIL) }
    var pendingExternalUrl by remember { mutableStateOf<String?>(null) }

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
            val res = DirectMailClient.syncInbox(account, maxMessages = 25)
            if (res.ok) {
                repository.updateAccountLastSynced(account.id, System.currentTimeMillis())
                if (res.messages.isNotEmpty()) {
                    repository.addOrMergeMessagesWithSpamFilter(res.messages)
                }
            }
            Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
            syncing = false
        }
    }

    fun syncAllAccounts() {
        if (syncing || database.accounts.isEmpty()) return
        syncing = true
        scope.launch {
            var okCount = 0
            var totalNew = 0
            database.accounts.forEach { acc ->
                val res = DirectMailClient.syncInbox(acc, maxMessages = 20)
                if (res.ok) {
                    okCount++
                    repository.updateAccountLastSynced(acc.id, System.currentTimeMillis())
                    if (res.messages.isNotEmpty()) {
                        totalNew += repository.addOrMergeMessagesWithSpamFilter(res.messages).size
                    }
                }
            }
            Toast.makeText(
                context,
                appRes.getString(R.string.hub_sync_all_result_fmt, okCount, database.accounts.size, totalNew),
                Toast.LENGTH_SHORT,
            ).show()
            syncing = false
        }
    }

    fun openExternalLinkSafely(rawUrl: String) {
        val clean = if (database.autoStripUrlTrackers) {
            EmailPrivacyEngine.cleanTrackingUrl(rawUrl, strict = database.stripTrackingParamsStrict)
        } else {
            rawUrl
        }
        if (database.confirmExternalLinks) {
            pendingExternalUrl = clean
        } else {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(clean)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    val insideAccountMailbox = !showSettingsScreen && selectedTab == EmailTab.ACCOUNTS && activeAccountScope != null
    val activeAccount = remember(database.accounts, activeAccountScope) {
        database.accounts.firstOrNull { it.id == activeAccountScope }
    }

    BackHandler(enabled = showSettingsScreen) { onToggleSettings(false) }
    BackHandler(enabled = !showSettingsScreen && selectedTab == EmailTab.ACCOUNTS && activeAccountScope != null && !searchExpanded) {
        if (subView != MailboxSubView.MAIL) {
            subView = MailboxSubView.MAIL
        } else {
            onSelectAccountScope(null)
            onSearchChange("")
            onSelectFilter(null)
        }
    }
    KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && !(selectedTab == EmailTab.ACCOUNTS && activeAccountScope != null),
    )

    val navItems = EmailTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    val topBarTitle = when {
        insideAccountMailbox && activeAccountScope == ALL_ACCOUNTS_SCOPE -> appString(R.string.all_accounts_label)
        insideAccountMailbox && activeAccountScope == LOCAL_ACCOUNT_SCOPE -> appString(R.string.hub_local_mailbox)
        insideAccountMailbox && activeAccount != null -> activeAccount.displayName.ifBlank { activeAccount.emailAddress }
        else -> appString(R.string.app_name)
    }
    val topBarSubtitle = when {
        insideAccountMailbox && activeAccount != null -> activeAccount.emailAddress
        insideAccountMailbox && activeAccountScope == ALL_ACCOUNTS_SCOPE -> appString(R.string.hub_accounts_count_fmt, database.accounts.size)
        else -> null
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx ->
            val target = EmailTab.entries[idx]
            onSelectTab(target)
        },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
        Scaffold(
            topBar = {
                KrillionTopAppBar(
                    title = topBarTitle,
                    subtitle = topBarSubtitle,
                    showSettingsScreen = showSettingsScreen,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onToggleSettings(true) },
                    onBackFromSettings = { onToggleSettings(false) },
                    navigationIcon = {
                        if (insideAccountMailbox) {
                            IconButton(
                                onClick = {
                                    onSelectAccountScope(null)
                                    onSearchChange("")
                                    onSelectFilter(null)
                                    subView = MailboxSubView.MAIL
                                },
                                modifier = Modifier.padding(start = 6.dp).size(44.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                            contentDescription = appString(DesignR.string.krillion_cd_back),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onOpenGridSort = if (insideAccountMailbox && subView == MailboxSubView.MAIL) {
                        { showGridSortDialog = true }
                    } else {
                        null
                    },
                    actions = {
                        if (!showSettingsScreen && database.accounts.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (insideAccountMailbox && activeAccount != null) {
                                        syncAccount(activeAccount)
                                    } else {
                                        syncAllAccounts()
                                    }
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
                if (!isExpandedWidth && !showSettingsScreen && !(insideAccountMailbox && subView == MailboxSubView.MAIL && searchExpanded)) {
                    KrillionGlideNavigationBar(
                        items = navItems,
                        selectedIndex = selectedTab.ordinal,
                        onSelect = { idx -> onSelectTab(EmailTab.entries[idx]) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            },
            floatingActionButton = {
                if (!showSettingsScreen && !(insideAccountMailbox && subView == MailboxSubView.MAIL && searchExpanded)) {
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
                            title = appString(R.string.settings_default_app_title),
                            subtitle = appString(R.string.settings_default_app_sub),
                            fallbackSettingsAction = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
                        ),
                        showBatteryOptimizationOption = true,
                        modifier = Modifier.padding(innerPadding),
                        extraSections = {
                            KrillionSettingsGroup(title = appString(R.string.accounts_section)) {
                                Text(
                                    text = appString(R.string.settings_accounts_summary_fmt, database.accounts.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { showConnectWizard = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(appString(R.string.hub_add_account_btn))
                                }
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
                                            bgSyncEnabled = EmailSyncScheduler.schedulePeriodicSync(context, 15L)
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

                CompositionLocalProvider(
                    LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding.withoutBottom()),
                    ) {
                        when (activeTab) {
                            EmailTab.ACCOUNTS -> {
                                if (activeAccountScope == null) {
                                    AccountHubScreen(
                                        database = database,
                                        syncing = syncing,
                                        onOpenAccount = { scopeId ->
                                            onSelectAccountScope(scopeId)
                                            subView = MailboxSubView.MAIL
                                            onSelectFolder(MailFolder.INBOX)
                                            onSearchChange("")
                                            onSelectFilter(null)
                                        },
                                        onOpenConnectWizard = { showConnectWizard = true },
                                        onSyncAll = ::syncAllAccounts,
                                        onSyncAccount = ::syncAccount,
                                        onToggleNotifications = repository::setAccountNotifications,
                                        onDeleteAccount = { accId ->
                                            repository.deleteAccount(accId)
                                            if (activeAccountScope == accId) onSelectAccountScope(null)
                                        },
                                    )
                                } else {
                                    AccountMailboxScreen(
                                        database = database,
                                        accountScope = activeAccountScope,
                                        subView = subView,
                                        onSelectSubView = { next ->
                                            subView = next
                                            if (next == MailboxSubView.SPAM) onSelectFolder(MailFolder.SPAM)
                                            if (next == MailboxSubView.MAIL && selectedFolder == MailFolder.SPAM) {
                                                onSelectFolder(MailFolder.INBOX)
                                            }
                                        },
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
                                        onEmptySpam = {
                                            repository.emptyFolder(MailFolder.SPAM, activeAccountScope)
                                        },
                                        onUnsubscribed = repository::markSenderUnsubscribed,
                                        onBlockSender = { email ->
                                            repository.blockSender(email, moveExistingToSpam = true)
                                            Toast.makeText(context, appRes.getString(R.string.spam_sender_blocked_msg), Toast.LENGTH_SHORT).show()
                                        },
                                        onDeleteAllFromSender = { email ->
                                            repository.deleteMessagesFromSender(email, activeAccountScope)
                                            Toast.makeText(context, appRes.getString(R.string.subs_deleted_all_msg), Toast.LENGTH_SHORT).show()
                                        },
                                        onViewSenderMessages = { email ->
                                            subView = MailboxSubView.MAIL
                                            onSelectFolder(MailFolder.INBOX)
                                            onSearchChange(email)
                                        },
                                    )
                                }
                            }

                            EmailTab.SPAM -> AntiSpamTab(
                                database = database,
                                onToggleAutoFilter = repository::setAutoFilterSpam,
                                onChangeSensitivity = repository::setSpamSensitivity,
                                onScanInbox = repository::scanInboxForSpam,
                                onEmptySpam = { repository.emptyFolder(MailFolder.SPAM, null) },
                                onAddBlockedSender = { repository.blockSender(it, moveExistingToSpam = true) },
                                onRemoveBlockedSender = repository::unblockSender,
                                onAddBlockedDomain = { repository.blockDomain(it, moveExistingToSpam = true) },
                                onRemoveBlockedDomain = repository::unblockDomain,
                                onAddTrustedSender = repository::addTrustedSender,
                                onRemoveTrustedSender = repository::removeTrustedSender,
                                onAddSpamKeyword = repository::addSpamKeyword,
                                onRemoveSpamKeyword = repository::removeSpamKeyword,
                            )

                            EmailTab.PRIVACY -> PrivacyTab(
                                database = database,
                                onToggleBlockRemote = repository::setBlockRemoteImages,
                                onToggleStripTrackers = repository::setAutoStripUrlTrackers,
                                onToggleStripStrict = repository::setStripTrackingParamsStrict,
                                onTogglePreferPlainText = repository::setPreferPlainText,
                                onTogglePhishingWarnings = repository::setPhishingWarnings,
                                onToggleConfirmLinks = repository::setConfirmExternalLinks,
                                onToggleBlockReadReceipts = repository::setBlockReadReceipts,
                                onToggleMinimalHeaders = repository::setMinimalOutgoingHeaders,
                                onClearCache = repository::clearCachedMessages,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConnectWizard) {
        AccountConnectWizardDialog(
            onDismiss = { showConnectWizard = false },
            onAccountConnected = { account, initialMessages ->
                repository.saveAccount(account)
                if (initialMessages.isNotEmpty()) {
                    repository.addOrMergeMessagesWithSpamFilter(initialMessages)
                }
                EmailSyncScheduler.ensureScheduledIfHasAccounts(context, hasAccounts = true)
                showConnectWizard = false
                Toast.makeText(context, appRes.getString(R.string.wizard_connected_msg, account.emailAddress), Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = listOf(
                KrillionSortOption("date", appString(R.string.sort_date)),
                KrillionSortOption("sender", appString(R.string.sort_sender)),
                KrillionSortOption("subject", appString(R.string.sort_subject)),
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
        val defaultAccId = if (activeAccountScope != null && activeAccountScope != ALL_ACCOUNTS_SCOPE && activeAccountScope != LOCAL_ACCOUNT_SCOPE) {
            activeAccountScope
        } else {
            database.accounts.firstOrNull()?.id
        }
        ComposeMailDialog(
            accounts = database.accounts,
            defaultAccountId = defaultAccId,
            initialTo = replyDraftTo,
            initialSubject = replyDraftSubject,
            initialBody = replyDraftBody,
            onDismiss = onCloseCompose,
            onSaveDraft = { account, to, subject, body ->
                val fromAddr = account?.emailAddress?.ifBlank { account.username } ?: "local@krillion.local"
                repository.saveLocalMessage(
                    accountId = account?.id ?: LOCAL_ACCOUNT_SCOPE,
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
                        accountId = LOCAL_ACCOUNT_SCOPE,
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
                    val res = DirectMailClient.sendEmail(
                        account = account,
                        toAddress = to,
                        subject = subject,
                        body = body,
                        minimalHeaders = database.minimalOutgoingHeaders,
                    )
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
            database = database,
            onDismiss = { onOpenMessage(null) },
            onOpenLink = ::openExternalLinkSafely,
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
            onMarkSpam = { blockSender, blockDomain ->
                repository.markAsSpam(openMessage.id, blockSender = blockSender, blockDomain = blockDomain)
                onOpenMessage(null)
                Toast.makeText(context, appRes.getString(R.string.spam_marked_msg), Toast.LENGTH_SHORT).show()
            },
            onMarkNotSpam = { trustSender ->
                repository.markAsNotSpam(openMessage.id, trustSender = trustSender)
                onOpenMessage(null)
                Toast.makeText(context, appRes.getString(R.string.spam_restored_msg), Toast.LENGTH_SHORT).show()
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
                val cleanBody = if (database.preferPlainText) {
                    EmailPrivacyEngine.htmlToPlainTextStrict(openMessage.rawBody)
                } else {
                    EmailPrivacyEngine.htmlToReadableText(openMessage.rawBody)
                }
                KrillionShareHelper.sharePlainText(
                    context = context,
                    title = openMessage.subject,
                    body = "From: ${openMessage.fromAddress}\nSubject: ${openMessage.subject}\n\n$cleanBody",
                    chooserTitle = appRes.getString(R.string.share_notes_btn),
                )
            },
        )
    }

    pendingExternalUrl?.let { targetUrl ->
        val clipboard = LocalClipboardManager.current
        val domain = remember(targetUrl) { EmailPrivacyEngine.extractDomain(targetUrl) }
        val isInsecure = remember(targetUrl) {
            targetUrl.startsWith("http://", ignoreCase = true) || EmailPrivacyEngine.isIpAddressUrl(targetUrl)
        }
        AlertDialog(
            onDismissRequest = { pendingExternalUrl = null },
            title = { Text(appString(R.string.link_guard_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = appString(R.string.link_guard_domain_fmt, domain.ifBlank { targetUrl }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isInsecure) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = appString(R.string.link_guard_insecure_warning),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                    Text(
                        text = targetUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(targetUrl))
                            pendingExternalUrl = null
                            Toast.makeText(context, appRes.getString(R.string.privacy_url_copied), Toast.LENGTH_SHORT).show()
                        },
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(appString(R.string.privacy_copy_btn))
                    }
                    Button(
                        onClick = {
                            pendingExternalUrl = null
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(appString(R.string.link_guard_open_btn))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExternalUrl = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun AccountMailboxScreen(
    database: EmailDatabase,
    accountScope: String?,
    subView: MailboxSubView,
    onSelectSubView: (MailboxSubView) -> Unit,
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
    onEmptySpam: () -> Unit,
    onUnsubscribed: (String) -> Unit,
    onBlockSender: (String) -> Unit,
    onDeleteAllFromSender: (String) -> Unit,
    onViewSenderMessages: (String) -> Unit,
) {
    val subsCount = remember(database.messages, accountScope, database.unsubscribedSenders, database.blockedSenders, database.blockedDomains) {
        EmailSubscriptionEngine.buildSubscriptions(database.messages, accountScope, database).size
    }
    val spamCount = remember(database.messages, accountScope) {
        database.messages.count { msg ->
            msg.folder == MailFolder.SPAM &&
                (accountScope == null || accountScope == ALL_ACCOUNTS_SCOPE || msg.accountId == accountScope)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = subView == MailboxSubView.MAIL,
                onClick = { onSelectSubView(MailboxSubView.MAIL) },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(appString(R.string.subview_mail)) },
            )
            FilterChip(
                selected = subView == MailboxSubView.SUBSCRIPTIONS,
                onClick = { onSelectSubView(MailboxSubView.SUBSCRIPTIONS) },
                leadingIcon = { Icon(Icons.Outlined.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(appString(R.string.subview_subscriptions_fmt, subsCount)) },
            )
            FilterChip(
                selected = subView == MailboxSubView.SPAM,
                onClick = { onSelectSubView(MailboxSubView.SPAM) },
                leadingIcon = { Icon(Icons.Outlined.Report, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text(appString(R.string.subview_spam_fmt, spamCount)) },
            )
        }

        if (subView == MailboxSubView.SUBSCRIPTIONS) {
            SubscriptionsView(
                database = database,
                accountScope = accountScope,
                onUnsubscribed = onUnsubscribed,
                onBlockSender = onBlockSender,
                onDeleteAllFromSender = onDeleteAllFromSender,
                onViewSenderMessages = onViewSenderMessages,
            )
        } else {
            val effectiveFolder = if (subView == MailboxSubView.SPAM) MailFolder.SPAM else selectedFolder
            MailInboxContent(
                database = database,
                accountScope = accountScope,
                gridSort = gridSort,
                selectedFolder = effectiveFolder,
                onSelectFolder = { folder ->
                    onSelectFolder(folder)
                    if (folder == MailFolder.SPAM) onSelectSubView(MailboxSubView.SPAM)
                    else if (subView == MailboxSubView.SPAM) onSelectSubView(MailboxSubView.MAIL)
                },
                selectedFilterId = selectedFilterId,
                onSelectFilter = onSelectFilter,
                searchExpanded = searchExpanded,
                onSearchExpandedChange = onSearchExpandedChange,
                searchQuery = searchQuery,
                onSearchChange = onSearchChange,
                onAddFilter = onAddFilter,
                onUpdateFilter = onUpdateFilter,
                onDeleteFilter = onDeleteFilter,
                onMoveFilter = onMoveFilter,
                onResetFilters = onResetFilters,
                onOpenMessage = onOpenMessage,
                onToggleStar = onToggleStar,
                onEmptySpam = onEmptySpam,
            )
        }
    }
}

@Composable
private fun MailInboxContent(
    database: EmailDatabase,
    accountScope: String?,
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
    onEmptySpam: () -> Unit,
) {
    val activeFilter = database.filters.firstOrNull { it.id == selectedFilterId }
    val filteredMessages = remember(database.messages, selectedFolder, accountScope, activeFilter, searchQuery, gridSort.sortFieldId, gridSort.sortAscending) {
        val q = searchQuery.trim().lowercase()
        val matched = database.messages.filter { msg ->
            msg.folder == selectedFolder &&
                (accountScope == null || accountScope == ALL_ACCOUNTS_SCOPE || msg.accountId == accountScope) &&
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
                                MailFolder.SPAM -> appString(R.string.folder_spam)
                                MailFolder.TRASH -> appString(R.string.folder_trash)
                            }
                        },
                        onSelect = onSelectFolder,
                        leadingIcon = if (selectedFolder == MailFolder.SPAM) Icons.Outlined.Report else Icons.Outlined.Email,
                    )
                },
            )

            if (selectedFolder == MailFolder.SPAM && filteredMessages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onEmptySpam) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(appString(R.string.spam_empty_btn))
                    }
                }
            }

            if (filteredMessages.isEmpty()) {
                KrillionEmptyState(
                    icon = if (selectedFolder == MailFolder.SPAM) Icons.Outlined.Report else Icons.Outlined.Email,
                    title = appString(if (selectedFolder == MailFolder.SPAM) R.string.spam_empty_folder_title else R.string.empty_mail_title),
                    subtitle = appString(if (selectedFolder == MailFolder.SPAM) R.string.spam_empty_folder_body else R.string.empty_mail_body),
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
                        val spamEval = remember(msg.id, msg.rawBody, msg.fromAddress, database.spamSensitivity, database.blockedSenders, database.blockedDomains, database.spamKeywords, database.trustedSenders) {
                            EmailSpamEngine.evaluate(msg, database)
                        }
                        val snippet = remember(msg.rawBody, database.preferPlainText) {
                            if (database.preferPlainText) EmailPrivacyEngine.htmlToPlainTextStrict(msg.rawBody)
                            else EmailPrivacyEngine.htmlToReadableText(msg.rawBody)
                        }

                        KrillionBundledCard(
                            onClick = { onOpenMessage(msg) },
                            selected = !msg.isRead,
                            accentStripeColor = when {
                                database.phishingWarnings && spamEval.isPhishingRisk -> sem.danger
                                !msg.isRead -> MaterialTheme.colorScheme.primary
                                else -> null
                            },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    KrillionIconBadge(
                                        icon = if (database.phishingWarnings && spamEval.isPhishingRisk) {
                                            Icons.Outlined.WarningAmber
                                        } else {
                                            Icons.Outlined.Email
                                        },
                                        tint = when {
                                            database.phishingWarnings && spamEval.isPhishingRisk -> sem.danger
                                            !msg.isRead -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (database.phishingWarnings && spamEval.isPhishingRisk) {
                                            KrillionBadge(
                                                text = appString(R.string.phishing_badge),
                                                accentColor = sem.danger,
                                                showDot = true,
                                            )
                                        }
                                        KrillionBadge(
                                            text = if (trackerCount > 0) {
                                                appString(R.string.trackers_blocked_fmt, trackerCount)
                                            } else {
                                                appString(R.string.clean_badge)
                                            },
                                            accentColor = if (trackerCount > 0) sem.warning else sem.success,
                                            showDot = true,
                                        )
                                    }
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
private fun ComposeMailDialog(
    accounts: List<MailAccount>,
    defaultAccountId: String?,
    initialTo: String,
    initialSubject: String,
    initialBody: String = "",
    onDismiss: () -> Unit,
    onSaveDraft: (MailAccount?, String, String, String) -> Unit,
    onSendMail: (MailAccount?, String, String, String) -> Unit,
) {
    var selectedId by rememberSaveable(defaultAccountId) { mutableStateOf(defaultAccountId) }
    val selectedAccount = accounts.firstOrNull { it.id == selectedId } ?: accounts.firstOrNull()
    var to by rememberSaveable(initialTo) { mutableStateOf(initialTo) }
    var subject by rememberSaveable(initialSubject) { mutableStateOf(initialSubject) }
    var body by rememberSaveable(initialBody) { mutableStateOf(initialBody) }
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    fun close() {
        if (to != initialTo || subject != initialSubject || body != initialBody) askDiscard = true
        else onDismiss()
    }
    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(appString(R.string.unsaved_mail)) },
            confirmButton = {
                TextButton(onClick = { onSaveDraft(selectedAccount, to, subject, body) }) {
                    Text(appString(R.string.save_draft))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(appString(R.string.discard_mail)) }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(appString(R.string.compose_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (accounts.size > 1) {
                    KrillionDropdownSelector(
                        items = accounts,
                        selectedItem = selectedAccount ?: accounts.first(),
                        itemLabel = { it.emailAddress.ifBlank { it.displayName } },
                        onSelect = { selectedId = it.id },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = if (selectedAccount != null) {
                            appString(R.string.from_account_label, selectedAccount.emailAddress)
                        } else {
                            appString(R.string.no_account_local)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text(appString(R.string.to_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(appString(R.string.subject_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(appString(R.string.body_label)) }, minLines = 4, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onSaveDraft(selectedAccount, to, subject, body) }) {
                    Text(appString(R.string.save_draft))
                }
                Button(
                    onClick = { onSendMail(selectedAccount, to, subject, body) },
                    enabled = to.isNotBlank() && subject.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(appString(R.string.send_email))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = ::close) { Text(appString(DesignR.string.krillion_btn_cancel)) }
        },
    )
}

@Composable
private fun MailReaderDialog(
    message: EmailMessage,
    database: EmailDatabase,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
    onReply: () -> Unit,
    onArchive: () -> Unit,
    onMarkSpam: (blockSender: Boolean, blockDomain: Boolean) -> Unit,
    onMarkNotSpam: (trustSender: Boolean) -> Unit,
    onTrashOrDelete: () -> Unit,
    onShare: () -> Unit,
) {
    val trackers = remember(message.rawBody) { EmailPrivacyEngine.detectTrackingPixels(message.rawBody) }
    val extractedAttachments = remember(message.rawBody, message.attachments) {
        (message.attachments + EmailAttachmentEngine.extractAttachmentNames(message.rawBody)).distinct()
    }
    val spamEval = remember(message.id, message.rawBody, message.fromAddress, database.spamSensitivity, database.blockedSenders, database.blockedDomains, database.spamKeywords, database.trustedSenders) {
        EmailSpamEngine.evaluate(message, database)
    }
    val readableBody = remember(message.rawBody, database.preferPlainText) {
        if (database.preferPlainText) EmailPrivacyEngine.htmlToPlainTextStrict(message.rawBody)
        else EmailPrivacyEngine.htmlToReadableText(message.rawBody)
    }
    val cleanLinks = remember(message.rawBody, database.autoStripUrlTrackers, database.stripTrackingParamsStrict) {
        EmailPrivacyEngine.extractCleanLinks(
            message.rawBody,
            stripTrackers = database.autoStripUrlTrackers,
            strict = database.stripTrackingParamsStrict,
        )
    }
    val unsubUrl = remember(message.unsubscribeUrl, message.rawBody) {
        message.unsubscribeUrl.ifBlank { EmailSubscriptionEngine.extractUnsubscribeLinkFromBody(message.rawBody) }
    }

    var showSpamDialog by remember { mutableStateOf(false) }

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
                modifier = Modifier.fillMaxWidth().height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (database.phishingWarnings && spamEval.isPhishingRisk) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                Text(
                                    text = appString(R.string.phishing_warning_banner),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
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
                if (unsubUrl.isNotBlank()) {
                    item {
                        OutlinedButton(
                            onClick = { onOpenLink(unsubUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(R.string.subs_unsub_btn))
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
                        Text(
                            text = link,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLink(link) }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (message.folder == MailFolder.SPAM) {
                    IconButton(onClick = { onMarkNotSpam(true) }) {
                        Icon(Icons.Outlined.MarkEmailRead, contentDescription = appString(R.string.spam_not_spam_btn))
                    }
                } else {
                    IconButton(onClick = { showSpamDialog = true }) {
                        Icon(Icons.Outlined.Report, contentDescription = appString(R.string.spam_mark_btn))
                    }
                }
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

    if (showSpamDialog) {
        val senderEmail = remember(message.fromAddress) { EmailSpamEngine.extractSenderEmail(message.fromAddress) }
        val senderDomain = remember(message.fromAddress) { EmailSpamEngine.extractSenderDomain(message.fromAddress) }
        var blockSender by remember { mutableStateOf(true) }
        var blockDomain by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSpamDialog = false },
            title = { Text(appString(R.string.spam_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appString(R.string.spam_dialog_body), style = MaterialTheme.typography.bodySmall)
                    if (senderEmail.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { blockSender = !blockSender },
                        ) {
                            Checkbox(checked = blockSender, onCheckedChange = { blockSender = it })
                            Text(appString(R.string.spam_dialog_block_sender_fmt, senderEmail), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (senderDomain.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { blockDomain = !blockDomain },
                        ) {
                            Checkbox(checked = blockDomain, onCheckedChange = { blockDomain = it })
                            Text(appString(R.string.spam_dialog_block_domain_fmt, senderDomain), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSpamDialog = false
                        onMarkSpam(blockSender, blockDomain)
                    },
                ) {
                    Text(appString(R.string.spam_mark_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpamDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

private fun formatMailDate(millis: Long): String {
    if (millis <= 0L) return ""
    return com.krillion.core.common.KrillionFormatters.formatShortDateTime(millis)
}
