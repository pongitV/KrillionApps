package com.krillion.email.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.email.R

class EmailWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("unread", getString(R.string.widget_email_mode_unread)),
            KrillionWidgetModeOption("inbox", getString(R.string.widget_email_mode_inbox)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (unread, rows) = EmailWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = unread.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_email_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        EmailWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
