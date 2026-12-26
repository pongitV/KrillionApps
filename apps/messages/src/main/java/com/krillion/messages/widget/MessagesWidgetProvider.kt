package com.krillion.messages.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.messages.MainActivity
import com.krillion.messages.R

class MessagesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "unread")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "unread")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val hasRead = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_SMS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasRead) {
                return 0 to listOf(context.getString(R.string.widget_messages_perm) to "")
            }
            var unread = 0
            val rows = mutableListOf<Pair<String, String>>()
            runCatching {
                val sel = if (mode == "unread") "${Telephony.Sms.READ} = 0" else null
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.READ),
                    sel,
                    null,
                    "${Telephony.Sms.DATE} DESC",
                )?.use { c ->
                    while (c.moveToNext() && rows.size < 8) {
                        val addr = c.getString(0).orEmpty().ifBlank { "SMS" }
                        val body = c.getString(1).orEmpty().replace('\n', ' ').trim().take(60)
                        val isRead = c.getInt(2) == 1
                        if (!isRead) unread++
                        rows += addr to body
                    }
                }
                if (mode != "unread") {
                    context.contentResolver.query(
                        Telephony.Sms.Inbox.CONTENT_URI,
                        arrayOf(Telephony.Sms._ID),
                        "${Telephony.Sms.READ} = 0",
                        null,
                        null,
                    )?.use { unread = it.count }
                }
            }
            return unread to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (unread, rows) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 801)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = unread.toString(),
                emptyText = context.getString(R.string.widget_messages_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, MessagesWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "unread")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
