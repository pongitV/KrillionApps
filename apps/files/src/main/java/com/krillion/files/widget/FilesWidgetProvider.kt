package com.krillion.files.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.files.MainActivity
import com.krillion.files.R
import com.krillion.files.model.FilesDatabase
import com.krillion.files.model.FilesEngine
import com.krillion.files.model.FilesJsonCodec
import java.io.File

class FilesWidgetProvider : AppWidgetProvider() {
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
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
            val total = stat?.totalBytes ?: 0L
            val free = stat?.availableBytes ?: 0L
            val used = (total - free).coerceAtLeast(0L)
            val pct = if (total > 0L) ((used * 100L) / total).toInt() else 0
            val dbFile = File(context.filesDir, "krillion_files_db.json")
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { FilesJsonCodec.decode(raw) }.getOrNull()
            } ?: FilesDatabase()
            val hero = if (total > 0L) "$pct%" else "-"
            val sub = if (total > 0L) {
                "${FilesEngine.formatSize(used)} / ${FilesEngine.formatSize(total)}"
            } else {
                context.getString(R.string.app_name)
            }
            val metrics = listOf(
                context.getString(R.string.widget_files_free) to FilesEngine.formatSize(free),
                context.getString(R.string.widget_files_bookmarks) to db.bookmarks.size.toString(),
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
            val openFiles = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 401)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_files_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = metrics,
                actions = listOf(
                    context.getString(R.string.widget_files_act_browse) to openFiles,
                ),
                rootClick = openFiles,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, FilesWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "storage")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
