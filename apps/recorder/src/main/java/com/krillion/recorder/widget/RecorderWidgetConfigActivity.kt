package com.krillion.recorder.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.recorder.R

class RecorderWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, metrics) = RecorderWidgetProvider.loadSummary(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = context.getString(R.string.widget_recorder_badge),
            heroValue = hero,
            heroSubtitle = sub,
            rows = metrics,
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        RecorderWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
