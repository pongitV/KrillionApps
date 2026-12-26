package com.krillion.weather.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Widget nativo simples (mantém o nome da classe para preservar widgets já adicionados pelo usuário).
 */
class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            -> {
                val pending = goAsync()
                WeatherWidgetUpdater.refreshAllWidgetsAsync(context, pending)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        WeatherWidgetUpdater.refreshAndUpdateWidgets(
            context = context,
            manager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            defaultKind = WeatherWidgetKind.SIMPLE,
            pendingResult = pending,
        )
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
