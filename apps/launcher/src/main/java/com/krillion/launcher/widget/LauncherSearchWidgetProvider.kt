package com.krillion.launcher.widget

import android.appwidget.AppWidgetManager
import com.krillion.core.common.KrillionWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.launcher.MainActivity
import com.krillion.launcher.R

class LauncherSearchWidgetProvider : KrillionWidgetProvider("search", Companion::renderWidget) {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        const val EXTRA_OPEN_UNIVERSAL_SEARCH = "krillion_open_universal_search"

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val click = KrillionWidgetRemoteHelper.launchActivityPendingIntent(
                context = context,
                targetClass = MainActivity::class.java,
                requestCode = 1101,
            ) {
                putExtra(EXTRA_OPEN_UNIVERSAL_SEARCH, true)
            }
            KrillionWidgetRemoteHelper.renderSearchWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultLabel = context.getString(R.string.widget_search_hint),
                rootClick = click,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, LauncherSearchWidgetProvider::class.java))
            KrillionWidgetProvider.enqueue {
                ids.forEach { id ->
                    val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "search")
                    renderWidget(context, manager, id, cfg)
                }
            }
        }
    }
}
