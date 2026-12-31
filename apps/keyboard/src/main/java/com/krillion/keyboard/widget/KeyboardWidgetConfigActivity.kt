package com.krillion.keyboard.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.keyboard.R

class KeyboardWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, metrics) = KeyboardWidgetProvider.loadSummary(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = context.getString(R.string.widget_keyboard_badge),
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
        KeyboardWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
