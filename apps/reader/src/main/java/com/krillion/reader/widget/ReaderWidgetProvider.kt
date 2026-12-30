package com.krillion.reader.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.reader.MainActivity
import com.krillion.reader.R
import com.krillion.reader.data.ReaderRepository

class ReaderWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "reader")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "reader")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val works = ReaderRepository.getInstance(context).database.value.works
            val latest = works.maxByOrNull { it.lastOpenedMillis }
            val hero = latest?.let {
                if (it.chapters.isNotEmpty()) {
                    val read = it.chapters.count { c -> c.read }
                    "${(read * 100 / it.chapters.size).coerceIn(0, 100)}%"
                } else {
                    val pct = ((it.currentUnit + 1) * 100 / it.totalUnits.coerceAtLeast(1)).coerceIn(0, 100)
                    "$pct%"
                }
            } ?: "0"
            val sub = latest?.title ?: context.getString(R.string.widget_reader_books)
            val metrics = listOf(
                context.getString(R.string.widget_reader_books) to works.size.toString(),
                context.getString(R.string.widget_reader_favorites) to works.count { it.isFavorite }.toString(),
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
            val openApp = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 701)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_reader_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = metrics,
                actions = listOf(context.getString(R.string.widget_reader_act_open) to openApp),
                rootClick = openApp,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ReaderWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "reader")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
