package com.krillion.weather.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/**
 * Widget nativo simples (mantém o nome da classe para preservar widgets já adicionados pelo usuário).
 */
class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.SIMPLE)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WeatherWidgetUpdater.updateWidgetWithOptions(context, appWidgetManager, appWidgetId, WeatherWidgetKind.SIMPLE, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.cleanupCachedFrames(context, appWidgetIds)
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun requestUpdate(context: Context) {
            WeatherWidgetUpdater.requestUpdateAll(context)
        }
    }
}
