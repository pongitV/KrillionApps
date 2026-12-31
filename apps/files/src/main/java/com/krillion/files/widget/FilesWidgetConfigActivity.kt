package com.krillion.files.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.files.R

class FilesWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, metrics) = FilesWidgetProvider.loadSummary(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = context.getString(R.string.widget_files_badge),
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
        FilesWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
