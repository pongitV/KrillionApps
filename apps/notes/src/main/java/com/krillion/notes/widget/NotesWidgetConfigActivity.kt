package com.krillion.notes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetModeOption
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData
import com.krillion.notes.R

class NotesWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override val modeOptions: List<KrillionWidgetModeOption>
        get() = listOf(
            KrillionWidgetModeOption("recent", getString(R.string.widget_notes_mode_recent)),
            KrillionWidgetModeOption("pinned", getString(R.string.widget_notes_mode_pinned)),
        )

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val (count, rows, rowIcons) = NotesWidgetProvider.loadRows(context, config.mode)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = count.toString(),
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_notes_empty) to ""),
            rowIcons = if (rows.isNotEmpty()) rowIcons.map { spec -> spec?.let { it.first to it.second?.let { c -> Color(c) } } } else emptyList(),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        NotesWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
