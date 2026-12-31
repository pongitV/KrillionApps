package com.krillion.clock.widget

import android.appwidget.AppWidgetManager
import com.krillion.core.common.KrillionWidgetProvider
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
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ClockWidgetProvider : KrillionWidgetProvider("alarm", Companion::renderWidget) {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        private const val DB_FILE_NAME = "krillion_clock_db.json"

        data class ClockWidgetInfo(
            val badgeText: String,
            val subtitle: String,
            val extras: List<String>,
            val badgeIconRes: Int? = null,
        )

        fun loadClockInfo(context: Context, mode: String): ClockWidgetInfo {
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
                ClockWidgetInfo(
                    badgeText = if (nextAlarm != null) String.format(Locale.US, "%02d:%02d", nextAlarm.hour, nextAlarm.minute) else "",
                    subtitle = worldLines.firstOrNull() ?: alarmLabel,
                    extras = worldLines.drop(1),
                    badgeIconRes = if (nextAlarm != null) DesignR.drawable.ic_kw_alarm else null,
                )
            } else {
                ClockWidgetInfo(
                    badgeText = context.getString(R.string.app_name),
                    subtitle = alarmLabel,
                    extras = worldLines.take(2),
                    badgeIconRes = null,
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
            val info = loadClockInfo(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            KrillionWidgetRemoteHelper.renderClockWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                badgeText = info.badgeText,
                subtitleText = info.subtitle,
                extraLines = info.extras,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
                badgeIconRes = info.badgeIconRes,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            KrillionWidgetProvider.enqueue {
                ids.forEach { id ->
                    val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "alarm")
                    renderWidget(context, manager, id, cfg)
                }
            }
        }
    }
}
