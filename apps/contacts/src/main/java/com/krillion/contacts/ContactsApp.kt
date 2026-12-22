package com.krillion.contacts

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.krillion.contacts.model.ContactItem
import com.krillion.contacts.model.ContactsDatabase
import com.krillion.contacts.model.ContactsEngine
import com.krillion.contacts.model.LabeledValue
import com.krillion.contacts.model.VCardCodec
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionQrCode
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.contacts.model.BirthdayCalendarBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ContactsTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CONTACTS(R.string.tab_contacts, Icons.Rounded.Contacts, Icons.Outlined.Contacts),
    FAVORITES(R.string.tab_favorites, Icons.Rounded.Star, Icons.Outlined.StarBorder),
    GROUPS(R.string.tab_groups, Icons.Rounded.Group, Icons.Outlined.Group),
}

/**
 * Interface principal do Krillion Contacts com agenda offline, vCard (.vcf), grupos e detecção de duplicados.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsApp(
    appState: KrillionAppState,
    database: ContactsDatabase,
    selectedTab: ContactsTab,
    onSelectTab: (ContactsTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
    prefillContact: ContactItem?,
    onConsumePrefill: () -> Unit,
    onUpsertContact: (ContactItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteContact: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onResetDefaultGroups: () -> Unit,
    onMergeCluster: (List<ContactItem>) -> Unit,
    onImportDeviceContacts: suspend () -> Int,
    onExportVCard: suspend () -> String,
    onImportVCard: suspend (String) -> Int,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var editingContact by remember { mutableStateOf<ContactItem?>(null) }
    var inspectingContact by remember { mutableStateOf<ContactItem?>(null) }
    var pendingDeleteContact by remember { mutableStateOf<ContactItem?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<String?>(null) }
    var pendingDeleteGroup by remember { mutableStateOf<String?>(null) }
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var qrContact by remember { mutableStateOf<ContactItem?>(null) }

    LaunchedEffect(prefillContact) {
        if (prefillContact != null) {
            editingContact = prefillContact
            onConsumePrefill()
        }
    }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val readContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            showMessage(appResources.getString(R.string.msg_contacts_permission_denied))
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            val count = onImportDeviceContacts()
            showMessage(appResources.getString(R.string.msg_imported_count, count))
        }
    }

    val exportVcfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vcard"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val vcf = onExportVCard()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(vcf.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.vcf_exported else R.string.vcf_failed))
        }
    }

    val importVcfLauncher = rememberLauncherForActivityResult(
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
            val count = if (raw != null) onImportVCard(raw) else 0
            showMessage(
                if (count > 0) {
                    appResources.getString(R.string.msg_imported_count, count)
                } else {
                    appResources.getString(R.string.vcf_failed)
                },
            )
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

    val exportBirthdaysIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val ics = BirthdayCalendarBridge.buildYearlyBirthdayIcs(database.contacts)
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(ics.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.msg_birthdays_exported else R.string.backup_failed))
        }
    }

    val duplicateClusters = remember(database.contacts) {
        ContactsEngine.findDuplicateClusters(database.contacts)
    }

    val upcomingBirthdays = remember(database.contacts) {
        ContactsEngine.upcomingBirthdays(database.contacts)
    }

    val filteredContacts = remember(database.contacts, selectedTab, searchQuery, selectedGroup) {
        ContactsEngine.filterContacts(
            contacts = database.contacts,
            query = searchQuery,
            favoritesOnly = selectedTab == ContactsTab.FAVORITES,
            selectedGroup = if (selectedTab == ContactsTab.CONTACTS) selectedGroup else null,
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
                    if (duplicateClusters.isNotEmpty() && !showSettingsScreen) {
                        IconButton(onClick = { showDuplicatesDialog = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MergeType,
                                contentDescription = appString(R.string.cd_duplicates),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    ContactsTab.entries.forEach { tab ->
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
                        if (selectedTab == ContactsTab.GROUPS) {
                            showCreateGroupDialog = true
                        } else {
                            editingContact = ContactItem(
                                displayName = "",
                                isFavorite = selectedTab == ContactsTab.FAVORITES,
                                groups = selectedGroup?.let { setOf(it) } ?: emptySet(),
                            )
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = appString(
                            if (selectedTab == ContactsTab.GROUPS) R.string.cd_add_group else R.string.cd_add_contact,
                        ),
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
                    KrillionSectionHeader(title = appString(R.string.section_tools))
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_merge_duplicates_title),
                        subtitle = appResources.getString(R.string.pref_merge_duplicates_sub, duplicateClusters.size),
                        icon = Icons.AutoMirrored.Outlined.MergeType,
                        onClick = { showDuplicatesDialog = true },
                    )
                    KrillionPreferenceRow(
                        title = appString(R.string.pref_import_device_title),
                        subtitle = appString(R.string.pref_import_device_sub),
                        icon = Icons.Outlined.PersonAdd,
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                coroutineScope.launch {
                                    val count = onImportDeviceContacts()
                                    showMessage(appResources.getString(R.string.msg_imported_count, count))
                                }
                            } else {
                                readContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    KrillionBackupSection(
                        sectionTitle = appString(R.string.section_vcard),
                        subtitle = appString(R.string.vcard_sub),
                        exportLabel = appString(R.string.btn_export_vcf),
                        importLabel = appString(R.string.btn_import_vcf),
                        onExportClick = { exportVcfLauncher.launch("krillion-contacts.vcf") },
                        onImportClick = { importVcfLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "text/plain", "*/*")) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    KrillionBackupSection(
                        onExportClick = { exportBackupLauncher.launch("krillion-contacts-backup.json") },
                        onImportClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                    OutlinedButton(
                        onClick = { exportBirthdaysIcsLauncher.launch("krillion-birthdays.ics") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(appString(R.string.btn_export_birthdays_ics))
                    }
                },
            )
        } else {
            val modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (selectedTab) {
                ContactsTab.CONTACTS,
                ContactsTab.FAVORITES,
                -> ContactsListTab(
                    contacts = filteredContacts,
                    groups = database.groups,
                    upcomingBirthdays = if (selectedTab == ContactsTab.CONTACTS && searchQuery.isBlank() && selectedGroup == null) {
                        upcomingBirthdays
                    } else {
                        emptyList()
                    },
                    showGroupFilter = selectedTab == ContactsTab.CONTACTS,
                    selectedGroup = selectedGroup,
                    onSelectGroup = onSelectGroup,
                    onCreateGroup = onCreateGroup,
                    onRenameGroup = onRenameGroup,
                    onDeleteGroup = onDeleteGroup,
                    onMoveGroup = onMoveGroup,
                    onResetDefaultGroups = onResetDefaultGroups,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onOpenContact = { inspectingContact = it },
                    onToggleFavorite = onToggleFavorite,
                    onDial = { number -> launchDial(context, number) { showMessage(it) } },
                    onSms = { number -> launchSms(context, number) { showMessage(it) } },
                    modifier = modifier,
                )

                ContactsTab.GROUPS -> GroupsTab(
                    groups = database.groups,
                    contacts = database.contacts,
                    onOpenGroup = { group ->
                        onSelectGroup(group)
                        onSelectTab(ContactsTab.CONTACTS)
                    },
                    onRenameGroup = { renamingGroup = it },
                    onDeleteGroup = { pendingDeleteGroup = it },
                    modifier = modifier,
                )
            }
        }
    }

    inspectingContact?.let { selected ->
        val latest = database.contacts.find { it.id == selected.id } ?: selected
        ModalBottomSheet(
            onDismissRequest = { inspectingContact = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            ContactDetailsSheetContent(
                contact = latest,
                onDial = { number -> launchDial(context, number) { showMessage(it) } },
                onSms = { number -> launchSms(context, number) { showMessage(it) } },
                onEmail = { addr -> launchEmail(context, addr) { showMessage(it) } },
                onCopy = { value ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(latest.displayName, value))
                    showMessage(appResources.getString(R.string.msg_copied))
                },
                onShare = {
                    KrillionShareHelper.sharePlainText(
                        context = context,
                        title = latest.displayName,
                        body = ContactsEngine.toMarkdown(latest),
                        chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                    )
                },
                onShowQr = {
                    inspectingContact = null
                    qrContact = latest
                },
                onToggleFavorite = { onToggleFavorite(latest.id) },
                onEdit = {
                    inspectingContact = null
                    editingContact = latest
                },
                onDelete = {
                    inspectingContact = null
                    pendingDeleteContact = latest
                },
            )
        }
    }

    editingContact?.let { draft ->
        ContactEditorDialog(
            initialContact = draft,
            availableGroups = database.groups,
            isNew = database.contacts.none { it.id == draft.id },
            onDismiss = { editingContact = null },
            onSave = { saved ->
                onUpsertContact(saved)
                editingContact = null
            },
        )
    }

    pendingDeleteContact?.let { target ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_contact_title),
            message = appString(R.string.confirm_delete_contact_msg, target.displayName),
            onConfirm = {
                onDeleteContact(target.id)
                pendingDeleteContact = null
            },
            onDismiss = { pendingDeleteContact = null },
        )
    }

    if (showCreateGroupDialog || renamingGroup != null) {
        GroupNameDialog(
            initialName = renamingGroup.orEmpty(),
            isRename = renamingGroup != null,
            onDismiss = {
                showCreateGroupDialog = false
                renamingGroup = null
            },
            onSave = { newName ->
                val old = renamingGroup
                if (old != null) {
                    onRenameGroup(old, newName)
                } else {
                    onCreateGroup(newName)
                }
                showCreateGroupDialog = false
                renamingGroup = null
            },
        )
    }

    pendingDeleteGroup?.let { group ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_group_title),
            message = appString(R.string.confirm_delete_group_msg, group),
            onConfirm = {
                onDeleteGroup(group)
                pendingDeleteGroup = null
            },
            onDismiss = { pendingDeleteGroup = null },
        )
    }

    if (showDuplicatesDialog) {
        DuplicatesDialog(
            clusters = duplicateClusters,
            onMergeCluster = { cluster ->
                onMergeCluster(cluster)
                showMessage(appResources.getString(R.string.msg_merged_duplicates))
            },
            onDismiss = { showDuplicatesDialog = false },
        )
    }

    qrContact?.let { target ->
        val qrPayload = remember(target) { VCardCodec.exportCompactVCardForQr(target) }
        AlertDialog(
            onDismissRequest = { qrContact = null },
            title = { Text(appString(R.string.dialog_vcard_qr_title)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(target.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    KrillionQrCode(data = qrPayload, size = 210.dp)
                    Text(
                        text = appString(R.string.dialog_vcard_qr_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { qrContact = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }
}

@Composable
private fun ContactsListTab(
    contacts: List<ContactItem>,
    groups: List<String>,
    upcomingBirthdays: List<Pair<ContactItem, Long>>,
    showGroupFilter: Boolean,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
    onCreateGroup: (String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onMoveGroup: (String, Int) -> Unit,
    onResetDefaultGroups: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenContact: (ContactItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDial: (String) -> Unit,
    onSms: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupFilterItems = remember(groups) {
        groups.map { KrillionFilterItem(id = it, label = it) }
    }
    var showSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = searchQuery,
                onOpenSearch = { showSearchDialog = true },
                onClear = { onSearchQueryChange("") },
            )

            if (showGroupFilter) {
            KrillionEditableFilterBar(
                filters = groupFilterItems,
                selectedFilterId = selectedGroup,
                onSelectFilter = onSelectGroup,
                onCreateFilter = { label, _ -> onCreateGroup(label) },
                onUpdateFilter = { oldId, newLabel, _ -> onRenameGroup(oldId, newLabel) },
                onDeleteFilter = onDeleteGroup,
                onMoveFilter = onMoveGroup,
                onResetDefaults = onResetDefaultGroups,
                allLabel = appString(R.string.group_all),
            )
        }

        if (upcomingBirthdays.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(appString(R.string.section_upcoming_birthdays), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                    upcomingBirthdays.take(3).forEach { (contact, days) ->
                        val whenText = if (days == 0L) appString(R.string.birthday_today) else appString(R.string.birthday_in_days, days.toInt())
                        Text(
                            text = "${contact.displayName} • $whenText (${contact.birthday})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { onOpenContact(contact) },
                        )
                    }
                }
            }
        }

        if (contacts.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Contacts,
                title = appString(R.string.empty_contacts_title),
                subtitle = appString(R.string.empty_contacts_sub),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = contacts, key = { it.id }) { contact ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenContact(contact) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ContactsEngine.initials(contact.displayName),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitle = contact.phones.firstOrNull()?.value
                                    ?: contact.emails.firstOrNull()?.value
                                    ?: contact.organization
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            contact.phones.firstOrNull()?.value?.let { phone ->
                                IconButton(onClick = { onDial(phone) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = appString(R.string.cd_call),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { onSms(phone) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Sms,
                                        contentDescription = appString(R.string.cd_sms),
                                    )
                                }
                            }
                            IconButton(onClick = { onToggleFavorite(contact.id) }) {
                                Icon(
                                    imageVector = if (contact.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                    contentDescription = appString(R.string.cd_favorite),
                                    tint = if (contact.isFavorite) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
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
            onQueryChange = onSearchQueryChange,
            placeholder = appString(R.string.hint_search_contacts),
            onDismiss = { showSearchDialog = false },
        )
    }
}

@Composable
private fun GroupsTab(
    groups: List<String>,
    contacts: List<ContactItem>,
    onOpenGroup: (String) -> Unit,
    onRenameGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    if (groups.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.Group,
            title = appString(R.string.empty_groups_title),
            subtitle = appString(R.string.empty_groups_sub),
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = groups, key = { it }) { group ->
            val count = contacts.count { c -> c.groups.any { it.equals(group, ignoreCase = true) } }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGroup(group) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = appResources.getString(R.string.group_count, count),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onRenameGroup(group) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.cd_edit))
                    }
                    IconButton(onClick = { onDeleteGroup(group) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.cd_delete))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactDetailsSheetContent(
    contact: ContactItem,
    onDial: (String) -> Unit,
    onSms: (String) -> Unit,
    onEmail: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: () -> Unit,
    onShowQr: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                val roleText = listOf(contact.jobTitle, contact.organization)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (roleText.isNotBlank()) {
                    Text(
                        text = roleText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (contact.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = appString(R.string.cd_favorite),
                    tint = if (contact.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShowQr) {
                Icon(Icons.Outlined.QrCode2, contentDescription = appString(R.string.cd_qr_code))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.cd_edit))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.cd_delete))
            }
        }

        contact.phones.forEach { phone ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopy(phone.value) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(phone.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(phone.value, style = MaterialTheme.typography.bodyLarge)
                    }
                    IconButton(onClick = { onDial(phone.value) }) {
                        Icon(Icons.Outlined.Call, contentDescription = appString(R.string.cd_call))
                    }
                    IconButton(onClick = { onSms(phone.value) }) {
                        Icon(Icons.Outlined.Sms, contentDescription = appString(R.string.cd_sms))
                    }
                    IconButton(onClick = { onCopy(phone.value) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.cd_copy))
                    }
                }
            }
        }

        contact.emails.forEach { email ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopy(email.value) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(email.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(email.value, style = MaterialTheme.typography.bodyLarge)
                    }
                    IconButton(onClick = { onEmail(email.value) }) {
                        Icon(Icons.Outlined.Email, contentDescription = appString(R.string.cd_email))
                    }
                    IconButton(onClick = { onCopy(email.value) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.cd_copy))
                    }
                }
            }
        }

        if (contact.address.isNotBlank()) {
            Text("${appString(R.string.field_address)}: ${contact.address}", style = MaterialTheme.typography.bodyMedium)
        }
        if (contact.birthday.isNotBlank()) {
            Text("${appString(R.string.field_birthday)}: ${contact.birthday}", style = MaterialTheme.typography.bodyMedium)
        }
        if (contact.customFields.isNotEmpty()) {
            Text(appString(R.string.section_custom_fields), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            contact.customFields.forEach { field ->
                Text(
                    text = "${field.label}: ${field.value}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable { onCopy(field.value) },
                )
            }
        }
        if (contact.groups.isNotEmpty()) {
            Text("${appString(R.string.tab_groups)}: ${contact.groups.sorted().joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        if (contact.notes.isNotBlank()) {
            Text(contact.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactEditorDialog(
    initialContact: ContactItem,
    availableGroups: List<String>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ContactItem) -> Unit,
) {
    var name by remember { mutableStateOf(initialContact.displayName) }
    var org by remember { mutableStateOf(initialContact.organization) }
    var jobTitle by remember { mutableStateOf(initialContact.jobTitle) }
    var address by remember { mutableStateOf(initialContact.address) }
    var birthday by remember { mutableStateOf(initialContact.birthday) }
    var notes by remember { mutableStateOf(initialContact.notes) }
    var selectedGroups by remember { mutableStateOf(initialContact.groups) }

    val phones = remember {
        mutableStateListOf<LabeledValue>().apply {
            addAll(initialContact.phones.ifEmpty { listOf(LabeledValue("Mobile", "")) })
        }
    }
    val emails = remember {
        mutableStateListOf<LabeledValue>().apply {
            addAll(initialContact.emails.ifEmpty { listOf(LabeledValue("Personal", "")) })
        }
    }
    val customFields = remember {
        mutableStateListOf<LabeledValue>().apply {
            addAll(initialContact.customFields)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (isNew) R.string.dialog_new_contact else R.string.dialog_edit_contact)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appString(R.string.field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                phones.forEachIndexed { idx, phone ->
                    OutlinedTextField(
                        value = phone.value,
                        onValueChange = { phones[idx] = phone.copy(value = it) },
                        label = { Text("${appString(R.string.field_phone)} (${phone.label})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = { phones.add(LabeledValue("Work", "")) }) {
                    Text(appString(R.string.btn_add_phone))
                }
                emails.forEachIndexed { idx, mail ->
                    OutlinedTextField(
                        value = mail.value,
                        onValueChange = { emails[idx] = mail.copy(value = it) },
                        label = { Text("${appString(R.string.field_email)} (${mail.label})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = { emails.add(LabeledValue("Work", "")) }) {
                    Text(appString(R.string.btn_add_email))
                }
                OutlinedTextField(
                    value = org,
                    onValueChange = { org = it },
                    label = { Text(appString(R.string.field_company)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = jobTitle,
                    onValueChange = { jobTitle = it },
                    label = { Text(appString(R.string.field_job_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(appString(R.string.field_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = birthday,
                    onValueChange = { birthday = it },
                    label = { Text(appString(R.string.field_birthday)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (BirthdayCalendarBridge.parseMonthDay(birthday) != null) {
                    val dialogContext = LocalContext.current
                    TextButton(
                        onClick = {
                            val temp = initialContact.copy(
                                displayName = name.ifBlank { initialContact.displayName },
                                birthday = birthday,
                            )
                            val intent = BirthdayCalendarBridge.buildInsertCalendarIntent(temp)
                            if (intent != null) {
                                runCatching { dialogContext.startActivity(intent) }
                            }
                        },
                    ) {
                        Text(appString(R.string.btn_add_birthday_calendar))
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(appString(R.string.field_notes)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(appString(R.string.section_custom_fields), style = MaterialTheme.typography.labelLarge)
                customFields.forEachIndexed { idx, custom ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = custom.label,
                            onValueChange = { customFields[idx] = custom.copy(label = it) },
                            label = { Text(appString(R.string.field_custom_label)) },
                            singleLine = true,
                            modifier = Modifier.weight(0.45f),
                        )
                        OutlinedTextField(
                            value = custom.value,
                            onValueChange = { customFields[idx] = custom.copy(value = it) },
                            label = { Text(appString(R.string.field_custom_value)) },
                            singleLine = true,
                            modifier = Modifier.weight(0.55f),
                        )
                        IconButton(onClick = { customFields.removeAt(idx) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.cd_delete))
                        }
                    }
                }
                TextButton(onClick = { customFields.add(LabeledValue("Label", "")) }) {
                    Text(appString(R.string.btn_add_custom_field))
                }
                if (availableGroups.isNotEmpty()) {
                    Text(appString(R.string.tab_groups), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableGroups.forEach { grp ->
                            val active = grp in selectedGroups
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedGroups = if (active) selectedGroups - grp else selectedGroups + grp
                                },
                                label = { Text(grp) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPhones = phones.mapNotNull {
                        it.value.trim().takeIf(String::isNotEmpty)?.let { v -> it.copy(value = v) }
                    }
                    val cleanEmails = emails.mapNotNull {
                        it.value.trim().takeIf(String::isNotEmpty)?.let { v -> it.copy(value = v) }
                    }
                    val cleanCustom = customFields.mapNotNull {
                        val v = it.value.trim()
                        val l = it.label.trim().ifEmpty { "Custom" }
                        if (v.isNotEmpty()) LabeledValue(l, v) else null
                    }
                    onSave(
                        initialContact.copy(
                            displayName = name.trim(),
                            phones = cleanPhones,
                            emails = cleanEmails,
                            customFields = cleanCustom,
                            organization = org.trim(),
                            jobTitle = jobTitle.trim(),
                            address = address.trim(),
                            birthday = birthday.trim(),
                            notes = notes.trim(),
                            groups = selectedGroups,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                },
                enabled = name.isNotBlank(),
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

@Composable
private fun GroupNameDialog(
    initialName: String,
    isRename: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (isRename) R.string.dialog_rename_group else R.string.dialog_new_group)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(appString(R.string.field_group_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) {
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

@Composable
private fun DuplicatesDialog(
    clusters: List<List<ContactItem>>,
    onMergeCluster: (List<ContactItem>) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_duplicates_title)) },
        text = {
            if (clusters.isEmpty()) {
                Text(appString(R.string.duplicates_none))
            } else {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = clusters) { cluster ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cluster.first().displayName,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = appString(R.string.duplicate_cluster_count, cluster.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(onClick = { onMergeCluster(cluster) }) {
                                    Text(appString(R.string.btn_merge))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

private fun launchDial(context: Context, phone: String, onError: (String) -> Unit) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.onFailure {
        onError(context.getString(R.string.msg_no_handler))
    }
}

private fun launchSms(context: Context, phone: String, onError: (String) -> Unit) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.onFailure {
        onError(context.getString(R.string.msg_no_handler))
    }
}

private fun launchEmail(context: Context, email: String, onError: (String) -> Unit) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.onFailure {
        onError(context.getString(R.string.msg_no_handler))
    }
}
