package com.krillion.maps.widget

import android.appwidget.AppWidgetManager
import com.krillion.core.common.KrillionWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.maps.MainActivity
import com.krillion.maps.R
import com.krillion.maps.model.MapsDatabase
import com.krillion.maps.model.MapsJsonCodec
import java.io.File
import java.util.Locale

class MapsWidgetProvider : KrillionWidgetProvider("saved", Companion::renderWidget) {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "maps_db.json"

        fun loadRows(context: Context): Pair<Int, List<Pair<String, String>>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { MapsJsonCodec.decode(raw) }.getOrNull()
            } ?: MapsDatabase()
            val rows = db.savedPlaces.take(6).map { p ->
                p.name to (p.subtitle.ifBlank { String.format(Locale.US, "%.4f, %.4f", p.lat, p.lon) })
            }
            return db.savedPlaces.size to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows) = loadRows(context)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = if (count > 0) count.toString() else "",
                emptyText = context.getString(R.string.widget_maps_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, MapsWidgetProvider::class.java))
            KrillionWidgetProvider.enqueue {
                ids.forEach { id ->
                    val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "saved")
                    renderWidget(context, manager, id, cfg)
                }
            }
        }
    }
}
