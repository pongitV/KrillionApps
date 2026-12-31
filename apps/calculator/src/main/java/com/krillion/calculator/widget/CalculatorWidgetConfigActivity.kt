package com.krillion.calculator.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import com.krillion.calculator.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.designsystem.widget.KrillionBaseWidgetConfigActivity
import com.krillion.core.designsystem.widget.KrillionWidgetPreviewData

class CalculatorWidgetConfigActivity : KrillionBaseWidgetConfigActivity() {
    override val defaultTitle: String
        get() = getString(R.string.app_name)

    override suspend fun buildPreviewData(context: Context, config: KrillionWidgetConfig): KrillionWidgetPreviewData {
        val rows = CalculatorWidgetProvider.loadRows(context)
        return KrillionWidgetPreviewData(
            headerTitle = defaultTitle,
            badgeText = if (rows.isNotEmpty()) "${rows.size}" else "",
            rows = if (rows.isNotEmpty()) rows else listOf(context.getString(R.string.widget_calc_empty) to ""),
        )
    }

    override suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    ) {
        CalculatorWidgetProvider.renderWidget(context, manager, appWidgetId, config)
    }
}
