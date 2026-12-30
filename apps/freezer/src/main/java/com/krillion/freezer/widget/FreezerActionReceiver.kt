package com.krillion.freezer.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.freezer.data.FreezerController
import com.krillion.freezer.model.FreezerDatabase
import com.krillion.freezer.model.FreezerEngine
import com.krillion.freezer.model.FreezerJsonCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/**
 * Receiver interno (`exported="false"`) para ações privilegiadas disparadas exclusivamente
 * pelo PendingIntent do widget local do Krillion App Freezer.
 */
class FreezerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FreezerWidgetProvider.ACTION_FREEZE_ALL) return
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
                val file = File(appCtx.filesDir, "krillion_freezer_db.json")
                val db = AtomicFileStore.readTextOrNull(file)?.let { raw ->
                    runCatching { FreezerJsonCodec.decode(raw) }.getOrNull()
                } ?: FreezerDatabase()
                val targets = db.appGroups.keys.toList()
                if (targets.isNotEmpty()) {
                    val script = FreezerEngine.buildBatchScript(
                        packages = targets,
                        mode = db.freezeMode,
                        freeze = true,
                        whitelist = db.whitelist.toSet(),
                    )
                    FreezerController.executeBatch(appCtx, script)
                }
                FreezerWidgetProvider.requestUpdate(appCtx)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
