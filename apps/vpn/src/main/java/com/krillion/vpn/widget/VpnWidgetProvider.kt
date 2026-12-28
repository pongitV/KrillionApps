package com.krillion.vpn.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.vpn.MainActivity
import com.krillion.vpn.R
import com.krillion.vpn.data.VpnController
import com.krillion.vpn.data.VpnRepository
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnConnectionState

class VpnWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_VPN) {
            val controller = VpnController.getInstance(context)
            if (controller.prepareVpnIntent(context) == null) {
                controller.toggleQuickConnect()
            } else {
                context.startActivity(
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            requestUpdate(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "vpn")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "vpn")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        const val ACTION_TOGGLE_VPN = "com.krillion.vpn.widget.TOGGLE"

        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val stats = VpnController.getInstance(context).runtimeStats.value
            val db = VpnRepository.getInstance(context).database.value
            val hero = when (stats.state) {
                VpnConnectionState.CONNECTED -> context.getString(R.string.status_connected)
                VpnConnectionState.CONNECTING -> context.getString(R.string.status_connecting)
                VpnConnectionState.ERROR -> context.getString(R.string.status_error)
                VpnConnectionState.DISCONNECTED -> context.getString(R.string.status_disconnected)
            }
            val modeLabel = when (db.activeMode) {
                VpnConnectionMode.WIREGUARD -> context.getString(R.string.mode_wireguard)
                VpnConnectionMode.SHIELD_DNS -> context.getString(R.string.mode_shield_dns)
                VpnConnectionMode.APP_FIREWALL -> context.getString(R.string.mode_app_firewall)
            }
            val sub = if (db.activeMode == VpnConnectionMode.WIREGUARD) {
                db.selectedProfile?.name ?: context.getString(R.string.label_no_profile)
            } else {
                modeLabel
            }
            val metrics = listOf(
                context.getString(R.string.widget_vpn_mode) to modeLabel,
                context.getString(R.string.widget_vpn_blocked) to stats.blockedDnsCount.toString(),
            )
            return Triple(hero, sub, metrics)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, metrics) = loadSummary(context)
            val openVpn = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 501)
            val togglePi = PendingIntent.getBroadcast(
                context,
                502,
                Intent(context, VpnWidgetProvider::class.java).apply { action = ACTION_TOGGLE_VPN },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_vpn_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = metrics,
                actions = listOf(
                    context.getString(R.string.widget_vpn_act_toggle) to togglePi,
                    context.getString(R.string.widget_vpn_act_open) to openVpn,
                ),
                rootClick = openVpn,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, VpnWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "vpn")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
