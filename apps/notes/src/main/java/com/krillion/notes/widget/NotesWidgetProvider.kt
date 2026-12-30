package com.krillion.notes.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.notes.MainActivity
import com.krillion.notes.R
import com.krillion.notes.data.NotesJsonCodec
import com.krillion.notes.model.NotesDatabase
import java.io.File

class NotesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recent")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "recent")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_notes_db.json"

        fun loadRows(context: Context, mode: String): Triple<Int, List<Pair<String, String>>, List<Pair<Int, Int?>?>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { NotesJsonCodec.decode(raw) }.getOrNull()
            } ?: NotesDatabase()

            val active = db.notes.filterNot { it.isTrashed }
            val filtered = when (mode) {
                "pinned" -> active.filter { it.isPinned }.sortedByDescending { it.updatedAt }
                else -> active.sortedWith(compareByDescending<com.krillion.notes.model.NoteItem> { it.isPinned }.thenByDescending { it.updatedAt })
            }
            val rows = filtered.map { note ->
                val title = note.title.ifBlank { context.getString(R.string.app_name) }
                val snippet = note.content.replace('\n', ' ').trim().take(60)
                title to snippet
            }
            val rowIcons = filtered.map { note ->
                if (note.isPinned) DesignR.drawable.ic_kw_star to null else null
            }
            return Triple(filtered.size, rows, rowIcons)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows, rowIcons) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = count.toString(),
                emptyText = context.getString(R.string.widget_notes_empty),
                items = rows,
                rowIcons = rowIcons,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, NotesWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recent")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
