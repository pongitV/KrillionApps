package com.krillion.automations

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.*
import android.media.AudioManager
import android.net.*
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.core.common.Entry
import com.krillion.core.common.LocalJournal
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime

internal val running = MutableStateFlow(false)
private val gate = Mutex()

private fun Context.device(): Device {
    val battery = getSystemService(BatteryManager::class.java)
    val net = getSystemService(ConnectivityManager::class.java)
    return Device(battery.isCharging, net.getNetworkCapabilities(net.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
        getSystemService(PowerManager::class.java).isInteractive, battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY))
}

internal fun Context.canWatchApps(): Boolean {
    val ops = getSystemService(AppOpsManager::class.java)
    @Suppress("DEPRECATION")
    return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
}

private fun Context.notice(title: String, text: String, target: Intent? = null, persistent: Boolean = false): Notification {
    val id = if (persistent) "monitor" else "routines"
    getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(id,
        getString(if (persistent) R.string.monitor else R.string.routines),
        if (persistent) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT))
    val builder = NotificationCompat.Builder(this, id).setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setContentTitle(title).setContentText(text).setOngoing(persistent).setAutoCancel(!persistent)
        .setContentIntent(PendingIntent.getActivity(this, title.hashCode(), target ?: Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
    if (persistent) builder.addAction(0, getString(R.string.stop), PendingIntent.getService(this, 0,
        Intent(this, Monitor::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE))
    return builder.build()
}

internal suspend fun Context.execute(rule: Entry, manual: Boolean) = gate.withLock {
    val now = LocalDateTime.now()
    var result = 0
    var detail = ""
    try {
        val value = rule[5]
        if (!rule.allowed(device(), now)) {
            result = 1
        } else when (rule.action) {
            0, 1 -> {
                val target = if (rule.action == 1) requireNotNull(packageManager.getLaunchIntentForPackage(value)) else null
                if (target != null && manual) startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else {
                    val nm = getSystemService(NotificationManager::class.java)
                    check(nm.areNotificationsEnabled())
                    val notification = notice(rule[0], value, target)
                    check(nm.getNotificationChannel("routines").importance != NotificationManager.IMPORTANCE_NONE)
                    nm.notify(rule.ref, 2, notification)
                    if (target != null) result = 3
                }
            }
            10, 11 -> applyGroup(value, rule.action == 10)
            2 -> {
                val audio = getSystemService(AudioManager::class.java)
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * value.toInt().coerceIn(0,100) / 100, 0)
            }
            else -> {
                val command = when (rule.action) {
                    3 -> "cmd power set-mode 1"
                    4 -> "cmd power set-mode 0"
                    5 -> "settings put system screen_brightness ${(value.toInt().coerceIn(1,100)*255/100)}"
                    6 -> "settings put system accelerometer_rotation 1"
                    7 -> "settings put system accelerometer_rotation 0"
                    PRIVATE_DNS -> {
                        require(dnsHost(value))
                        "settings put global private_dns_specifier $value && settings put global private_dns_mode hostname"
                    }
                    AUTO_DNS -> "settings put global private_dns_mode opportunistic"
                    else -> error("Unknown action")
                }
                KrillionShizukuBridge.runShizukuCommand(this, command, 10000).getOrThrow()
            }
        }
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        result = 2
        detail = e.javaClass.simpleName
    }
    LocalJournal.put(this, Entry("run", rule.ref, rule.fields + listOf(result.toString(), detail, manual.toString())))
}

class Monitor : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastBattery = -1
    private var previousMinute = ""
    private var lastApp = ""
    private var since = System.currentTimeMillis()
    private var connected = false
    private var listening = false
    private fun fire(type: Int, pkg: String = "", previous: Int = -1, current: Int = -1) {
        val now = LocalDateTime.now()
        LocalJournal.entries.value.orEmpty().filter { it.type == "rule" && it.matches(type, now, previous, current, pkg) }
            .forEach { scope.launch { execute(it, false) } }
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> fire(2)
                Intent.ACTION_POWER_DISCONNECTED -> fire(3)
                Intent.ACTION_SCREEN_OFF -> fire(4)
                Intent.ACTION_SCREEN_ON -> fire(5)
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra("level", -1) * 100 / intent.getIntExtra("scale", 100).coerceAtLeast(1)
                    if (level >= 0) {
                        fire(BATTERY, previous = lastBattery, current = level)
                        lastBattery = level
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> if (!isInitialStickyBroadcast && intent.getIntExtra("state", 0) == 1) fire(8)
            }
        }
    }
    private var ssid: String? = null
    private var probe: Job? = null
    private var currentNetwork: Network? = null

    private fun leaveWifi() {
        probe?.cancel()
        ssid = null
        if (connected) fire(DISCONNECTED)
        connected = false
    }

    private fun checkName() {
        if (probe?.isActive == true || !connected || !KrillionShizukuBridge.isReady()) return
        if (LocalJournal.entries.value.orEmpty().none { it.type == "rule" && it.enabled && it.trigger == NETWORK }) return
        probe = scope.launch {
            repeat(3) {
                val info = KrillionShizukuBridge.runShizukuCommand(this@Monitor, "cmd wifi status", 5000).getOrNull()
                ensureActive()
                val name = info?.let(::wifiName)
                if (name != null) {
                    if (ssid != name) fire(NETWORK, name)
                    ssid = name
                    return@launch
                }
                delay(1800)
            }
        }
    }

    private val network = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            scope.launch {
                if (network != currentNetwork) {
                    probe?.cancel()
                    currentNetwork = network
                }
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    if (!connected) fire(7)
                    connected = true
                    checkName()
                } else leaveWifi()
            }
        }
        override fun onLost(network: Network) {
            scope.launch { if (network == currentNetwork) { currentNetwork = null; leaveWifi() } }
        }
    }

    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
        if (running.value) return START_NOT_STICKY
        startForeground(1, notice(getString(R.string.app_name), getString(R.string.active), persistent = true))
        running.value = true
        scope.launch {
            LocalJournal.load(this@Monitor)
            if (LocalJournal.entries.value == null) { stopSelf(); return@launch }
            connected = device().wifi
            KrillionShizukuBridge.init(applicationContext)
            ContextCompat.registerReceiver(this@Monitor, receiver, IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_HEADSET_PLUG)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            listening = true
            getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(network)
            while (isActive) {
                val minute = LocalDateTime.now().withSecond(0).withNano(0).toString()
                if (previousMinute != minute) {
                    if (previousMinute.isNotEmpty()) fire(CLOCK)
                    previousMinute = minute
                }
                val now = System.currentTimeMillis()
                val watch = LocalJournal.entries.value.orEmpty().any { it.type == "rule" && it.enabled && it.trigger == APP } && canWatchApps()
                if (watch) {
                    val events = getSystemService(UsageStatsManager::class.java).queryEvents(since, now)
                    val event = UsageEvents.Event()
                    while (events != null && events.hasNextEvent()) {
                        events.getNextEvent(event)
                        if (event.eventType == 1 && event.packageName != lastApp) {
                            lastApp = event.packageName
                            fire(APP, lastApp)
                        }
                    }
                }
                since = now
                delay(if (watch) 3000 else 15000)
            }
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        running.value = false
        scope.cancel()
        if (listening) {
            unregisterReceiver(receiver)
            runCatching { getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(network) }
        }
        super.onDestroy()
    }
}
