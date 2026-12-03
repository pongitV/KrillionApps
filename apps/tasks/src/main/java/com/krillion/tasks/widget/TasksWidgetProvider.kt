package com.krillion.tasks.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.krillion.core.common.AtomicFileStore
import com.krillion.tasks.MainActivity
import com.krillion.tasks.R
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import com.krillion.tasks.model.TasksJsonCodec
import java.io.File

/**
 * Widget nativo para a tela inicial exibindo as próximas tarefas pendentes localmente.
 */
class TasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_tasks_db.json"

        /**
         * Solicita atualização imediata de todas as instâncias ativas do widget de tarefas.
         */
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, TasksWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                updateAllWidgets(context, manager, ids)
            }
        }

        private fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val database = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { TasksJsonCodec.decode(raw) }.getOrNull()
            } ?: TasksDatabase()

            val pending = TasksEngine.filterTasks(
                tasks = database.tasks,
                showCompleted = false,
                sortOrder = TaskSortOrder.PRIORITY_DESC,
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val rowIds = intArrayOf(
                R.id.widget_item_1,
                R.id.widget_item_2,
                R.id.widget_item_3,
                R.id.widget_item_4,
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_tasks)
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                views.setTextViewText(R.id.widget_count, pending.size.toString())

                if (pending.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    rowIds.forEach { id -> views.setViewVisibility(id, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    rowIds.forEachIndexed { index, viewId ->
                        val item = pending.getOrNull(index)
                        if (item == null) {
                            views.setViewVisibility(viewId, View.GONE)
                        } else {
                            val badge = when (item.priority) {
                                TaskPriority.URGENT -> "!!"
                                TaskPriority.HIGH -> "!"
                                TaskPriority.MEDIUM -> "•"
                                TaskPriority.LOW -> "◦"
                            }
                            views.setViewVisibility(viewId, View.VISIBLE)
                            views.setTextViewText(viewId, "$badge ${item.title}")
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
