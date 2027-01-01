package com.krillion.vpn.service

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.TrafficStats
import android.os.*
import android.telephony.TelephonyManager
import com.krillion.core.common.shizuku.KrillionShizukuBridge as Bridge
import com.krillion.vpn.MainActivity
import com.krillion.vpn.R
import com.krillion.vpn.data.VpnController
import com.krillion.vpn.data.conditionalBlock
import com.krillion.vpn.model.WireGuardConfigEngine.formatThroughput
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.text.DateFormat
import java.util.Date

internal data class Conditions(
    val pkg: String,
    val screenOff: Boolean = false,
    val roaming: Boolean = false,
    val background: Boolean = false,
    val alert: Boolean = false,
)

internal class FirewallMonitor : Service() {
    companion object {
        val active = MutableStateFlow(false)
        val stopping = MutableStateFlow(false)
        val conditions = MutableStateFlow<Map<Int, Conditions>>(emptyMap())
        val denied = MutableStateFlow<Set<Int>>(emptySet())
        val errors = MutableStateFlow(false)
        val events = MutableStateFlow<List<String>>(emptyList())
        private const val CHANNEL = "firewall_live"
        private const val NOTICE = "firewall_events"
        private const val STOP = "com.krillion.vpn.STOP_MONITOR"

        fun toggle(context: Context) {
            val intent = Intent(context, FirewallMonitor::class.java)
            if (active.value) context.startService(intent.setAction(STOP))
            else context.startForegroundService(intent)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notices by lazy { getSystemService(NotificationManager::class.java)!! }
    private val controller by lazy { VpnController.getInstance(this) }
    private var loop: Job? = null
    private val history = ArrayDeque<Long>()
    private fun open(uid: Int = -1): PendingIntent {
        return PendingIntent.getActivity(this, uid, Intent(this, MainActivity::class.java)
            .putExtra("firewall", true).putExtra("uid", uid),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    private val installs = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            val uid = intent.getIntExtra(Intent.EXTRA_UID, -1)
            val pkg = intent.data?.schemeSpecificPart ?: return
            if (intent.action == Intent.ACTION_PACKAGE_REMOVED) {
                conditions.update { it - uid }
            } else notifyEvent(uid, getString(R.string.new_install), pkg)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notices.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.live_monitor), NotificationManager.IMPORTANCE_LOW))
        notices.createNotificationChannel(NotificationChannel(NOTICE, getString(R.string.firewall_events), NotificationManager.IMPORTANCE_DEFAULT))
        startForeground(41, notification("Krillion Connections"))
        val filter = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(installs, filter, RECEIVER_EXPORTED)
        else registerReceiver(installs, filter)
        active.value = true
    }

    private fun notification(text: String): Notification {
        val stop = PendingIntent.getService(this, 45, Intent(this, FirewallMonitor::class.java).setAction(STOP),
            PendingIntent.FLAG_IMMUTABLE)
        val graph = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(graph)
        val pen = Paint().apply { color = Color.rgb(255, 109, 26); strokeWidth = 3f }
        val peak = history.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        history.forEachIndexed { i, value ->
            canvas.drawLine(i * 4f, 94f, i * 4f, 94f - value * 90f / peak, pen)
        }
        return Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.live_monitor)).setContentText(text).setContentIntent(open())
            .setShowWhen(false).setLargeIcon(graph).setOnlyAlertOnce(true).setOngoing(true)
            .addAction(Notification.Action.Builder(null, getString(R.string.stop_monitor), stop).build()).build()
    }

    private fun notifyEvent(uid: Int, title: String, details: String) {
        runCatching {
            notices.notify(uid, Notification.Builder(this, NOTICE).setContentTitle(title)
                .setSmallIcon(R.drawable.ic_launcher_monochrome).setContentText(details)
                .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(open(uid)).build())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            if (!stopping.value) {
                stopping.value = true
                scope.launch {
                    loop?.cancelAndJoin()
                    val ok = applyDenied(emptySet())
                    errors.value = !ok
                    if (ok) {
                        conditions.value = emptyMap()
                        stopSelf()
                    }
                    stopping.value = false
                }
            }
            return START_NOT_STICKY
        }
        if (loop == null) loop = scope.launch {
            if (Bridge.state.value.uid == 0) controller.readRules(true)
            var time = SystemClock.elapsedRealtime()
            var rx = TrafficStats.getTotalRxBytes()
            var tx = TrafficStats.getTotalTxBytes()
            var previous = emptySet<String>()
            val uidPattern = Regex("\\buid:(\\d+)")
            while (isActive) {
                runCatching {
                    val policies = conditions.value
                    val interactive = getSystemService(PowerManager::class.java)?.isInteractive == true
                    val roaming = runCatching { getSystemService(TelephonyManager::class.java)?.isNetworkRoaming }.getOrNull() == true
                    val tracked = policies.filterValues { it.background }.keys
                    val states = if (tracked.isEmpty()) emptyList() else {
                        val script = tracked.joinToString("\n") { "cmd activity get-uid-state $it || echo unknown" }
                        Bridge.runShizukuCommand(this@FirewallMonitor, script).getOrNull()?.lines().orEmpty()
                    }
                    val parsed = if (states.size == tracked.size) tracked.zip(states).associate { (uid, value) ->
                        uid to value.substringBefore(' ').toIntOrNull()
                    } else emptyMap()
                    val target = policies.filter { (uid, rule) ->
                        val background = (parsed[uid] ?: 0) > 4
                        conditionalBlock(rule.screenOff, rule.roaming, rule.background, interactive, roaming, background)
                    }.keys
                    errors.value = !applyDenied(target) || tracked.any { parsed[it] == null }
                    controller.sample(true)
                    val current = controller.snapshot.value.sockets.filter { "uid:" in it }
                        .associateBy { line -> line.substringBefore('\n').substringAfter("ino:", line.substringBefore('\n')).substringBefore(' ') + "|" +
                            line.substringBefore('\n').trim().split(Regex("\\s+")).filterIndexed { index, _ -> index in 4..5 }.joinToString() }
                    val clock = DateFormat.getTimeInstance().format(Date())
                    val additions = (current.keys - previous).mapNotNull { key ->
                        val line = current.getValue(key)
                        val uid = uidPattern.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
                        val name = packageManager.getPackagesForUid(uid)?.firstOrNull() ?: uid.toString()
                        if (policies[uid]?.alert == true) notifyEvent(uid, getString(R.string.access_seen), name)
                        "$clock • $name\n$line"
                    }
                    if (additions.isNotEmpty()) events.update { (additions + it).take(300) }
                    previous = current.keys
                    val now = SystemClock.elapsedRealtime()
                    val nextRx = TrafficStats.getTotalRxBytes()
                    val nextTx = TrafficStats.getTotalTxBytes()
                    val down = (nextRx - rx).coerceAtLeast(0) * 1000 / (now - time).coerceAtLeast(1)
                    val up = (nextTx - tx).coerceAtLeast(0) * 1000 / (now - time).coerceAtLeast(1)
                    if (history.size >= 24) history.removeFirst()
                    history.addLast(down + up)
                    notices.notify(41, notification("↓ ${formatThroughput(down)}/s   ↑ ${formatThroughput(up)}/s"))
                    time = now
                    rx = nextRx
                    tx = nextTx
                }.onFailure { errors.value = true }
                delay(4000)
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun applyDenied(next: Set<Int>): Boolean {
        val current = denied.value
        if (next == current && !errors.value) return true
        for (uid in (current + next)) {
            if (uid < 10000) return false
            val add = uid in next
            if (add && uid in current && !errors.value) continue
            val rule = "OUTPUT -m owner --uid-owner $uid -m comment --comment krillion_condition -j REJECT"
            val script = listOf("iptables", "ip6tables").joinToString("\n") { tool ->
                if (add) "$tool -C $rule || $tool -I $rule || exit 1"
                else "if $tool -C $rule; then $tool -D $rule || exit 1; else $tool -S OUTPUT >/dev/null || exit 1; fi"
            }
            if (add) denied.update { it + uid }
            if (Bridge.runShizukuCommand(this, script).isFailure) return false
            if (!add) denied.update { it - uid }
        }
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        unregisterReceiver(installs)
        active.value = false
        super.onDestroy()
    }
}
