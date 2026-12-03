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
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Share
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SysInfoTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW(R.string.tab_overview, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    HARDWARE(R.string.tab_hardware, Icons.Rounded.Memory, Icons.Outlined.Memory),
    SENSORS(R.string.tab_sensors, Icons.Rounded.Sensors, Icons.Outlined.Sensors),
}

/**
 * Interface principal do Krillion System Info com resumo, hardware detalhado e leitura de sensores ao vivo.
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
    val o = report.overview
    val m = report.memory
    val s = report.storage
    val b = report.battery

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            InfoCard(title = appString(R.string.section_device)) {
                InfoLine(appString(R.string.label_model), "${o.manufacturer} ${o.model} (${o.device})")
                InfoLine(appString(R.string.label_android), "${o.androidVersion} (API ${o.sdkInt})")
                InfoLine(appString(R.string.label_security_patch), o.securityPatch.ifBlank { "-" })
                InfoLine(appString(R.string.label_kernel), o.kernelVersion)
                InfoLine(appString(R.string.label_uptime), SysInfoFormatter.formatUptime(o.uptimeMillis))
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
            }
        }

        item {
            InfoCard(title = appString(R.string.section_storage)) {
                val frac = SysInfoFormatter.computeUsageFraction(s.usedBytes, s.totalBytes)
                Text(
                    text = appResources.getString(
                        R.string.used_of_total,
                        SysInfoFormatter.formatBytes(s.usedBytes),
                        SysInfoFormatter.formatBytes(s.totalBytes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            InfoCard(title = appString(R.string.section_battery)) {
                Text(
                    text = appResources.getString(
                        R.string.battery_summary,
                        b.levelPercent,
                        b.statusLabel,
                        b.temperatureCelsius,
                        b.voltageMv,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = b.technology,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
private fun HardwareTab(
    report: SystemReport,
    modifier: Modifier = Modifier,
) {
    val c = report.cpu
    val d = report.display
    val freqText = if (c.minFreqKhz != null && c.maxFreqKhz != null) {
        "${c.minFreqKhz / 1000} – ${c.maxFreqKhz / 1000} MHz"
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
                InfoLine(appString(R.string.label_abis), c.supportedAbis.joinToString(", "))
                InfoLine(appString(R.string.label_freq_range), freqText)
            }
        }
        item {
            InfoCard(title = appString(R.string.section_display)) {
                InfoLine(
                    appString(R.string.label_resolution),
                    "${d.widthPx} × ${d.heightPx} px (${d.densityDpi} dpi)",
                )
                InfoLine(appString(R.string.label_refresh_rate), "${d.refreshRateHz.toInt()} Hz")
                InfoLine(
                    appString(R.string.label_hdr),
                    appString(if (d.hdrSupported) R.string.value_yes else R.string.value_no),
                )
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
            placeholder = { Text(appString(R.string.hint_search_sensors)) },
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
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
