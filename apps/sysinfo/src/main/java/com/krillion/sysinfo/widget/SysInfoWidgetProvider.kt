package com.krillion.sysinfo.widget

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.sysinfo.MainActivity
import com.krillion.sysinfo.R
import java.util.Locale

class SysInfoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "overview")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "overview")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadMetrics(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val batteryPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 0
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
            val usedRamGb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
            val ramPct = if (memInfo.totalMem > 0L) (((memInfo.totalMem - memInfo.availMem) * 100L) / memInfo.totalMem).toInt() else 0
            val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
            val diskFreePct = if (stat != null && stat.totalBytes > 0L) ((stat.availableBytes * 100L) / stat.totalBytes).toInt() else 0
            val hero = "$batteryPct%"
            val sub = context.getString(
                R.string.widget_sysinfo_sub,
                String.format(Locale.US, "%.1f/%.1f GB", usedRamGb, totalRamGb),
            )
            val triple = listOf(
                "BAT" to "$batteryPct%",
                "RAM" to "$ramPct%",
                "FREE" to "$diskFreePct%",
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
            val (hero, sub, triple) = loadMetrics(context)
            val badge = if (KrillionShizukuBridge.isReady()) "SHIZUKU" else android.os.Build.MODEL.take(10)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 601)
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
            val ids = manager.getAppWidgetIds(ComponentName(context, SysInfoWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "overview")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
