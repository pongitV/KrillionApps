package com.krillion.vpn.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.krillion.vpn.MainActivity
import com.krillion.vpn.R
import com.krillion.vpn.data.VpnController
import com.krillion.vpn.data.VpnRepository
import com.krillion.vpn.model.Ipv4UdpPacketCodec
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnConnectionState
import com.krillion.vpn.model.VpnShieldEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

/**
 * Local rootless VpnService powering two on-device protection modes:
 * 1. DNS Shield: intercepts DNS queries sent to 10.215.173.2, filters ads/trackers/malware locally,
 *    and forwards clean queries over a protected UDP socket to the selected upstream resolver.
 * 2. App Firewall: routes selected apps into a local blackhole TUN interface with zero root required.
 */
class KrillionShieldVpnService : VpnService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var workerJob: Job? = null
    private var activeMode: VpnConnectionMode = VpnConnectionMode.SHIELD_DNS

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_FIREWALL -> startFirewallMode()
            ACTION_START_SHIELD -> startShieldDnsMode()
            else -> startShieldDnsMode()
        }
        return START_STICKY
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopTunnel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startShieldDnsMode() {
        stopTunnel(notifyDisconnect = false)
        activeMode = VpnConnectionMode.SHIELD_DNS
        val repo = VpnRepository.getInstance(this)
        val controller = VpnController.getInstance(this)
        ensureNotificationChannel()
        startForegroundSafe(
            buildNotification(
                title = getString(R.string.notif_title_shield),
                body = getString(R.string.notif_body_shield, controller.runtimeStats.value.blockedDnsCount),
            ),
        )

        val pfd = runCatching {
            Builder()
                .setSession("Krillion DNS Shield")
                .addAddress(LOCAL_TUN_IP, 32)
                .addDnsServer(LOCAL_DNS_IP)
                .addRoute(LOCAL_DNS_IP, 32)
                .setMtu(1500)
                .apply {
                    runCatching { addDisallowedApplication(packageName) }
                }
                .establish()
        }.getOrNull()

        if (pfd == null) {
            controller.onLocalServiceState(activeMode, VpnConnectionState.ERROR, getString(R.string.msg_vpn_permission_denied))
            stopSelf()
            return
        }

        tunInterface = pfd
        controller.onLocalServiceState(activeMode, VpnConnectionState.CONNECTED)

        workerJob = serviceScope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val writeLock = Any()
            val buffer = ByteArray(32_767)

            while (isActive) {
                val read = runCatching { input.read(buffer) }.getOrDefault(-1)
                if (read <= 0) break
                val decoded = Ipv4UdpPacketCodec.decode(buffer, read) ?: continue
                if (decoded.dstPort != 53 || decoded.payloadLength <= 0) continue

                val queryBytes = buffer.copyOfRange(decoded.payloadOffset, decoded.payloadOffset + decoded.payloadLength)
                val domain = VpnShieldEngine.extractDnsQueryDomain(queryBytes, 0, queryBytes.size)
                val shieldCfg = repo.database.value.shield

                if (domain != null) {
                    val (blocked, reason) = VpnShieldEngine.evaluateDomain(domain, shieldCfg)
                    controller.recordDnsEvent(domain, blocked, reason)
                    if (blocked) {
                        val nxPayload = VpnShieldEngine.buildNxDomainResponse(queryBytes, 0, queryBytes.size)
                        if (nxPayload != null) {
                            val replyPacket = Ipv4UdpPacketCodec.buildResponse(
                                srcIp = decoded.dstIp,
                                dstIp = decoded.srcIp,
                                srcPort = decoded.dstPort,
                                dstPort = decoded.srcPort,
                                payload = nxPayload,
                            )
                            synchronized(writeLock) {
                                runCatching { output.write(replyPacket) }
                            }
                        }
                        continue
                    }
                }

                // Forward clean DNS query upstream on a protected socket
                val upstreamIp = shieldCfg.effectiveDnsServers().firstOrNull() ?: "9.9.9.9"
                launch {
                    val respBytes = forwardDnsUdp(upstreamIp, queryBytes) ?: return@launch
                    val replyPacket = Ipv4UdpPacketCodec.buildResponse(
                        srcIp = decoded.dstIp,
                        dstIp = decoded.srcIp,
                        srcPort = decoded.dstPort,
                        dstPort = decoded.srcPort,
                        payload = respBytes,
                    )
                    synchronized(writeLock) {
                        runCatching { output.write(replyPacket) }
                    }
                }
            }
        }
    }

    private fun startFirewallMode() {
        stopTunnel(notifyDisconnect = false)
        activeMode = VpnConnectionMode.APP_FIREWALL
        val repo = VpnRepository.getInstance(this)
        val controller = VpnController.getInstance(this)
        val blockedApps = repo.database.value.security.firewallBlockedPackages
            .filter { it != packageName }

        ensureNotificationChannel()
        startForegroundSafe(
            buildNotification(
                title = getString(R.string.notif_title_firewall),
                body = getString(R.string.notif_body_firewall, blockedApps.size),
            ),
        )

        val pfd = runCatching {
            val builder = Builder()
                .setSession("Krillion App Firewall")
                .addAddress(LOCAL_TUN_IP, 32)
                .addRoute("0.0.0.0", 0)
                .addRoute("::", 0)
                .setMtu(1500)
            if (blockedApps.isNotEmpty()) {
                blockedApps.forEach { pkg ->
                    runCatching { builder.addAllowedApplication(pkg) }
                }
            } else {
                // Keep VPN active safely with no apps routed when list is empty
                runCatching { builder.addAllowedApplication("com.krillion.vpn.noop") }
            }
            builder.establish()
        }.getOrNull()

        if (pfd == null) {
            controller.onLocalServiceState(activeMode, VpnConnectionState.ERROR, getString(R.string.msg_vpn_permission_denied))
            stopSelf()
            return
        }

        tunInterface = pfd
        controller.onLocalServiceState(activeMode, VpnConnectionState.CONNECTED)

        // Drain packets silently so blocked apps are cut off cleanly without root
        workerJob = serviceScope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val sink = ByteArray(4096)
            while (isActive) {
                val read = runCatching { input.read(sink) }.getOrDefault(-1)
                if (read <= 0) break
            }
        }
    }

    private fun forwardDnsUdp(upstreamIp: String, query: ByteArray): ByteArray? = runCatching {
        DatagramSocket().use { socket ->
            protect(socket)
            socket.soTimeout = 3500
            val address = InetAddress.getByName(upstreamIp)
            socket.send(DatagramPacket(query, query.size, address, 53))
            val recvBuf = ByteArray(4096)
            val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
            socket.receive(recvPacket)
            recvBuf.copyOf(recvPacket.length)
        }
    }.getOrNull()

    private fun stopTunnel(notifyDisconnect: Boolean = true) {
        workerJob?.cancel()
        workerJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        if (notifyDisconnect) {
            VpnController.getInstance(this).onLocalServiceState(activeMode, VpnConnectionState.DISCONNECTED)
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this,
            11,
            Intent(this, KrillionShieldVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(
                Notification.Action.Builder(null, getString(R.string.btn_disconnect), stopPi).build(),
            )
            .build()
    }

    companion object {
        const val ACTION_START_SHIELD = "com.krillion.vpn.action.START_SHIELD"
        const val ACTION_START_FIREWALL = "com.krillion.vpn.action.START_FIREWALL"
        const val ACTION_STOP = "com.krillion.vpn.action.STOP"
        private const val LOCAL_TUN_IP = "10.215.173.1"
        private const val LOCAL_DNS_IP = "10.215.173.2"
        private const val CHANNEL_ID = "krillion_vpn_status"
        private const val NOTIF_ID = 4401
    }
}
