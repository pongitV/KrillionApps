package com.krillion.appmanager.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import com.krillion.appmanager.MainActivity
import com.krillion.appmanager.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper

class AppManagerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "summary")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "summary")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val pm = context.packageManager
            val pkgs = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(0)
                }
            }.getOrDefault(emptyList())
            val systemCount = pkgs.count { p ->
                val info = p.applicationInfo ?: return@count false
                (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            }
            val userCount = (pkgs.size - systemCount).coerceAtLeast(0)
            val hero = pkgs.size.toString()
            val sub = context.getString(R.string.widget_appmgr_sub, userCount, systemCount)
            val triple = listOf(
                context.getString(R.string.widget_appmgr_user) to userCount.toString(),
                context.getString(R.string.widget_appmgr_sys) to systemCount.toString(),
            )
            return Triple(hero, sub, triple)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, triple) = loadSummary(context)
            val badge = when {
                KrillionShizukuBridge.isReady() -> "SHIZUKU"
                KrillionShizukuBridge.isRootAvailable() -> "ROOT"
                else -> "APPS"
            }
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1501)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = badge,
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = triple,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AppManagerWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "summary")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
