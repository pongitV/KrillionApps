package com.krillion.cleaner.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import com.krillion.cleaner.MainActivity
import com.krillion.cleaner.R
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper

class CleanerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "storage")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "storage")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, String> {
            val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
            val total = stat?.totalBytes ?: 0L
            val free = stat?.availableBytes ?: 0L
            val usedPct = if (total > 0L) (((total - free) * 100L) / total).toInt() else 0
            val hero = if (total > 0L) CleanerRulesEngine.formatBytes(free) else "-"
            val sub = context.getString(R.string.widget_cleaner_sub, usedPct)
            val badge = if (KrillionShizukuBridge.isReady()) "SHIZUKU" else context.getString(R.string.widget_cleaner_badge)
            return Triple(hero, sub, badge)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, badge) = loadSummary(context)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 501)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = badge,
                heroValue = hero,
                heroSubtitle = sub,
                actions = listOf(context.getString(R.string.widget_cleaner_scan) to rootClick),
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, CleanerWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "storage")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
