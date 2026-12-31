package com.krillion.cleaner.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.cleaner.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData

class CleanerWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, badge) = CleanerWidgetProvider.loadSummary(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = badge,
            heroValue = hero,
            heroSubtitle = sub,
            actions = listOf(context.getString(R.string.widget_cleaner_scan)),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CleanerWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
