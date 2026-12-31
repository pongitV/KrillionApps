package com.krillion.launcher.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.launcher.R

class LauncherSearchWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.widget_search_hint)

    override val showMaxItemsSlider: Boolean = false
    override val showMetaToggle: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        return KrillionWidgetPreviewData(
            headerTitle = config.titleOverride.ifBlank { defaultTitle },
            badgeText = "",
            badgeIconRes = DesignR.drawable.ic_kw_search,
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        LauncherSearchWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
