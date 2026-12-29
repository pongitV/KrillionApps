package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed class ScheduleWidgetRow {
    data class DayHeader(val date: LocalDate, val label: String) : ScheduleWidgetRow()
    data class EventRow(val event: CalendarWidgetEvent) : ScheduleWidgetRow()
}

class CalendarScheduleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        return CalendarScheduleRemoteViewsFactory(applicationContext, widgetId)
    }
}

private class CalendarScheduleRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {
    private var rows: List<ScheduleWidgetRow> = emptyList()
    private var showMeta: Boolean = true
    private var primaryColor: Int = 0xFFFFFFFF.toInt()
    private var secondaryColor: Int = 0xFFCBD5E1.toInt()
    private var accentColor: Int = 0xFFFF6D1A.toInt()

    override fun onCreate() {
        onDataSetChanged()
    }

    override fun onDataSetChanged() {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "next_7_days")
        val palette = KrillionWidgetRemoteHelper.resolvePalette(cfg)
        showMeta = cfg.showMeta
        primaryColor = palette.primaryText
        secondaryColor = palette.secondaryText
        accentColor = palette.accentText

        val today = LocalDate.now()
        val end = CalendarWidgetDataLoader.endDateForMode(today, cfg.mode)
        val events = CalendarWidgetDataLoader.loadEventsInRange(context, today, end, limit = 120)
        val dayFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
        val todayLabel = context.getString(R.string.countdown_today)
        val tomorrowLabel = context.getString(R.string.countdown_tomorrow)

        val grouped = events.groupBy { it.date }.toSortedMap()
        val built = mutableListOf<ScheduleWidgetRow>()
        grouped.forEach { (date, list) ->
            val formatted = date.format(dayFmt).replaceFirstChar { it.titlecase(Locale.getDefault()) }
            val header = when (date) {
                today -> "$todayLabel • $formatted"
                today.plusDays(1) -> "$tomorrowLabel • $formatted"
                else -> formatted
            }
            built += ScheduleWidgetRow.DayHeader(date, header)
            list.forEach { ev -> built += ScheduleWidgetRow.EventRow(ev) }
        }
        rows = built
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = rows.getOrNull(position) ?: return null
        return when (row) {
            is ScheduleWidgetRow.DayHeader -> {
                RemoteViews(context.packageName, R.layout.widget_calendar_schedule_header_item).apply {
                    setTextViewText(R.id.cal_sched_day_header, row.label)
                    setTextColor(
                        R.id.cal_sched_day_header,
                        if (row.date == LocalDate.now()) accentColor else secondaryColor,
                    )
                    val fill = Intent().putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, row.date.toEpochDay())
                    setOnClickFillInIntent(R.id.cal_sched_day_header, fill)
                }
            }
            is ScheduleWidgetRow.EventRow -> {
                val ev = row.event
                val allDay = context.getString(R.string.all_day_label)
                val timeStr = CalendarWidgetDataLoader.formatTimeRange(ev, allDay)
                val meta = if (ev.location.isNotBlank()) "$timeStr • ${ev.location}" else timeStr
                RemoteViews(context.packageName, R.layout.widget_calendar_schedule_event_item).apply {
                    setInt(R.id.cal_sched_color_bar, "setColorFilter", CalendarWidgetDataLoader.colorForIndex(ev.colorIndex))
                    setTextViewText(R.id.cal_sched_event_title, ev.title)
                    setTextColor(R.id.cal_sched_event_title, primaryColor)
                    if (showMeta) {
                        setViewVisibility(R.id.cal_sched_event_meta, View.VISIBLE)
                        setTextViewText(R.id.cal_sched_event_meta, meta)
                        setTextColor(R.id.cal_sched_event_meta, secondaryColor)
                    } else {
                        setViewVisibility(R.id.cal_sched_event_meta, View.GONE)
                    }
                    val fill = Intent().putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, ev.date.toEpochDay())
                    setOnClickFillInIntent(R.id.cal_sched_event_root, fill)
                }
            }
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 2
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
