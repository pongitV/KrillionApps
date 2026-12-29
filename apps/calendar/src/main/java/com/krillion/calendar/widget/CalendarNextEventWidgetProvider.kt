package com.krillion.calendar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarNextEventWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "next_event")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "next_event")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val todayCount = CalendarWidgetDataLoader.loadEventsInRange(context, today, today).size
            val weekCount = CalendarWidgetDataLoader.loadEventsInRange(context, today, today.plusDays(6)).size
            val nextPair = CalendarWidgetDataLoader.loadNextUpcomingEvent(context, now)

            val allDayLabel = context.getString(R.string.all_day_label)
            val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
            val heroValue = nextPair?.first?.title ?: context.getString(R.string.widget_calendar_empty)
            val badgeText = nextPair?.second ?: ""
            val heroSub = nextPair?.first?.let { ev ->
                val timePart = CalendarWidgetDataLoader.formatTimeRange(ev, allDayLabel)
                val datePart = ev.date.format(dateFmt)
                if (ev.location.isNotBlank()) "$datePart • $timePart • ${ev.location}" else "$datePart • $timePart"
            } ?: context.getString(R.string.widget_calendar_next_empty_sub)

            val openTargetDate = nextPair?.first?.date ?: today
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                context = context,
                targetClass = MainActivity::class.java,
                requestCode = appWidgetId * 37 + 1,
            ) {
                putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, openTargetDate.toEpochDay())
            }
            val todayClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                context = context,
                targetClass = MainActivity::class.java,
                requestCode = appWidgetId * 37 + 2,
            ) {
                putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, today.toEpochDay())
            }
            val addClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                context = context,
                targetClass = MainActivity::class.java,
                requestCode = appWidgetId * 37 + 3,
            ) {
                putExtra(MainActivity.EXTRA_CREATE_EVENT, true)
                putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, today.toEpochDay())
            }

            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.widget_calendar_next_label),
                badgeText = badgeText,
                heroValue = heroValue,
                heroSubtitle = heroSub,
                metricsTriple = listOf(
                    context.getString(R.string.btn_today) to todayCount.toString(),
                    context.getString(R.string.tab_week) to weekCount.toString(),
                ),
                actions = listOf(
                    context.getString(R.string.btn_today) to todayClick,
                    "+ ${context.getString(R.string.cd_add_event)}" to addClick,
                ),
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }
    }
}
