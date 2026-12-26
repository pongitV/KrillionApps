package com.krillion.weather.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * Widget nativo simples (mantém o nome da classe para preservar widgets já adicionados pelo usuário).
 */
class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WeatherWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, WeatherWidgetKind.SIMPLE)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WeatherWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun requestUpdate(context: Context) {
            WeatherWidgetUpdater.requestUpdateAll(context)
        }
    }
}
