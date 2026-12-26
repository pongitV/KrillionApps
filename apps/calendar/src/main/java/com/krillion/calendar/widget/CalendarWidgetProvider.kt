package com.krillion.calendar.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.calendar.model.CalendarDatabase
import com.krillion.calendar.model.CalendarJsonCodec
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarWidgetProvider : AppWidgetProvider() {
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
        private const val DB_FILE_NAME = "krillion_calendar_db.json"

        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { CalendarJsonCodec.decode(raw) }.getOrNull()
            } ?: CalendarDatabase()

            val today = LocalDate.now().toEpochDay()
            val maxDay = if (mode == "today") today else today + 7
            val fmt = DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())

            val localUpcoming = db.events.filter { it.dateEpochDay in today..maxDay }
                .toMutableList()

            val hasRead = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasRead) {
                runCatching {
                    val startMs = LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val endMs = LocalDate.ofEpochDay(maxDay + 1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val builder = android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon()
                    android.content.ContentUris.appendId(builder, startMs)
                    android.content.ContentUris.appendId(builder, endMs)
                    val proj = arrayOf(
                        android.provider.CalendarContract.Instances.TITLE,
                        android.provider.CalendarContract.Instances.BEGIN,
                        android.provider.CalendarContract.Instances.ALL_DAY,
                    )
                    context.contentResolver.query(
                        builder.build(),
                        proj,
                        null,
                        null,
                        "${android.provider.CalendarContract.Instances.BEGIN} ASC",
                    )?.use { c ->
                        var count = 0
                        val zone = java.time.ZoneId.systemDefault()
                        while (c.moveToNext() && count < 12) {
                            val title = c.getString(0).orEmpty().ifBlank { "Event" }
                            val begin = c.getLong(1)
                            val allDay = c.getInt(2) == 1
                            val zdt = java.time.Instant.ofEpochMilli(begin).atZone(if (allDay) java.time.ZoneOffset.UTC else zone)
                            localUpcoming += com.krillion.calendar.model.CalendarEvent(
                                id = "sys_${count}_$begin",
                                title = title,
                                dateEpochDay = zdt.toLocalDate().toEpochDay(),
                                startMinute = zdt.hour * 60 + zdt.minute,
                                endMinute = zdt.hour * 60 + zdt.minute,
                                allDay = allDay,
                            )
                            count++
                        }
                    }
                }
            }

            val sorted = localUpcoming
                .distinctBy { "${it.title}|${it.dateEpochDay}|${it.startMinute}" }
                .sortedWith(compareBy({ it.dateEpochDay }, { it.startMinute }))
            val rows = sorted.map { ev ->
                val dateLabel = LocalDate.ofEpochDay(ev.dateEpochDay).format(fmt)
                val timeLabel = if (ev.allDay) {
                    "All day"
                } else {
                    String.format(Locale.US, "%02d:%02d", ev.startMinute / 60, ev.startMinute % 60)
                }
                ev.title to "$dateLabel • $timeLabel"
            }
            return sorted.size to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = count.toString(),
                emptyText = context.getString(R.string.widget_calendar_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, CalendarWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "week")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
