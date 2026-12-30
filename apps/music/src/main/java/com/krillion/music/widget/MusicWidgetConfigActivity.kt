package com.krillion.music.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.music.R

class MusicWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (title, artist, badge) = MusicWidgetProvider.loadStatus(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = badge,
            heroValue = title,
            heroSubtitle = artist,
            actions = listOf("|<", "> / ||", ">|"),
        )
    }

    override fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        MusicWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
