package com.krillion.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.music.MainActivity
import com.krillion.music.R
import com.krillion.music.service.MusicPlaybackController

class MusicWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV -> {
                MusicPlaybackController.onStepPrevious?.invoke()
                requestUpdate(context)
            }
            ACTION_TOGGLE -> {
                if (MusicPlaybackController.currentTrack.value == null) {
                    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                        context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                } else {
                    MusicPlaybackController.togglePlayPause()
                }
                requestUpdate(context)
            }
            ACTION_NEXT -> {
                MusicPlaybackController.onStepNext?.invoke()
                requestUpdate(context)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "player")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "player")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        const val ACTION_PREV = "com.krillion.music.widget.ACTION_PREV"
        const val ACTION_TOGGLE = "com.krillion.music.widget.ACTION_TOGGLE"
        const val ACTION_NEXT = "com.krillion.music.widget.ACTION_NEXT"

        private fun broadcastIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java).apply { this.action = action }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        data class MusicWidgetStatus(
            val title: String,
            val artist: String,
            val badgeText: String,
            val badgeIconRes: Int?,
            val isPlaying: Boolean,
        )

        fun loadStatus(context: Context): MusicWidgetStatus {
            val track = MusicPlaybackController.currentTrack.value
            val isPlaying = MusicPlaybackController.isPlaying.value
            val title = track?.title ?: context.getString(R.string.widget_music_idle)
            val artist = track?.let { "${it.artist} • ${it.album}" } ?: context.getString(R.string.app_name)
            val badgeText = if (track == null) context.getString(R.string.widget_music_ready) else ""
            val badgeIconRes = if (track == null) {
                null
            } else if (isPlaying) {
                DesignR.drawable.ic_kw_play
            } else {
                DesignR.drawable.ic_kw_pause
            }
            return MusicWidgetStatus(title, artist, badgeText, badgeIconRes, isPlaying)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val status = loadStatus(context)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java)
            val actionIcons = listOf(
                DesignR.drawable.ic_kw_skip_prev to broadcastIntent(context, ACTION_PREV, 301),
                (if (status.isPlaying) DesignR.drawable.ic_kw_pause else DesignR.drawable.ic_kw_play) to broadcastIntent(context, ACTION_TOGGLE, 302),
                DesignR.drawable.ic_kw_skip_next to broadcastIntent(context, ACTION_NEXT, 303),
            )
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = status.badgeText,
                badgeIconRes = status.badgeIconRes,
                heroValue = status.title,
                heroSubtitle = status.artist,
                actions = emptyList(),
                actionIcons = actionIcons,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "player")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
