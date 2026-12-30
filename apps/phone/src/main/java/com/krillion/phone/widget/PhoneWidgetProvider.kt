package com.krillion.phone.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.R as DesignR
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
        fun loadRows(context: Context, mode: String): Triple<Int, List<Pair<String, String>>, List<Pair<Int, Int?>?>> {
            val rows = mutableListOf<Pair<String, String>>()
            val rowIcons = mutableListOf<Pair<Int, Int?>?>()
            if (mode == "contacts") {
                val hasRead = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasRead) return Triple(0, listOf(context.getString(R.string.widget_phone_perm) to ""), emptyList())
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
                                rowIcons += null
                            }
                        }
                    }
                }
            } else {
                val hasLog = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALL_LOG,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasLog) return Triple(0, listOf(context.getString(R.string.widget_phone_perm) to ""), emptyList())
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
                            val iconSpec: Pair<Int, Int?> = when (c.getInt(2)) {
                                CallLog.Calls.INCOMING_TYPE -> DesignR.drawable.ic_kw_call_received to AndroidColor.rgb(34, 197, 94)
                                CallLog.Calls.OUTGOING_TYPE -> DesignR.drawable.ic_kw_call_made to null
                                CallLog.Calls.MISSED_TYPE -> DesignR.drawable.ic_kw_call_missed to AndroidColor.rgb(239, 68, 68)
                                else -> DesignR.drawable.ic_kw_call to null
                            }
                            val title = name.ifBlank { num }
                            rows += title to if (name.isNotBlank()) num else ""
                            rowIcons += iconSpec
                        }
                    }
                }
            }
            return Triple(rows.size, rows, rowIcons)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (count, rows, rowIcons) = loadRows(context, config.mode)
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
                rowIcons = rowIcons,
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
