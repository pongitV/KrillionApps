package com.krillion.tasks.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.tasks.MainActivity
import com.krillion.tasks.R
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import com.krillion.tasks.model.TasksJsonCodec
import java.io.File
import java.time.LocalDate

class TasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "all")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "all")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_tasks_db.json"

        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val database = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { TasksJsonCodec.decode(raw) }.getOrNull()
            } ?: TasksDatabase()

            val base = TasksEngine.filterTasks(
                tasks = database.tasks,
                showCompleted = false,
                sortOrder = TaskSortOrder.PRIORITY_DESC,
            )
            val today = LocalDate.now().toEpochDay()
            val filtered = when (mode) {
                "priority" -> base.filter { it.priority == TaskPriority.URGENT || it.priority == TaskPriority.HIGH }
                "today" -> base.filter { it.dueDateEpochDay != null && it.dueDateEpochDay <= today }
                else -> base
            }
            val rows = filtered.map { item ->
                val badge = when (item.priority) {
                    TaskPriority.URGENT -> "!!"
                    TaskPriority.HIGH -> "!"
                    TaskPriority.MEDIUM -> "•"
                    TaskPriority.LOW -> "◦"
                }
                val sub = buildString {
                    append(item.priority.name.lowercase().replaceFirstChar { it.uppercase() })
                    if (item.dueDateEpochDay != null) {
                        append(" • ")
                        append(LocalDate.ofEpochDay(item.dueDateEpochDay).toString())
                    }
                }
                "$badge ${item.title}" to sub
            }
            return filtered.size to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = count.toString(),
                emptyText = context.getString(R.string.widget_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "all")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
