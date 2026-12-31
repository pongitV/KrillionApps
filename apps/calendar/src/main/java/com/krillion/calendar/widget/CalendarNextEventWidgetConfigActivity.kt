package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarNextEventWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.widget_calendar_next_label)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val now = LocalDateTime.now()
        val nextPair = CalendarWidgetDataLoader.loadNextUpcomingEvent(context, now)
        val allDay = context.getString(R.string.all_day_label)
        val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
        return KrillionWidgetPreviewData(
            headerTitle = config.titleOverride.ifBlank { defaultTitle },
            badgeText = nextPair?.second.orEmpty(),
            heroValue = nextPair?.first?.title ?: context.getString(R.string.widget_calendar_empty),
            heroSubtitle = nextPair?.first?.let {
                "${it.date.format(dateFmt)} • ${CalendarWidgetDataLoader.formatTimeRange(it, allDay)}"
            } ?: context.getString(R.string.widget_calendar_next_empty_sub),
            actions = listOf(context.getString(R.string.btn_today), "+ ${context.getString(R.string.cd_add_event)}"),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CalendarNextEventWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
