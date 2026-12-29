package com.krillion.calendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.calendar.model.CalendarEngine
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class CalendarMonthWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        when (intent.action) {
            ACTION_PREV_MONTH -> {
                adjustMonthOffset(context, appWidgetId, -1)
                refreshSingle(context, appWidgetId)
            }
            ACTION_NEXT_MONTH -> {
                adjustMonthOffset(context, appWidgetId, +1)
                refreshSingle(context, appWidgetId)
            }
            ACTION_RESET_MONTH -> {
                setMonthOffset(context, appWidgetId, 0)
                refreshSingle(context, appWidgetId)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "month")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "month")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
        val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { prefs.remove(offsetKey(it)) }
        prefs.apply()
    }

    companion object {
        const val ACTION_PREV_MONTH = "com.krillion.calendar.widget.ACTION_PREV_MONTH"
        const val ACTION_NEXT_MONTH = "com.krillion.calendar.widget.ACTION_NEXT_MONTH"
        const val ACTION_RESET_MONTH = "com.krillion.calendar.widget.ACTION_RESET_MONTH"
        private const val STATE_PREFS = "krillion_calendar_month_widget_state"

        private fun offsetKey(appWidgetId: Int) = "offset_$appWidgetId"

        private fun getMonthOffset(context: Context, appWidgetId: Int): Int =
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE).getInt(offsetKey(appWidgetId), 0)

        private fun setMonthOffset(context: Context, appWidgetId: Int, value: Int) {
            context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(offsetKey(appWidgetId), value.coerceIn(-24, 24))
                .apply()
        }

        private fun adjustMonthOffset(context: Context, appWidgetId: Int, delta: Int) {
            setMonthOffset(context, appWidgetId, getMonthOffset(context, appWidgetId) + delta)
        }

        private fun refreshSingle(context: Context, appWidgetId: Int) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "month")
            renderWidget(context, mgr, appWidgetId, cfg)
        }

        private fun resolveCellIds(context: Context): IntArray {
            val res = context.resources
            val pkg = context.packageName
            return IntArray(42) { idx -> res.getIdentifier("cal_cell_$idx", "id", pkg) }
        }

        private fun resolveDayTextIds(context: Context): IntArray {
            val res = context.resources
            val pkg = context.packageName
            return IntArray(42) { idx -> res.getIdentifier("cal_day_$idx", "id", pkg) }
        }

        private fun resolveDotIds(context: Context): IntArray {
            val res = context.resources
            val pkg = context.packageName
            return IntArray(42) { idx -> res.getIdentifier("cal_dot_$idx", "id", pkg) }
        }

        private fun resolveWeekdayIds(context: Context): IntArray {
            val res = context.resources
            val pkg = context.packageName
            return IntArray(7) { idx -> res.getIdentifier("cal_wk_$idx", "id", pkg) }
        }

        private fun broadcastIntent(context: Context, action: String, appWidgetId: Int, requestCode: Int): PendingIntent {
            val intent = Intent(context, CalendarMonthWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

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
            val views = RemoteViews(context.packageName, R.layout.widget_calendar_month)
            KrillionWidgetRemoteHelper.applyChrome(context, views, config, metrics, palette)

            val offset = getMonthOffset(context, appWidgetId)
            val today = LocalDate.now()
            val visibleMonth = YearMonth.from(today).plusMonths(offset.toLong())
            val grid = CalendarEngine.buildMonthGrid(visibleMonth, DayOfWeek.SUNDAY)
            val counts = CalendarWidgetDataLoader.loadMonthEventCounts(context, visibleMonth)

            val monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
            val monthLabel = visibleMonth.format(monthFmt).replaceFirstChar { it.titlecase(Locale.getDefault()) }
            views.setTextViewText(R.id.cal_month_title, config.titleOverride.ifBlank { monthLabel })
            views.setTextColor(R.id.cal_month_title, palette.primaryText)
            views.setTextColor(R.id.cal_month_prev, palette.secondaryText)
            views.setTextColor(R.id.cal_month_next, palette.secondaryText)
            views.setTextColor(R.id.cal_month_add, palette.accentText)

            views.setOnClickPendingIntent(
                R.id.cal_month_prev,
                broadcastIntent(context, ACTION_PREV_MONTH, appWidgetId, appWidgetId * 100 + 1),
            )
            views.setOnClickPendingIntent(
                R.id.cal_month_next,
                broadcastIntent(context, ACTION_NEXT_MONTH, appWidgetId, appWidgetId * 100 + 2),
            )
            views.setOnClickPendingIntent(
                R.id.cal_month_title,
                broadcastIntent(context, ACTION_RESET_MONTH, appWidgetId, appWidgetId * 100 + 3),
            )
            views.setOnClickPendingIntent(
                R.id.cal_month_add,
                KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                    context = context,
                    targetClass = MainActivity::class.java,
                    requestCode = appWidgetId * 100 + 4,
                ) {
                    putExtra(MainActivity.EXTRA_CREATE_EVENT, true)
                    putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, today.toEpochDay())
                },
            )

            val weekdayIds = resolveWeekdayIds(context)
            val locale = Locale.getDefault()
            for (i in 0 until 7) {
                val dow = DayOfWeek.SUNDAY.plus(i.toLong())
                val id = weekdayIds[i]
                if (id != 0) {
                    views.setTextViewText(id, dow.getDisplayName(TextStyle.NARROW, locale).uppercase(locale))
                    views.setTextColor(id, palette.secondaryText)
                }
            }

            val cellIds = resolveCellIds(context)
            val dayTextIds = resolveDayTextIds(context)
            val dotIds = resolveDotIds(context)
            val mutedText = Color.argb(
                120,
                Color.red(palette.secondaryText),
                Color.green(palette.secondaryText),
                Color.blue(palette.secondaryText),
            )

            for (i in 0 until 42) {
                val date = grid[i]
                val inMonth = date.month == visibleMonth.month
                val isToday = date == today
                val evCount = counts[date] ?: 0
                val dayTextId = dayTextIds[i]
                val dotId = dotIds[i]
                val cellId = cellIds[i]

                if (dayTextId != 0) {
                    views.setTextViewText(dayTextId, date.dayOfMonth.toString())
                    views.setTextColor(
                        dayTextId,
                        when {
                            isToday -> Color.WHITE
                            inMonth -> palette.primaryText
                            else -> mutedText
                        },
                    )
                    views.setInt(
                        dayTextId,
                        "setBackgroundResource",
                        if (isToday) R.drawable.cal_widget_day_today_bg else 0,
                    )
                }
                if (dotId != 0) {
                    if (evCount > 0 && config.showMeta) {
                        views.setViewVisibility(dotId, View.VISIBLE)
                        views.setTextViewText(dotId, if (evCount > 2) "••" else "•")
                        views.setTextColor(dotId, palette.accentText)
                    } else {
                        views.setViewVisibility(dotId, View.INVISIBLE)
                    }
                }
                if (cellId != 0) {
                    views.setOnClickPendingIntent(
                        cellId,
                        KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                            context = context,
                            targetClass = MainActivity::class.java,
                            requestCode = appWidgetId * 100 + 10 + i,
                        ) {
                            putExtra(MainActivity.EXTRA_OPEN_DATE_EPOCH_DAY, date.toEpochDay())
                        },
                    )
                }
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
