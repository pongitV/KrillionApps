package com.krillion.messages.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.messages.R

class MessagesWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("unread", getString(R.string.widget_messages_mode_unread)),
            KrillionWidgetModeOption("recent", getString(R.string.widget_messages_mode_recent)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (unread, rows) = MessagesWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = unread.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_messages_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        MessagesWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
