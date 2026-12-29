package com.krillion.keyboard.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.keyboard.MainActivity
import com.krillion.keyboard.R
import com.krillion.keyboard.data.KeyboardRepository

class KeyboardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "keyboard")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "keyboard")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val db = KeyboardRepository.getInstance(context).database.value
            val hero = db.settings.language.label
            val sub = db.settings.themePreset.label
            val metrics = listOf(
                context.getString(R.string.widget_keyboard_theme) to db.settings.themePreset.label,
                context.getString(R.string.widget_keyboard_words) to db.userWords.size.toString(),
            )
            return Triple(hero, sub, metrics)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, metrics) = loadSummary(context)
            val openApp = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 801)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_keyboard_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = metrics,
                actions = listOf(context.getString(R.string.widget_keyboard_act_open) to openApp),
                rootClick = openApp,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, KeyboardWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "keyboard")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
