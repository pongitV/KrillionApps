package com.krillion.clock.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.clock.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class ClockWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val showMaxItemsSlider: Boolean = false

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("alarm", getString(R.string.widget_clock_mode_alarm)),
            KrillionWidgetModeOption("world", getString(R.string.widget_clock_mode_world)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val info = ClockWidgetProvider.loadClockInfo(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = info.badgeText,
            badgeIconRes = info.badgeIconRes,
            heroValue = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            heroSubtitle = info.subtitle,
            rows = info.extras.map { it to "" },
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        ClockWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
