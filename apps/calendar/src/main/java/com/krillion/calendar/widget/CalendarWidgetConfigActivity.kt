package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData

class CalendarWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("week", getString(R.string.widget_calendar_mode_week)),
            KrillionWidgetModeOption("today", getString(R.string.widget_calendar_mode_today)),
        )

    override fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (count, rows) = CalendarWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = count.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_calendar_empty) to ""),
        )
    }

    override fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CalendarWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
