package com.krillion.phone.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.phone.R

class PhoneWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("recents", getString(R.string.widget_phone_mode_recents)),
            KrillionWidgetModeOption("contacts", getString(R.string.widget_phone_mode_contacts)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (count, rows, rowIcons) = PhoneWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = if (count > 0) count.toString() else "",
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_phone_empty) to ""),
            rowIcons = if (rows.isNotEmpty()) rowIcons.map { spec -> spec?.let { it.first to it.second?.let { c -> Color(c) } } } else emptyList(),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        PhoneWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
