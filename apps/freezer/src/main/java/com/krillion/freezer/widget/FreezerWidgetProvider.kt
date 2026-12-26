package com.krillion.freezer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.freezer.MainActivity
import com.krillion.freezer.R
import com.krillion.freezer.data.FreezerController
import com.krillion.freezer.model.FreezerDatabase
import com.krillion.freezer.model.FreezerEngine
import com.krillion.freezer.model.FreezerJsonCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class FreezerWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_FREEZE_ALL) {
            if (!KrillionShizukuBridge.isReady() && !KrillionShizukuBridge.isRootAvailable()) {
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                    context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                return
            }
            val pending = goAsync()
            val appCtx = context.applicationContext
            scope.launch {
                try {
                    val db = loadDb(appCtx)
                    val targets = db.appGroups.values.flatten().distinct()
                    if (targets.isNotEmpty()) {
                        val script = FreezerEngine.buildBatchScript(
                            packages = targets,
                            mode = db.freezeMode,
                            freeze = true,
                            whitelist = db.whitelist.toSet(),
                        )
                        FreezerController.executeBatch(appCtx, script)
                    }
                    requestUpdate(appCtx)
                } finally {
                    pending.finish()
                }
            }
        }
    }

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
        const val ACTION_FREEZE_ALL = "com.krillion.freezer.widget.ACTION_FREEZE_ALL"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private fun loadDb(context: Context): FreezerDatabase {
            val file = File(context.filesDir, "krillion_freezer_db.json")
            return AtomicFileStore.readTextOrNull(file)?.let { raw ->
                runCatching { FreezerJsonCodec.decode(raw) }.getOrNull()
            } ?: FreezerDatabase()
        }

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
            val frozen = pkgs.count { p ->
                val info = p.applicationInfo ?: return@count false
                !info.enabled || (info.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
            }
            val active = (pkgs.size - frozen).coerceAtLeast(0)
            val db = loadDb(context)
            val grouped = db.appGroups.values.flatten().distinct().size
            val hero = frozen.toString()
            val sub = context.getString(R.string.widget_freezer_sub, active, grouped)
            val triple = listOf(
                context.getString(R.string.widget_freezer_frozen) to frozen.toString(),
                context.getString(R.string.widget_freezer_active) to active.toString(),
                context.getString(R.string.widget_freezer_groups) to db.appGroups.size.toString(),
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
                else -> "OFFLINE"
            }
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1401)
            val freezeClick = PendingIntent.getBroadcast(
                context,
                1402,
                Intent(context, FreezerWidgetProvider::class.java).apply { action = ACTION_FREEZE_ALL },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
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
                actions = listOf(
                    context.getString(R.string.widget_freezer_open) to rootClick,
                    context.getString(R.string.widget_freezer_freeze_now) to freezeClick,
                ),
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, FreezerWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "summary")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
