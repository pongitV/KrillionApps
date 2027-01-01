package com.krillion.vpn.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.krillion.vpn.MainActivity
import com.krillion.vpn.R
import com.krillion.vpn.data.VpnController
import com.krillion.vpn.model.VpnConnectionState

class KrillionVpnTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val controller = VpnController.getInstance(this)
        if (!com.krillion.core.common.shizuku.KrillionShizukuBridge.isReady()) {
            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    android.app.PendingIntent.getActivity(
                        this,
                        20,
                        intent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }
        controller.toggleQuickConnect()
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val stats = VpnController.getInstance(this).runtimeStats.value
        tile.label = getString(R.string.tile_vpn_label)
        tile.state = when (stats.state) {
            VpnConnectionState.CONNECTED, VpnConnectionState.CONNECTING -> Tile.STATE_ACTIVE
            VpnConnectionState.DISCONNECTED, VpnConnectionState.ERROR -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (stats.state) {
                VpnConnectionState.CONNECTED -> getString(R.string.status_connected)
                VpnConnectionState.CONNECTING -> getString(R.string.status_connecting)
                VpnConnectionState.ERROR -> getString(R.string.status_error)
                VpnConnectionState.DISCONNECTED -> getString(R.string.status_disconnected)
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestTileUpdate(context: Context) {
            runCatching {
                requestListeningState(context, ComponentName(context, KrillionVpnTileService::class.java))
            }
        }
    }
}
