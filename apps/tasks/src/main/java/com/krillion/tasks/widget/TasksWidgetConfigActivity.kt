package com.krillion.tasks.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.tasks.R

class TasksWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("all", getString(R.string.widget_tasks_mode_all)),
            KrillionWidgetModeOption("priority", getString(R.string.widget_tasks_mode_priority)),
            KrillionWidgetModeOption("today", getString(R.string.widget_tasks_mode_today)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (count, rows) = TasksWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = count.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        TasksWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
