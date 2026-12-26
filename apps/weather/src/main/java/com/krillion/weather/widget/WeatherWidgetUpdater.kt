package com.krillion.weather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.FileProvider
import com.krillion.core.common.AtomicFileStore
import com.krillion.weather.R
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherJsonCodec
import java.io.File
import java.io.FileOutputStream

/**
 * Atualizador central dos 4 tipos de widgets do Krillion Weather (Simples, Detalhado, Dia, Semana).
 */
object WeatherWidgetUpdater {
    private const val DB_FILE_NAME = "krillion_weather_db.json"

    private val hourlyIds = listOf(
        Triple(R.id.slot_0_label, R.id.slot_0_emoji, R.id.slot_0_temp) to R.id.slot_0_rain,
        Triple(R.id.slot_1_label, R.id.slot_1_emoji, R.id.slot_1_temp) to R.id.slot_1_rain,
        Triple(R.id.slot_2_label, R.id.slot_2_emoji, R.id.slot_2_temp) to R.id.slot_2_rain,
        Triple(R.id.slot_3_label, R.id.slot_3_emoji, R.id.slot_3_temp) to R.id.slot_3_rain,
        Triple(R.id.slot_4_label, R.id.slot_4_emoji, R.id.slot_4_temp) to R.id.slot_4_rain,
    )

    private val dailyIds = listOf(
        Triple(R.id.day_0_label, R.id.day_0_emoji, R.id.day_0_temps) to R.id.day_0_rain,
        Triple(R.id.day_1_label, R.id.day_1_emoji, R.id.day_1_temps) to R.id.day_1_rain,
        Triple(R.id.day_2_label, R.id.day_2_emoji, R.id.day_2_temps) to R.id.day_2_rain,
        Triple(R.id.day_3_label, R.id.day_3_emoji, R.id.day_3_temps) to R.id.day_3_rain,
        Triple(R.id.day_4_label, R.id.day_4_emoji, R.id.day_4_temps) to R.id.day_4_rain,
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

    fun updateSingleWidget(
        context: Context,
        manager: AppWidgetManager,
        db: WeatherDatabase,
        config: WeatherWidgetConfig,
        pendingIntent: PendingIntent? = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        },
    ) {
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

        val isLightSolid = config.bgMode == WeatherWidgetBgMode.SOLID_COLOR &&
            config.bgOpacityPct >= 45 &&
            WeatherWidgetConfigStore.isLightColorHex(config.bgColorHex)
        val primaryText = if (isLightSolid) Color.rgb(17, 24, 39) else Color.WHITE
        val secondaryText = if (isLightSolid) Color.rgb(55, 65, 81) else Color.rgb(226, 232, 240)
        val accentText = if (isLightSolid) Color.rgb(217, 79, 30) else Color.rgb(255, 138, 61)
        val rainText = if (isLightSolid) Color.rgb(2, 132, 199) else Color.rgb(125, 211, 252)

        val frameIds = listOf(
            R.id.widget_shrimp_frame_0,
            R.id.widget_shrimp_frame_1,
            R.id.widget_shrimp_frame_2,
            R.id.widget_shrimp_frame_3,
            R.id.widget_shrimp_frame_4,
            R.id.widget_shrimp_frame_5,
        )

        if (config.bgMode == WeatherWidgetBgMode.SHRIMP_ANIMATED) {
            views.setViewVisibility(R.id.widget_bg_solid, View.GONE)
            views.setViewVisibility(R.id.widget_bg_shrimp_flipper, View.VISIBLE)
            val opts = runCatching { manager.getAppWidgetOptions(config.appWidgetId) }.getOrNull()
            val maxW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
            val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
            val density = context.resources.displayMetrics.density
            val (targetW, targetH) = WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(
                kind = config.kind,
                maxWidthDp = maxW,
                maxHeightDp = maxH,
                density = density,
            )
            val publishedUris = runCatching {
                val frames = WeatherWidgetArtworkRenderer.renderShrimpSceneFrames(
                    weatherCode = data.conditionCode,
                    isDay = data.isDay,
                    scrimAlphaPct = config.bgOpacityPct.coerceIn(0, 75),
                    widthPx = targetW,
                    heightPx = targetH,
                    frameCount = frameIds.size,
                    bitmapConfig = Bitmap.Config.ARGB_8888,
                )
                publishFrameUris(context, config.appWidgetId, frames)
            }.getOrNull()

            if (!publishedUris.isNullOrEmpty() && publishedUris.size == frameIds.size) {
                frameIds.forEachIndexed { idx, viewId ->
                    views.setImageViewUri(viewId, publishedUris[idx])
                }
            } else {
                val fallbackFrames = WeatherWidgetArtworkRenderer.renderShrimpSceneFrames(
                    weatherCode = data.conditionCode,
                    isDay = data.isDay,
                    scrimAlphaPct = config.bgOpacityPct.coerceIn(0, 75),
                    widthPx = 320,
                    heightPx = 160,
                    frameCount = frameIds.size,
                    bitmapConfig = Bitmap.Config.RGB_565,
                )
                frameIds.forEachIndexed { idx, viewId ->
                    fallbackFrames.getOrNull(idx)?.let { views.setImageViewBitmap(viewId, it) }
                }
            }
            views.setInt(R.id.widget_bg_border, "setColorFilter", Color.WHITE)
            views.setInt(R.id.widget_bg_border, "setImageAlpha", 62)
        } else {
            views.setViewVisibility(R.id.widget_bg_shrimp_flipper, View.GONE)
            views.setViewVisibility(R.id.widget_bg_solid, View.VISIBLE)
            val (r, g, b) = WeatherWidgetConfigStore.parseRgb(config.bgColorHex)
            val alpha = (config.bgOpacityPct.coerceIn(0, 100) * 255 / 100).coerceIn(0, 255)
            views.setImageViewResource(R.id.widget_bg_solid, R.drawable.bg_weather_widget_solid_fill)
            views.setInt(R.id.widget_bg_solid, "setColorFilter", Color.rgb(r, g, b))
            views.setInt(R.id.widget_bg_solid, "setImageAlpha", alpha)
            val borderColor = if (isLightSolid) Color.BLACK else Color.WHITE
            val borderAlpha = if (isLightSolid) 36 else 52
            views.setInt(R.id.widget_bg_border, "setColorFilter", borderColor)
            views.setInt(R.id.widget_bg_border, "setImageAlpha", borderAlpha)
        }

        views.setTextViewText(R.id.widget_weather_city, data.cityName)
        views.setTextColor(R.id.widget_weather_city, primaryText)
        views.setTextViewText(R.id.widget_weather_temp, data.currentTemp)
        views.setTextColor(R.id.widget_weather_temp, accentText)

        when (config.kind) {
            WeatherWidgetKind.SIMPLE -> {
                views.setTextViewText(R.id.widget_weather_emoji, data.emoji)
                views.setTextViewText(
                    R.id.widget_weather_meta,
                    if (data.hasForecast) data.highLow else context.getString(R.string.widget_weather_no_data),
                )
                views.setTextColor(R.id.widget_weather_meta, secondaryText)
            }

            WeatherWidgetKind.DETAILED -> {
                views.setTextViewText(R.id.widget_weather_emoji, data.emoji)
                views.setTextViewText(R.id.widget_weather_feels, context.getString(R.string.widget_feels_short, data.feelsLike))
                views.setTextColor(R.id.widget_weather_feels, secondaryText)
                views.setTextViewText(R.id.widget_weather_hl, data.highLow)
                views.setTextColor(R.id.widget_weather_hl, secondaryText)

                views.setTextViewText(R.id.widget_metric_rh_val, data.humidity)
                views.setTextViewText(R.id.widget_metric_wind_val, data.wind)
                views.setTextViewText(R.id.widget_metric_uv_val, data.uv)
                views.setTextViewText(R.id.widget_metric_aqi_label, data.aqiOrPressureLabel)
                views.setTextViewText(R.id.widget_metric_aqi_val, data.aqiOrPressure)

                listOf(R.id.widget_metric_rh_label, R.id.widget_metric_wind_label, R.id.widget_metric_uv_label, R.id.widget_metric_aqi_label).forEach {
                    views.setTextColor(it, secondaryText)
                }
                listOf(R.id.widget_metric_rh_val, R.id.widget_metric_wind_val, R.id.widget_metric_uv_val, R.id.widget_metric_aqi_val).forEach {
                    views.setTextColor(it, primaryText)
                }
            }

            WeatherWidgetKind.DAY_HOURLY -> {
                views.setTextViewText(R.id.widget_weather_emoji, data.emoji)
                hourlyIds.forEachIndexed { idx, (triple, rainId) ->
                    val slot = data.hourlySlots[idx]
                    views.setTextViewText(triple.first, slot.hourLabel)
                    views.setTextColor(triple.first, secondaryText)
                    views.setTextViewText(triple.second, slot.emoji)
                    views.setTextViewText(triple.third, slot.tempLabel)
                    views.setTextColor(triple.third, primaryText)
                    views.setTextViewText(rainId, slot.rainPctLabel)
                    views.setTextColor(rainId, rainText)
                }
            }

            WeatherWidgetKind.WEEK_DAILY -> {
                views.setTextViewText(R.id.widget_weather_hl, data.highLow)
                views.setTextColor(R.id.widget_weather_hl, secondaryText)
                dailyIds.forEachIndexed { idx, (triple, rainId) ->
                    val day = data.dailySlots[idx]
                    views.setTextViewText(triple.first, day.dayLabel)
                    views.setTextColor(triple.first, secondaryText)
                    views.setTextViewText(triple.second, day.emoji)
                    views.setTextViewText(triple.third, "${day.maxLabel}/${day.minLabel}")
                    views.setTextColor(triple.third, primaryText)
                    views.setTextViewText(rainId, day.rainPctLabel)
                    views.setTextColor(rainId, rainText)
                }
            }
        }

        manager.updateAppWidget(config.appWidgetId, views)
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

    private fun publishFrameUris(
        context: Context,
        appWidgetId: Int,
        frames: List<Bitmap>,
    ): List<android.net.Uri> {
        val dir = File(context.cacheDir, "widget_frames")
        if (!dir.exists()) dir.mkdirs()
        cleanupCachedFrames(context, intArrayOf(appWidgetId))
        val stamp = System.currentTimeMillis()
        val authority = "${context.packageName}.widgetfiles"
        val grantTargets = resolveHomeLauncherPackages(context)
        return frames.mapIndexed { idx, bmp ->
            val file = File(dir, "w_${appWidgetId}_${stamp}_f${idx}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()
            val uri = FileProvider.getUriForFile(context, authority, file)
            grantTargets.forEach { pkg ->
                runCatching {
                    context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            uri
        }
    }

    private fun resolveHomeLauncherPackages(context: Context): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val packages = runCatching {
            context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .toMutableSet()
        }.getOrDefault(mutableSetOf())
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
