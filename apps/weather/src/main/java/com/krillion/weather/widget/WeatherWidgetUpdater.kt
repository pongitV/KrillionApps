package com.krillion.weather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.FileProvider
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.weather.R
import com.krillion.weather.data.OpenMeteoClient
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherJsonCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * Atualizador central dos 4 tipos de widgets do Krillion Weather (Simples, Detalhado, Dia, Semana).
 */
object WeatherWidgetUpdater {
    private const val DB_FILE_NAME = "krillion_weather_db.json"
    private val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dbWriteLock = Any()

    private val hourlyIds = listOf(
        Triple(R.id.slot_0_label, R.id.slot_0_icon, R.id.slot_0_temp) to R.id.slot_0_rain,
        Triple(R.id.slot_1_label, R.id.slot_1_icon, R.id.slot_1_temp) to R.id.slot_1_rain,
        Triple(R.id.slot_2_label, R.id.slot_2_icon, R.id.slot_2_temp) to R.id.slot_2_rain,
        Triple(R.id.slot_3_label, R.id.slot_3_icon, R.id.slot_3_temp) to R.id.slot_3_rain,
        Triple(R.id.slot_4_label, R.id.slot_4_icon, R.id.slot_4_temp) to R.id.slot_4_rain,
    )

    private val dailyIds = listOf(
        Triple(R.id.day_0_label, R.id.day_0_icon, R.id.day_0_temps) to R.id.day_0_rain,
        Triple(R.id.day_1_label, R.id.day_1_icon, R.id.day_1_temps) to R.id.day_1_rain,
        Triple(R.id.day_2_label, R.id.day_2_icon, R.id.day_2_temps) to R.id.day_2_rain,
        Triple(R.id.day_3_label, R.id.day_3_icon, R.id.day_3_temps) to R.id.day_3_rain,
        Triple(R.id.day_4_label, R.id.day_4_icon, R.id.day_4_temps) to R.id.day_4_rain,
    )

    private val hourlyColIds = listOf(
        R.id.slot_0_col,
        R.id.slot_1_col,
        R.id.slot_2_col,
        R.id.slot_3_col,
        R.id.slot_4_col,
    )

    private val dailyColIds = listOf(
        R.id.day_0_col,
        R.id.day_1_col,
        R.id.day_2_col,
        R.id.day_3_col,
        R.id.day_4_col,
    )

    fun loadDatabase(context: Context): WeatherDatabase {
        val dbFile = File(context.filesDir, DB_FILE_NAME)
        return AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
            runCatching { WeatherJsonCodec.decodeDatabase(raw) }.getOrNull()
        } ?: WeatherDatabase()
    }

    fun requestUpdateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        listOf(
            WeatherWidgetProvider::class.java to WeatherWidgetKind.SIMPLE,
            WeatherDetailedWidgetProvider::class.java to WeatherWidgetKind.DETAILED,
            WeatherDayWidgetProvider::class.java to WeatherWidgetKind.DAY_HOURLY,
            WeatherWeekWidgetProvider::class.java to WeatherWidgetKind.WEEK_DAILY,
        ).forEach { (clazz, kind) ->
            val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids, kind)
            }
        }
    }

    fun refreshAllWidgetsAsync(
        context: Context,
        pendingResult: BroadcastReceiver.PendingResult? = null,
    ) {
        val appCtx = context.applicationContext
        val manager = AppWidgetManager.getInstance(appCtx) ?: run {
            pendingResult?.finish()
            return
        }
        val targets = listOf(
            WeatherWidgetProvider::class.java to WeatherWidgetKind.SIMPLE,
            WeatherDetailedWidgetProvider::class.java to WeatherWidgetKind.DETAILED,
            WeatherDayWidgetProvider::class.java to WeatherWidgetKind.DAY_HOURLY,
            WeatherWeekWidgetProvider::class.java to WeatherWidgetKind.WEEK_DAILY,
        ).mapNotNull { (clazz, kind) ->
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, clazz))
            if (ids.isNotEmpty()) ids to kind else null
        }

        if (targets.isEmpty()) {
            pendingResult?.finish()
            return
        }

        // Renderiza cache imediato antes da busca de rede
        targets.forEach { (ids, kind) ->
            updateWidgets(appCtx, manager, ids, kind)
        }

        val configs = targets.flatMap { (ids, kind) ->
            ids.map { id -> WeatherWidgetConfigStore.get(appCtx, id, kind) }
        }
        widgetRefreshScope.launch {
            try {
                if (fetchAndPersistLocations(appCtx, configs)) {
                    requestUpdateAll(appCtx)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    fun refreshAndUpdateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        defaultKind: WeatherWidgetKind,
        pendingResult: BroadcastReceiver.PendingResult? = null,
    ) {
        val appCtx = context.applicationContext
        updateWidgets(appCtx, manager, appWidgetIds, defaultKind)
        if (appWidgetIds.isEmpty()) {
            pendingResult?.finish()
            return
        }
        val configs = appWidgetIds.map { id ->
            WeatherWidgetConfigStore.get(appCtx, id, defaultKind)
        }
        widgetRefreshScope.launch {
            try {
                if (fetchAndPersistLocations(appCtx, configs)) {
                    requestUpdateAll(appCtx)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private suspend fun fetchAndPersistLocations(
        appCtx: Context,
        configs: List<WeatherWidgetConfig>,
    ): Boolean {
        val db = loadDatabase(appCtx)
        val locationsToFetch = configs.mapNotNull { cfg ->
            val targetId = cfg.locationId.ifBlank { db.selectedLocationId }
            db.locations.firstOrNull { it.id == targetId } ?: db.locations.firstOrNull()
        }.distinctBy { it.id }

        if (locationsToFetch.isEmpty()) return false

        val freshById = mutableMapOf<String, WeatherForecastSnapshot>()
        locationsToFetch.forEach { loc ->
            OpenMeteoClient.fetchForecast(loc.latitude, loc.longitude)
                .onSuccess { snapshot ->
                    freshById[loc.id] = snapshot
                }
        }
        if (freshById.isEmpty()) return false

        synchronized(dbWriteLock) {
            val latest = loadDatabase(appCtx)
            val updated = latest.copy(
                locations = latest.locations.map { loc ->
                    val fresh = freshById[loc.id]
                    if (fresh != null) loc.copy(cachedForecast = fresh) else loc
                },
            )
            AtomicFileStore.writeTextAtomic(
                File(appCtx.filesDir, DB_FILE_NAME),
                WeatherJsonCodec.encodeDatabase(updated),
            )
        }
        return true
    }

    fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        defaultKind: WeatherWidgetKind,
    ) {
        val db = loadDatabase(context)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        for (widgetId in appWidgetIds) {
            val config = WeatherWidgetConfigStore.get(context, widgetId, defaultKind)
            updateSingleWidget(context, manager, db, config, pendingIntent)
        }
    }

    fun updateWidgetWithOptions(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        defaultKind: WeatherWidgetKind,
        optionsOverride: Bundle,
    ) {
        val db = loadDatabase(context)
        val config = WeatherWidgetConfigStore.get(context, appWidgetId, defaultKind)
        updateSingleWidget(context, manager, db, config, optionsOverride = optionsOverride)
    }

    fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        db: WeatherDatabase,
        config: WeatherWidgetConfig,
        pendingIntent: PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        },
        optionsOverride: Bundle? = null,
    ) {
        val options = optionsOverride ?: runCatching { manager.getAppWidgetOptions(config.appWidgetId) }.getOrNull()
        val (sizeWidthDp, sizeHeightDp) = extractWidgetSizeDp(options)
        val layout = WeatherWidgetConfigStore.computeResponsiveLayout(
            kind = config.kind,
            rawWidthDp = sizeWidthDp,
            rawHeightDp = sizeHeightDp,
        )
        val data = WeatherWidgetConfigStore.buildWidgetViewData(
            database = db,
            locationId = config.locationId,
            fallbackTitle = context.getString(R.string.app_name),
        )
        val layoutRes = when (config.kind) {
            WeatherWidgetKind.SIMPLE -> R.layout.widget_weather
            WeatherWidgetKind.DETAILED -> R.layout.widget_weather_detailed
            WeatherWidgetKind.DAY_HOURLY -> R.layout.widget_weather_day
            WeatherWidgetKind.WEEK_DAILY -> R.layout.widget_weather_week
        }
        val views = RemoteViews(context.packageName, layoutRes)
        if (pendingIntent != null) {
            views.setOnClickPendingIntent(R.id.widget_weather_root, pendingIntent)
        }

        val isDarkTheme = ThemePreferencesRepository.isDarkThemeSync(context)
        val hostSurfaceIsLight = options
            ?.takeIf { it.containsKey(WeatherWidgetConfigStore.EXTRA_HOST_SURFACE_IS_LIGHT) }
            ?.getBoolean(WeatherWidgetConfigStore.EXTRA_HOST_SURFACE_IS_LIGHT)
        val useDarkText = WeatherWidgetConfigStore.shouldUseDarkText(
            config = config,
            hostSurfaceIsLight = hostSurfaceIsLight,
            appIsDarkTheme = isDarkTheme,
            isDay = data.isDay,
        )
        val primaryText = if (useDarkText) Color.rgb(15, 23, 42) else Color.WHITE
        val secondaryText = if (useDarkText) Color.rgb(30, 41, 59) else Color.rgb(226, 232, 240)
        val accentText = if (useDarkText) Color.rgb(194, 65, 12) else Color.rgb(255, 138, 61)
        val rainText = if (useDarkText) Color.rgb(3, 105, 161) else Color.rgb(125, 211, 252)

        if (config.bgMode == WeatherWidgetBgMode.SHRIMP_ANIMATED) {
            views.setViewVisibility(R.id.widget_bg_solid, View.GONE)
            views.setViewVisibility(R.id.widget_bg_shrimp, View.VISIBLE)
            val density = context.resources.displayMetrics.density
            val (targetW, targetH) = WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(
                kind = config.kind,
                maxWidthDp = sizeWidthDp,
                maxHeightDp = sizeHeightDp,
                density = density,
            )
            val publishedUri = runCatching {
                val bmp = WeatherWidgetArtworkRenderer.renderShrimpSceneBitmap(
                    weatherCode = data.conditionCode,
                    isDay = data.isDay,
                    scrimAlphaPct = config.bgOpacityPct.coerceIn(0, 75),
                    widthPx = targetW,
                    heightPx = targetH,
                    bitmapConfig = Bitmap.Config.ARGB_8888,
                    isDarkTheme = isDarkTheme,
                )
                publishImageUri(context, config.appWidgetId, bmp)
            }.getOrNull()

            if (publishedUri != null) {
                views.setImageViewUri(R.id.widget_bg_shrimp, publishedUri)
            } else {
                val fallbackBmp = WeatherWidgetArtworkRenderer.renderShrimpSceneBitmap(
                    weatherCode = data.conditionCode,
                    isDay = data.isDay,
                    scrimAlphaPct = config.bgOpacityPct.coerceIn(0, 75),
                    widthPx = 360,
                    heightPx = 200,
                    bitmapConfig = Bitmap.Config.RGB_565,
                    isDarkTheme = isDarkTheme,
                )
                views.setImageViewBitmap(R.id.widget_bg_shrimp, fallbackBmp)
            }
            views.setInt(R.id.widget_bg_border, "setColorFilter", if (useDarkText) Color.BLACK else Color.WHITE)
            views.setInt(R.id.widget_bg_border, "setImageAlpha", if (useDarkText) 42 else 62)
        } else {
            views.setViewVisibility(R.id.widget_bg_shrimp, View.GONE)
            views.setViewVisibility(R.id.widget_bg_solid, View.VISIBLE)
            val (r, g, b) = WeatherWidgetConfigStore.parseRgb(config.bgColorHex)
            val alpha = (config.bgOpacityPct.coerceIn(0, 100) * 255 / 100).coerceIn(0, 255)
            views.setImageViewResource(R.id.widget_bg_solid, R.drawable.bg_weather_widget_solid_fill)
            views.setInt(R.id.widget_bg_solid, "setColorFilter", Color.rgb(r, g, b))
            views.setInt(R.id.widget_bg_solid, "setImageAlpha", alpha)
            val borderColor = if (useDarkText) Color.BLACK else Color.WHITE
            val borderAlpha = if (useDarkText) 36 else 52
            views.setInt(R.id.widget_bg_border, "setColorFilter", borderColor)
            views.setInt(R.id.widget_bg_border, "setImageAlpha", borderAlpha)
        }

        val padPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            layout.paddingDp.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
        views.setViewPadding(R.id.widget_content_container, padPx, padPx, padPx, padPx)

        views.setTextViewText(R.id.widget_weather_city, data.cityName)
        views.setTextColor(R.id.widget_weather_city, primaryText)
        views.setTextViewTextSize(R.id.widget_weather_city, TypedValue.COMPLEX_UNIT_SP, layout.citySp)
        views.setTextViewText(R.id.widget_weather_temp, data.currentTemp)
        views.setTextColor(R.id.widget_weather_temp, accentText)
        views.setTextViewTextSize(R.id.widget_weather_temp, TypedValue.COMPLEX_UNIT_SP, layout.tempSp)

        when (config.kind) {
            WeatherWidgetKind.SIMPLE -> {
                applyWeatherIcon(
                    views = views,
                    viewId = R.id.widget_weather_icon,
                    icon = data.icon,
                    sizeDp = layout.emojiSp * 1.18f,
                    visible = layout.showSimpleEmoji,
                )
                views.setTextViewText(
                    R.id.widget_weather_meta,
                    if (data.hasForecast) data.highLow else context.getString(R.string.widget_weather_no_data),
                )
                views.setTextColor(R.id.widget_weather_meta, secondaryText)
                views.setTextViewTextSize(R.id.widget_weather_meta, TypedValue.COMPLEX_UNIT_SP, layout.metaSp)
                views.setViewVisibility(
                    R.id.widget_weather_meta,
                    if (layout.showSimpleMeta) View.VISIBLE else View.GONE,
                )
            }

            WeatherWidgetKind.DETAILED -> {
                applyWeatherIcon(
                    views = views,
                    viewId = R.id.widget_weather_icon,
                    icon = data.icon,
                    sizeDp = layout.emojiSp * 1.18f,
                    visible = true,
                )
                views.setTextViewText(R.id.widget_weather_feels, context.getString(R.string.widget_feels_short, data.feelsLike))
                views.setTextColor(R.id.widget_weather_feels, secondaryText)
                views.setTextViewTextSize(R.id.widget_weather_feels, TypedValue.COMPLEX_UNIT_SP, layout.metaSp)
                views.setViewVisibility(
                    R.id.widget_weather_feels,
                    if (layout.showDetailedFeels) View.VISIBLE else View.GONE,
                )
                views.setTextViewText(R.id.widget_weather_hl, data.highLow)
                views.setTextColor(R.id.widget_weather_hl, secondaryText)
                views.setTextViewTextSize(R.id.widget_weather_hl, TypedValue.COMPLEX_UNIT_SP, layout.metaSp)

                views.setViewVisibility(
                    R.id.widget_detailed_metrics_row,
                    if (layout.showDetailedMetricsRow) View.VISIBLE else View.GONE,
                )
                views.setViewVisibility(
                    R.id.widget_metric_uv_col,
                    if (layout.showDetailedExtraMetrics) View.VISIBLE else View.GONE,
                )
                views.setViewVisibility(
                    R.id.widget_metric_aqi_col,
                    if (layout.showDetailedExtraMetrics) View.VISIBLE else View.GONE,
                )

                views.setTextViewText(R.id.widget_metric_rh_val, data.humidity)
                views.setTextViewText(R.id.widget_metric_wind_val, data.wind)
                views.setTextViewText(R.id.widget_metric_uv_val, data.uv)
                views.setTextViewText(R.id.widget_metric_aqi_label, data.aqiOrPressureLabel)
                views.setTextViewText(R.id.widget_metric_aqi_val, data.aqiOrPressure)

                listOf(R.id.widget_metric_rh_label, R.id.widget_metric_wind_label, R.id.widget_metric_uv_label, R.id.widget_metric_aqi_label).forEach {
                    views.setTextColor(it, secondaryText)
                    views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, layout.slotLabelSp)
                }
                listOf(R.id.widget_metric_rh_val, R.id.widget_metric_wind_val, R.id.widget_metric_uv_val, R.id.widget_metric_aqi_val).forEach {
                    views.setTextColor(it, primaryText)
                    views.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_SP, layout.slotTempSp)
                }
            }

            WeatherWidgetKind.DAY_HOURLY -> {
                applyWeatherIcon(
                    views = views,
                    viewId = R.id.widget_weather_icon,
                    icon = data.icon,
                    sizeDp = layout.emojiSp * 1.18f,
                    visible = true,
                )
                views.setViewVisibility(
                    R.id.widget_day_slots_row,
                    if (layout.showForecastRow) View.VISIBLE else View.GONE,
                )
                hourlyIds.forEachIndexed { idx, (triple, rainId) ->
                    val slot = data.hourlySlots[idx]
                    views.setViewVisibility(
                        hourlyColIds[idx],
                        if (idx < layout.visibleSlots) View.VISIBLE else View.GONE,
                    )
                    views.setTextViewText(triple.first, slot.hourLabel)
                    views.setTextColor(triple.first, secondaryText)
                    views.setTextViewTextSize(triple.first, TypedValue.COMPLEX_UNIT_SP, layout.slotLabelSp)
                    applyWeatherIcon(
                        views = views,
                        viewId = triple.second,
                        icon = slot.icon,
                        sizeDp = layout.slotEmojiSp * 1.18f,
                        visible = true,
                        invisibleWhenNone = true,
                    )
                    views.setTextViewText(triple.third, slot.tempLabel)
                    views.setTextColor(triple.third, primaryText)
                    views.setTextViewTextSize(triple.third, TypedValue.COMPLEX_UNIT_SP, layout.slotTempSp)
                    views.setTextViewText(rainId, slot.rainPctLabel)
                    views.setTextColor(rainId, rainText)
                    views.setTextViewTextSize(rainId, TypedValue.COMPLEX_UNIT_SP, layout.slotRainSp)
                    views.setViewVisibility(rainId, if (layout.showForecastRain) View.VISIBLE else View.GONE)
                }
            }

            WeatherWidgetKind.WEEK_DAILY -> {
                views.setTextViewText(R.id.widget_weather_hl, data.highLow)
                views.setTextColor(R.id.widget_weather_hl, secondaryText)
                views.setTextViewTextSize(R.id.widget_weather_hl, TypedValue.COMPLEX_UNIT_SP, layout.metaSp)
                views.setViewVisibility(
                    R.id.widget_weather_hl,
                    if (layout.showWeekHeaderHl) View.VISIBLE else View.GONE,
                )
                views.setViewVisibility(
                    R.id.widget_week_days_row,
                    if (layout.showForecastRow) View.VISIBLE else View.GONE,
                )
                dailyIds.forEachIndexed { idx, (triple, rainId) ->
                    val day = data.dailySlots[idx]
                    views.setViewVisibility(
                        dailyColIds[idx],
                        if (idx < layout.visibleSlots) View.VISIBLE else View.GONE,
                    )
                    views.setTextViewText(triple.first, day.dayLabel)
                    views.setTextColor(triple.first, secondaryText)
                    views.setTextViewTextSize(triple.first, TypedValue.COMPLEX_UNIT_SP, layout.slotLabelSp)
                    applyWeatherIcon(
                        views = views,
                        viewId = triple.second,
                        icon = day.icon,
                        sizeDp = layout.slotEmojiSp * 1.18f,
                        visible = true,
                        invisibleWhenNone = true,
                    )
                    views.setTextViewText(triple.third, "${day.maxLabel}/${day.minLabel}")
                    views.setTextColor(triple.third, primaryText)
                    views.setTextViewTextSize(triple.third, TypedValue.COMPLEX_UNIT_SP, layout.slotTempSp)
                    views.setTextViewText(rainId, day.rainPctLabel)
                    views.setTextColor(rainId, rainText)
                    views.setTextViewTextSize(rainId, TypedValue.COMPLEX_UNIT_SP, layout.slotRainSp)
                    views.setViewVisibility(rainId, if (layout.showForecastRain) View.VISIBLE else View.GONE)
                }
            }
        }

        manager.updateAppWidget(config.appWidgetId, views)
    }

    private fun applyWeatherIcon(
        views: RemoteViews,
        viewId: Int,
        icon: WeatherIconType,
        sizeDp: Float,
        visible: Boolean = true,
        invisibleWhenNone: Boolean = false,
    ) {
        val res = WeatherWidgetConfigStore.drawableResFor(icon)
        if (!visible) {
            views.setViewVisibility(viewId, View.GONE)
            return
        }
        if (res == null) {
            views.setViewVisibility(viewId, if (invisibleWhenNone) View.INVISIBLE else View.GONE)
            return
        }
        views.setImageViewResource(viewId, res)
        views.setViewVisibility(viewId, View.VISIBLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewLayoutWidth(viewId, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(viewId, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
        }
    }

    fun cleanupCachedFrames(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val dir = File(context.cacheDir, "widget_frames")
        if (!dir.exists()) return
        val prefixes = appWidgetIds.map { "w_${it}_" }
        dir.listFiles()?.forEach { file ->
            if (prefixes.any { file.name.startsWith(it) }) {
                runCatching { file.delete() }
            }
        }
    }

    private fun publishImageUri(
        context: Context,
        appWidgetId: Int,
        bitmap: Bitmap,
    ): android.net.Uri {
        val dir = File(context.cacheDir, "widget_frames")
        if (!dir.exists()) dir.mkdirs()
        cleanupCachedFrames(context, intArrayOf(appWidgetId))
        val stamp = System.currentTimeMillis()
        val authority = "${context.packageName}.widgetfiles"
        val grantTargets = resolveHomeLauncherPackages(context)
        val file = File(dir, "w_${appWidgetId}_${stamp}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, authority, file)
        grantTargets.forEach { pkg ->
            runCatching {
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return uri
    }

    private fun extractWidgetSizeDp(options: Bundle?): Pair<Int, Int> {
        if (options == null) return 0 to 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            val first = sizes?.firstOrNull()
            if (first != null && first.width > 0f && first.height > 0f) {
                return first.width.toInt() to first.height.toInt()
            }
        }
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        val resolvedW = if (minW > 0) minW else maxW
        val resolvedH = if (minH > 0) minH else maxH
        return resolvedW to resolvedH
    }

    private fun resolveHomeLauncherPackages(context: Context): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val packages = runCatching {
            val all = context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_ALL)
                .mapNotNull { it.activityInfo?.packageName }
                .toMutableSet()
            if (all.isEmpty()) {
                context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    .mapNotNull { it.activityInfo?.packageName }
                    .forEach { all.add(it) }
            }
            all
        }.getOrDefault(mutableSetOf())
        packages.add("com.krillion.launcher")
        packages.add("com.sec.android.app.launcher")
        packages.add("com.google.android.apps.nexuslauncher")
        packages.add("com.android.systemui")
        return packages
    }

    fun inferKindForWidget(context: Context, appWidgetId: Int): WeatherWidgetKind {
        val manager = AppWidgetManager.getInstance(context) ?: return WeatherWidgetKind.SIMPLE
        val clsName = runCatching { manager.getAppWidgetInfo(appWidgetId)?.provider?.className }.getOrNull().orEmpty()
        return when {
            clsName.endsWith("WeatherDetailedWidgetProvider") -> WeatherWidgetKind.DETAILED
            clsName.endsWith("WeatherDayWidgetProvider") -> WeatherWidgetKind.DAY_HOURLY
            clsName.endsWith("WeatherWeekWidgetProvider") -> WeatherWidgetKind.WEEK_DAILY
            else -> WeatherWidgetKind.SIMPLE
        }
    }
}
