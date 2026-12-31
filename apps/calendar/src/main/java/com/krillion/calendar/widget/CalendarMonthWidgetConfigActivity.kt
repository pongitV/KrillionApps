package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarMonthWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.widget_calendar_month_label)

    override val showMaxItemsSlider: Boolean = false

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("month", getString(R.string.widget_calendar_month_label)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val ym = YearMonth.now()
        val label = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }
        val count = CalendarWidgetDataLoader.loadMonthEventCounts(context, ym).values.sum()
        return KrillionWidgetPreviewData(
            headerTitle = config.titleOverride.ifBlank { label },
            badgeText = "$count",
            rows = listOf(
                "S  M  T  W  T  F  S" to "1  2  3  4  5  6  7",
                "8  9  10 11 12 13 14" to "15 16 17 18 19 20 21",
                "22 23 24 25 26 27 28" to "29 30 31",
            ),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CalendarMonthWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
