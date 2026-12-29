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

class CalendarEventsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        return CalendarEventsRemoteViewsFactory(applicationContext, widgetId)
    }
}

private class CalendarEventsRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {
    private var events: List<CalendarWidgetEvent> = emptyList()
    private var showMeta: Boolean = true
    private var primaryColor: Int = 0xFFFFFFFF.toInt()
    private var secondaryColor: Int = 0xFFCBD5E1.toInt()
    private var accentColor: Int = 0xFFFF6D1A.toInt()

    override fun onCreate() {
        onDataSetChanged()
    }

    override fun onDataSetChanged() {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "week")
        val palette = KrillionWidgetRemoteHelper.resolvePalette(cfg)
        showMeta = cfg.showMeta
        primaryColor = palette.primaryText
        secondaryColor = palette.secondaryText
        accentColor = palette.accentText

        val today = LocalDate.now()
        val end = CalendarWidgetDataLoader.endDateForMode(today, cfg.mode)
        events = CalendarWidgetDataLoader.loadEventsInRange(context, today, end, limit = 100)
    }

    override fun onDestroy() {
        events = emptyList()
    }

    override fun getCount(): Int = events.size

    override fun getViewAt(position: Int): RemoteViews? {
        val ev = events.getOrNull(position) ?: return null
        val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
        val monthShort = ev.date.format(monthFmt).replace(".", "").uppercase(Locale.getDefault()).take(3)
        val allDay = context.getString(R.string.all_day_label)
        val timeRange = CalendarWidgetDataLoader.formatTimeRange(ev, allDay)
        val meta = if (ev.location.isNotBlank()) "$timeRange • ${ev.location}" else timeRange

        return RemoteViews(context.packageName, R.layout.widget_calendar_event_row).apply {
            setTextViewText(R.id.cal_ev_row_day, ev.date.dayOfMonth.toString())
            setTextColor(R.id.cal_ev_row_day, if (ev.date == LocalDate.now()) accentColor else primaryColor)
            setTextViewText(R.id.cal_ev_row_month, monthShort)
            setTextColor(R.id.cal_ev_row_month, secondaryColor)
            setInt(R.id.cal_ev_row_dot, "setColorFilter", CalendarWidgetDataLoader.colorForIndex(ev.colorIndex))
            setTextViewText(R.id.cal_ev_row_title, ev.title)
            setTextColor(R.id.cal_ev_row_title, primaryColor)
            if (showMeta) {
                setViewVisibility(R.id.cal_ev_row_sub, View.VISIBLE)
                setTextViewText(R.id.cal_ev_row_sub, meta)
                setTextColor(R.id.cal_ev_row_sub, secondaryColor)
            } else {
                setViewVisibility(R.id.cal_ev_row_sub, View.GONE)
            }
            val fill = Intent().putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, ev.date.toEpochDay())
            setOnClickFillInIntent(R.id.cal_ev_row_root, fill)
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
