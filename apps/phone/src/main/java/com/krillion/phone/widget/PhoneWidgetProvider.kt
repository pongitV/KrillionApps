package com.krillion.phone.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.phone.MainActivity
import com.krillion.phone.R

class PhoneWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recents")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "recents")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadRows(context: Context, mode: String): Pair<Int, List<Pair<String, String>>> {
            val rows = mutableListOf<Pair<String, String>>()
            if (mode == "contacts") {
                val hasRead = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasRead) return 0 to listOf(context.getString(R.string.widget_phone_perm) to "")
                runCatching {
                    context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ),
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
                    )?.use { c ->
                        val seen = hashSetOf<String>()
                        while (c.moveToNext() && rows.size < 6) {
                            val name = c.getString(0).orEmpty()
                            val num = c.getString(1).orEmpty()
                            if (name.isNotBlank() && seen.add(name)) {
                                rows += name to num
                            }
                        }
                    }
                }
            } else {
                val hasLog = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALL_LOG,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasLog) return 0 to listOf(context.getString(R.string.widget_phone_perm) to "")
                runCatching {
                    context.contentResolver.query(
                        CallLog.Calls.CONTENT_URI,
                        arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE),
                        null,
                        null,
                        "${CallLog.Calls.DATE} DESC",
                    )?.use { c ->
                        while (c.moveToNext() && rows.size < 6) {
                            val name = c.getString(0).orEmpty()
                            val num = c.getString(1).orEmpty()
                            val type = when (c.getInt(2)) {
                                CallLog.Calls.INCOMING_TYPE -> "↙"
                                CallLog.Calls.OUTGOING_TYPE -> "↗"
                                CallLog.Calls.MISSED_TYPE -> "✕"
                                else -> "•"
                            }
                            val title = name.ifBlank { num }
                            rows += "$type $title" to if (name.isNotBlank()) num else ""
                        }
                    }
                }
            }
            return rows.size to rows
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows) = loadRows(context, config.mode)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 901)
            KrillionWidgetRemoteHelper.renderListWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = if (count > 0) count.toString() else "",
                emptyText = context.getString(R.string.widget_phone_empty),
                items = rows,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, PhoneWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "recents")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
