package com.krillion.sysinfo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAppScaffold
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionShizukuSettingsCard
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.sysinfo.data.LocalBenchmarkEngine
import com.krillion.sysinfo.data.LocalBenchmarkResult
import com.krillion.sysinfo.data.NetworkAnalyzerEngine
import com.krillion.sysinfo.data.SensorEntry
import com.krillion.sysinfo.data.SysInfoFormatter
import com.krillion.sysinfo.data.SysInfoSensorFilterEngine
import com.krillion.sysinfo.data.SystemReport
import com.krillion.sysinfo.data.TelemetrySample
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SysInfoTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW(R.string.tab_overview, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    BATTERY(R.string.tab_battery, Icons.Rounded.BatteryChargingFull, Icons.Outlined.BatteryChargingFull),
    HARDWARE(R.string.tab_hardware, Icons.Rounded.Memory, Icons.Outlined.Memory),
    SENSORS(R.string.tab_sensors, Icons.Rounded.Sensors, Icons.Outlined.Sensors),
}

private val LocalCopyMetric = compositionLocalOf<(String, String) -> Unit> { { _, _ -> } }

/**
 * Interface principal do Krillion System Info com resumo completo, bateria/saúde, hardware e sensores ao vivo.
 */
@Composable
fun SysInfoApp(
    appState: KrillionAppState,
    report: SystemReport?,
    telemetryHistory: List<TelemetrySample>,
    sensorFilters: List<KrillionFilterItem>,
    selectedSensorFilterId: String?,
    onSelectSensorFilter: (String?) -> Unit,
    onCreateSensorFilter: (String, String) -> Unit,
    onUpdateSensorFilter: (String, String, String) -> Unit,
    onDeleteSensorFilter: (String) -> Unit,
    onMoveSensorFilter: (String, Int) -> Unit,
    onResetSensorFilters: () -> Unit,
    showDisplayTest: Boolean,
    onShowDisplayTest: (Boolean) -> Unit,
    selectedTab: SysInfoTab,
    onSelectTab: (SysInfoTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    sensorQuery: String,
    onSensorQueryChange: (String) -> Unit,
    liveRefresh: Boolean,
    onToggleLiveRefresh: () -> Unit,
    onRefresh: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    var liveSensor by remember { mutableStateOf<SensorEntry?>(null) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        val current = report ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val md = SysInfoFormatter.buildMarkdownReport(current)
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(md.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }.isSuccess
            }
            showMessage(
                appResources.getString(if (ok) R.string.report_exported else R.string.report_export_failed),
            )
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = SysInfoTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }
    KrillionAppScaffold(
        showNavigation = !showSettingsScreen,
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(SysInfoTab.entries[idx]) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    if (report != null) {
                        IconButton(
                            onClick = {
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = "${report.overview.manufacturer} ${report.overview.model}",
                                    body = SysInfoFormatter.buildMarkdownReport(report),
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = appString(DesignR.string.krillion_cd_share),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleLiveRefresh,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (liveRefresh) Icons.Outlined.PauseCircle else Icons.Outlined.Autorenew,
                            contentDescription = appString(R.string.cd_live_refresh),
                            tint = if (liveRefresh) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = appString(R.string.cd_refresh),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = androidx.compose.ui.platform.LocalContext.current.let { it.packageManager.getPackageInfo(it.packageName, 0).versionName.orEmpty() },
                privacySummary = appString(R.string.sysinfo_pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionShizukuSettingsCard(
                        benefitDescription = appString(R.string.shizuku_sysinfo_benefit),
                    )
                    if (report != null) {
                        KrillionSettingsGroup(title = appString(DesignR.string.krillion_section_backup)) {
                            OutlinedButton(
                                onClick = {
                                    exportMdLauncher.launch("krillion-sysinfo-${report.overview.device}.md")
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null)
                                Text(
                                    text = appString(R.string.btn_export_md),
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                },
            )
        } else if (report == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                KrillionLoadingSpinner(size = 84.dp)
            }
        } else {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())

            CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
                LocalCopyMetric provides { label, value ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(label, "$label: $value"))
                    showMessage(appResources.getString(R.string.metric_copied, label))
                },
            ) {
                when (selectedTab) {
                    SysInfoTab.OVERVIEW -> OverviewTab(
                        report = report,
                        telemetryHistory = telemetryHistory,
                        modifier = contentModifier,
                    )

                    SysInfoTab.BATTERY -> BatteryTab(
                        report = report,
                        telemetryHistory = telemetryHistory,
                        modifier = contentModifier,
                    )

                    SysInfoTab.HARDWARE -> HardwareTab(
                        report = report,
                        telemetryHistory = telemetryHistory,
                        onOpenDisplayTest = { onShowDisplayTest(true) },
                        modifier = contentModifier,
                    )

                    SysInfoTab.SENSORS -> SensorsTab(
                        sensors = report.sensors,
                        filters = sensorFilters,
                        selectedFilterId = selectedSensorFilterId,
                        onSelectFilter = onSelectSensorFilter,
                        onCreateFilter = onCreateSensorFilter,
                        onUpdateFilter = onUpdateSensorFilter,
                        onDeleteFilter = onDeleteSensorFilter,
                        onMoveFilter = onMoveSensorFilter,
                        onResetFilters = onResetSensorFilters,
                        query = sensorQuery,
                        onQueryChange = onSensorQueryChange,
                        onOpenLiveSensor = { liveSensor = it },
                        modifier = contentModifier,
                    )
                }
            }
        }
    }

    liveSensor?.let { sensor ->
        LiveSensorDialog(
            sensor = sensor,
            onDismiss = { liveSensor = null },
        )
    }

    if (showDisplayTest) {
        DisplayDiagnosticsDialog(
            onDismiss = { onShowDisplayTest(false) },
        )
    }
}

@Composable
private fun OverviewTab(
    report: SystemReport,
    telemetryHistory: List<TelemetrySample>,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val yesLabel = appString(R.string.value_yes)
    val noLabel = appString(R.string.value_no)
    val enabledLabel = appString(R.string.state_enabled)
    val disabledLabel = appString(R.string.state_disabled)

    val o = report.overview
    val m = report.memory
    val s = report.storage
    val shizukuContext = LocalContext.current
    val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()
    var shizukuDiag by remember { mutableStateOf("") }
    var shizukuRefreshTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { KrillionShizukuBridge.init(shizukuContext) }
    LaunchedEffect(shizukuState.isReady, shizukuRefreshTick) {
        if (shizukuState.isReady) {
            shizukuDiag = KrillionShizukuBridge.runShizukuCommand(
                shizukuContext,
                "uptime; echo '--- BATTERY ---'; dumpsys battery | head -n 14; echo '--- THERMAL ---'; dumpsys thermalservice | head -n 10",
            ).getOrElse { it.message.orEmpty() }
        } else {
            shizukuDiag = ""
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (shizukuState.isReady) {
            item {
                InfoCard(title = appString(R.string.shizuku_diag_title)) {
                    Text(
                        text = shizukuDiag.ifBlank { appString(R.string.shizuku_diag_loading) },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { shizukuRefreshTick++ },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    ) {
                        Text(appString(DesignR.string.krillion_cd_refresh))
                    }
                }
            }
        }
        item {
            InfoCard(title = appString(R.string.section_device)) {
                InfoLine(appString(R.string.label_model), "${o.manufacturer} ${o.model} (${o.device})")
                InfoLine(
                    appString(R.string.label_brand_product),
                    "${o.brand.ifBlank { "-" }} / ${o.product.ifBlank { o.device }}",
                )
                InfoLine(
                    appString(R.string.label_board),
                    "${o.board.ifBlank { "-" }} / ${o.hardware.ifBlank { "-" }}",
                )
                if (o.socName.isNotBlank()) {
                    InfoLine(appString(R.string.label_soc), o.socName)
                }
                InfoLine(appString(R.string.label_arch), o.architecture.ifBlank { "-" })
            }
        }

        item {
            InfoCard(title = appString(R.string.section_os)) {
                val androidText = buildString {
                    append(o.androidVersion)
                    append(" (API ${o.sdkInt}")
                    if (o.codename.isNotBlank() && o.codename != "REL") {
                        append(", ${o.codename}")
                    }
                    append(")")
                }
                InfoLine(appString(R.string.label_android), androidText)
                InfoLine(appString(R.string.label_security_patch), o.securityPatch.ifBlank { "-" })
                InfoLine(appString(R.string.label_kernel), o.kernelVersion)
                InfoLine(
                    appString(R.string.label_build_id),
                    "${o.buildId.ifBlank { "-" }} (${o.buildType.ifBlank { "-" }})",
                )
                if (o.bootloader.isNotBlank()) {
                    InfoLine(appString(R.string.label_bootloader), o.bootloader)
                }
                if (o.radioVersion.isNotBlank()) {
                    InfoLine(appString(R.string.label_radio), o.radioVersion)
                }
                if (o.javaVm.isNotBlank()) {
                    InfoLine(appString(R.string.label_java_vm), o.javaVm)
                }
                if (o.webViewVersion.isNotBlank()) {
                    InfoLine(appString(R.string.label_webview), o.webViewVersion)
                }
                if (o.locale.isNotBlank() || o.timeZone.isNotBlank()) {
                    InfoLine(appString(R.string.label_locale_tz), "${o.locale} • ${o.timeZone}")
                }
                InfoLine(appString(R.string.label_uptime), SysInfoFormatter.formatUptime(o.uptimeMillis))
                InfoLine(appString(R.string.label_deep_sleep), SysInfoFormatter.formatUptime(o.deepSleepMillis))
            }
        }

        item {
            val context = LocalContext.current
            val wifi = remember(report) { NetworkAnalyzerEngine.readCurrentWifi(context) }
            InfoCard(title = appString(R.string.section_wifi_analyzer)) {
                if (wifi == null) {
                    Text(
                        text = appString(R.string.wifi_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    InfoLine(appString(R.string.wifi_band_label), "${wifi.band.label} (${wifi.frequencyMhz} MHz)")
                    InfoLine(appString(R.string.wifi_channel_label), wifi.channel?.toString() ?: "-")
                    InfoLine(appString(R.string.wifi_signal_label), "${wifi.rssiDbm} dBm (${wifi.qualityPercent}%) • ${wifi.linkSpeedMbps} Mbps")
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (wifi.qualityPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            InfoCard(title = appString(R.string.section_security)) {
                InfoLine(appString(R.string.label_encryption), o.encryptionStatus.ifBlank { "-" })
                InfoLine(appString(R.string.label_dev_options), if (o.devOptionsEnabled) enabledLabel else disabledLabel)
                InfoLine(appString(R.string.label_adb), if (o.adbEnabled) enabledLabel else disabledLabel)
                InfoLine(
                    appString(R.string.label_root),
                    appString(if (o.rootDetected) R.string.root_detected else R.string.root_not_detected),
                )
            }
        }

        item {
            InfoCard(title = appString(R.string.section_memory)) {
                val frac = SysInfoFormatter.computeUsageFraction(m.usedBytes, m.totalBytes)
                Text(
                    text = appResources.getString(
                        R.string.used_of_total,
                        SysInfoFormatter.formatBytes(m.usedBytes),
                        SysInfoFormatter.formatBytes(m.totalBytes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                InfoLine(
                    appString(R.string.label_ram_available),
                    "${SysInfoFormatter.formatBytes(m.availableBytes)} / ${SysInfoFormatter.formatBytes(m.thresholdBytes)}",
                )
                if (m.buffersBytes > 0L || m.cachedBytes > 0L) {
                    InfoLine(
                        appString(R.string.label_ram_buffers),
                        "${SysInfoFormatter.formatBytes(m.buffersBytes)} / ${SysInfoFormatter.formatBytes(m.cachedBytes)}",
                    )
                }
                if (m.swapTotalBytes > 0L) {
                    InfoLine(
                        appString(R.string.label_swap),
                        "${SysInfoFormatter.formatBytes(m.swapUsedBytes)} / ${SysInfoFormatter.formatBytes(m.swapTotalBytes)}",
                    )
                }
                if (m.appHeapMaxBytes > 0L) {
                    InfoLine(
                        appString(R.string.label_app_heap),
                        "${SysInfoFormatter.formatBytes(m.appHeapUsedBytes)} / ${SysInfoFormatter.formatBytes(m.appHeapMaxBytes)}",
                    )
                }
                InfoLine(appString(R.string.label_low_memory), if (m.lowMemory) yesLabel else noLabel)
            }
        }

        item {
            val ramValues = telemetryHistory.map { it.ramUsagePercent }
            val currentRam = ramValues.lastOrNull() ?: 0f
            TelemetrySparklineCard(
                title = appString(R.string.chart_ram_title),
                currentLabel = String.format(Locale.US, "%.1f%%", currentRam),
                samples = ramValues,
                unitFormatter = { String.format(Locale.US, "%.1f%%", it) },
                lineColor = MaterialTheme.colorScheme.primary,
            )
        }

        item {
            InfoCard(title = appString(R.string.section_network_interfaces)) {
                if (report.networkInterfaces.isEmpty()) {
                    Text(
                        text = appString(R.string.network_no_interfaces),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    report.networkInterfaces.forEach { iface ->
                        val statusTag = appString(
                            if (iface.isUp) R.string.network_up_tag else R.string.network_down_tag,
                        )
                        val loopbackTag = if (iface.isLoopback) " (${appString(R.string.network_loopback_tag)})" else ""
                        val addrText = (iface.ipv4Addresses + iface.ipv6Addresses).joinToString(", ")
                        InfoLine(
                            label = "${iface.name} • $statusTag$loopbackTag",
                            value = addrText,
                        )
                    }
                }
            }
        }

        item {
            InfoCard(title = appString(R.string.section_storage)) {
                val dataFrac = SysInfoFormatter.computeUsageFraction(s.usedBytes, s.totalBytes)
                InfoLine(appString(R.string.label_data_partition), "")
                Text(
                    text = appResources.getString(
                        R.string.used_of_total,
                        SysInfoFormatter.formatBytes(s.usedBytes),
                        SysInfoFormatter.formatBytes(s.totalBytes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(progress = { dataFrac }, modifier = Modifier.fillMaxWidth())

                if (s.systemTotalBytes > 0L) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val sysFrac = SysInfoFormatter.computeUsageFraction(s.systemUsedBytes, s.systemTotalBytes)
                    InfoLine(
                        appString(R.string.label_system_partition),
                        appResources.getString(
                            R.string.used_of_total,
                            SysInfoFormatter.formatBytes(s.systemUsedBytes),
                            SysInfoFormatter.formatBytes(s.systemTotalBytes),
                        ),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { sysFrac }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun BatteryTab(
    report: SystemReport,
    telemetryHistory: List<TelemetrySample>,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val yesLabel = appString(R.string.value_yes)
    val noLabel = appString(R.string.value_no)
    val activeLabel = appString(R.string.state_enabled)
    val inactiveLabel = appString(R.string.state_disabled)
    val unavailableLabel = appString(R.string.value_unavailable_oem)

    val b = report.battery
    val levelFrac = (b.levelPercent / 100f).coerceIn(0f, 1f)
    val tempF = (b.temperatureCelsius * 9f / 5f) + 32f

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            InfoCard(title = appString(R.string.section_battery_health)) {
                Text(
                    text = appResources.getString(
                        R.string.battery_summary,
                        b.levelPercent,
                        b.statusLabel,
                        b.temperatureCelsius,
                        b.voltageMv,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(progress = { levelFrac }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))

                InfoLine(appString(R.string.label_bat_health), b.healthLabel)
                InfoLine(
                    appString(R.string.label_bat_est_health),
                    b.estimatedHealthPercent?.let { "$it%" } ?: unavailableLabel,
                )
                InfoLine(
                    appString(R.string.label_bat_cycles),
                    b.cycleCount?.toString() ?: unavailableLabel,
                )
                InfoLine(appString(R.string.label_bat_status), b.statusLabel)
                InfoLine(appString(R.string.label_bat_source), b.plugSource)
                InfoLine(appString(R.string.label_bat_tech), b.technology)
                InfoLine(appString(R.string.label_bat_present), if (b.isPresent) yesLabel else noLabel)
            }
        }

        item {
            InfoCard(title = appString(R.string.section_battery_electrical)) {
                InfoLine(
                    appString(R.string.label_bat_temp),
                    String.format(Locale.US, "%.1f °C (%.1f °F)", b.temperatureCelsius, tempF),
                )
                InfoLine(
                    appString(R.string.label_bat_voltage),
                    String.format(Locale.US, "%d mV (%.2f V)", b.voltageMv, b.voltageMv / 1000f),
                )
                InfoLine(
                    appString(R.string.label_bat_current_now),
                    b.currentNowMa?.let { "$it mA" } ?: unavailableLabel,
                )
                InfoLine(
                    appString(R.string.label_bat_current_avg),
                    b.currentAvgMa?.let { "$it mA" } ?: unavailableLabel,
                )
                b.currentNowMa?.let { currentMa ->
                    val watts = SysInfoFormatter.computeWattage(b.voltageMv, currentMa)
                    InfoLine(
                        appString(R.string.label_bat_wattage),
                        String.format(Locale.US, "%.2f W", watts),
                    )
                }
                InfoLine(
                    appString(R.string.label_bat_charge_counter),
                    b.chargeCounterMah?.let { "$it mAh" } ?: unavailableLabel,
                )
                InfoLine(
                    appString(R.string.label_bat_design_cap),
                    b.designCapacityMah?.let { "$it mAh" } ?: unavailableLabel,
                )
                InfoLine(
                    appString(R.string.label_bat_est_full),
                    b.estimatedFullMah?.let { "$it mAh" } ?: unavailableLabel,
                )
                b.chargeTimeRemainingMs?.let { etaMs ->
                    InfoLine(appString(R.string.label_bat_eta), SysInfoFormatter.formatUptime(etaMs))
                }
            }
        }

        item {
            val tempValues = telemetryHistory.map { it.batteryTempCelsius }
            val currentTemp = tempValues.lastOrNull() ?: b.temperatureCelsius
            TelemetrySparklineCard(
                title = appString(R.string.chart_battery_temp_title),
                currentLabel = String.format(Locale.US, "%.1f °C", currentTemp),
                samples = tempValues,
                unitFormatter = { String.format(Locale.US, "%.1f°C", it) },
                lineColor = MaterialTheme.colorScheme.tertiary,
            )
        }

        item {
            InfoCard(title = appString(R.string.section_thermal)) {
                InfoLine(
                    appString(R.string.label_power_save),
                    if (b.powerSaveMode) activeLabel else inactiveLabel,
                )
                InfoLine(appString(R.string.label_thermal_status), b.thermalStatusLabel)
                if (b.thermalZones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = appString(R.string.label_thermal_zones),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    b.thermalZones.forEach { zone ->
                        InfoLine(
                            label = zone.type,
                            value = String.format(Locale.US, "%.1f °C", zone.temperatureCelsius),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareTab(
    report: SystemReport,
    telemetryHistory: List<TelemetrySample>,
    onOpenDisplayTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val yesLabel = appString(R.string.value_yes)
    val noLabel = appString(R.string.value_no)
    val c = report.cpu
    val d = report.display
    val freqText = if (c.minFreqKhz != null && c.maxFreqKhz != null) {
        "${SysInfoFormatter.formatFreqKhz(c.minFreqKhz)} - ${SysInfoFormatter.formatFreqKhz(c.maxFreqKhz)}"
    } else {
        "-"
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            InfoCard(title = appString(R.string.section_cpu)) {
                InfoLine(appString(R.string.label_cores), c.coreCount.toString())
                InfoLine(appString(R.string.label_hardware), c.hardware)
                if (c.bogoMips.isNotBlank()) {
                    InfoLine(appString(R.string.label_bogomips), c.bogoMips)
                }
                InfoLine(appString(R.string.label_abis), c.supportedAbis.joinToString(", "))
                InfoLine(appString(R.string.label_freq_range), freqText)
            }
        }

        item {
            val cpuValues = telemetryHistory.map { it.avgCpuMhz }
            val currentMhz = cpuValues.lastOrNull() ?: 0f
            TelemetrySparklineCard(
                title = appString(R.string.chart_cpu_freq_title),
                currentLabel = "${currentMhz.toInt()} MHz",
                samples = cpuValues,
                unitFormatter = { "${it.toInt()} MHz" },
                lineColor = MaterialTheme.colorScheme.secondary,
            )
        }

        if (c.cores.isNotEmpty()) {
            item {
                InfoCard(title = appString(R.string.section_cpu_cores)) {
                    c.cores.forEach { core ->
                        val cur = SysInfoFormatter.formatFreqKhz(core.currentKhz)
                        val max = SysInfoFormatter.formatFreqKhz(core.maxKhz)
                        val gov = core.governor.ifBlank { "-" }
                        InfoLine(
                            label = "CPU ${core.index}",
                            value = "$cur (max $max) • $gov",
                        )
                    }
                }
            }
        }

        item {
            InfoCard(title = appString(R.string.section_gpu)) {
                InfoLine(appString(R.string.label_gpu_renderer), c.gpuRenderer.ifBlank { "-" })
                InfoLine(appString(R.string.label_gpu_vendor), c.gpuVendor.ifBlank { "-" })
                InfoLine(appString(R.string.label_opengles), c.openGlEsVersion.ifBlank { "-" })
                InfoLine(appString(R.string.label_vulkan), if (c.vulkanSupported) yesLabel else noLabel)
            }
        }

        item {
            InfoCard(title = appString(R.string.section_display)) {
                InfoLine(
                    appString(R.string.label_resolution),
                    "${d.widthPx} × ${d.heightPx} px",
                )
                if (d.physicalInches > 0f) {
                    InfoLine(
                        appString(R.string.label_physical_size),
                        String.format(Locale.US, "%.2f in", d.physicalInches),
                    )
                }
                InfoLine(
                    appString(R.string.label_density),
                    "${d.densityDpi} dpi (${d.densityBucket})",
                )
                if (d.smallestWidthDp > 0) {
                    InfoLine(appString(R.string.label_smallest_width), "sw${d.smallestWidthDp}dp")
                }
                InfoLine(appString(R.string.label_refresh_rate), "${d.refreshRateHz.toInt()} Hz")
                if (d.supportedRefreshRatesHz.isNotEmpty()) {
                    InfoLine(
                        appString(R.string.label_refresh_modes),
                        d.supportedRefreshRatesHz.joinToString(", ") { "${it.toInt()} Hz" },
                    )
                }
                InfoLine(appString(R.string.label_hdr), if (d.hdrSupported) yesLabel else noLabel)
                if (d.hdrTypes.isNotEmpty()) {
                    InfoLine(appString(R.string.label_hdr_types), d.hdrTypes.joinToString(", "))
                }
                InfoLine(appString(R.string.label_wide_color), if (d.wideColorGamut) yesLabel else noLabel)
                d.brightnessPercent?.let { pct ->
                    val modeText = when (d.autoBrightness) {
                        true -> " (${appString(R.string.brightness_auto)})"
                        false -> " (${appString(R.string.brightness_manual)})"
                        null -> ""
                    }
                    InfoLine(appString(R.string.label_brightness), "$pct%$modeText")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenDisplayTest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.DisplaySettings, contentDescription = null)
                    Text(
                        text = appString(R.string.btn_display_test),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        if (report.cameras.isNotEmpty()) {
            item {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var benchRunning by remember { mutableStateOf(false) }
                var benchResult by remember { mutableStateOf<LocalBenchmarkResult?>(null) }
                InfoCard(title = appString(R.string.section_benchmark)) {
                    benchResult?.let { res ->
                        Text(
                            text = appResources.getString(
                                R.string.benchmark_result_fmt,
                                res.cpuScore,
                                res.cpuPrimesMs,
                                String.format(Locale.US, "%.1f", res.storageWriteMbPerSec),
                                String.format(Locale.US, "%.1f", res.storageReadMbPerSec),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            benchRunning = true
                            scope.launch {
                                benchResult = LocalBenchmarkEngine.runQuickBenchmark(context.cacheDir)
                                benchRunning = false
                            }
                        },
                        enabled = !benchRunning,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(if (benchRunning) R.string.benchmark_running else R.string.btn_run_benchmark))
                    }
                }
            }
            item {
                InfoCard(
                    title = appResources.getString(R.string.section_cameras, report.cameras.size),
                ) {
                    report.cameras.forEach { cam ->
                        val apertureText = cam.apertures.firstOrNull()?.let { "f/$it" } ?: "-"
                        val focalText = cam.focalLengthsMm.firstOrNull()?.let { "${it}mm" } ?: "-"
                        val flags = buildList {
                            add(cam.hardwareLevel)
                            if (cam.hasOis) add("OIS")
                            if (cam.hasFlash) add("Flash")
                            if (cam.supportsRaw) add("RAW")
                        }.joinToString(" • ")
                        InfoLine(
                            label = "#${cam.id} ${cam.facing}",
                            value = String.format(
                                Locale.US,
                                "%.1f MP (%s) • %s • %s • %s",
                                cam.megapixels,
                                cam.resolutionPx,
                                apertureText,
                                focalText,
                                flags,
                            ),
                        )
                    }
                }
            }
        }

        if (report.codecs.isNotEmpty()) {
            item {
                InfoCard(title = appString(R.string.section_codecs)) {
                    report.codecs.forEach { codec ->
                        val dec = if (codec.hardwareDecoders.isEmpty()) "-" else "HW×${codec.hardwareDecoders.size}"
                        val enc = if (codec.hardwareEncoders.isEmpty()) "-" else "HW×${codec.hardwareEncoders.size}"
                        InfoLine(
                            label = codec.label,
                            value = "Dec $dec • Enc $enc • SW ${codec.softwareCount}",
                        )
                    }
                }
            }
        }

        if (report.features.isNotEmpty()) {
            item {
                InfoCard(title = appString(R.string.section_features)) {
                    report.features.forEach { feat ->
                        InfoLine(
                            label = feat.key,
                            value = if (feat.supported) yesLabel else noLabel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorsTab(
    sensors: List<SensorEntry>,
    filters: List<KrillionFilterItem>,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenLiveSensor: (SensorEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(filters, selectedFilterId) {
        filters.firstOrNull { it.id == selectedFilterId }
    }
    val filtered = remember(sensors, activeFilter, query) {
        val q = query.trim().lowercase()
        sensors.filter { sensor ->
            val filterMatches = activeFilter == null || SysInfoSensorFilterEngine.matches(sensor, activeFilter)
            val queryMatches = q.isEmpty() ||
                sensor.name.lowercase().contains(q) ||
                sensor.vendor.lowercase().contains(q) ||
                sensor.typeName.lowercase().contains(q)
            filterMatches && queryMatches
        }
    }

    var showSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KrillionActiveSearchChip(
                query = query,
                onOpenSearch = { showSearchDialog = true },
                onClear = { onQueryChange("") },
            )

            KrillionEditableFilterBar(
            filters = filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetFilters,
            showRuleField = true,
            ruleHint = appString(R.string.sensor_filter_rule_hint),
        )

        if (filtered.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Sensors,
                title = appString(R.string.empty_sensors_title),
                subtitle = appString(R.string.empty_sensors_sub),
            )
        } else {
            LazyColumn(
                contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(KrillionTokens.ListPaddingWithFab),
                verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
            ) {
                items(items = filtered, key = { "${it.type}_${it.name}" }) { sensor ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLiveSensor(sensor) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = sensor.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appResources.getString(
                                    R.string.sensor_meta,
                                    sensor.vendor.ifBlank { sensor.typeName },
                                    sensor.powerMa,
                                    sensor.maxRange,
                                    appResources.getString(
                                        if (sensor.isWakeUp) R.string.sensor_wakeup else R.string.sensor_non_wakeup,
                                    ),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        }
        KrillionExpandableSearchFab(
            expanded = showSearchDialog,
            query = query,
            placeholder = appResources.getString(R.string.hint_search_sensors, sensors.size),
            onExpandedChange = { showSearchDialog = it },
            onQueryChange = onQueryChange,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (showSearchDialog) 0.dp else 16.dp,
                bottom = if (showSearchDialog) 0.dp else 16.dp,
            ),
        )
    }
}

@Composable
private fun LiveSensorDialog(
    sensor: SensorEntry,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var latestValues by remember(sensor) { mutableStateOf<List<Float>>(emptyList()) }

    DisposableEffect(sensor) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val hwSensor = sm?.getDefaultSensor(sensor.type)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event != null) {
                    latestValues = event.values.toList()
                }
            }

            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        if (sm != null && hwSensor != null) {
            sm.registerListener(listener, hwSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.sensor_live_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(sensor.name, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${sensor.vendor} • ${sensor.typeName} • ${sensor.powerMa} mA • res ${sensor.resolution}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (latestValues.isEmpty()) {
                    Text(
                        text = appString(R.string.sensor_waiting_data),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    latestValues.forEachIndexed { idx, value ->
                        Text(
                            text = "v[$idx] = ${"%.4f".format(value)}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium,
                        )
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

@Composable
private fun InfoCard(
    title: String,
    content: @Composable () -> Unit,
) {
    KrillionBundledCard(
        contentPadding = PaddingValues(14.dp),
    ) {
        KrillionSectionHeader(
            title = title,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        content()
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val onCopy = LocalCopyMetric.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (value.isNotEmpty()) {
                    Modifier.clickable { onCopy(label, value) }
                } else {
                    Modifier
                },
            )
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetrySparklineCard(
    title: String,
    currentLabel: String,
    samples: List<Float>,
    unitFormatter: (Float) -> String,
    lineColor: Color,
) {
    val appResources = LocalAppResources.current
    InfoCard(title = title) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = lineColor,
            )
            if (samples.isNotEmpty()) {
                val minVal = samples.minOrNull() ?: 0f
                val maxVal = samples.maxOrNull() ?: 0f
                Text(
                    text = appResources.getString(
                        R.string.chart_samples_range,
                        samples.size,
                        unitFormatter(minVal),
                        unitFormatter(maxVal),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.sysinfo.R.string.cd_live_metric_sparkline)),
        ) {
            val w = size.width
            val h = size.height
            if (samples.isEmpty() || w <= 0f || h <= 0f) return@Canvas
            val minVal = samples.minOrNull() ?: 0f
            val maxVal = samples.maxOrNull() ?: minVal
            val range = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f
            val padY = 6.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(1f)
            val points = if (samples.size == 1) {
                val y = padY + usableH * 0.5f
                listOf(Offset(0f, y), Offset(w, y))
            } else {
                samples.mapIndexed { idx, value ->
                    val x = w * idx.toFloat() / (samples.size - 1).toFloat()
                    val norm = ((value - minVal) / range).coerceIn(0f, 1f)
                    val y = h - padY - (norm * usableH)
                    Offset(x, y)
                }
            }

            val fillPath = Path().apply {
                moveTo(points.first().x, h)
                points.forEach { pt -> lineTo(pt.x, pt.y) }
                lineTo(points.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                ),
            )

            val strokePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = points.last(),
            )
        }
    }
}

private data class DiagnosticTouchPoint(
    val id: Long,
    val position: Offset,
    val pressure: Float,
)

@Composable
private fun DisplayDiagnosticsDialog(
    onDismiss: () -> Unit,
) {
    val appResources = LocalAppResources.current
    var modeIndex by remember { mutableIntStateOf(0) }
    var colorIndex by remember { mutableIntStateOf(0) }
    var activePointers by remember { mutableStateOf<List<DiagnosticTouchPoint>>(emptyList()) }

    val colorSwatches = remember {
        listOf(
            "Red" to Color(0xFFFF0000),
            "Green" to Color(0xFF00FF00),
            "Blue" to Color(0xFF0000FF),
            "White" to Color(0xFFFFFFFF),
            "Black" to Color(0xFF000000),
            "Gray 50%" to Color(0xFF808080),
            "Cyan" to Color(0xFF00FFFF),
            "Magenta" to Color(0xFFFF00FF),
            "Yellow" to Color(0xFFFFFF00),
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val currentSwatch = colorSwatches[colorIndex % colorSwatches.size]
        val useLightText = modeIndex == 1 || (currentSwatch.second.red + currentSwatch.second.green + currentSwatch.second.blue) < 1.5f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (modeIndex == 0) currentSwatch.second else Color(0xFF0E1117)),
        ) {
            if (modeIndex == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { colorIndex = (colorIndex + 1) % colorSwatches.size },
                )
            } else {
                val accentColors = remember {
                    listOf(
                        Color(0xFF4FC3F7),
                        Color(0xFF81C784),
                        Color(0xFFFFB74D),
                        Color(0xFFE57373),
                        Color(0xFFBA68C8),
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.sysinfo.R.string.cd_multi_touch_test_surface))
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    activePointers = event.changes
                                        .filter { it.pressed }
                                        .map { change ->
                                            DiagnosticTouchPoint(
                                                id = change.id.value,
                                                position = change.position,
                                                pressure = change.pressure,
                                            )
                                        }
                                }
                            }
                        },
                ) {
                    val gridStep = 48.dp.toPx()
                    var gx = gridStep
                    while (gx < size.width) {
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height))
                        gx += gridStep
                    }
                    var gy = gridStep
                    while (gy < size.height) {
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy))
                        gy += gridStep
                    }

                    activePointers.forEachIndexed { idx, pt ->
                        val tint = accentColors[idx % accentColors.size]
                        drawLine(tint.copy(alpha = 0.65f), Offset(0f, pt.position.y), Offset(size.width, pt.position.y), strokeWidth = 1.5.dp.toPx())
                        drawLine(tint.copy(alpha = 0.65f), Offset(pt.position.x, 0f), Offset(pt.position.x, size.height), strokeWidth = 1.5.dp.toPx())
                        drawCircle(
                            color = tint,
                            radius = (26.dp.toPx() * (0.7f + pt.pressure.coerceIn(0f, 1.5f) * 0.4f)),
                            center = pt.position,
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(color = tint, radius = 5.dp.toPx(), center = pt.position)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = modeIndex == 0,
                            onClick = { modeIndex = 0 },
                            label = { Text(appString(R.string.display_test_mode_colors)) },
                        )
                        FilterChip(
                            selected = modeIndex == 1,
                            onClick = {
                                activePointers = emptyList()
                                modeIndex = 1
                            },
                            label = { Text(appString(R.string.display_test_mode_touch)) },
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(appString(DesignR.string.krillion_btn_close))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (modeIndex == 0) {
                        appResources.getString(R.string.display_test_tap_hint, currentSwatch.first)
                    } else {
                        appResources.getString(R.string.display_test_touch_hint, activePointers.size)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (useLightText) Color.White else Color.Black,
                )
                if (modeIndex == 1 && activePointers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = activePointers.joinToString(" | ") { pt ->
                            "#${pt.id} (${pt.position.x.toInt()},${pt.position.y.toInt()})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}
