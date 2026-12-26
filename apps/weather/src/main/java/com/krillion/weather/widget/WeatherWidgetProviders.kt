package com.krillion.weather.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

class WeatherDetailedWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.DETAILED)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WeatherWidgetKind.DETAILED)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.cleanupCachedFrames(context, appWidgetIds)
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}

class WeatherDayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.DAY_HOURLY)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WeatherWidgetKind.DAY_HOURLY)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.cleanupCachedFrames(context, appWidgetIds)
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}

class WeatherWeekWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.WEEK_DAILY)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), WeatherWidgetKind.WEEK_DAILY)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.cleanupCachedFrames(context, appWidgetIds)
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }
}
