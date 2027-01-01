package com.krillion.vpn

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import com.krillion.vpn.service.FirewallMonitor
import com.krillion.vpn.service.Conditions
import kotlinx.coroutines.flow.update
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.rounded.Dns
import com.krillion.vpn.ui.DnsTab
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.vpn.data.*
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import android.content.Intent
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.vpn.data.VpnInstalledApp
import com.krillion.vpn.model.DnsPreset
import com.krillion.vpn.model.ShieldLevel
import com.krillion.vpn.model.SplitTunnelMode
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnConnectionState
import com.krillion.vpn.model.VpnDatabase
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.VpnRuntimeStats
import com.krillion.vpn.model.WireGuardConfigEngine
import com.krillion.vpn.ui.ImportConfigPasteDialog
import com.krillion.vpn.ui.ProfileEditorDialog
import com.krillion.vpn.ui.ProfileQrDialog
import com.krillion.vpn.ui.VpnProtectionButton
import com.krillion.vpn.ui.VpnThroughputSparkline
import kotlinx.coroutines.launch

enum class VpnTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CONNECT(R.string.tab_connect, Icons.Rounded.Public, Icons.Outlined.Public),
    FIREWALL(R.string.tab_firewall, Icons.Rounded.Shield, Icons.Outlined.Shield),
    DNS(R.string.tab_dns, Icons.Rounded.Dns, Icons.Outlined.Dns),
}

@Composable
fun VpnApp(
    appState: KrillionAppState,
    viewModel: VpnViewModel,
    database: VpnDatabase,
    runtimeStats: VpnRuntimeStats,
    installedApps: List<VpnInstalledApp>,
    selectedTab: VpnTab,
    onSelectTab: (VpnTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var profiles by remember { mutableStateOf(false) }
    val bridge by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(selectedTab, profiles, showSettingsScreen, bridge, owner) {
        if (!showSettingsScreen && selectedTab == VpnTab.CONNECT && !profiles) {
            owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    viewModel.controller.sample(false)
                    delay(2000)
                }
            }
        }
    }
    LaunchedEffect(selectedTab) { if (selectedTab != VpnTab.CONNECT) profiles = false }
    var editingProfile by remember { mutableStateOf<Pair<Boolean, VpnProfile?>?>(null) } // isNew to profile
    var showPasteDialog by remember { mutableStateOf(false) }
    var qrProfile by remember { mutableStateOf<VpnProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<VpnProfile?>(null) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun requestConnect(mode: VpnConnectionMode, profile: VpnProfile? = null) {
        if ((profile ?: database.selectedProfile) == null) {
            profiles = true
            return
        }
        profiles = false
        if (runtimeStats.state == VpnConnectionState.CONNECTED) {
            showMessage(appResources.getString(R.string.stop_first))
        } else viewModel.connect(mode, profile)
    }

    val importConfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val (displayName, text) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val displayName = runCatching {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull() ?: "Imported"
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.use {
                        com.krillion.core.common.KrillionDocumentIO.readLimited(it, 1024 * 1024).decodeToString()
                    }
                }.getOrNull()
                displayName to text
            }
            if (text != null) {
                val imported = viewModel.importWgQuick(text, displayName)
                if (imported != null) {
                    showMessage(
                        appResources.getString(
                            if (imported.amnezia.isActive) R.string.msg_amnezia_note else R.string.msg_profile_imported,
                        ),
                    )
                } else {
                    showMessage(appResources.getString(R.string.msg_profile_invalid))
                }
            } else {
                showMessage(appResources.getString(R.string.msg_profile_invalid))
            }
        }
    }

    val backupLaunchers = com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers(
        onExportJson = { viewModel.repository.exportSanitizedJson() },
        onImportJson = { text -> viewModel.repository.importBackupJson(text) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_exported else R.string.msg_backup_failed))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_imported else R.string.msg_backup_failed))
        },
    )

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen && !profiles,
    )
    BackHandler(enabled = profiles && !showSettingsScreen) { profiles = false }

    val navItems = VpnTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(VpnTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(if (profiles) R.string.tab_profiles else selectedTab.labelRes),
                    showSettingsScreen = showSettingsScreen,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onShowSettingsScreen(true) },
                    onBackFromSettings = { onShowSettingsScreen(false) },
                )
            },
            bottomBar = {
                if (!isExpandedWidth && !showSettingsScreen) {
                    KrillionGlideNavigationBar(
                        items = navItems,
                        selectedIndex = selectedTab.ordinal,
                        onSelect = { idx -> onSelectTab(VpnTab.entries[idx]) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            },
            floatingActionButton = {
                if (!showSettingsScreen && selectedTab == VpnTab.CONNECT && profiles) {
                    KrillionPrimaryFab(
                        icon = Icons.Outlined.Add,
                        contentDescription = appString(R.string.btn_new_profile),
                        onClick = { editingProfile = true to null },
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
                        extraSections = {
                            KrillionSettingsGroupRows(title = appString(R.string.section_vpn_prefs)) {
                                KrillionSwitchRow(
                                    title = appString(R.string.toggle_block_ipv6),
                                    subtitle = appString(R.string.toggle_block_ipv6_sub),
                                    icon = Icons.Outlined.Lock,
                                    checked = database.security.blockIpv6Leaks,
                                    onCheckedChange = { checked ->
                                        viewModel.updateSecurity { it.copy(blockIpv6Leaks = checked) }
                                    },
                                )
                                KrillionSwitchRow(
                                    title = appString(R.string.toggle_lan_bypass),
                                    subtitle = appString(R.string.toggle_lan_bypass_sub),
                                    icon = Icons.Outlined.Public,
                                    checked = database.security.allowLanBypass,
                                    onCheckedChange = { checked ->
                                        viewModel.updateSecurity { it.copy(allowLanBypass = checked) }
                                    },
                                )
                                TextButton(onClick = { backupLaunchers.launchExport("krillion-vpn-backup.json") }) {
                                    Text(appString(R.string.btn_export_backup))
                                }
                                TextButton(onClick = { backupLaunchers.launchImport() }) {
                                    Text(appString(R.string.btn_import_backup))
                                }
                            }
                            KrillionShizukuSettingsCard(
                                benefitDescription = appString(R.string.shizuku_vpn_benefit),
                            )
                        },
                    )
                } else {
                    CompositionLocalProvider(
                        LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding.withoutBottom())

                        when (activeTab) {
                            VpnTab.CONNECT -> if (!profiles) ConnectTab(
                                database = database,
                                stats = runtimeStats,
                                onToggleConnect = {
                                    if (runtimeStats.state == VpnConnectionState.CONNECTED ||
                                        runtimeStats.state == VpnConnectionState.CONNECTING
                                    ) {
                                        viewModel.disconnect()
                                    } else {
                                        requestConnect(VpnConnectionMode.WIREGUARD)
                                    }
                                },
                                onOpenProfiles = { profiles = true },
                                modifier = contentModifier,
                            )

                            else ProfilesTab(
                                database = database,
                                onBack = { profiles = false },
                                onImportFile = { importConfLauncher.launch(arrayOf("*/*")) },
                                onPasteConfig = { showPasteDialog = true },
                                onSelectProfile = { profile ->
                                    viewModel.selectProfile(profile.id)
                                    viewModel.setActiveMode(VpnConnectionMode.WIREGUARD)
                                },
                                onConnectProfile = { profile ->
                                    viewModel.selectProfile(profile.id)
                                    requestConnect(VpnConnectionMode.WIREGUARD, profile)
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowQr = { qrProfile = it },
                                onEdit = { editingProfile = false to it },
                                onDelete = { deletingProfile = it },
                                modifier = contentModifier,
                            )

                            VpnTab.FIREWALL -> FirewallTab(viewModel, installedApps, contentModifier)
                            VpnTab.DNS -> DnsTab(viewModel, database.shield, contentModifier)
                        }
                    }
                }
            }
        }
    }

    editingProfile?.let { (isNew, target) ->
        ProfileEditorDialog(
            initial = if (isNew) null else target,
            onGenerateKeyPair = {
                val kp = viewModel.repository.generateKeyPairBase64()
                showMessage(appResources.getString(R.string.msg_keys_generated))
                kp
            },
            onGeneratePsk = {
                showMessage(appResources.getString(R.string.msg_psk_generated))
                viewModel.repository.generatePresharedKeyBase64()
            },
            onDismiss = { editingProfile = null },
            onSave = { saved ->
                viewModel.upsertProfile(saved)
                editingProfile = null
                showMessage(appResources.getString(R.string.msg_profile_saved))
            },
        )
    }

    if (showPasteDialog) {
        ImportConfigPasteDialog(
            onDismiss = { showPasteDialog = false },
            onImport = { raw, name ->
                val imported = viewModel.importWgQuick(raw, name)
                showPasteDialog = false
                if (imported != null) {
                    showMessage(
                        appResources.getString(
                            if (imported.amnezia.isActive) R.string.msg_amnezia_note else R.string.msg_profile_imported,
                        ),
                    )
                } else {
                    showMessage(appResources.getString(R.string.msg_profile_invalid))
                }
            },
        )
    }

    qrProfile?.let { profile ->
        ProfileQrDialog(
            profile = profile,
            onDismiss = { qrProfile = null },
        )
    }

    deletingProfile?.let { target ->
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_profile_title),
            message = appString(R.string.confirm_delete_profile_msg, target.name),
            confirmLabel = appString(R.string.btn_delete),
            onConfirm = {
                viewModel.deleteProfile(target.id)
                deletingProfile = null
                showMessage(appResources.getString(R.string.msg_profile_deleted))
            },
            onDismiss = { deletingProfile = null },
        )
    }

}

@Composable
private fun ConnectTab(
    database: VpnDatabase,
    stats: VpnRuntimeStats,
    onToggleConnect: () -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = stats.state == VpnConnectionState.CONNECTED
    val isConnecting = stats.state == VpnConnectionState.CONNECTING
    val statusText = when (stats.state) {
        VpnConnectionState.CONNECTED -> appString(R.string.status_connected)
        VpnConnectionState.CONNECTING -> appString(R.string.status_connecting)
        VpnConnectionState.ERROR -> stats.errorMessage ?: appString(R.string.status_error)
        VpnConnectionState.DISCONNECTED -> appString(R.string.status_disconnected)
    }
    val statusColor = when (stats.state) {
        VpnConnectionState.CONNECTED -> Color(0xFF2ECC71)
        VpnConnectionState.CONNECTING -> MaterialTheme.colorScheme.primary
        VpnConnectionState.ERROR -> MaterialTheme.colorScheme.error
        VpnConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KrillionBundledCard(contentPadding = PaddingValues(18.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VpnProtectionButton(
                        state = stats.state,
                        onClick = { if (!isConnecting) onToggleConnect() },
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    val name = stats.activeProfileName.ifBlank { database.selectedProfile?.name.orEmpty() }
                    val subtitle = if (name.isBlank()) appString(R.string.label_no_profile)
                        else appString(R.string.label_active_profile, name)
                    if (isConnected && stats.errorMessage != null) Text(stats.errorMessage, color = MaterialTheme.colorScheme.error)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { if (!isConnecting) onToggleConnect() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            appString(
                                if (isConnected || isConnecting) R.string.btn_disconnect else R.string.btn_connect,
                            ),
                        )
                    }
                    TextButton(onClick = onOpenProfiles) { Text(appString(R.string.tab_profiles)) }
                }
            }
        }

        item {
            KrillionSectionHeader(title = appString(R.string.section_live_metrics))
        }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricColumn(appString(R.string.metric_download), "${WireGuardConfigEngine.formatThroughput(stats.rxBps)}/s")
                        MetricColumn(appString(R.string.metric_upload), "${WireGuardConfigEngine.formatThroughput(stats.txBps)}/s")
                        val durMillis = if (stats.connectedSinceMillis > 0L) {
                            System.currentTimeMillis() - stats.connectedSinceMillis
                        } else {
                            0L
                        }
                        MetricColumn(appString(R.string.metric_duration), WireGuardConfigEngine.formatDuration(durMillis))
                    }
                    if (stats.speedHistoryKbps.size >= 2) {
                        VpnThroughputSparkline(
                            samplesKbps = stats.speedHistoryKbps,
                            lineColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfilesTab(
    database: VpnDatabase,
    onBack: () -> Unit,
    onImportFile: () -> Unit,
    onPasteConfig: () -> Unit,
    onSelectProfile: (VpnProfile) -> Unit,
    onConnectProfile: (VpnProfile) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onShowQr: (VpnProfile) -> Unit,
    onEdit: (VpnProfile) -> Unit,
    onDelete: (VpnProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sorted = remember(database.profiles) {
        database.profiles.sortedWith(compareByDescending<VpnProfile> { it.isFavorite }.thenBy { it.name.lowercase() })
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = appString(R.string.hint_byo_banner),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onBack) { Text("‹ VPN") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onImportFile, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(R.string.btn_import_file), maxLines = 1)
                        }
                        OutlinedButton(onClick = onPasteConfig, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(R.string.btn_paste_config), maxLines = 1)
                        }
                    }
                }
            }
        }

        if (sorted.isEmpty()) {
            item {
                KrillionEmptyState(
                    icon = Icons.Outlined.VpnKey,
                    title = appString(R.string.profiles_empty_title),
                    subtitle = appString(R.string.profiles_empty_sub),
                )
            }
        } else {
            items(sorted, key = { it.id }) { profile ->
                val isSelected = profile.id == database.selectedProfile?.id
                KrillionBundledCard(
                    onClick = { onSelectProfile(profile) },
                    selected = isSelected,
                    accentStripeColor = if (isSelected) MaterialTheme.colorScheme.primary else null,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KrillionIconBadge(icon = Icons.Outlined.VpnKey, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val detail = buildString {
                                    if (profile.isMultiHop && profile.entryHopLabel.isNotBlank()) {
                                        append(profile.entryHopLabel).append(" -> ")
                                    }
                                    if (profile.countryLabel.isNotBlank()) {
                                        append(profile.countryLabel).append(" • ")
                                    }
                                    append(profile.endpoint)
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(profile.id) }) {
                                Icon(
                                    imageVector = if (profile.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                    contentDescription = appString(R.string.cd_favorite),
                                    tint = if (profile.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isSelected) KrillionBadge(text = appString(R.string.badge_selected), highlighted = true, showDot = true)
                            if (profile.isMultiHop) KrillionBadge(text = appString(R.string.badge_multihop))
                            if (profile.amnezia.isActive) KrillionBadge(text = appString(R.string.badge_stealth))
                            if (profile.presharedKey.isNotBlank()) KrillionBadge(text = appString(R.string.badge_pq_psk))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(onClick = { onConnectProfile(profile) }) {
                                Text(appString(R.string.btn_connect))
                            }
                            Row {
                                IconButton(onClick = { onShowQr(profile) }) {
                                    Icon(Icons.Outlined.QrCode2, contentDescription = appString(R.string.cd_show_qr))
                                }
                                IconButton(onClick = { onEdit(profile) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.cd_edit_profile))
                                }
                                IconButton(onClick = { onDelete(profile) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.cd_delete_profile),
                                        tint = MaterialTheme.colorScheme.error,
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

@Composable
private fun FirewallTab(vm: VpnViewModel, apps: List<VpnInstalledApp>, modifier: Modifier) {
    val bridge by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    val root = bridge.uid == 0
    val db by vm.database.collectAsStateWithLifecycle()
    val sec = db.security
    val rules by vm.controller.blocked.collectAsStateWithLifecycle()
    val packages by vm.controller.packageFirewall.state.collectAsStateWithLifecycle()
    val nativeRules = packages?.denied.orEmpty()
    val supportsNative = packages?.supported == true
    val bg by vm.controller.background.collectAsStateWithLifecycle()
    val addresses by vm.controller.addresses.collectAsStateWithLifecycle()
    val monitoring by FirewallMonitor.active.collectAsStateWithLifecycle()
    val conditions by FirewallMonitor.conditions.collectAsStateWithLifecycle()
    val stopping by FirewallMonitor.stopping.collectAsStateWithLifecycle()
    val monitorError by FirewallMonitor.errors.collectAsStateWithLifecycle()
    val denied by FirewallMonitor.denied.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<String?>(null) }
    var system by remember { mutableStateOf(false) }
    var restricted by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    if (details) {
        BackHandler { details = false }
        TrafficTab(vm, modifier) { details = false }
        return
    }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) FirewallMonitor.toggle(context)
    }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(bridge, owner) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            vm.refreshApps()
            if (bridge.isReady) vm.controller.readRules(root)
        }
    }
    val requestedUid = (context as? MainActivity)?.intent?.getIntExtra("uid", -1) ?: -1
    NetworkList(modifier, requestedUid.takeIf { it >= 10000 }?.toString().orEmpty()) { query ->
        val filtered = apps.run {
            filter { app ->
                (system || !app.system || query.isNotBlank()) &&
                    (!restricted || app.uid in nativeRules || rules?.containsKey(app.uid) == true || bg?.contains(app.uid) == true ||
                        app.uid in addresses || app.uid in denied) &&
                    (app.label.contains(query, true) || app.packageName.contains(query, true) || app.uid.toString().contains(query))
            }
                .sortedByDescending { it.uid in nativeRules || rules?.containsKey(it.uid) == true || bg?.contains(it.uid) == true }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { details = true }) { Text(appString(R.string.tab_traffic)) }
                TextButton(onClick = { more = !more }) { Text(appString(R.string.firewall_options)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = system, onClick = { system = !system }, label = { Text(appString(R.string.system_apps)) })
                FilterChip(selected = restricted, onClick = { restricted = !restricted }, label = { Text(appString(R.string.restricted_apps)) })
            }
            if (more) {
                KrillionSwitchRow(title = appString(R.string.live_monitor), subtitle = appString(R.string.monitor_help),
                    checked = monitoring, enabled = !stopping && (monitoring || bridge.isReady),
                    onCheckedChange = {
                        if (it && android.os.Build.VERSION.SDK_INT >= 33 &&
                            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                            notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        else FirewallMonitor.toggle(context)
                    })
            }
            if (denied.isNotEmpty() && !monitoring && root) {
                TextButton(onClick = { FirewallMonitor.toggle(context) }) { Text(appString(R.string.clean_stale)) }
            }
            if (monitorError || failed) Text(appString(R.string.rule_error), color = MaterialTheme.colorScheme.error)
            if (root && more) {
                KrillionSectionHeader(title = appString(R.string.section_split_tunnel))
                KrillionDropdownSelector(
                    items = SplitTunnelMode.entries,
                    selectedItem = sec.splitTunnelMode,
                    itemLabel = { mode ->
                        appString(when (mode) {
                            SplitTunnelMode.OFF -> R.string.split_off
                            SplitTunnelMode.EXCLUDE_APPS -> R.string.split_exclude
                            SplitTunnelMode.INCLUDE_APPS -> R.string.split_include
                        })
                    },
                    onSelect = { mode -> vm.updateSecurity { it.copy(splitTunnelMode = mode) } },
                    fillWidth = true,
                )
                Text(appString(R.string.next_connect), style = MaterialTheme.typography.bodySmall)
            }
            if (bridge.isReady) {
                Text(appString(when {
                    supportsNative -> R.string.native_firewall_help
                    root -> R.string.firewall_root
                    packages == null -> R.string.checking_firewall
                    else -> R.string.firewall_adb
                }), style = MaterialTheme.typography.bodySmall)
            }
            if (!bridge.isReady) KrillionShizukuSettingsCard(benefitDescription = appString(R.string.shizuku_vpn_benefit))
            if (bridge.isReady && (more || packages == null || (root && rules == null) || bg == null)) TextButton(onClick = {
                scope.launch { vm.controller.readRules(root) }
            }) { Text(appString(R.string.reload_rules)) }
        }
        items(filtered, key = { it.packageName }) { app ->
            val mask = rules?.get(app.uid) ?: 0
            fun change(next: Int) {
                pending = true
                scope.launch {
                    try { failed = !vm.controller.setRule(app.uid, next) }
                    finally { pending = false }
                }
            }
            val enabled = bridge.isReady && root && rules != null && !pending
            val nativeBlock = app.uid in nativeRules
            val expanded = selected == app.packageName
            val condition = conditions[app.uid] ?: Conditions(app.packageName)
            fun save(policy: Conditions) {
                FirewallMonitor.conditions.update { it + (app.uid to policy) }
            }
            fun addressRule(ip: String, block: Boolean) {
                pending = true
                scope.launch {
                    try { failed = !vm.controller.setAddress(app.uid, ip, block) }
                    finally { pending = false }
                }
            }
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = appString(R.string.app_rules)) {
                            selected = if (expanded) null else app.packageName
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionAppIcon(packageName = app.packageName, contentDescription = app.label, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall)
                            Text("${app.packageName} • ${app.uid}", style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = appString(if (expanded) R.string.btn_close else R.string.app_rules))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val general = appString(R.string.block_all)
                        val background = appString(R.string.block_background)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(general, style = MaterialTheme.typography.labelLarge)
                            KrillionSwitch(
                                checked = nativeBlock || mask == BOTH,
                                enabled = bridge.isReady && !pending && (supportsNative || enabled),
                                modifier = Modifier.semantics { contentDescription = "${app.label} • $general" },
                                onCheckedChange = { block ->
                                    if (!supportsNative || (mask != 0 && !nativeBlock)) {
                                        change(if (block) BOTH else 0)
                                    } else {
                                        pending = true
                                        scope.launch {
                                            try {
                                                failed = !vm.controller.packageFirewall.change(app, block)
                                            } finally { pending = false }
                                        }
                                    }
                                },
                            )
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(background, style = MaterialTheme.typography.labelLarge)
                            KrillionSwitch(
                                checked = bg?.contains(app.uid) == true,
                                enabled = bridge.isReady && bg != null && !pending,
                                modifier = Modifier.semantics { contentDescription = "${app.label} • $background" },
                                onCheckedChange = { checked ->
                                    pending = true
                                    scope.launch {
                                        try { failed = !vm.controller.setBackground(app.uid, checked) }
                                        finally { pending = false }
                                    }
                                },
                            )
                        }
                    }
                    if (expanded && root) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (kind in listOf(WIFI, MOBILE)) {
                                val label = appString(if (kind == WIFI) R.string.wifi else R.string.mobile)
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                    val description = appString(R.string.restrict_network, app.label, label)
                                    KrillionSwitch(checked = (mask and kind) != 0,
                                        onCheckedChange = { change(mask xor kind) }, enabled = enabled && !nativeBlock,
                                        modifier = Modifier.semantics { contentDescription = description })
                                }
                            }
                        }
                        if (sec.splitTunnelMode != SplitTunnelMode.OFF) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = app.packageName in sec.splitTunnelPackages,
                                    onCheckedChange = { vm.toggleSplitTunnelApp(app.packageName) },
                                )
                                Text(appString(if (sec.splitTunnelMode == SplitTunnelMode.INCLUDE_APPS)
                                    R.string.include_vpn else R.string.exclude_vpn))
                            }
                        }
                    }
                    if (app.uid in denied) Text(appString(R.string.condition_active), color = MaterialTheme.colorScheme.error)
                    if (expanded) {
                        if (!monitoring) Text(appString(R.string.need_monitor), style = MaterialTheme.typography.bodySmall)
                        KrillionSwitchRow(title = appString(R.string.notify_access), checked = condition.alert,
                            enabled = monitoring, onCheckedChange = { save(condition.copy(alert = it)) })
                        if (root) {
                            KrillionSwitchRow(title = appString(R.string.screen_off), checked = condition.screenOff,
                                enabled = monitoring, onCheckedChange = { save(condition.copy(screenOff = it)) })
                            KrillionSwitchRow(title = appString(R.string.roaming), checked = condition.roaming,
                                enabled = monitoring, onCheckedChange = { save(condition.copy(roaming = it)) })
                            KrillionSwitchRow(title = appString(R.string.all_background), checked = condition.background,
                                enabled = monitoring, onCheckedChange = { save(condition.copy(background = it)) })
                            var ip by remember { mutableStateOf("") }
                            OutlinedTextField(ip, { ip = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text(appString(R.string.block_ip)) })
                            TextButton(enabled = enabled && numericAddress(ip), onClick = { addressRule(ip, true) }) {
                                Text(appString(R.string.btn_add))
                            }
                            addresses[app.uid].orEmpty().forEach { address ->
                                TextButton(enabled = enabled, onClick = { addressRule(address, false) }) {
                                    Text("$address • ${appString(R.string.unblock_uid)}")
                                }
                            }
                        }
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${app.packageName}"))) }
                        }) { Text(appString(R.string.app_details)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkList(modifier: Modifier, initial: String = "", content: LazyListScope.(String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(initial) }
    Box(modifier) {
        LazyColumn(Modifier.fillMaxSize(),
            contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (query.isNotBlank()) item {
                KrillionActiveSearchChip(query, { expanded = true }, { query = "" })
            }
            content(query.trim())
        }
        KrillionExpandableSearchFab(
            expanded = expanded, query = query, placeholder = appString(R.string.search_apps),
            onExpandedChange = { expanded = it }, onQueryChange = { query = it },
            modifier = Modifier.align(Alignment.BottomEnd).padding(if (expanded) 0.dp else 16.dp),
        )
    }
}

@Composable
private fun TrafficTab(vm: VpnViewModel, modifier: Modifier, onBack: () -> Unit) {
    val events by FirewallMonitor.events.collectAsStateWithLifecycle()
    val root = KrillionShizukuBridge.state.collectAsStateWithLifecycle().value.uid == 0
    val monitoring by FirewallMonitor.active.collectAsStateWithLifecycle()
    var showLog by remember { mutableStateOf(false) }
    val snapshot by vm.controller.snapshot.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var paused by remember { mutableStateOf<com.krillion.vpn.data.NetworkSnapshot?>(null) }
    val shown = paused ?: snapshot
    val owner = LocalLifecycleOwner.current
    val apps by vm.installedApps.collectAsStateWithLifecycle()
    val byUid = remember(apps) { apps.groupBy { it.uid } }
    var report by remember { mutableStateOf<UsageReport?>(null) }
    LaunchedEffect(owner, paused, monitoring) {
        if (paused == null && !monitoring) owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                vm.controller.sample(true)
                delay(2000)
            }
        }
    }
    LaunchedEffect(owner, paused) {
        if (paused == null) owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                report = readAppUsage(context)
                delay(30000)
            }
        }
    }
    val sections = remember(report) {
        report?.rows?.mapValues { (_, rows) -> rows.entries.sortedByDescending { it.value.rx + it.value.tx } }.orEmpty()
    }
    NetworkList(modifier) { query ->
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("‹ Firewall") }
                TextButton(onClick = { showLog = !showLog }) {
                    Text(appString(if (showLog) R.string.tab_traffic else R.string.firewall_events))
                }
            }
        }
        if (showLog) {
            item {
                Text(appString(R.string.log_help))
                if (root) CaptureHeaders()
                TextButton(onClick = { FirewallMonitor.events.value = emptyList() }) { Text(appString(R.string.btn_clear_log)) }
            }
            items(events.filter { it.contains(query, true) }) { entry ->
                Text(entry, style = MaterialTheme.typography.bodySmall)
            }
            return@NetworkList
        }
        if (query.isBlank()) {
            item {
                Text(appString(R.string.live_help), style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { paused = if (paused == null) snapshot else null }) {
                        Text(appString(if (paused == null) R.string.freeze else R.string.resume_live))
                    }
                    TextButton(onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_DATA_USAGE_SETTINGS)) }
                            .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } }
                    }) { Text(appString(R.string.data_settings)) }
                }
            }
            items(shown.links.keys.sortedByDescending { it == "krillion0" }, key = { "link-$it" }) { name ->
                val link = shown.links.getValue(name)
                val samples = shown.history[name].orEmpty()
                KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (name == "krillion0") "WireGuard • $name" else name, style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            for (down in listOf(true, false)) {
                                val color = if (down) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                val speed = if (down) link.down else link.up
                                val total = if (down) link.rx else link.tx
                                Column(Modifier.weight(1f)) {
                                    Text(appString(if (down) R.string.metric_download else R.string.metric_upload),
                                        color = color, style = MaterialTheme.typography.labelMedium)
                                    Text("${sizeText(speed)}/s", style = MaterialTheme.typography.titleMedium)
                                    VpnThroughputSparkline(samples.map { (if (down) it.down else it.up) / 1024f }, color)
                                    Text("Σ ${sizeText(total)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { KrillionSectionHeader(title = appString(R.string.app_usage)) }
        if (report?.granted == false) {
            item {
                KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
                    Column {
                        Text(appString(R.string.usage_info))
                        Button(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        }) { Text(appString(R.string.usage_grant)) }
                    }
                }
            }
        } else if (report != null) {
            for (kind in listOf(WIFI, MOBILE)) {
                val group = sections[kind].orEmpty().filter { (uid, _) ->
                    query.isBlank() || uid.toString().contains(query) || byUid[uid].orEmpty().any {
                        it.label.contains(query, true) || it.packageName.contains(query, true)
                    }
                }
                val total = group.sumOf { it.value.rx + it.value.tx }
                item {
                    val label = appString(if (kind == WIFI) R.string.wifi else R.string.mobile)
                    Text("$label • ${sizeText(total)}", style = MaterialTheme.typography.titleMedium)
                    if (group.isEmpty()) Text(appString(if (kind in sections) R.string.no_traffic else R.string.no_report))
                }
                items(group, key = { "$kind-${it.key}" }) { (uid, value) ->
                    val entries = byUid[uid].orEmpty()
                    val name = entries.joinToString(" / ") { it.label }.ifBlank { "UID $uid" }
                    val pkg = entries.firstOrNull()?.packageName
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (pkg != null) KrillionAppIcon(packageName = pkg, contentDescription = name, size = 40.dp)
                            else KrillionIconBadge(icon = Icons.Outlined.Settings, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(name, style = MaterialTheme.typography.titleSmall)
                                Text("↓ ${sizeText(value.rx)}   ↑ ${sizeText(value.tx)}", style = MaterialTheme.typography.bodySmall)
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { (value.rx + value.tx).toFloat() / total.coerceAtLeast(1) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Text(sizeText(value.rx + value.tx), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.socket_filter))
            if (shown.sockets.isEmpty()) Text(appString(R.string.no_sockets))
        }
        items(shown.sockets.filter { it.contains(query, true) }) { socket ->
            Text(socket, style = MaterialTheme.typography.bodySmall, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
        }
    }
}

private fun sizeText(bytes: Long) = if (bytes >= 1073741824L)
    String.format("%.2f GB", bytes / 1073741824.0) else WireGuardConfigEngine.formatThroughput(bytes)

@Composable
private fun CaptureHeaders() {
    val context = LocalContext.current
    var working by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    val scope = rememberCoroutineScope()
    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.tcpdump.pcap")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        working = true
        result = null
        scope.launch {
            result = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    // Linux cooked IPv4 headers only, no packet payload. No privileged temporary file.
                    val raw = KrillionShizukuBridge.runShizukuCommand(context,
                        "timeout 8 tcpdump -p -i any -U -s 36 -c 256 -w - ip 2>/dev/null | base64").getOrThrow()
                    val bytes = android.util.Base64.decode(raw, android.util.Base64.DEFAULT)
                    check(validCapture(bytes))
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                }
            }.isSuccess
            working = false
        }
    }
    Text(appString(R.string.pcap_help), style = MaterialTheme.typography.bodySmall)
    TextButton(enabled = !working, onClick = { destination.launch("connections.pcap") }) {
        Text(appString(if (working) R.string.pcap_running else R.string.pcap_save))
    }
    result?.let { Text(appString(if (it) R.string.pcap_ok else R.string.pcap_error)) }
}
