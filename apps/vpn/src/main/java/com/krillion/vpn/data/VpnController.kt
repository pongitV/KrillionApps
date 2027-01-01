package com.krillion.vpn.data

import android.content.Context
import android.net.TrafficStats
import android.os.SystemClock
import com.krillion.core.common.shizuku.KrillionShizukuBridge as Bridge
import com.krillion.vpn.R
import com.krillion.vpn.model.*
import com.krillion.vpn.service.KrillionVpnTileService
import com.krillion.vpn.widget.VpnWidgetProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class LinkUsage(val rx: Long, val tx: Long, val down: Long = 0, val up: Long = 0)
data class NetworkSnapshot(
    val time: Long = 0,
    val links: Map<String, LinkUsage> = emptyMap(),
    val sockets: List<String> = emptyList(),
    val history: Map<String, List<LinkUsage>> = emptyMap(),
)

internal fun parseLinks(raw: String, before: NetworkSnapshot, now: Long): Map<String, LinkUsage> =
    raw.lineSequence().mapNotNull { line ->
        val name = line.substringBefore(':').trim()
        if (name == "lo" || ':' !in line) return@mapNotNull null
        val values = line.substringAfter(':').trim().split(Regex("\\s+"))
        val rx = values.firstOrNull()?.toLongOrNull() ?: return@mapNotNull null
        val tx = values.getOrNull(8)?.toLongOrNull() ?: return@mapNotNull null
        val prev = before.links[name]
        fun rate(bytes: Long, old: Long?) = if (old == null || now <= before.time) 0L
            else (bytes - old).coerceAtLeast(0) * 1000 / (now - before.time)
        name to LinkUsage(rx, tx, rate(rx, prev?.rx), rate(tx, prev?.tx))
    }.toMap()

internal fun validNativeConfig(config: String): Boolean {
    val keys = setOf("PrivateKey", "Address", "DNS", "MTU", "PublicKey", "PresharedKey",
        "Endpoint", "AllowedIPs", "PersistentKeepalive", "IncludedApplications", "ExcludedApplications")
    val seen = mutableSetOf<String>()
    return config.length <= 65536 && config.lineSequence().all { line ->
        val key = line.substringBefore(" = ")
        line.isEmpty() || ((line == "[Interface]" || line == "[Peer]") && seen.add(line)) ||
            (key in keys && seen.add(key) && line.substringAfter(" = ", "").matches(Regex("[A-Za-z0-9_./+:, =\\[\\]-]+")))
    } && seen.containsAll(listOf("[Interface]", "[Peer]", "PrivateKey", "PublicKey", "Address", "AllowedIPs", "Endpoint"))
}

class VpnController private constructor(private val appContext: Context) {
    init { Bridge.init(appContext) }

    private val repository = VpnRepository.getInstance(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val stats = MutableStateFlow(VpnRuntimeStats())
    val runtimeStats = stats.asStateFlow()
    val snapshot = MutableStateFlow(NetworkSnapshot())
    internal val packageFirewall = PackageFirewall(appContext)
    val background = MutableStateFlow<Set<Int>?>(null)
    val addresses = MutableStateFlow<Map<Int, Set<String>>>(emptyMap())
    val blocked = MutableStateFlow<Map<Int, Int>?>(null)
    private val prefs = appContext.getSharedPreferences("native_tunnel", Context.MODE_PRIVATE)

    fun connect(mode: VpnConnectionMode, profile: VpnProfile?) {
        if (mode == VpnConnectionMode.WIREGUARD) change(true, profile)
    }
    fun disconnect() = change(false, null)
    fun toggleQuickConnect() = change(null, null)

    private fun change(up: Boolean?, selected: VpnProfile?) {
        scope.launch {
            lock.withLock {
                val db = repository.database.value
                val profile = selected ?: db.selectedProfile
                val prior = stats.value
                val failure = appContext.getString(R.string.native_failure)
                stats.value = prior.copy(state = VpnConnectionState.CONNECTING)
                runCatching {
                    check(Bridge.state.value.uid == 0 && Bridge.isReady()) { appContext.getString(R.string.root_required) }
                    val active = Bridge.runShizukuCommand(appContext,
                        "if ip link show krillion0 >/dev/null 2>&1; then echo yes; else echo no; fi").getOrThrow() == "yes"
                    val start = up ?: !active
                    if (active == start) {
                        check(!active) { appContext.getString(R.string.stop_first) }
                        return@runCatching VpnRuntimeStats()
                    }
                    val config = if (start) {
                        requireNotNull(profile) { appContext.getString(R.string.msg_no_profile_selected) }
                        require(!profile.amnezia.isActive) { appContext.getString(R.string.standard_only) }
                        require(db.security.splitTunnelMode != SplitTunnelMode.INCLUDE_APPS || db.security.splitTunnelPackages.isNotEmpty()) {
                            appContext.getString(R.string.choose_apps)
                        }
                        val raw = WireGuardConfigEngine.buildEffectiveWgQuick(profile, db.shield, db.security, appContext.packageName)
                        require(validNativeConfig(raw)) { appContext.getString(R.string.msg_profile_invalid) }
                        raw
                    } else "[Interface]\n"
                    val lib = appContext.applicationInfo.nativeLibraryDir
                    val action = if (start) "up" else "down"
                    val script = """
                        set -e
                        test "$(id -u)" = 0
                        umask 077
                        d=$(mktemp -d /data/local/tmp/krillion.XXXXXXXX)
                        cd "${'$'}d"
                        trap 'rm -f krillion0.conf wg; rmdir "${'$'}d"' EXIT
                        ln -s '$lib/libwg.so' wg
                        export PATH="${'$'}d:${'$'}PATH"
                        cat > krillion0.conf
                        '$lib/libwg-quick.so' $action "${'$'}d/krillion0.conf"
                    """.trimIndent()
                    check(Bridge.runShizukuCommand(appContext, script, 30000, config).isSuccess) { failure }
                    prefs.edit().putString("id", if (start) profile?.id else null).apply()
                    if (start) VpnRuntimeStats(state = VpnConnectionState.CONNECTED,
                        activeProfileId = profile?.id, activeProfileName = profile?.name.orEmpty(),
                        connectedSinceMillis = System.currentTimeMillis()) else VpnRuntimeStats()
                }.onSuccess { stats.value = it }.onFailure {
                    stats.value = prior.copy(state = if (prior.state == VpnConnectionState.CONNECTED) prior.state
                        else VpnConnectionState.ERROR, errorMessage = it.message ?: failure)
                }
                notifySystemSurfaces()
            }
        }
    }

    suspend fun sample(details: Boolean) = lock.withLock {
        val command = "cat /proc/net/dev; echo ---; " + if (details) "(ss -tnuei 2>/dev/null || ss -tnue 2>/dev/null) | head -161" else ":"
        val raw = if (Bridge.isReady()) Bridge.runShizukuCommand(appContext, command).getOrNull().orEmpty() else ""
        val now = SystemClock.elapsedRealtime()
        val old = snapshot.value
        val links = parseLinks(raw.substringBefore("---"), old, now).ifEmpty {
            val fallback = "Android: ${TrafficStats.getTotalRxBytes()} 0 0 0 0 0 0 0 ${TrafficStats.getTotalTxBytes()}"
            parseLinks(fallback, old, now)
        }
        snapshot.value = NetworkSnapshot(now, links, socketRows(raw.substringAfter("---", "")),
            links.mapValues { (name, link) -> (old.history[name].orEmpty() + link).takeLast(45) })
        val link = links["krillion0"]
        val prev = stats.value
        if (link != null) {
            val id = prefs.getString("id", null)
            stats.value = prev.copy(state = VpnConnectionState.CONNECTED, activeProfileId = id,
                activeProfileName = repository.database.value.profiles.find { it.id == id }?.name.orEmpty(),
                rxBytes = link.rx, txBytes = link.tx, rxBps = link.down, txBps = link.up,
                speedHistoryKbps = (prev.speedHistoryKbps + (link.down + link.up) / 1024f).takeLast(40))
        } else if ("Android" !in links && prev.state == VpnConnectionState.CONNECTED) stats.value = VpnRuntimeStats()
    }

    suspend fun readRules(root: Boolean) {
        packageFirewall.refresh()
        val query = "cmd netpolicy list restrict-background-blacklist"
        val policy = Bridge.runShizukuCommand(appContext, query).getOrNull()
        background.value = policy?.takeIf { it.contains("UID", true) }?.let {
            Regex("\\d+").findAll(it).mapNotNull { match -> match.value.toIntOrNull() }.toSet()
        }
        if (root) {
            val raw = Bridge.runShizukuCommand(appContext,
                "iptables -S OUTPUT && ip6tables -S OUTPUT").getOrNull()
            blocked.value = raw?.let(::parseRules)
            if (raw != null) {
                val ids = raw.lineSequence().filter { "krillion_condition" in it }.mapNotNull {
                    it.substringAfter("--uid-owner ", "").substringBefore(" ").toIntOrNull()
                }.toSet()
                com.krillion.vpn.service.FirewallMonitor.denied.value = ids
            }
            addresses.value = raw?.let(::parseAddresses).orEmpty()
        } else {
            blocked.value = null
            addresses.value = emptyMap()
        }
    }

    suspend fun setBackground(uid: Int, restricted: Boolean): Boolean {
        require(uid >= 10000)
        val action = if (restricted) "add" else "remove"
        val result = Bridge.runShizukuCommand(appContext, "cmd netpolicy $action restrict-background-blacklist $uid")
        readRules(Bridge.state.value.uid == 0)
        return result.isSuccess && background.value?.contains(uid) == restricted
    }

    suspend fun setAddress(uid: Int, address: String, denied: Boolean): Boolean {
        require(uid >= 10000 && numericAddress(address))
        val ip = java.net.InetAddress.getByName(address).hostAddress ?: return false
        val tool = if (':' in ip) "ip6tables" else "iptables"
        val rule = "OUTPUT -d $ip -m owner --uid-owner $uid -m comment --comment krillion_address -j REJECT"
        val command = if (denied) "$tool -C $rule || $tool -I $rule" else "$tool -D $rule"
        val result = Bridge.runShizukuCommand(appContext, command)
        readRules(true)
        return result.isSuccess && blocked.value != null && (ip in addresses.value[uid].orEmpty()) == denied
    }

    suspend fun setRule(uid: Int, mask: Int): Boolean {
        require(uid >= 10000 && mask in 0..BOTH)
        val old = blocked.value?.getOrDefault(uid, 0) ?: return false
        val result = Bridge.runShizukuCommand(appContext, firewallChange(uid, old, mask))
        readRules(true)
        return result.isSuccess && blocked.value?.getOrDefault(uid, 0) == mask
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
