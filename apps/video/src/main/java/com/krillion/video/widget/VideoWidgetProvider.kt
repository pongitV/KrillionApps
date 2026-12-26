package com.krillion.video.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.video.MainActivity
import com.krillion.video.R
import com.krillion.video.model.VideoDatabase
import com.krillion.video.model.VideoJsonCodec
import java.io.File

class VideoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "resume")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "resume")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadRows(context: Context): Pair<Int, List<Pair<String, String>>> {
            val dbFile = File(context.filesDir, "krillion_video_db.json")
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { VideoJsonCodec.decode(raw) }.getOrNull()
            } ?: VideoDatabase()
            val resumed = db.resumePositionsMs.entries
                .filter { it.value > 0L }
                .take(6)
                .map { (uriStr, posMs) ->
                    val name = Uri.parse(uriStr).lastPathSegment?.substringAfterLast('/')?.ifBlank { "Video" } ?: "Video"
                    name to KrillionFormatters.formatDurationMs(posMs)
                }
            return db.favoriteUris.size + resumed.size to resumed
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows) = loadRows(context)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1301)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = if (count > 0) count.toString() else "",
                emptyText = context.getString(R.string.widget_video_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, VideoWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "resume")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
