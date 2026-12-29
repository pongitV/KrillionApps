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
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.time.LocalDate

class CalendarScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "next_7_days")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "next_7_days")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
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
            val views = RemoteViews(context.packageName, R.layout.widget_calendar_schedule)
            KrillionWidgetRemoteHelper.applyChrome(context, views, config, metrics, palette)

            val today = LocalDate.now()
            val endDate = CalendarWidgetDataLoader.endDateForMode(today, config.mode)
            val count = CalendarWidgetDataLoader.loadEventsInRange(context, today, endDate).size

            views.setTextViewText(R.id.cal_schedule_title, config.titleOverride.ifBlank { context.getString(R.string.widget_calendar_schedule_label) })
            views.setTextColor(R.id.cal_schedule_title, palette.primaryText)
            views.setTextViewText(R.id.cal_schedule_badge, count.toString())
            views.setTextColor(R.id.cal_schedule_badge, palette.accentText)
            views.setTextColor(R.id.cal_schedule_add, palette.accentText)
            views.setTextColor(R.id.cal_schedule_empty, palette.secondaryText)

            val rootIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 31 + 1)
            views.setOnClickPendingIntent(R.id.cal_schedule_header, rootIntent)

            val addIntent = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, appWidgetId * 31 + 2) {
                putExtra(MainActivity.EXTRA_CREATE_EVENT, true)
                putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, today.toEpochDay())
            }
            views.setOnClickPendingIntent(R.id.cal_schedule_add, addIntent)

            val serviceIntent = Intent(context, CalendarScheduleWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.cal_schedule_list_view, serviceIntent)
            views.setEmptyView(R.id.cal_schedule_list_view, R.id.cal_schedule_empty)

            val clickTemplate = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingTemplate = PendingIntent.getActivity(
                context,
                appWidgetId * 31 + 3,
                clickTemplate,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            views.setPendingIntentTemplate(R.id.cal_schedule_list_view, pendingTemplate)

            manager.updateAppWidget(appWidgetId, views)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.cal_schedule_list_view)
        }
    }
}
