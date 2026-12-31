package com.krillion.video.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.video.R

class VideoWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (count, rows) = VideoWidgetProvider.loadRows(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = if (count > 0) count.toString() else "",
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_video_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        VideoWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
