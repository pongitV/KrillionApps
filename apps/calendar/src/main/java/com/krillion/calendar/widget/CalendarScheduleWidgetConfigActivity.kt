package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarScheduleWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.widget_calendar_schedule_label)

    override val showMaxItemsSlider: Boolean = false

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("next_7_days", getString(R.string.widget_calendar_mode_week)),
            KrillionWidgetModeOption("next_14_days", getString(R.string.widget_calendar_mode_14d)),
            KrillionWidgetModeOption("next_30_days", getString(R.string.widget_calendar_mode_30d)),
            KrillionWidgetModeOption("today", getString(R.string.widget_calendar_mode_today)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val today = LocalDate.now()
        val end = CalendarWidgetDataLoader.endDateForMode(today, config.mode)
        val events = CalendarWidgetDataLoader.loadEventsInRange(context, today, end, limit = 12)
        val fmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
        val allDay = context.getString(R.string.all_day_label)
        val rows = events.take(5).map { ev ->
            ev.title to "${ev.date.format(fmt)} • ${CalendarWidgetDataLoader.formatTimeRange(ev, allDay)}"
        }
        return KrillionWidgetPreviewData(
            headerTitle = config.titleOverride.ifBlank { defaultTitle },
            badgeText = events.size.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_calendar_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CalendarScheduleWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
