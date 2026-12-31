package com.krillion.music.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.music.R

class MusicWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val status = MusicWidgetProvider.loadStatus(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = status.badgeText,
            badgeIconRes = status.badgeIconRes,
            heroValue = status.title,
            heroSubtitle = status.artist,
            actions = emptyList(),
            actionIconRes = listOf(
                DesignR.drawable.ic_kw_skip_prev,
                if (status.isPlaying) DesignR.drawable.ic_kw_pause else DesignR.drawable.ic_kw_play,
                DesignR.drawable.ic_kw_skip_next,
            ),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        MusicWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
