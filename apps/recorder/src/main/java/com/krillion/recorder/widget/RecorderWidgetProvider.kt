package com.krillion.recorder.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.recorder.MainActivity
import com.krillion.recorder.R
import com.krillion.recorder.data.RecorderRepository
import com.krillion.recorder.model.CapturePhase
import com.krillion.recorder.service.RecorderService

class RecorderWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recorder")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "recorder")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val live = RecorderService.liveState.value
            val activeEntries = RecorderRepository.getInstance(context).database.value.entries
                .filter { it.trashedAtMillis == null }
            val totalMs = activeEntries.sumOf { it.durationMs }
            val hero = when (live.phase) {
                CapturePhase.RECORDING -> context.getString(R.string.status_recording)
                CapturePhase.PAUSED -> context.getString(R.string.status_paused)
                CapturePhase.IDLE -> activeEntries.size.toString()
            }
            val sub = if (live.phase == CapturePhase.IDLE) {
                context.getString(R.string.widget_recorder_recordings)
            } else {
                KrillionFormatters.formatDurationMs(live.elapsedMs)
            }
            val metrics = listOf(
                context.getString(R.string.widget_recorder_recordings) to activeEntries.size.toString(),
                context.getString(R.string.widget_recorder_duration) to KrillionFormatters.formatDurationMs(totalMs),
            )
            return Triple(hero, sub, metrics)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, metrics) = loadSummary(context)
            val openApp = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 601)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_recorder_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = metrics,
                actions = listOf(context.getString(R.string.widget_recorder_act_open) to openApp),
                rootClick = openApp,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, RecorderWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recorder")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
