package com.krillion.tasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.tasks.MainActivity
import com.krillion.tasks.R
import com.krillion.tasks.model.TaskItem
import java.time.LocalDate

class TasksWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        return TasksBarsRemoteViewsFactory(applicationContext, widgetId)
    }
}

private class TasksBarsRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {
    private var tasks: List<TaskItem> = emptyList()
    private var listNames: Map<String, String> = emptyMap()
    private var showMeta: Boolean = true
    private var isLightBg: Boolean = false
    private var primaryColor: Int = Color.WHITE
    private var secondaryColor: Int = Color.rgb(203, 213, 225)
    private var accentColor: Int = Color.rgb(255, 109, 26)

    override fun onCreate() {
        onDataSetChanged()
    }

    override fun onDataSetChanged() {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "all")
        val palette = KrillionWidgetRemoteHelper.resolvePalette(cfg)
        showMeta = cfg.showMeta
        isLightBg = cfg.bgOpacityPct >= 45 && KrillionWidgetConfigStore.isLightColorHex(cfg.bgColorHex)
        primaryColor = palette.primaryText
        secondaryColor = palette.secondaryText
        accentColor = palette.accentText

        val loaded = TasksWidgetProvider.loadWidgetTasks(context, cfg.mode)
        tasks = loaded.first
        listNames = loaded.second
    }

    override fun onDestroy() {
        tasks = emptyList()
        listNames = emptyMap()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews? {
        val task = tasks.getOrNull(position) ?: return null
        val today = LocalDate.now().toEpochDay()
        val todayLabel = context.getString(R.string.widget_tasks_today)
        val overdueLabel = context.getString(R.string.widget_tasks_overdue)
        val (pillText, isOverdue) = TasksWidgetProvider.formatDuePill(
            dueEpochDay = task.dueDateEpochDay,
            todayEpochDay = today,
            todayLabel = todayLabel,
            overdueLabel = overdueLabel,
        )

        val metaParts = mutableListOf<String>()
        task.listId?.let { id -> listNames[id]?.takeIf { it.isNotBlank() }?.let { metaParts += it } }
        if (task.subtasks.isNotEmpty()) {
            val done = task.subtasks.count { it.completed }
            metaParts += "$done/${task.subtasks.size}"
        }
        val metaText = if (metaParts.isNotEmpty()) {
            metaParts.joinToString(" • ")
        } else {
            task.priority.name.lowercase().replaceFirstChar { it.uppercase() }
        }

        val barTint = if (isLightBg) Color.BLACK else Color.WHITE
        val barAlpha = if (isLightBg) 22 else 28

        return RemoteViews(context.packageName, R.layout.widget_task_bar_item).apply {
            setInt(R.id.task_bar_bg, "setColorFilter", barTint)
            setInt(R.id.task_bar_bg, "setImageAlpha", barAlpha)
            setInt(R.id.task_bar_stripe, "setColorFilter", TasksWidgetProvider.priorityBarColor(task.priority))
            setTextViewText(R.id.task_bar_title, task.title)
            setTextColor(R.id.task_bar_title, primaryColor)
            if (showMeta) {
                setViewVisibility(R.id.task_bar_meta, View.VISIBLE)
                setTextViewText(R.id.task_bar_meta, metaText)
                setTextColor(R.id.task_bar_meta, secondaryColor)
            } else {
                setViewVisibility(R.id.task_bar_meta, View.GONE)
            }
            if (pillText.isNotEmpty()) {
                setViewVisibility(R.id.task_bar_pill, View.VISIBLE)
                setTextViewText(R.id.task_bar_pill, pillText)
                setTextColor(
                    R.id.task_bar_pill,
                    when {
                        isOverdue -> Color.rgb(239, 68, 68)
                        task.dueDateEpochDay == today -> accentColor
                        else -> secondaryColor
                    },
                )
            } else {
                setViewVisibility(R.id.task_bar_pill, View.GONE)
            }
            val fill = Intent().putExtra(MainActivity.EXTRA_OPEN_TASK_ID, task.id)
            setOnClickFillInIntent(R.id.task_bar_root, fill)
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
