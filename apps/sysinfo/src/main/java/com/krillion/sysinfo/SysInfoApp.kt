package com.krillion.sysinfo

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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.sysinfo.data.SensorEntry
import com.krillion.sysinfo.data.SysInfoFormatter
import com.krillion.sysinfo.data.SystemReport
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

/**
 * Interface principal do Krillion System Info com resumo completo, bateria/saúde, hardware e sensores ao vivo.
 */
@Composable
fun SysInfoApp(
    appState: KrillionAppState,
    report: SystemReport?,
    selectedTab: SysInfoTab,
    onSelectTab: (SysInfoTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    sensorQuery: String,
    onSensorQueryChange: (String) -> Unit,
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
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = appString(DesignR.string.krillion_cd_share),
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = appString(R.string.cd_refresh),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    SysInfoTab.entries.forEach { tab ->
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
                .padding(innerPadding)

            when (selectedTab) {
                SysInfoTab.OVERVIEW -> OverviewTab(
                    report = report,
                    onExportMarkdown = {
                        exportMdLauncher.launch("krillion-sysinfo-${report.overview.device}.md")
                    },
                    modifier = contentModifier,
                )

                SysInfoTab.BATTERY -> BatteryTab(
                    report = report,
                    modifier = contentModifier,
                )

                SysInfoTab.HARDWARE -> HardwareTab(
                    report = report,
                    modifier = contentModifier,
                )

                SysInfoTab.SENSORS -> SensorsTab(
                    sensors = report.sensors,
                    query = sensorQuery,
                    onQueryChange = onSensorQueryChange,
                    onOpenLiveSensor = { liveSensor = it },
                    modifier = contentModifier,
                )
            }
        }
    }

    liveSensor?.let { sensor ->
        LiveSensorDialog(
            sensor = sensor,
            onDismiss = { liveSensor = null },
        )
    }
}

@Composable
private fun OverviewTab(
    report: SystemReport,
    onExportMarkdown: () -> Unit,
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

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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

        item {
            OutlinedButton(
                onClick = onExportMarkdown,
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
}

@Composable
private fun BatteryTab(
    report: SystemReport,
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
        contentPadding = PaddingValues(16.dp),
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
        contentPadding = PaddingValues(16.dp),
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
            }
        }

        if (report.cameras.isNotEmpty()) {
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
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenLiveSensor: (SensorEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val filtered = remember(sensors, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) sensors else sensors.filter {
            it.name.lowercase().contains(q) ||
                it.vendor.lowercase().contains(q) ||
                it.typeName.lowercase().contains(q)
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(appResources.getString(R.string.hint_search_sensors, sensors.size))
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        if (filtered.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.Sensors,
                title = appString(R.string.empty_sensors_title),
                subtitle = appString(R.string.empty_sensors_sub),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            KrillionSectionHeader(
                title = title,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
