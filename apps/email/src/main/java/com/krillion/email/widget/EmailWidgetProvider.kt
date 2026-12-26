package com.krillion.email.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.email.MainActivity
import com.krillion.email.R
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailJsonCodec
import com.krillion.email.model.MailFolder
import java.io.File

class EmailWidgetProvider : AppWidgetProvider() {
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
        private const val DB_FILE_NAME = "krillion_email_db.json"

        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val dbFile = File(context.filesDir, DB_FILE_NAME)
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { EmailJsonCodec.decode(raw) }.getOrNull()
            } ?: EmailDatabase()
            val inbox = db.messages.filter { it.folder == MailFolder.INBOX }
                .sortedByDescending { it.timestampMillis }
            val unreadCount = inbox.count { !it.isRead }
            val list = if (mode == "inbox") inbox else inbox.filter { !it.isRead }
            val rows = list.map { msg ->
                val sender = msg.fromAddress.substringBefore('<').trim().ifBlank { msg.fromAddress }
                msg.subject to sender
            }
            return unreadCount to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (unread, rows) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 701)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = unread.toString(),
                emptyText = context.getString(R.string.widget_email_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, EmailWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "unread")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
