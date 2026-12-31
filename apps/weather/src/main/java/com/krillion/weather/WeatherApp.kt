package com.krillion.weather

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.weather.data.OfficialWeatherAlert
import com.krillion.weather.data.WeatherRiskClient
import com.krillion.weather.ui.AnimatedWeatherIcon
import com.krillion.weather.ui.DetailedMoonCanvas
import com.krillion.weather.ui.ShrimpOceanBanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.weather.data.OpenMeteoClient
import com.krillion.weather.model.AirQualitySnapshot
import com.krillion.weather.model.WeatherAlertEngine
import com.krillion.weather.model.WeatherAlertSeverity
import com.krillion.weather.model.DailyForecastPoint
import com.krillion.weather.model.GeocodingCandidate
import com.krillion.weather.model.HourlyForecastPoint
import com.krillion.weather.model.PressureUnit
import com.krillion.weather.model.WeatherAstronomyEngine
import com.krillion.weather.model.WeatherBlockConfig
import com.krillion.weather.model.WeatherBlockId
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherFilterEngine
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherLocation
import com.krillion.weather.model.WeatherUnits
import com.krillion.weather.model.WindUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.cos

enum class WeatherTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    FORECAST(R.string.tab_forecast, Icons.Rounded.CloudQueue, Icons.Outlined.CloudQueue),
    RISK_MAP(R.string.tab_risk_map, Icons.Rounded.Map, Icons.Outlined.Map),
    LOCATIONS(R.string.tab_locations, Icons.Rounded.LocationOn, Icons.Outlined.LocationOn),
    LAYOUT(R.string.tab_layout, Icons.Rounded.DashboardCustomize, Icons.Outlined.DashboardCustomize),
}

/**
 * Interface principal do Krillion Weather com blocos modulares, qualidade do ar, efemérides e filtros editáveis.
 */
@Composable
fun WeatherApp(
    appState: KrillionAppState,
    database: WeatherDatabase,
    activeLocation: WeatherLocation,
    selectedTab: WeatherTab,
    onSelectTab: (WeatherTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    showSearchDialog: Boolean,
    onShowSearchDialog: (Boolean) -> Unit,
    showCoordsDialog: Boolean,
    onShowCoordsDialog: (Boolean) -> Unit,
    isRefreshing: Boolean,
    onRefreshForecast: ((Boolean, String?) -> Unit) -> Unit,
    onSelectLocation: (String) -> Unit,
    onAddLocation: (String, String, Double, Double, List<String>) -> Unit,
    onUpdateLocationTags: (String, List<String>) -> Unit,
    onDeleteLocation: (String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onToggleBlock: (WeatherBlockId) -> Unit,
    onMoveBlock: (WeatherBlockId, Int) -> Unit,
    onResetBlocks: () -> Unit,
    onSetFahrenheit: (Boolean) -> Unit,
    onSetWindUnit: (WindUnit) -> Unit,
    onSetPressureUnit: (PressureUnit) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingTagsFor by remember { mutableStateOf<WeatherLocation?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = onExportJson,
        onImportJson = onImportJson,
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        },
    )

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val navItems = WeatherTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { idx -> onSelectTab(WeatherTab.entries[idx]) },
        showNavigation = !showSettingsScreen,
    ) { isExpandedWidth ->
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = if (selectedTab == WeatherTab.FORECAST) activeLocation.name else appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    if (selectedTab == WeatherTab.FORECAST) {
                        activeLocation.cachedForecast?.let { snap ->
                            IconButton(
                                onClick = {
                                    val report = buildMarkdownSummary(activeLocation, snap, database.units, appResources)
                                    KrillionShareHelper.sharePlainText(
                                        context = context,
                                        title = "${activeLocation.name} Weather",
                                        body = report,
                                        chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                    )
                                },
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = appString(DesignR.string.krillion_cd_share))
                            }
                        }
                        IconButton(
                            onClick = {
                                onRefreshForecast { ok, err ->
                                    showMessage(
                                        if (ok) {
                                            appResources.getString(R.string.msg_forecast_updated, activeLocation.name)
                                        } else {
                                            appResources.getString(R.string.msg_forecast_failed, err.orEmpty())
                                        },
                                    )
                                }
                            },
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isExpandedWidth && !showSettingsScreen) {
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(WeatherTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                    KrillionBackupSection(
                        onExportClick = { backupLaunchers.launchExport("krillion-weather-backup.json") },
                        onImportClick = { backupLaunchers.launchImport() },
                    )
                },
            )
        } else {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
            ) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutBottom())

            when (activeTab) {
                WeatherTab.FORECAST -> ForecastScreen(
                    location = activeLocation,
                    blocks = database.blocks,
                    units = database.units,
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        onRefreshForecast { ok, err ->
                            showMessage(
                                if (ok) {
                                    appResources.getString(R.string.msg_forecast_updated, activeLocation.name)
                                } else {
                                    appResources.getString(R.string.msg_forecast_failed, err.orEmpty())
                                },
                            )
                        }
                    },
                    modifier = contentModifier,
                )

                WeatherTab.RISK_MAP -> WeatherRiskMapScreen(
                    location = activeLocation,
                    modifier = contentModifier,
                )

                WeatherTab.LOCATIONS -> LocationsScreen(
                    database = database,
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetFilters = onResetFilters,
                    onSelectLocation = onSelectLocation,
                    onEditTags = { editingTagsFor = it },
                    onToggleFav = { loc ->
                        val next = if (loc.tags.any { it.equals("fav", ignoreCase = true) }) {
                            loc.tags.filterNot { it.equals("fav", ignoreCase = true) }
                        } else {
                            loc.tags + "fav"
                        }
                        onUpdateLocationTags(loc.id, next)
                    },
                    onDeleteLocation = onDeleteLocation,
                    onOpenSearch = { onShowSearchDialog(true) },
                    onOpenCoords = { onShowCoordsDialog(true) },
                    onUseGpsLocation = { name, lat, lon ->
                        onAddLocation(name, "", lat, lon, listOf("gps"))
                        onSelectTab(WeatherTab.FORECAST)
                        showMessage(appResources.getString(R.string.msg_gps_location_added))
                    },
                    onGpsUnavailable = {
                        showMessage(appResources.getString(R.string.msg_gps_unavailable))
                    },
                    modifier = contentModifier,
                )

                WeatherTab.LAYOUT -> LayoutAndUnitsScreen(
                    blocks = database.blocks,
                    units = database.units,
                    onToggleBlock = onToggleBlock,
                    onMoveBlock = onMoveBlock,
                    onResetBlocks = onResetBlocks,
                    onSetFahrenheit = onSetFahrenheit,
                    onSetWindUnit = onSetWindUnit,
                    onSetPressureUnit = onSetPressureUnit,
                    modifier = contentModifier,
                )
            }
            }
        }
        }
    }
    }

    if (showSearchDialog) {
        CitySearchDialog(
            onDismiss = { onShowSearchDialog(false) },
            onAddCandidate = { cand ->
                onAddLocation(cand.name, cand.country, cand.latitude, cand.longitude, emptyList())
                onShowSearchDialog(false)
                onSelectTab(WeatherTab.FORECAST)
            },
        )
    }

    if (showCoordsDialog) {
        ManualCoordsDialog(
            onDismiss = { onShowCoordsDialog(false) },
            onConfirm = { name, lat, lon, tags ->
                onAddLocation(name, "", lat, lon, tags)
                onShowCoordsDialog(false)
                onSelectTab(WeatherTab.FORECAST)
            },
        )
    }

    editingTagsFor?.let { loc ->
        EditTagsDialog(
            location = loc,
            onDismiss = { editingTagsFor = null },
            onSave = { tags ->
                onUpdateLocationTags(loc.id, tags)
                editingTagsFor = null
            },
        )
    }
}

@Composable
private fun ForecastScreen(
    location: WeatherLocation,
    blocks: List<WeatherBlockConfig>,
    units: WeatherUnits,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snap = location.cachedForecast
    if (snap == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                KrillionEmptyState(
                    icon = Icons.Outlined.CloudQueue,
                    title = appString(R.string.no_forecast_title),
                    subtitle = appString(R.string.no_forecast_sub, location.name),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRefresh, enabled = !isRefreshing) {
                    Text(appString(R.string.btn_fetch_now))
                }
            }
        }
        return
    }

    val today = snap.daily.firstOrNull()
    val appResources = LocalAppResources.current
    val alerts = remember(snap) { WeatherAlertEngine.evaluateAlerts(snap) }

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (alerts.isNotEmpty()) {
            item(key = "alerts") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        alerts.forEach { alert ->
                            val msgRes = when (alert.code) {
                                "uv_extreme" -> R.string.alert_uv_extreme
                                "wind_high" -> R.string.alert_wind_high
                                "rain_heavy" -> R.string.alert_rain_heavy
                                "freeze" -> R.string.alert_freeze
                                "heat" -> R.string.alert_heat
                                else -> R.string.alert_aqi_poor
                            }
                            Text(
                                text = appResources.getString(msgRes, alert.valueText),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (alert.severity == WeatherAlertSeverity.SEVERE) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
        item(key = "hero") {
            if (snap.fetchedAtMillis > 0L) {
                Text(
                    text = appString(R.string.weather_source_time,
                        com.krillion.core.common.KrillionFormatters.formatShortDateTime(snap.fetchedAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            HeroForecastCard(
                location = location,
                snap = snap,
                today = today,
                units = units,
                appResources = appResources,
            )
        }

        items(items = blocks.filter { it.enabled }, key = { it.id.name }) { block ->
            when (block.id) {
                WeatherBlockId.HOURLY_CHART -> HourlyChartCard(snap.hourly, units)
                WeatherBlockId.DAILY_OUTLOOK -> DailyOutlookCard(snap.daily, units, appResources)
                WeatherBlockId.AIR_QUALITY -> AirQualityCard(snap.airQuality, appResources)
                WeatherBlockId.UV_SOLAR -> UvSolarCard(snap, today)
                WeatherBlockId.WIND_PRESSURE -> WindPressureCard(snap, units)
                WeatherBlockId.COMFORT_DEW -> ComfortDewCard(snap, units, appResources)
                WeatherBlockId.MOON_PHASE -> MoonPhaseCard(snap.fetchedAtMillis, appResources)
            }
        }
    }
}

@Composable
private fun HeroForecastCard(
    location: WeatherLocation,
    snap: WeatherForecastSnapshot,
    today: DailyForecastPoint?,
    units: WeatherUnits,
    appResources: Resources,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            ShrimpOceanBanner(
                weatherCode = snap.weatherCode,
                isDay = snap.isDay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp),
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (location.country.isNotBlank()) "${location.name}, ${location.country}" else location.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = wmoLabel(appResources, snap.weatherCode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnimatedWeatherIcon(
                        weatherCode = snap.weatherCode,
                        isDay = snap.isDay,
                        size = 54.dp,
                    )
                    Text(
                        text = WeatherAstronomyEngine.formatTemp(snap.currentTempC, units),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = appResources.getString(
                                R.string.label_feels_like,
                                WeatherAstronomyEngine.formatTemp(snap.apparentTempC, units),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        today?.let {
                            Text(
                                text = appResources.getString(
                                    R.string.label_high_low,
                                    WeatherAstronomyEngine.formatTemp(it.tempMaxC, units),
                                    WeatherAstronomyEngine.formatTemp(it.tempMinC, units),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${appString(R.string.label_humidity)}: ${snap.humidityPct}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${appString(R.string.label_clouds)}: ${snap.cloudCoverPct}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyChartCard(
    hourly: List<HourlyForecastPoint>,
    units: WeatherUnits,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val rainColor = MaterialTheme.colorScheme.tertiary
    WeatherCard(title = appString(R.string.block_hourly)) {
        if (hourly.isEmpty()) return@WeatherCard
        val temps = hourly.map { it.tempC }
        val minT = temps.minOrNull() ?: 0f
        val maxT = temps.maxOrNull() ?: 1f
        val rangeT = (maxT - minT).takeIf { it > 0.5f } ?: 1f
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .krillionCanvasSemantics(com.krillion.core.designsystem.locale.appString(com.krillion.weather.R.string.cd_hourly_temperature_chart), "${minT.toInt()}..${maxT.toInt()}"),
        ) {
            val w = size.width
            val h = size.height
            val padY = 8.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(1f)
            val barWidth = (w / hourly.size.toFloat()) * 0.45f
            hourly.forEachIndexed { idx, pt ->
                val x = if (hourly.size == 1) w * 0.5f else w * idx.toFloat() / (hourly.size - 1).toFloat()
                val rainH = usableH * (pt.precipProbPct.coerceIn(0, 100) / 100f)
                if (rainH > 1f) {
                    drawLine(
                        color = rainColor.copy(alpha = 0.35f),
                        start = Offset(x, h),
                        end = Offset(x, h - rainH),
                        strokeWidth = barWidth,
                    )
                }
            }
            val points = hourly.mapIndexed { idx, pt ->
                val x = if (hourly.size == 1) w * 0.5f else w * idx.toFloat() / (hourly.size - 1).toFloat()
                val norm = ((pt.tempC - minT) / rangeT).coerceIn(0f, 1f)
                Offset(x, h - padY - norm * usableH)
            }
            val fill = Path().apply {
                moveTo(points.first().x, h)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, h)
                close()
            }
            drawPath(
                fill,
                Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)),
            )
            val stroke = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            }
            drawPath(stroke, lineColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(0, hourly.size / 3, (hourly.size * 2) / 3, hourly.lastIndex).distinct().forEach { idx ->
                val pt = hourly[idx]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pt.timeIso.substringAfter('T').take(5), style = MaterialTheme.typography.labelSmall)
                    Text(WeatherAstronomyEngine.formatTemp(pt.tempC, units), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Text("${pt.precipProbPct}%", style = MaterialTheme.typography.labelSmall, color = rainColor)
                }
            }
        }
    }
}

@Composable
private fun DailyOutlookCard(
    daily: List<DailyForecastPoint>,
    units: WeatherUnits,
    appResources: Resources,
) {
    WeatherCard(title = appString(R.string.block_daily)) {
        daily.forEach { day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(day.dateIso.takeLast(5), modifier = Modifier.width(56.dp), fontWeight = FontWeight.Medium)
                Text(
                    text = wmoLabel(appResources, day.weatherCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text("${day.precipProbMaxPct}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.width(38.dp))
                Text(
                    text = "${WeatherAstronomyEngine.formatTemp(day.tempMinC, units)} / ${WeatherAstronomyEngine.formatTemp(day.tempMaxC, units)}",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun AirQualityCard(
    aq: AirQualitySnapshot?,
    appResources: Resources,
) {
    WeatherCard(title = appString(R.string.block_air_quality)) {
        if (aq == null) return@WeatherCard
        MetricRow(appString(R.string.label_eu_aqi), "${aq.europeanAqi} (${aqiLabel(appResources, aq.europeanAqi)})")
        MetricRow(appString(R.string.label_us_aqi), aq.usAqi.toString())
        MetricRow("PM2.5 / PM10", String.format(Locale.US, "%.1f / %.1f µg/m³", aq.pm25, aq.pm10))
        MetricRow("O₃ / NO₂", String.format(Locale.US, "%.1f / %.1f µg/m³", aq.ozone, aq.no2))
        MetricRow(
            appString(R.string.label_pollen),
            String.format(Locale.US, "%.0f / %.0f / %.0f", aq.grassPollen, aq.birchPollen, aq.ragweedPollen),
        )
    }
}

@Composable
private fun UvSolarCard(
    snap: WeatherForecastSnapshot,
    today: DailyForecastPoint?,
) {
    val solar = remember(today) {
        WeatherAstronomyEngine.computeSolarWindow(
            today?.sunriseIso.orEmpty(),
            today?.sunsetIso.orEmpty(),
        )
    }
    WeatherCard(title = appString(R.string.block_uv_solar)) {
        MetricRow(appString(R.string.label_uv_now), String.format(Locale.US, "%.1f (max %.1f)", snap.uvIndex, today?.uvMax ?: snap.uvIndex))
        MetricRow(appString(R.string.label_sunrise_sunset), "${solar.sunriseText} / ${solar.sunsetText}")
        MetricRow(appString(R.string.label_golden_hour), "${solar.goldenMorning} • ${solar.goldenEvening}")
        MetricRow(appString(R.string.label_blue_hour), "${solar.blueMorning} • ${solar.blueEvening}")
    }
}

@Composable
private fun WindPressureCard(
    snap: WeatherForecastSnapshot,
    units: WeatherUnits,
) {
    val compass = WeatherAstronomyEngine.windDirectionCompass(snap.windDirDeg)
    WeatherCard(title = appString(R.string.block_wind_pressure)) {
        MetricRow(
            appString(R.string.label_wind_speed),
            "${WeatherAstronomyEngine.formatWind(snap.windSpeedKmh, units)} $compass (${snap.windDirDeg}°)",
        )
        MetricRow(appString(R.string.label_wind_gusts), WeatherAstronomyEngine.formatWind(snap.windGustsKmh, units))
        MetricRow(appString(R.string.label_pressure), WeatherAstronomyEngine.formatPressure(snap.pressureHpa, units))
    }
}

@Composable
private fun ComfortDewCard(
    snap: WeatherForecastSnapshot,
    units: WeatherUnits,
    appResources: Resources,
) {
    WeatherCard(title = appString(R.string.block_comfort_dew)) {
        MetricRow(appString(R.string.label_dew_point), WeatherAstronomyEngine.formatTemp(snap.dewPointC, units))
        MetricRow(appString(R.string.label_comfort), comfortLabel(appResources, snap.dewPointC))
        MetricRow(appString(R.string.label_humidity), "${snap.humidityPct}%")
    }
}

@Composable
private fun MoonPhaseCard(
    epochMillis: Long,
    appResources: Resources,
) {
    val moon = remember(epochMillis) { WeatherAstronomyEngine.computeMoonPhase(epochMillis) }
    WeatherCard(title = appString(R.string.block_moon_phase)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DetailedMoonCanvas(
                moon = moon,
                modifier = Modifier.size(92.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(moonLabel(appResources, moon.phaseKey), fontWeight = FontWeight.SemiBold)
                MetricRow(appString(R.string.label_moon_illum), "${moon.illuminationPercent}%")
                MetricRow(appString(R.string.label_moon_age), String.format(Locale.US, appResources.getString(R.string.moon_age_days), moon.ageDays))
                MetricRow(appString(R.string.label_next_full_moon), String.format(Locale.US, appResources.getString(R.string.moon_age_days), moon.daysUntilFullMoon))
                MetricRow(appString(R.string.label_next_new_moon), String.format(Locale.US, appResources.getString(R.string.moon_age_days), moon.daysUntilNewMoon))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationsScreen(
    database: WeatherDatabase,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onSelectLocation: (String) -> Unit,
    onEditTags: (WeatherLocation) -> Unit,
    onToggleFav: (WeatherLocation) -> Unit,
    onDeleteLocation: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCoords: () -> Unit,
    onUseGpsLocation: (String, Double, Double) -> Unit = { _, _, _ -> },
    onGpsUnavailable: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val gpsLabel = appString(R.string.gps_location_name)
    fun readCoarseAndAdd() {
        val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
        val loc = listOf(
            android.location.LocationManager.NETWORK_PROVIDER,
            android.location.LocationManager.GPS_PROVIDER,
            android.location.LocationManager.PASSIVE_PROVIDER,
        ).firstNotNullOfOrNull { provider ->
            runCatching { lm?.getLastKnownLocation(provider) }.getOrNull()
        }
        if (loc != null) {
            onUseGpsLocation(gpsLabel, loc.latitude, loc.longitude)
        } else {
            onGpsUnavailable()
        }
    }
    val gpsPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) readCoarseAndAdd() else onGpsUnavailable()
    }
    val activeFilter = remember(database.filters, selectedFilterId) {
        database.filters.firstOrNull { it.id == selectedFilterId }
    }
    val filteredLocations = remember(database.locations, activeFilter) {
        if (activeFilter == null) database.locations
        else database.locations.filter { WeatherFilterEngine.matches(it, activeFilter) }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenSearch, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.btn_add_city))
                    }
                    OutlinedButton(onClick = onOpenCoords, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.btn_add_coords))
                    }
                }
                OutlinedButton(
                    onClick = {
                        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (granted) readCoarseAndAdd()
                        else gpsPermLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_use_gps))
                }
            }
        }

        item(key = "filters") {
            KrillionEditableFilterBar(
                filters = database.filters,
                selectedFilterId = selectedFilterId,
                onSelectFilter = onSelectFilter,
                onCreateFilter = onCreateFilter,
                onUpdateFilter = onUpdateFilter,
                onDeleteFilter = onDeleteFilter,
                onMoveFilter = onMoveFilter,
                onResetDefaults = onResetFilters,
                showRuleField = true,
                ruleHint = appString(R.string.weather_filter_rule_hint),
            )
        }

        items(items = filteredLocations, key = { it.id }) { loc ->
            val isSelected = loc.id == database.selectedLocationId
            val isFav = loc.tags.any { it.equals("fav", ignoreCase = true) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLocation(loc.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(loc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = String.format(Locale.US, "%.2f, %.2f %s", loc.latitude, loc.longitude, loc.country).trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (loc.tags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                loc.tags.forEach { tag ->
                                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                        Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                    loc.cachedForecast?.let { snap ->
                        Text(
                            text = WeatherAstronomyEngine.formatTemp(snap.currentTempC, database.units),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                    }
                    KrillionLiquidToggleIcon(
                        checked = isFav,
                        onCheckedChange = { onToggleFav(loc) },
                        checkedIcon = Icons.Outlined.Star,
                        uncheckedIcon = Icons.Outlined.StarBorder,
                        contentDescription = appString(R.string.btn_toggle_fav),
                        checkedTint = MaterialTheme.colorScheme.primary,
                        uncheckedTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(onClick = { onEditTags(loc) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = appString(DesignR.string.krillion_cd_edit))
                    }
                    if (database.locations.size > 1) {
                        IconButton(onClick = { onDeleteLocation(loc.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherRiskMapScreen(
    location: WeatherLocation,
    modifier: Modifier = Modifier,
) {
    var alerts by remember(location.id) { mutableStateOf<List<OfficialWeatherAlert>>(emptyList()) }
    var loading by remember(location.id) { mutableStateOf(true) }
    var radiusKm by remember { mutableStateOf(150) }
    var zoom by remember(location.id) {
        mutableFloatStateOf(com.krillion.weather.ui.WeatherMapMath.defaultZoomForRadius(radiusKm))
    }
    var centerLat by remember(location.id) { mutableStateOf(location.latitude) }
    var centerLon by remember(location.id) { mutableStateOf(location.longitude) }
    var selectedAlert by remember { mutableStateOf<OfficialWeatherAlert?>(null) }
    val isDarkTheme = com.krillion.core.designsystem.theme.LocalKrillionIsDark.current
    var mapStyle by remember(isDarkTheme) {
        mutableStateOf(
            if (isDarkTheme) com.krillion.weather.data.WeatherMapStyle.DARK
            else com.krillion.weather.data.WeatherMapStyle.STANDARD_OSM,
        )
    }
    var showRainRadar by remember { mutableStateOf(true) }
    val radiusOptions = remember { listOf(15, 50, 150, 300, 500) }

    LaunchedEffect(location.id, location.latitude, location.longitude) {
        loading = true
        alerts = WeatherRiskClient.fetchInmetAlerts(location.latitude, location.longitude)
        loading = false
    }

    val filteredAlerts = remember(alerts, location.latitude, location.longitude, radiusKm) {
        alerts.filter { alert ->
            WeatherRiskClient.minDistanceToAlertKm(location.latitude, location.longitude, alert) <= radiusKm.toDouble()
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "radius_selector") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = appString(R.string.risk_radius_title, radiusKm),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(items = radiusOptions, key = { it }) { km ->
                        val selected = km == radiusKm
                        Surface(
                            onClick = {
                                radiusKm = km
                                centerLat = location.latitude
                                centerLon = location.longitude
                                zoom = com.krillion.weather.ui.WeatherMapMath.defaultZoomForRadius(km)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Text(
                                text = "$km km",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "map_style_selector") {
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(
                    items = listOf(
                        com.krillion.weather.data.WeatherMapStyle.STANDARD_OSM to R.string.map_style_osm,
                        com.krillion.weather.data.WeatherMapStyle.DARK to R.string.map_style_dark,
                        com.krillion.weather.data.WeatherMapStyle.SATELLITE to R.string.map_style_satellite,
                        com.krillion.weather.data.WeatherMapStyle.TOPO to R.string.map_style_topo,
                    ),
                    key = { it.first.name },
                ) { (style, labelRes) ->
                    FilterChip(
                        selected = mapStyle == style,
                        onClick = { mapStyle = style },
                        label = { Text(appString(labelRes)) },
                    )
                }
                item(key = "rain_radar_toggle") {
                    FilterChip(
                        selected = showRainRadar,
                        onClick = { showRainRadar = !showRainRadar },
                        label = { Text(appString(R.string.map_layer_radar)) },
                    )
                }
            }
        }

        item(key = "risk_map_canvas") {
            com.krillion.weather.ui.WeatherRiskMapCanvas(
                location = location,
                alerts = filteredAlerts,
                radiusKm = radiusKm,
                loading = loading,
                zoom = zoom,
                centerLat = centerLat,
                centerLon = centerLon,
                onCameraChange = { newZoom, newLat, newLon ->
                    zoom = newZoom
                    centerLat = newLat
                    centerLon = newLon
                },
                onResetView = {
                    zoom = com.krillion.weather.ui.WeatherMapMath.defaultZoomForRadius(radiusKm)
                    centerLat = location.latitude
                    centerLon = location.longitude
                },
                mapStyle = mapStyle,
                showRainRadar = showRainRadar,
            )
        }

        item(key = "alerts_hdr") {
            KrillionSectionHeader(title = appString(R.string.section_official_alerts))
        }

        if (!loading && filteredAlerts.isEmpty()) {
            item(key = "alerts_empty") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = appString(R.string.risk_no_alerts_radius, radiusKm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(
                count = filteredAlerts.size,
                key = { idx -> "${idx}_${filteredAlerts[idx].id}" },
            ) { idx ->
                val alert = filteredAlerts[idx]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { selectedAlert = alert },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(alert.title, fontWeight = FontWeight.SemiBold)
                        Text("${alert.severity} • ${alert.states.ifBlank { alert.source }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (alert.description.isNotBlank()) {
                            Text(alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                    }
                }
            }
        }
    }

    selectedAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = { selectedAlert = null },
            title = { Text(alert.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(alert.severity, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    if (alert.states.isNotBlank()) Text("Regions: ${alert.states}", style = MaterialTheme.typography.bodySmall)
                    if (alert.description.isNotBlank()) Text(alert.description, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAlert = null }) { Text(appString(DesignR.string.krillion_btn_close)) }
            },
        )
    }
}

@Composable
private fun LayoutAndUnitsScreen(
    blocks: List<WeatherBlockConfig>,
    units: WeatherUnits,
    onToggleBlock: (WeatherBlockId) -> Unit,
    onMoveBlock: (WeatherBlockId, Int) -> Unit,
    onResetBlocks: () -> Unit,
    onSetFahrenheit: (Boolean) -> Unit,
    onSetWindUnit: (WindUnit) -> Unit,
    onSetPressureUnit: (PressureUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Layout limpo em linhas uniformes de largura total sem chips soltos ou espaços vazios
    LazyColumn(
        modifier = modifier,
        contentPadding = com.krillion.core.designsystem.components.krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            KrillionSectionHeader(title = appString(R.string.section_units))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionDropdownSelector(
                        items = listOf(false to "Celsius (°C)", true to "Fahrenheit (°F)"),
                        selectedItem = if (units.useFahrenheit) (true to "Fahrenheit (°F)") else (false to "Celsius (°C)"),
                        itemLabel = { it.second },
                        onSelect = { onSetFahrenheit(it.first) },
                        prefixLabel = "Temperature",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionDropdownSelector(
                        items = WindUnit.entries,
                        selectedItem = units.windUnit,
                        itemLabel = { it.name.lowercase(Locale.US) },
                        onSelect = onSetWindUnit,
                        prefixLabel = "Wind",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionDropdownSelector(
                        items = PressureUnit.entries,
                        selectedItem = units.pressureUnit,
                        itemLabel = { it.name.lowercase(Locale.US) },
                        onSelect = onSetPressureUnit,
                        prefixLabel = "Pressure",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                KrillionSectionHeader(title = appString(R.string.section_dashboard_blocks), modifier = Modifier.weight(1f))
                TextButton(onClick = onResetBlocks) { Text(appString(R.string.btn_reset_blocks)) }
            }
        }

        items(items = blocks, key = { it.id.name }) { block ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = blockTitle(block.id),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    IconButton(onClick = { onMoveBlock(block.id, -1) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = appString(DesignR.string.krillion_cd_move_up), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onMoveBlock(block.id, 1) }, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = appString(DesignR.string.krillion_cd_move_down), modifier = Modifier.size(18.dp))
                    }
                    KrillionSwitch(checked = block.enabled, onCheckedChange = { onToggleBlock(block.id) })
                }
            }
        }
    }
}

@Composable
private fun CitySearchDialog(
    onDismiss: () -> Unit,
    onAddCandidate: (GeocodingCandidate) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<GeocodingCandidate>>(emptyList()) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_search_city_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = appString(R.string.hint_city_name),
                    actionContentDescription = appString(R.string.btn_search),
                    enabled = query.isNotBlank() && !searching,
                    activeIcon = Icons.Rounded.Search,
                    imeAction = ImeAction.Search,
                    onSubmit = {
                        searching = true
                        scope.launch {
                            results = OpenMeteoClient.searchCities(query).getOrDefault(emptyList())
                            searching = false
                        }
                    },
                )
                if (searching) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                results.take(6).forEach { cand ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddCandidate(cand) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(cand.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = listOf(cand.admin1, cand.country).filter { it.isNotBlank() }.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
private fun ManualCoordsDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Double, List<String>) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("") }
    var lonText by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_coords_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(appString(R.string.hint_location_label)) }, singleLine = true)
                OutlinedTextField(value = latText, onValueChange = { latText = it }, label = { Text(appString(R.string.hint_lat)) }, singleLine = true)
                OutlinedTextField(value = lonText, onValueChange = { lonText = it }, label = { Text(appString(R.string.hint_lon)) }, singleLine = true)
                OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text(appString(R.string.hint_tags_csv)) }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val lat = latText.toDoubleOrNull() ?: return@TextButton
                    val lon = lonText.toDoubleOrNull() ?: return@TextButton
                    val display = name.trim().ifBlank { String.format(Locale.US, "%.2f, %.2f", lat, lon) }
                    val tags = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    onConfirm(display, lat, lon, tags)
                },
            ) { Text(appString(DesignR.string.krillion_btn_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_cancel)) }
        },
    )
}

@Composable
private fun EditTagsDialog(
    location: WeatherLocation,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var tagsText by remember(location) { mutableStateOf(location.tags.joinToString(", ")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_edit_tags_title)) },
        text = {
            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text(appString(R.string.hint_tags_csv)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val list = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(list)
                },
            ) { Text(appString(DesignR.string.krillion_btn_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_cancel)) }
        },
    )
}

@Composable
private fun WeatherCard(
    title: String,
    content: @Composable () -> Unit,
) {
    KrillionBundledCard(
        contentPadding = PaddingValues(14.dp),
    ) {
        KrillionSectionHeader(title = title, modifier = Modifier.padding(bottom = 6.dp))
        content()
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun blockTitle(id: WeatherBlockId): String = when (id) {
    WeatherBlockId.HOURLY_CHART -> appString(R.string.block_hourly)
    WeatherBlockId.DAILY_OUTLOOK -> appString(R.string.block_daily)
    WeatherBlockId.AIR_QUALITY -> appString(R.string.block_air_quality)
    WeatherBlockId.UV_SOLAR -> appString(R.string.block_uv_solar)
    WeatherBlockId.WIND_PRESSURE -> appString(R.string.block_wind_pressure)
    WeatherBlockId.COMFORT_DEW -> appString(R.string.block_comfort_dew)
    WeatherBlockId.MOON_PHASE -> appString(R.string.block_moon_phase)
}

private fun wmoLabel(res: Resources, code: Int): String = when (WeatherAstronomyEngine.wmoCategoryKey(code)) {
    "clear" -> res.getString(R.string.wmo_clear)
    "partly_cloudy" -> res.getString(R.string.wmo_partly_cloudy)
    "overcast" -> res.getString(R.string.wmo_overcast)
    "fog" -> res.getString(R.string.wmo_fog)
    "drizzle" -> res.getString(R.string.wmo_drizzle)
    "rain" -> res.getString(R.string.wmo_rain)
    "snow" -> res.getString(R.string.wmo_snow)
    "showers" -> res.getString(R.string.wmo_showers)
    "snow_showers" -> res.getString(R.string.wmo_snow_showers)
    "thunderstorm" -> res.getString(R.string.wmo_thunderstorm)
    else -> res.getString(R.string.wmo_cloudy)
}

private fun aqiLabel(res: Resources, euAqi: Int): String = when (WeatherAstronomyEngine.aqiLevelKey(euAqi)) {
    "good" -> res.getString(R.string.aqi_good)
    "fair" -> res.getString(R.string.aqi_fair)
    "moderate" -> res.getString(R.string.aqi_moderate)
    "poor" -> res.getString(R.string.aqi_poor)
    else -> res.getString(R.string.aqi_very_poor)
}

private fun comfortLabel(res: Resources, dewC: Float): String = when (WeatherAstronomyEngine.comfortLevelKey(dewC)) {
    "dry" -> res.getString(R.string.comfort_dry)
    "comfortable" -> res.getString(R.string.comfort_comfortable)
    "humid" -> res.getString(R.string.comfort_humid)
    else -> res.getString(R.string.comfort_oppressive)
}

private fun moonLabel(res: Resources, key: String): String = when (key) {
    "new_moon" -> res.getString(R.string.moon_new_moon)
    "waxing_crescent" -> res.getString(R.string.moon_waxing_crescent)
    "first_quarter" -> res.getString(R.string.moon_first_quarter)
    "waxing_gibbous" -> res.getString(R.string.moon_waxing_gibbous)
    "full_moon" -> res.getString(R.string.moon_full_moon)
    "waning_gibbous" -> res.getString(R.string.moon_waning_gibbous)
    "last_quarter" -> res.getString(R.string.moon_last_quarter)
    else -> res.getString(R.string.moon_waning_crescent)
}

private fun buildMarkdownSummary(
    location: WeatherLocation,
    snap: WeatherForecastSnapshot,
    units: WeatherUnits,
    res: Resources,
): String = buildString {
    appendLine("# ${location.name}")
    appendLine("- Temperature: ${WeatherAstronomyEngine.formatTemp(snap.currentTempC, units)} (feels like ${WeatherAstronomyEngine.formatTemp(snap.apparentTempC, units)})")
    appendLine("- Condition: ${wmoLabel(res, snap.weatherCode)}")
    appendLine("- Humidity: ${snap.humidityPct}% | Dew Point: ${WeatherAstronomyEngine.formatTemp(snap.dewPointC, units)}")
    appendLine("- Wind: ${WeatherAstronomyEngine.formatWind(snap.windSpeedKmh, units)} ${WeatherAstronomyEngine.windDirectionCompass(snap.windDirDeg)} | Pressure: ${WeatherAstronomyEngine.formatPressure(snap.pressureHpa, units)}")
    snap.airQuality?.let {
        appendLine("- EU AQI: ${it.europeanAqi} (${aqiLabel(res, it.europeanAqi)}) | PM2.5: ${it.pm25}")
    }
}
