package com.krillion.weather.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.appString
import com.krillion.weather.R
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.ui.ShrimpOceanBanner
import kotlin.math.roundToInt

/**
 * Tela de configuração dos widgets do Krillion Weather (Simple, Detailed, Day, Week):
 * permite alternar entre cor sólida (com opacidade/transparência) ou fundo animado do camarão.
 */
class WeatherWidgetConfigActivity : KrillionActivity() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val ctx = LocalContext.current
        val db = remember { WeatherWidgetUpdater.loadDatabase(ctx) }
        val initialKind = remember(appWidgetId) {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WeatherWidgetUpdater.inferKindForWidget(ctx, appWidgetId)
            } else {
                WeatherWidgetKind.DETAILED
            }
        }
        val initialConfig = remember(appWidgetId, initialKind) {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WeatherWidgetConfigStore.get(ctx, appWidgetId, initialKind)
            } else {
                WeatherWidgetConfig(appWidgetId = -1, kind = initialKind)
            }
        }

        hostContent {
            WeatherWidgetConfigScreen(
                appState = appState,
                database = db,
                initialConfig = initialConfig,
                allowKindSwitch = appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID,
                onSave = { saved ->
                    if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        val finalCfg = saved.copy(appWidgetId = appWidgetId)
                        WeatherWidgetConfigStore.save(ctx, finalCfg)
                        AppWidgetManager.getInstance(ctx)?.let { mgr ->
                            WeatherWidgetUpdater.refreshAndUpdateWidgets(
                                context = ctx.applicationContext,
                                manager = mgr,
                                appWidgetIds = intArrayOf(appWidgetId),
                                defaultKind = finalCfg.kind,
                                pendingResult = null,
                            )
                        }
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                    }
                    finish()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherWidgetConfigScreen(
    appState: KrillionAppState,
    database: WeatherDatabase,
    initialConfig: WeatherWidgetConfig,
    allowKindSwitch: Boolean,
    onSave: (WeatherWidgetConfig) -> Unit,
) {
    val ctx = LocalContext.current
    val fallbackTitle = appString(R.string.app_name)
    val swatches = remember {
        listOf("#121418", "#0D1B2A", "#1E1B2E", "#FFFFFF", "#FF6D1A", "#0B2E26")
    }

    var kind by remember { mutableStateOf(initialConfig.kind) }
    var bgMode by remember { mutableStateOf(initialConfig.bgMode) }
    var bgColorHex by remember { mutableStateOf(initialConfig.bgColorHex) }
    var bgOpacityPct by remember { mutableIntStateOf(initialConfig.bgOpacityPct) }
    var locationId by remember { mutableStateOf(initialConfig.locationId) }

    val viewData = remember(database, locationId, fallbackTitle) {
        WeatherWidgetConfigStore.buildWidgetViewData(database, locationId, fallbackTitle)
    }

    val locationOptions = remember(database.locations, ctx) {
        listOf("" to ctx.getString(R.string.widget_city_active)) +
            database.locations.map { it.id to "${it.name}, ${it.country}" }
    }
    val selectedLocationOpt = locationOptions.firstOrNull { it.first == locationId } ?: locationOptions.first()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(appString(R.string.widget_config_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = { onSave(initialConfig) }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Prévia em tempo real sobre um wallpaper que acompanha o tema atual
            val previewIsDark = com.krillion.core.designsystem.theme.LocalKrillionIsDark.current
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            if (previewIsDark) {
                                listOf(Color(0xFF1F2A44), Color(0xFF0F172A), Color(0xFF090B10))
                            } else {
                                listOf(Color(0xFFCBEBFF), Color(0xFF8FD3FF), Color(0xFF5BB3F0))
                            },
                        ),
                    )
                    .padding(horizontal = 16.dp, vertical = 24.dp),
            ) {
                WeatherWidgetLivePreview(
                    kind = kind,
                    bgMode = bgMode,
                    bgColorHex = bgColorHex,
                    opacityPct = bgOpacityPct,
                    data = viewData,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Seletor de layout quando aberto em modo prévia livre
            if (allowKindSwitch) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    WeatherWidgetKind.entries.forEach { entry ->
                        val active = kind == entry
                        val label = when (entry) {
                            WeatherWidgetKind.SIMPLE -> "Simple"
                            WeatherWidgetKind.DETAILED -> "Detailed"
                            WeatherWidgetKind.DAY_HOURLY -> "Day"
                            WeatherWidgetKind.WEEK_DAILY -> "Week"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { kind = entry },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Estilo do fundo: Cor sólida vs Camarão animado
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(appString(R.string.widget_bg_mode), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            WeatherWidgetBgMode.SOLID_COLOR to appString(R.string.widget_bg_solid),
                            WeatherWidgetBgMode.SHRIMP_ANIMATED to appString(R.string.widget_bg_shrimp),
                        ).forEach { (mode, label) ->
                            val selected = bgMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        bgMode = mode
                                        if (mode == WeatherWidgetBgMode.SHRIMP_ANIMATED && bgOpacityPct > 65) {
                                            bgOpacityPct = 44
                                        } else if (mode == WeatherWidgetBgMode.SOLID_COLOR && bgOpacityPct < 20) {
                                            bgOpacityPct = 84
                                        }
                                    },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }

                    if (bgMode == WeatherWidgetBgMode.SOLID_COLOR) {
                        Text(appString(R.string.widget_solid_color), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            swatches.forEach { hex ->
                                val (r, g, b) = WeatherWidgetConfigStore.parseRgb(hex)
                                val selected = bgColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(r, g, b))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape,
                                        )
                                        .clickable { bgColorHex = hex },
                                )
                            }
                        }
                    }

                    Text(
                        text = if (bgMode == WeatherWidgetBgMode.SOLID_COLOR) {
                            appString(R.string.widget_transparency, bgOpacityPct)
                        } else {
                            appString(R.string.widget_scrim, bgOpacityPct)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = bgOpacityPct.toFloat(),
                        onValueChange = { bgOpacityPct = it.roundToInt() },
                        valueRange = if (bgMode == WeatherWidgetBgMode.SOLID_COLOR) 0f..100f else 0f..75f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Cidade do widget
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.widget_city), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    KrillionDropdownSelector(
                        items = locationOptions,
                        selectedItem = selectedLocationOpt,
                        itemLabel = { it.second },
                        onSelect = { locationId = it.first },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        initialConfig.copy(
                            kind = kind,
                            locationId = locationId,
                            bgMode = bgMode,
                            bgColorHex = bgColorHex,
                            bgOpacityPct = bgOpacityPct,
                        ),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(appString(R.string.widget_save), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WeatherWidgetLivePreview(
    kind: WeatherWidgetKind,
    bgMode: WeatherWidgetBgMode,
    bgColorHex: String,
    opacityPct: Int,
    data: WeatherWidgetViewData,
    modifier: Modifier = Modifier,
) {
    val isDarkTheme = com.krillion.core.designsystem.theme.LocalKrillionIsDark.current
    val previewConfig = remember(kind, bgMode, bgColorHex, opacityPct) {
        WeatherWidgetConfig(
            appWidgetId = -1,
            kind = kind,
            bgMode = bgMode,
            bgColorHex = bgColorHex,
            bgOpacityPct = opacityPct,
        )
    }
    val useDarkText = WeatherWidgetConfigStore.shouldUseDarkText(
        config = previewConfig,
        hostSurfaceIsLight = !isDarkTheme,
        appIsDarkTheme = isDarkTheme,
        isDay = data.isDay,
    )
    val primaryText = if (useDarkText) Color(0xFF0F172A) else Color.White
    val secondaryText = if (useDarkText) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val accentText = if (useDarkText) Color(0xFFC2410C) else Color(0xFFFF8A3D)
    val rainText = if (useDarkText) Color(0xFF0369A1) else Color(0xFF7DD3FC)

    val (r, g, b) = WeatherWidgetConfigStore.parseRgb(bgColorHex)
    val cardHeight = if (kind == WeatherWidgetKind.SIMPLE) 118.dp else 148.dp

    Box(
        modifier = modifier
            .height(cardHeight)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (bgMode == WeatherWidgetBgMode.SOLID_COLOR) {
                    Modifier
                        .background(Color(r, g, b).copy(alpha = opacityPct.coerceIn(0, 100) / 100f))
                        .border(1.dp, if (useDarkText) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
                } else {
                    Modifier.border(1.dp, if (useDarkText) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                },
            ),
    ) {
        if (bgMode == WeatherWidgetBgMode.SHRIMP_ANIMATED) {
            ShrimpOceanBanner(
                weatherCode = data.conditionCode,
                isDay = data.isDay,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF080C14).copy(alpha = (opacityPct.coerceIn(0, 75) / 100f) * 0.78f),
                                Color(0xFF080C14).copy(alpha = opacityPct.coerceIn(0, 75) / 100f),
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            when (kind) {
                WeatherWidgetKind.SIMPLE -> {
                    Text(data.cityName, color = primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(data.currentTemp, color = accentText, fontWeight = FontWeight.Bold, fontSize = 30.sp)
                        WeatherWidgetVectorIcon(data.icon, size = 28.dp)
                    }
                    Text(
                        text = if (data.hasForecast) data.highLow else appString(R.string.widget_weather_no_data),
                        color = secondaryText,
                        fontSize = 12.sp,
                    )
                }

                WeatherWidgetKind.DETAILED -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(data.cityName, color = primaryText, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                            Text(appString(R.string.widget_feels_short, data.feelsLike), color = secondaryText, fontSize = 11.sp)
                            Text(data.highLow, color = secondaryText, fontSize = 11.sp)
                        }
                        WeatherWidgetVectorIcon(data.icon, size = 32.dp, modifier = Modifier.padding(end = 6.dp))
                        Text(data.currentTemp, color = accentText, fontWeight = FontWeight.Bold, fontSize = 34.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        MiniPreviewMetric(appString(R.string.widget_metric_rh), data.humidity, secondaryText, primaryText)
                        MiniPreviewMetric(appString(R.string.widget_metric_wind), data.wind, secondaryText, primaryText)
                        MiniPreviewMetric(appString(R.string.widget_metric_uv), data.uv, secondaryText, primaryText)
                        MiniPreviewMetric(data.aqiOrPressureLabel, data.aqiOrPressure, secondaryText, primaryText)
                    }
                }

                WeatherWidgetKind.DAY_HOURLY -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(data.cityName, color = primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        WeatherWidgetVectorIcon(data.icon, size = 22.dp, modifier = Modifier.padding(end = 4.dp))
                        Text(data.currentTemp, color = accentText, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        data.hourlySlots.forEach { slot ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(slot.hourLabel, color = secondaryText, fontSize = 10.sp)
                                WeatherWidgetVectorIcon(slot.icon, size = 18.dp, modifier = Modifier.padding(vertical = 2.dp))
                                Text(slot.tempLabel, color = primaryText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(slot.rainPctLabel, color = rainText, fontSize = 9.sp)
                            }
                        }
                    }
                }

                WeatherWidgetKind.WEEK_DAILY -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(data.cityName, color = primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(data.highLow, color = secondaryText, fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
                        Text(data.currentTemp, color = accentText, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        data.dailySlots.forEach { day ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.dayLabel, color = secondaryText, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                WeatherWidgetVectorIcon(day.icon, size = 18.dp, modifier = Modifier.padding(vertical = 2.dp))
                                Text("${day.maxLabel}/${day.minLabel}", color = primaryText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text(day.rainPctLabel, color = rainText, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherWidgetVectorIcon(
    icon: WeatherIconType,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val res = WeatherWidgetConfigStore.drawableResFor(icon)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            modifier = modifier.size(size),
        )
    } else {
        Spacer(modifier = modifier.size(size))
    }
}

@Composable
private fun MiniPreviewMetric(label: String, value: String, labelColor: Color, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = labelColor, fontSize = 10.sp)
        Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
