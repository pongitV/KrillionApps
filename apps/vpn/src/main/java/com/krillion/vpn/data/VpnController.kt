package com.krillion.vpn.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import com.krillion.vpn.R
import com.krillion.vpn.model.DnsLogEntry
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnConnectionState
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.VpnRuntimeStats
import com.krillion.vpn.model.WireGuardConfigEngine
import com.krillion.vpn.service.KrillionShieldVpnService
import com.krillion.vpn.service.KrillionVpnTileService
import com.krillion.vpn.widget.VpnWidgetProvider
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

/**
 * Process-wide VPN coordinator managing mutual exclusion between WireGuard ([GoBackend])
 * and local [KrillionShieldVpnService] (DNS Shield / App Firewall), live telemetry,
 * Quick Settings Tile updates, Home Widget updates, and untrusted Wi-Fi auto-connect.
 */
class VpnController private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val repository = VpnRepository.getInstance(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val goBackend = GoBackend(appContext)

    private val _runtimeStats = MutableStateFlow(VpnRuntimeStats())
    val runtimeStats: StateFlow<VpnRuntimeStats> = _runtimeStats.asStateFlow()

    private var statsJob: Job? = null
    private var networkCallbackRegistered = false
    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastSampleMillis = 0L

    private val tunnel = object : Tunnel {
        override fun getName(): String = "krillion0"

        override fun onStateChange(newState: Tunnel.State) {
            val mapped = when (newState) {
                Tunnel.State.UP -> VpnConnectionState.CONNECTED
                Tunnel.State.DOWN -> {
                    if (_runtimeStats.value.activeMode == VpnConnectionMode.WIREGUARD) {
                        VpnConnectionState.DISCONNECTED
                    } else {
                        _runtimeStats.value.state
                    }
                }
                Tunnel.State.TOGGLE -> VpnConnectionState.CONNECTING
            }
            if (_runtimeStats.value.activeMode == VpnConnectionMode.WIREGUARD) {
                _runtimeStats.update { cur ->
                    if (mapped == VpnConnectionState.DISCONNECTED) {
                        cur.copy(
                            state = mapped,
                            rxBps = 0L,
                            txBps = 0L,
                            connectedSinceMillis = 0L,
                        )
                    } else {
                        cur.copy(state = mapped)
                    }
                }
                notifySystemSurfaces()
            }
        }
    }

    init {
        registerWifiMonitorIfNeeded()
    }

    fun prepareVpnIntent(context: Context): Intent? = VpnService.prepare(context)

    fun connect(
        mode: VpnConnectionMode = repository.database.value.activeMode,
        explicitProfile: VpnProfile? = null,
    ) {
        scope.launch {
            repository.setActiveMode(mode)
            when (mode) {
                VpnConnectionMode.WIREGUARD -> startWireGuard(explicitProfile ?: repository.database.value.selectedProfile)
                VpnConnectionMode.SHIELD_DNS -> startLocalService(VpnConnectionMode.SHIELD_DNS)
                VpnConnectionMode.APP_FIREWALL -> startLocalService(VpnConnectionMode.APP_FIREWALL)
            }
        }
    }

    fun disconnect() {
        scope.launch {
            statsJob?.cancel()
            statsJob = null
            runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
            stopLocalService()
            lastRxBytes = 0L
            lastTxBytes = 0L
            lastSampleMillis = 0L
            _runtimeStats.update { cur ->
                cur.copy(
                    state = VpnConnectionState.DISCONNECTED,
                    connectedSinceMillis = 0L,
                    rxBps = 0L,
                    txBps = 0L,
                    speedHistoryKbps = emptyList(),
                    errorMessage = null,
                )
            }
            notifySystemSurfaces()
        }
    }

    fun toggleQuickConnect() {
        val current = _runtimeStats.value.state
        if (current == VpnConnectionState.CONNECTED || current == VpnConnectionState.CONNECTING) {
            disconnect()
        } else {
            connect()
        }
    }

    fun clearDnsLog() {
        _runtimeStats.update { it.copy(recentDnsEvents = emptyList(), blockedDnsCount = 0) }
        notifySystemSurfaces()
    }

    internal fun onLocalServiceState(
        mode: VpnConnectionMode,
        state: VpnConnectionState,
        error: String? = null,
    ) {
        _runtimeStats.update { cur ->
            cur.copy(
                state = state,
                activeMode = mode,
                activeProfileId = null,
                activeProfileName = when (mode) {
                    VpnConnectionMode.SHIELD_DNS -> appContext.getString(R.string.mode_shield_dns)
                    VpnConnectionMode.APP_FIREWALL -> appContext.getString(R.string.mode_app_firewall)
                    VpnConnectionMode.WIREGUARD -> cur.activeProfileName
                },
                connectedSinceMillis = if (state == VpnConnectionState.CONNECTED) {
                    if (cur.connectedSinceMillis > 0L) cur.connectedSinceMillis else System.currentTimeMillis()
                } else {
                    0L
                },
                rxBps = if (state == VpnConnectionState.DISCONNECTED) 0L else cur.rxBps,
                txBps = if (state == VpnConnectionState.DISCONNECTED) 0L else cur.txBps,
                errorMessage = error,
            )
        }
        notifySystemSurfaces()
    }

    internal fun recordDnsEvent(domain: String, blocked: Boolean, reason: String) {
        val entry = DnsLogEntry(
            timestampMillis = System.currentTimeMillis(),
            domain = domain,
            blocked = blocked,
            reason = reason,
        )
        _runtimeStats.update { cur ->
            val nextEvents = (listOf(entry) + cur.recentDnsEvents).take(50)
            cur.copy(
                blockedDnsCount = if (blocked) cur.blockedDnsCount + 1 else cur.blockedDnsCount,
                recentDnsEvents = nextEvents,
            )
        }
        if (blocked && _runtimeStats.value.blockedDnsCount % 5 == 0) {
            notifySystemSurfaces()
        }
    }

    private suspend fun startWireGuard(profile: VpnProfile?) {
        if (profile == null) {
            _runtimeStats.update {
                it.copy(
                    state = VpnConnectionState.ERROR,
                    activeMode = VpnConnectionMode.WIREGUARD,
                    errorMessage = appContext.getString(R.string.msg_no_profile_selected),
                )
            }
            notifySystemSurfaces()
            return
        }
        stopLocalService()
        statsJob?.cancel()
        _runtimeStats.update {
            it.copy(
                state = VpnConnectionState.CONNECTING,
                activeMode = VpnConnectionMode.WIREGUARD,
                activeProfileId = profile.id,
                activeProfileName = profile.name,
                errorMessage = null,
            )
        }
        notifySystemSurfaces()

        val db = repository.database.value
        val wgText = WireGuardConfigEngine.buildEffectiveWgQuick(
            profile = profile,
            shield = db.shield,
            security = db.security,
            ownPackageName = appContext.packageName,
            includeAmneziaKeys = false,
        )

        val result = runCatching {
            val parsedConfig = Config.parse(ByteArrayInputStream(wgText.toByteArray(StandardCharsets.UTF_8)))
            withContext(Dispatchers.IO) {
                goBackend.setState(tunnel, Tunnel.State.UP, parsedConfig)
            }
        }

        if (result.isSuccess) {
            lastRxBytes = 0L
            lastTxBytes = 0L
            lastSampleMillis = System.currentTimeMillis()
            _runtimeStats.update {
                it.copy(
                    state = VpnConnectionState.CONNECTED,
                    activeMode = VpnConnectionMode.WIREGUARD,
                    activeProfileId = profile.id,
                    activeProfileName = profile.name,
                    connectedSinceMillis = System.currentTimeMillis(),
                    errorMessage = null,
                )
            }
            startStatsPolling()
        } else {
            val err = result.exceptionOrNull()?.message ?: appContext.getString(R.string.status_error)
            _runtimeStats.update {
                it.copy(
                    state = VpnConnectionState.ERROR,
                    activeMode = VpnConnectionMode.WIREGUARD,
                    errorMessage = err,
                )
            }
        }
        notifySystemSurfaces()
    }

    private fun startLocalService(mode: VpnConnectionMode) {
        statsJob?.cancel()
        runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
        val intent = Intent(appContext, KrillionShieldVpnService::class.java).apply {
            action = if (mode == VpnConnectionMode.SHIELD_DNS) {
                KrillionShieldVpnService.ACTION_START_SHIELD
            } else {
                KrillionShieldVpnService.ACTION_START_FIREWALL
            }
        }
        _runtimeStats.update {
            it.copy(
                state = VpnConnectionState.CONNECTING,
                activeMode = mode,
                activeProfileId = null,
                errorMessage = null,
            )
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        }.onFailure { err ->
            _runtimeStats.update {
                it.copy(state = VpnConnectionState.ERROR, errorMessage = err.message)
            }
        }
        notifySystemSurfaces()
    }

    private fun stopLocalService() {
        runCatching {
            val intent = Intent(appContext, KrillionShieldVpnService::class.java).apply {
                action = KrillionShieldVpnService.ACTION_STOP
            }
            appContext.startService(intent)
        }
    }

    private fun startStatsPolling() {
        statsJob?.cancel()
        statsJob = scope.launch {
            while (isActive && _runtimeStats.value.state == VpnConnectionState.CONNECTED) {
                runCatching {
                    val stats = goBackend.getStatistics(tunnel)
                    val rx = stats.totalRx()
                    val tx = stats.totalTx()
                    val now = System.currentTimeMillis()
                    val dtSec = ((now - lastSampleMillis).coerceAtLeast(200L)) / 1000.0
                    val rxBps = if (lastSampleMillis > 0L && rx >= lastRxBytes) ((rx - lastRxBytes) / dtSec).toLong() else 0L
                    val txBps = if (lastSampleMillis > 0L && tx >= lastTxBytes) ((tx - lastTxBytes) / dtSec).toLong() else 0L
                    lastRxBytes = rx
                    lastTxBytes = tx
                    lastSampleMillis = now
                    val totalKbps = ((rxBps + txBps) / 1024f).coerceAtLeast(0f)
                    _runtimeStats.update { cur ->
                        cur.copy(
                            rxBytes = rx,
                            txBytes = tx,
                            rxBps = rxBps,
                            txBps = txBps,
                            speedHistoryKbps = (cur.speedHistoryKbps + totalKbps).takeLast(30),
                        )
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun registerWifiMonitorIfNeeded() {
        if (networkCallbackRegistered) return
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        runCatching {
            cm.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val db = repository.database.value
                        if (!db.security.autoConnectUntrustedWifi) return
                        if (_runtimeStats.value.state == VpnConnectionState.DISCONNECTED) {
                            if (VpnService.prepare(appContext) == null) {
                                connect()
                            }
                        }
                    }
                },
            )
            networkCallbackRegistered = true
        }
    }

    private fun notifySystemSurfaces() {
        runCatching { VpnWidgetProvider.requestUpdate(appContext) }
        runCatching { KrillionVpnTileService.requestTileUpdate(appContext) }
    }

    companion object {
        @Volatile
        private var instance: VpnController? = null

        fun getInstance(context: Context): VpnController =
            instance ?: synchronized(this) {
                instance ?: VpnController(context.applicationContext).also { instance = it }
            }
    }
}
