package com.krillion.clock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.clock.MainActivity
import com.krillion.clock.R
import com.krillion.clock.model.ClockDatabase
import com.krillion.clock.model.ClockJsonCodec
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "alarm")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "alarm")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_clock_db.json"

        fun loadClockInfo(context: Context, mode: String): Triple<String, String, List<String>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { ClockJsonCodec.decode(raw) }.getOrNull()
            } ?: ClockDatabase()

            val nextAlarm = db.alarms.filter { it.enabled }
                .minWithOrNull(compareBy({ it.hour }, { it.minute }))
            val alarmLabel = if (nextAlarm != null) {
                val timeStr = String.format(Locale.US, "%02d:%02d", nextAlarm.hour, nextAlarm.minute)
                if (nextAlarm.label.isNotBlank()) "$timeStr • ${nextAlarm.label}" else timeStr
            } else {
                context.getString(R.string.widget_clock_no_alarm)
            }

            val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
            val worldLines = db.worldClocks.take(2).mapNotNull { entry ->
                runCatching {
                    val now = ZonedDateTime.now(ZoneId.of(entry.zoneId))
                    "${entry.cityLabel}: ${now.format(fmt)}"
                }.getOrNull()
            }

            return if (mode == "world") {
                Triple(
                    if (nextAlarm != null) String.format(Locale.US, "⏰ %02d:%02d", nextAlarm.hour, nextAlarm.minute) else "",
                    worldLines.firstOrNull() ?: alarmLabel,
                    worldLines.drop(1),
                )
            } else {
                Triple(
                    context.getString(R.string.app_name),
                    alarmLabel,
                    worldLines.take(2),
                )
            }
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (badge, sub, extras) = loadClockInfo(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderClockWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                badgeText = badge,
                subtitleText = sub,
                extraLines = extras,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "alarm")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
