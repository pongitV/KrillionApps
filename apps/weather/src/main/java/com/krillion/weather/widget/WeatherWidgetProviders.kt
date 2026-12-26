package com.krillion.weather.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

class WeatherDetailedWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.DETAILED)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}

class WeatherDayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.DAY_HOURLY)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}

class WeatherWeekWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.WEEK_DAILY)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}
