package com.krillion.freezer.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.freezer.R

class FreezerWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.freezer_app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, triple) = FreezerWidgetProvider.loadSummary(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = "SHIZUKU",
            heroValue = hero,
            heroSubtitle = sub,
            rows = triple,
            actions = listOf(
                context.getString(R.string.widget_freezer_open),
                context.getString(R.string.widget_freezer_freeze_now),
            ),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        FreezerWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
