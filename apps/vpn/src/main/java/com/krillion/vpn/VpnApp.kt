package com.krillion.vpn

import android.app.Activity
import android.content.Intent
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroupRows
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionSwitch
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
import com.krillion.vpn.ui.DomainRuleDialog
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
    PROFILES(R.string.tab_profiles, Icons.Rounded.VpnKey, Icons.Outlined.VpnKey),
    SHIELD(R.string.tab_shield, Icons.Rounded.Shield, Icons.Outlined.Shield),
    SECURITY(R.string.tab_security, Icons.Rounded.Security, Icons.Outlined.Security),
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

    var pendingConnectRequest by remember { mutableStateOf<Pair<VpnConnectionMode, VpnProfile?>?>(null) }
    var editingProfile by remember { mutableStateOf<Pair<Boolean, VpnProfile?>?>(null) } // isNew to profile
    var showPasteDialog by remember { mutableStateOf(false) }
    var qrProfile by remember { mutableStateOf<VpnProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<VpnProfile?>(null) }
    var domainDialogIsBlock by remember { mutableStateOf<Boolean?>(null) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val req = pendingConnectRequest
        pendingConnectRequest = null
        if (result.resultCode == Activity.RESULT_OK && req != null) {
            viewModel.connect(req.first, req.second)
        } else if (result.resultCode != Activity.RESULT_OK) {
            showMessage(appResources.getString(R.string.msg_vpn_permission_denied))
        }
    }

    fun requestConnect(mode: VpnConnectionMode, profile: VpnProfile? = null) {
        if (mode == VpnConnectionMode.WIREGUARD && (profile ?: database.selectedProfile) == null) {
            showMessage(appResources.getString(R.string.msg_no_profile_selected))
            onSelectTab(VpnTab.PROFILES)
            return
        }
        val consentIntent = viewModel.prepareVpnIntent(context)
        if (consentIntent != null) {
            pendingConnectRequest = mode to profile
            vpnPermissionLauncher.launch(consentIntent)
        } else {
            viewModel.connect(mode, profile)
        }
    }

    val importConfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "Imported"
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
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

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                it.write(viewModel.repository.exportSanitizedJson())
            }
        }.isSuccess
        showMessage(appResources.getString(if (ok) R.string.msg_backup_exported else R.string.msg_backup_failed))
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        val ok = text != null && viewModel.repository.importBackupJson(text)
        showMessage(appResources.getString(if (ok) R.string.msg_backup_imported else R.string.msg_backup_failed))
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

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
                    title = appString(selectedTab.labelRes),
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
                if (!showSettingsScreen && selectedTab == VpnTab.PROFILES) {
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
                                KrillionPreferenceRow(
                                    title = appString(R.string.pref_always_on_title),
                                    subtitle = appString(R.string.pref_always_on_sub),
                                    icon = Icons.Outlined.Security,
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                                        }
                                    },
                                )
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
                            VpnTab.CONNECT -> ConnectTab(
                                database = database,
                                stats = runtimeStats,
                                onSelectMode = viewModel::setActiveMode,
                                onToggleConnect = {
                                    if (runtimeStats.state == VpnConnectionState.CONNECTED ||
                                        runtimeStats.state == VpnConnectionState.CONNECTING
                                    ) {
                                        viewModel.disconnect()
                                    } else {
                                        requestConnect(database.activeMode)
                                    }
                                },
                                onOpenProfiles = { onSelectTab(VpnTab.PROFILES) },
                                modifier = contentModifier,
                            )

                            VpnTab.PROFILES -> ProfilesTab(
                                database = database,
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

                            VpnTab.SHIELD -> ShieldTab(
                                database = database,
                                stats = runtimeStats,
                                onUpdateShield = viewModel::updateShield,
                                onAddBlocked = { domainDialogIsBlock = true },
                                onAddAllowed = { domainDialogIsBlock = false },
                                onRemoveBlocked = viewModel.repository::removeBlockedDomain,
                                onRemoveAllowed = viewModel.repository::removeAllowedDomain,
                                onClearLog = viewModel::clearDnsLog,
                                modifier = contentModifier,
                            )

                            VpnTab.SECURITY -> SecurityTab(
                                database = database,
                                installedApps = installedApps,
                                isVaultEncrypted = viewModel.repository.isVaultHardwareEncrypted,
                                onUpdateSecurity = viewModel::updateSecurity,
                                onToggleSplitApp = viewModel::toggleSplitTunnelApp,
                                onToggleFirewallApp = viewModel::toggleFirewallBlockedApp,
                                onOpenAndroidVpnSettings = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                                    }
                                },
                                onExportBackup = { exportBackupLauncher.launch("krillion-vpn-backup.json") },
                                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = contentModifier,
                            )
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

    domainDialogIsBlock?.let { isBlock ->
        DomainRuleDialog(
            isBlock = isBlock,
            onDismiss = { domainDialogIsBlock = null },
            onConfirm = { domain ->
                if (isBlock) viewModel.addBlockedDomain(domain) else viewModel.addAllowedDomain(domain)
                domainDialogIsBlock = null
            },
        )
    }
}

@Composable
private fun ConnectTab(
    database: VpnDatabase,
    stats: VpnRuntimeStats,
    onSelectMode: (VpnConnectionMode) -> Unit,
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
                        onClick = onToggleConnect,
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    val subtitle = when (database.activeMode) {
                        VpnConnectionMode.WIREGUARD -> {
                            val prof = database.selectedProfile
                            if (prof != null) appString(R.string.label_active_profile, prof.name)
                            else appString(R.string.label_no_profile)
                        }
                        VpnConnectionMode.SHIELD_DNS -> appString(R.string.hint_shield_local)
                        VpnConnectionMode.APP_FIREWALL -> appString(R.string.hint_firewall_local)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onToggleConnect,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            appString(
                                if (isConnected || isConnecting) R.string.btn_disconnect else R.string.btn_connect,
                            ),
                        )
                    }
                    if (database.activeMode == VpnConnectionMode.WIREGUARD && database.selectedProfile == null) {
                        TextButton(onClick = onOpenProfiles) {
                            Text(appString(R.string.btn_import_file))
                        }
                    }
                }
            }
        }

        item {
            KrillionSectionHeader(title = appString(R.string.section_connection_mode))
        }

        items(VpnConnectionMode.entries, key = { it.name }) { mode ->
            val selected = database.activeMode == mode
            val (icon, titleRes, subRes) = when (mode) {
                VpnConnectionMode.WIREGUARD -> Triple(Icons.Outlined.VpnKey, R.string.mode_wireguard, R.string.mode_wireguard_sub)
                VpnConnectionMode.SHIELD_DNS -> Triple(Icons.Outlined.Shield, R.string.mode_shield_dns, R.string.mode_shield_dns_sub)
                VpnConnectionMode.APP_FIREWALL -> Triple(Icons.Outlined.Block, R.string.mode_app_firewall, R.string.mode_app_firewall_sub)
            }
            KrillionBundledCard(
                onClick = { onSelectMode(mode) },
                selected = selected,
                accentStripeColor = if (selected) MaterialTheme.colorScheme.primary else null,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KrillionIconBadge(icon = icon, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(appString(titleRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(appString(subRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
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
                        MetricColumn(appString(R.string.metric_blocked), stats.blockedDnsCount.toString())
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
private fun ShieldTab(
    database: VpnDatabase,
    stats: VpnRuntimeStats,
    onUpdateShield: ((com.krillion.vpn.model.VpnShieldConfig) -> com.krillion.vpn.model.VpnShieldConfig) -> Unit,
    onAddBlocked: () -> Unit,
    onAddAllowed: () -> Unit,
    onRemoveBlocked: (String) -> Unit,
    onRemoveAllowed: (String) -> Unit,
    onClearLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sh = database.shield
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { KrillionSectionHeader(title = appString(R.string.section_shield_level)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionDropdownSelector(
                        items = ShieldLevel.entries,
                        selectedItem = sh.level,
                        itemLabel = { lvl ->
                            when (lvl) {
                                ShieldLevel.OFF -> appString(R.string.shield_off)
                                ShieldLevel.MALWARE -> appString(R.string.shield_malware)
                                ShieldLevel.STANDARD -> appString(R.string.shield_standard)
                                ShieldLevel.STRICT -> appString(R.string.shield_strict)
                            }
                        },
                        onSelect = { lvl -> onUpdateShield { it.copy(level = lvl) } },
                        fillWidth = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.toggle_override_tunnel_dns), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(appString(R.string.toggle_override_tunnel_dns_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        KrillionSwitch(
                            checked = sh.overrideTunnelDns,
                            onCheckedChange = { v -> onUpdateShield { it.copy(overrideTunnelDns = v) } },
                        )
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.section_dns_resolver)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDropdownSelector(
                        items = DnsPreset.entries,
                        selectedItem = sh.dnsPreset,
                        itemLabel = { p ->
                            when (p) {
                                DnsPreset.QUAD9 -> appString(R.string.dns_quad9)
                                DnsPreset.ADGUARD -> appString(R.string.dns_adguard)
                                DnsPreset.MULLVAD_ADBLOCK -> appString(R.string.dns_mullvad)
                                DnsPreset.CLOUDFLARE_MALWARE -> appString(R.string.dns_cloudflare)
                                DnsPreset.CUSTOM -> appString(R.string.dns_custom)
                            }
                        },
                        onSelect = { p -> onUpdateShield { it.copy(dnsPreset = p) } },
                        fillWidth = true,
                    )
                    if (sh.dnsPreset == DnsPreset.CUSTOM) {
                        OutlinedTextField(
                            value = sh.customDnsPrimary,
                            onValueChange = { v -> onUpdateShield { it.copy(customDnsPrimary = v) } },
                            label = { Text(appString(R.string.field_dns_primary)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = sh.customDnsSecondary,
                            onValueChange = { v -> onUpdateShield { it.copy(customDnsSecondary = v) } },
                            label = { Text(appString(R.string.field_dns_secondary)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.section_custom_rules)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onAddBlocked, modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.btn_add_block_domain), maxLines = 1)
                        }
                        OutlinedButton(onClick = onAddAllowed, modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.btn_add_allow_domain), maxLines = 1)
                        }
                    }
                    if (sh.customBlockedDomains.isNotEmpty()) {
                        Text(appString(R.string.label_blocked_domains, sh.customBlockedDomains.size), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        sh.customBlockedDomains.forEach { domain ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(domain, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemoveBlocked(domain) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.Close, contentDescription = domain, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    if (sh.customAllowedDomains.isNotEmpty()) {
                        Text(appString(R.string.label_allowed_domains, sh.customAllowedDomains.size), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        sh.customAllowedDomains.forEach { domain ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(domain, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemoveAllowed(domain) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Outlined.Close, contentDescription = domain, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                KrillionSectionHeader(title = appString(R.string.section_dns_log))
                if (stats.recentDnsEvents.isNotEmpty()) {
                    TextButton(onClick = onClearLog) { Text(appString(R.string.btn_clear_log)) }
                }
            }
        }

        if (stats.recentDnsEvents.isEmpty()) {
            item {
                KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = appString(R.string.dns_log_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(stats.recentDnsEvents, key = { "${it.timestampMillis}_${it.domain}" }) { ev ->
                KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (ev.blocked) Icons.Outlined.Block else Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = if (ev.blocked) MaterialTheme.colorScheme.error else Color(0xFF2ECC71),
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.domain, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ev.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        KrillionBadge(
                            text = appString(if (ev.blocked) R.string.dns_badge_blocked else R.string.dns_badge_allowed),
                            accentColor = if (ev.blocked) MaterialTheme.colorScheme.error else Color(0xFF2ECC71),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityTab(
    database: VpnDatabase,
    installedApps: List<VpnInstalledApp>,
    isVaultEncrypted: Boolean,
    onUpdateSecurity: ((com.krillion.vpn.model.VpnSecurityConfig) -> com.krillion.vpn.model.VpnSecurityConfig) -> Unit,
    onToggleSplitApp: (String) -> Unit,
    onToggleFirewallApp: (String) -> Unit,
    onOpenAndroidVpnSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sec = database.security
    var appFilter by remember { mutableStateOf("") }
    var showFirewallList by remember { mutableStateOf(true) }
    var showSplitList by remember { mutableStateOf(false) }

    val filteredApps = remember(installedApps, appFilter) {
        val q = appFilter.trim().lowercase()
        if (q.isEmpty()) installedApps else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { KrillionSectionHeader(title = appString(R.string.section_kill_switch)) }
        item {
            KrillionSettingsGroupRows(title = appString(R.string.section_kill_switch)) {
                KrillionPreferenceRow(
                    title = appString(R.string.pref_always_on_title),
                    subtitle = appString(R.string.pref_always_on_sub),
                    icon = Icons.Outlined.Security,
                    onClick = onOpenAndroidVpnSettings,
                )
                KrillionSwitchRow(
                    title = appString(R.string.toggle_block_ipv6),
                    subtitle = appString(R.string.toggle_block_ipv6_sub),
                    icon = Icons.Outlined.Lock,
                    checked = sec.blockIpv6Leaks,
                    onCheckedChange = { v -> onUpdateSecurity { it.copy(blockIpv6Leaks = v) } },
                )
                KrillionSwitchRow(
                    title = appString(R.string.toggle_lan_bypass),
                    subtitle = appString(R.string.toggle_lan_bypass_sub),
                    icon = Icons.Outlined.Public,
                    checked = sec.allowLanBypass,
                    onCheckedChange = { v -> onUpdateSecurity { it.copy(allowLanBypass = v) } },
                )
                KrillionSwitchRow(
                    title = appString(R.string.toggle_auto_wifi),
                    subtitle = appString(R.string.toggle_auto_wifi_sub),
                    icon = Icons.Outlined.Shield,
                    checked = sec.autoConnectUntrustedWifi,
                    onCheckedChange = { v -> onUpdateSecurity { it.copy(autoConnectUntrustedWifi = v) } },
                )
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.section_split_tunnel)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDropdownSelector(
                        items = SplitTunnelMode.entries,
                        selectedItem = sec.splitTunnelMode,
                        itemLabel = { m ->
                            when (m) {
                                SplitTunnelMode.OFF -> appString(R.string.split_off)
                                SplitTunnelMode.EXCLUDE_APPS -> appString(R.string.split_exclude)
                                SplitTunnelMode.INCLUDE_APPS -> appString(R.string.split_include)
                            }
                        },
                        onSelect = { m -> onUpdateSecurity { it.copy(splitTunnelMode = m) } },
                        fillWidth = true,
                    )
                    if (sec.splitTunnelMode != SplitTunnelMode.OFF) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSplitList = !showSplitList },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Outlined.CallSplit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(appString(R.string.split_summary, sec.splitTunnelPackages.size), style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(if (showSplitList) "-" else "+", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        if (sec.splitTunnelMode != SplitTunnelMode.OFF && showSplitList) {
            item {
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    label = { Text(appString(R.string.hint_search_apps)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            items(filteredApps.take(40), key = { "split_${it.packageName}" }) { app ->
                val checked = app.packageName in sec.splitTunnelPackages
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        KrillionSwitch(checked = checked, onCheckedChange = { onToggleSplitApp(app.packageName) })
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.section_firewall)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFirewallList = !showFirewallList },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = appString(R.string.firewall_summary, sec.firewallBlockedPackages.size),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(if (showFirewallList) "-" else "+", style = MaterialTheme.typography.titleMedium)
                    }
                    if (showFirewallList) {
                        OutlinedTextField(
                            value = appFilter,
                            onValueChange = { appFilter = it },
                            label = { Text(appString(R.string.hint_search_apps)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (showFirewallList) {
            items(filteredApps.take(40), key = { "fw_${it.packageName}" }) { app ->
                val blocked = app.packageName in sec.firewallBlockedPackages
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (blocked) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        KrillionSwitch(
                            checked = blocked,
                            onCheckedChange = { onToggleFirewallApp(app.packageName) },
                            checkedTrackColor = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.section_vault_backup)) }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (isVaultEncrypted) Color(0xFF2ECC71) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(appString(R.string.vault_status_hw), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onExportBackup, modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.btn_export_backup), maxLines = 1)
                        }
                        OutlinedButton(onClick = onImportBackup, modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.btn_import_backup), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
