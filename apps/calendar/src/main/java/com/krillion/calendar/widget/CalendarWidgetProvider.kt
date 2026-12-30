package com.krillion.calendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.core.common.KrillionTasksCalendarContract
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == KrillionTasksCalendarContract.ACTION_TASKS_CHANGED) {
            CalendarWidgetUpdater.updateAll(context)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "week")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "week")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val today = LocalDate.now()
            val end = CalendarWidgetDataLoader.endDateForMode(today, mode)
            val events = CalendarWidgetDataLoader.loadEventsInRange(context, today, end, limit = 100)
            val fmt = DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())
            val allDay = context.getString(R.string.all_day_label)
            val rows = events.map { ev ->
                ev.title to "${ev.date.format(fmt)} • ${CalendarWidgetDataLoader.formatTimeRange(ev, allDay)}"
            }
            return events.size to rows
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
            val views = RemoteViews(context.packageName, R.layout.widget_calendar_events_list)
            KrillionWidgetRemoteHelper.applyChrome(context, views, config, metrics, palette)

            val today = LocalDate.now()
            val end = CalendarWidgetDataLoader.endDateForMode(today, config.mode)
            val count = CalendarWidgetDataLoader.loadEventsInRange(context, today, end, limit = 100).size

            views.setTextViewText(R.id.cal_events_title, config.titleOverride.ifBlank { context.getString(R.string.widget_calendar_label) })
            views.setTextColor(R.id.cal_events_title, palette.primaryText)
            views.setTextViewText(R.id.cal_events_badge, count.toString())
            views.setTextColor(R.id.cal_events_badge, palette.accentText)
            views.setTextColor(R.id.cal_events_add, palette.accentText)
            views.setTextColor(R.id.cal_events_empty, palette.secondaryText)

            val rootIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 29 + 1)
            views.setOnClickPendingIntent(R.id.cal_events_header, rootIntent)

            val addIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 29 + 2) {
                putExtra(MainActivity.EXTRA_CREATE_EVENT, true)
                putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, today.toEpochDay())
            }
            views.setOnClickPendingIntent(R.id.cal_events_add, addIntent)

            val serviceIntent = Intent(context, CalendarEventsWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.cal_events_list_view, serviceIntent)
            views.setEmptyView(R.id.cal_events_list_view, R.id.cal_events_empty)

            val clickTemplate = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingTemplate = PendingIntent.getActivity(
                context,
                appWidgetId * 29 + 3,
                clickTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.cal_events_list_view, pendingTemplate)

            manager.updateAppWidget(appWidgetId, views)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.cal_events_list_view)
        }

        fun requestUpdate(context: Context) {
            CalendarWidgetUpdater.updateAll(context)
        }
    }
}
