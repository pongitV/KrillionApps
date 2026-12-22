package com.krillion.weather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.krillion.core.common.AtomicFileStore
import com.krillion.weather.R
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherJsonCodec
import java.io.File
import java.util.Locale

/**
 * Widget nativo exibindo temperatura atual e condição da cidade selecionada a partir do cache local.
 */
class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_weather_db.json"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, WeatherWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                updateAllWidgets(context, manager, ids)
            }
        }

        private fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val database = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { WeatherJsonCodec.decodeDatabase(raw) }.getOrNull()
            } ?: WeatherDatabase()

            val selected = database.locations.firstOrNull { it.id == database.selectedLocationId }
                ?: database.locations.firstOrNull()
            val forecast = selected?.cachedForecast

            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val pendingIntent = launchIntent?.let {
                PendingIntent.getActivity(
                    context,
                    0,
                    it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            val cityText = selected?.name ?: context.getString(R.string.app_name)
            val tempText = if (forecast != null) {
                if (database.units.useFahrenheit) {
                    String.format(Locale.US, "%.0f°F", forecast.currentTempC * 9f / 5f + 32f)
                } else {
                    String.format(Locale.US, "%.0f°C", forecast.currentTempC)
                }
            } else {
                "--"
            }
            val metaText = if (forecast != null) {
                "RH ${forecast.humidityPct}% • UV ${String.format(Locale.US, "%.0f", forecast.uvIndex)}"
            } else {
                context.getString(R.string.widget_weather_no_data)
            }

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_weather)
                if (pendingIntent != null) {
                    views.setOnClickPendingIntent(R.id.widget_weather_root, pendingIntent)
                }
                views.setTextViewText(R.id.widget_weather_city, cityText)
                views.setTextViewText(R.id.widget_weather_temp, tempText)
                views.setTextViewText(R.id.widget_weather_meta, metaText)
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
