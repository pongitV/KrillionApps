package com.krillion.sysinfo.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.sysinfo.R

class SysInfoWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.sysinfo_app_name)

    override val showMaxItemsSlider: Boolean = false

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (hero, sub, triple) = SysInfoWidgetProvider.loadMetrics(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = android.os.Build.MODEL.take(10),
            heroValue = hero,
            heroSubtitle = sub,
            rows = triple,
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        SysInfoWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
