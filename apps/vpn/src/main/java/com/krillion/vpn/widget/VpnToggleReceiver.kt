package com.krillion.vpn.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krillion.vpn.MainActivity
import com.krillion.vpn.data.VpnController

/**
 * Receiver interno (`exported="false"`) para alternar a VPN/Firewall exclusivamente
 * a partir do PendingIntent do widget local do Krillion VPN.
 */
class VpnToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != VpnWidgetProvider.ACTION_TOGGLE_VPN) return
        val controller = VpnController.getInstance(context)
        if (com.krillion.core.common.shizuku.KrillionShizukuBridge.isReady()) {
            controller.toggleQuickConnect()
        } else {
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        VpnWidgetProvider.requestUpdate(context)
    }
}
