package com.krillion.tasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.tasks.MainActivity
import com.krillion.tasks.R
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import com.krillion.tasks.model.TasksJsonCodec
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
        private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM")

        fun priorityBarColor(priority: TaskPriority): Int = when (priority) {
            TaskPriority.URGENT -> 0xFFEF4444.toInt()
            TaskPriority.HIGH -> 0xFFFF6D1A.toInt()
            TaskPriority.MEDIUM -> 0xFF38BDF8.toInt()
            TaskPriority.LOW -> 0xFF94A3B8.toInt()
        }

        fun formatDuePill(
            dueEpochDay: Long?,
            todayEpochDay: Long,
            todayLabel: String,
            overdueLabel: String,
        ): Pair<String, Boolean> {
            if (dueEpochDay == null) return "" to false
            return when {
                dueEpochDay < todayEpochDay -> overdueLabel to true
                dueEpochDay == todayEpochDay -> todayLabel to false
                else -> LocalDate.ofEpochDay(dueEpochDay).format(SHORT_DATE_FMT) to false
            }
        }

        fun loadWidgetTasks(context: Context, mode: String): Pair<List<TaskItem>, Map<String, String>> {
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
            }.take(60)
            val listNames = database.lists.associate { it.id to it.name }
            return filtered to listNames
        }

        fun loadRows(context: Context, mode: String): Triple<Int, List<Pair<String, String>>, List<String>> {
            val (tasks, listNames) = loadWidgetTasks(context, mode)
            val rows = tasks.map { item ->
                val listLabel = item.listId?.let { listNames[it] }.orEmpty()
                val sub = buildString {
                    if (listLabel.isNotBlank()) {
                        append(listLabel)
                    } else {
                        append(item.priority.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                    if (item.dueDateEpochDay != null) {
                        append(" • ")
                        append(LocalDate.ofEpochDay(item.dueDateEpochDay).format(SHORT_DATE_FMT))
                    }
                }
                item.title to sub
            }
            return Triple(tasks.size, rows, tasks.map { it.id })
        }

        @Suppress("DEPRECATION")
        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (wDp, hDp) = KrillionWidgetRemoteHelper.extractWidgetSizeDp(manager, appWidgetId, optionsOverride)
            val metrics = KrillionWidgetConfigStore.computeWidgetMetrics(wDp, hDp, config.maxItems)
            val palette = KrillionWidgetRemoteHelper.resolvePalette(config)
            val views = RemoteViews(context.packageName, R.layout.widget_tasks_bars)
            KrillionWidgetRemoteHelper.applyChrome(context, views, config, metrics, palette)

            val count = loadWidgetTasks(context, config.mode).first.size
            views.setTextViewText(R.id.tasks_widget_title, config.titleOverride.ifBlank { context.getString(R.string.app_name) })
            views.setTextColor(R.id.tasks_widget_title, palette.primaryText)
            views.setTextViewText(R.id.tasks_widget_badge, count.toString())
            views.setTextColor(R.id.tasks_widget_badge, palette.accentText)
            views.setTextColor(R.id.tasks_widget_add, palette.accentText)
            views.setTextColor(R.id.tasks_widget_empty, palette.secondaryText)

            val rootIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 31 + 1)
            views.setOnClickPendingIntent(R.id.tasks_widget_header, rootIntent)

            val addIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 31 + 2) {
                putExtra(MainActivity.EXTRA_CREATE_TASK, true)
            }
            views.setOnClickPendingIntent(R.id.tasks_widget_add, addIntent)

            val serviceIntent = Intent(context, TasksWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.tasks_widget_list_view, serviceIntent)
            views.setEmptyView(R.id.tasks_widget_list_view, R.id.tasks_widget_empty)

            val clickTemplate = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingTemplate = PendingIntent.getActivity(
                context,
                appWidgetId * 31 + 3,
                clickTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.tasks_widget_list_view, pendingTemplate)

            manager.updateAppWidget(appWidgetId, views)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.tasks_widget_list_view)
        }

        @Suppress("DEPRECATION")
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, TasksWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "all")
                renderWidget(context, manager, id, cfg)
            }
            if (ids.isNotEmpty()) {
                manager.notifyAppWidgetViewDataChanged(ids, R.id.tasks_widget_list_view)
            }
        }
    }
}
