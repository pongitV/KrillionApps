package com.krillion.camera.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.camera.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData

class CameraWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = "CAM",
            heroValue = context.getString(R.string.widget_camera_hero),
            heroSubtitle = context.getString(R.string.widget_camera_sub),
            actions = listOf(
                context.getString(R.string.widget_camera_photo),
                context.getString(R.string.widget_camera_video),
                context.getString(R.string.widget_camera_pro),
            ),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CameraWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
