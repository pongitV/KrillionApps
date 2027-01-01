package com.krillion.vpn.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val WIFI = 1
internal const val MOBILE = 2
internal const val BOTH = WIFI or MOBILE

internal fun parseRules(raw: String): Map<Int, Int> {
    val uidPattern = Regex("--uid-owner (\\d+)\\b")
    val masks = mutableMapOf<Int, Int>()
    for (line in raw.lineSequence()) {
        val uid = uidPattern.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: continue
        val mask = when {
            "krillion_net_wifi" in line -> WIFI
            "krillion_net_mobile" in line -> MOBILE
            "krillion_net" in line -> BOTH
            else -> continue
        }
        masks[uid] = (masks[uid] ?: 0) or mask
    }
    return masks
}

internal fun firewallChange(uid: Int, old: Int, next: Int): String {
    require(uid >= 10000 && old in 0..BOTH && next in 0..BOTH)
    fun commands(mask: Int): List<Pair<String, String>> {
        val (interfaces, tag) = when (mask) {
            BOTH -> listOf("") to "krillion_net"
            WIFI -> listOf("wlan+", "wifi+", "swlan+") to "krillion_net_wifi"
            MOBILE -> listOf("rmnet+", "ccmni+", "pdp+", "wwan+", "v4-rmnet+", "v4-ccmni+") to "krillion_net_mobile"
            else -> return emptyList()
        }
        return interfaces.flatMap { iface ->
            val device = if (iface.isBlank()) "" else "-o $iface "
            val rule = "OUTPUT ${device}-m owner --uid-owner $uid -m comment --comment $tag -j REJECT"
            listOf("iptables" to rule, "ip6tables" to rule)
        }
    }
    if (old == next) return ":"
    // Install new restrictions first. Reverse only changes made by this operation on failure.
    return buildString {
        appendLine("undo=''")
        appendLine("rollback() { sh -c \"${'$'}undo\"; exit 1; }")
        for ((tool, rule) in commands(next)) {
            appendLine("$tool -I $rule || rollback")
            appendLine("undo=\"$tool -D $rule; ${'$'}undo\"")
        }
        for ((tool, rule) in commands(old)) {
            appendLine("if $tool -C $rule; then")
            appendLine("  $tool -D $rule || rollback")
            appendLine("  undo=\"$tool -I $rule; ${'$'}undo\"")
            appendLine("fi")
        }
    }
}

internal data class UsageReport(
    val granted: Boolean,
    val rows: Map<Int, Map<Int, LinkUsage>>,
)

@Suppress("DEPRECATION")
internal suspend fun readAppUsage(context: Context): UsageReport = withContext(Dispatchers.IO) {
    val ops = context.getSystemService(AppOpsManager::class.java)
    val granted = ops?.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
        AppOpsManager.MODE_ALLOWED
    if (!granted) return@withContext UsageReport(false, emptyMap())
    val manager = context.getSystemService(NetworkStatsManager::class.java)
    val end = System.currentTimeMillis()
    val result = mutableMapOf<Int, Map<Int, LinkUsage>>()
    for ((kind, type) in listOf(WIFI to ConnectivityManager.TYPE_WIFI, MOBILE to ConnectivityManager.TYPE_MOBILE)) {
        runCatching {
            val stats = manager?.querySummary(type, null, end - 86400000L, end) ?: return@runCatching
            val rows = mutableMapOf<Int, LinkUsage>()
            try {
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket() && stats.getNextBucket(bucket)) {
                    if (bucket.uid < 0 || bucket.rxBytes + bucket.txBytes <= 0) continue
                    val prev = rows[bucket.uid] ?: LinkUsage(0, 0)
                    rows[bucket.uid] = LinkUsage(prev.rx + bucket.rxBytes, prev.tx + bucket.txBytes)
                }
                result[kind] = rows
            } finally { stats.close() }
        }
    }
    UsageReport(true, result)
}

internal fun parseAddresses(raw: String): Map<Int, Set<String>> {
    val rows = mutableMapOf<Int, MutableSet<String>>()
    val uidPattern = Regex("--uid-owner (\\d+)\\b")
    val dest = Regex(" -d ([a-fA-F0-9.:]+)")
    for (line in raw.lineSequence().filter { "krillion_address" in it }) {
        val uid = uidPattern.find(line)?.groupValues?.get(1)?.toIntOrNull() ?: continue
        val ip = dest.find(line)?.groupValues?.get(1) ?: continue
        if (numericAddress(ip)) java.net.InetAddress.getByName(ip).hostAddress?.let {
            rows.getOrPut(uid) { mutableSetOf() }.add(it)
        }
    }
    return rows
}

internal fun conditionalBlock(screenOff: Boolean, roaming: Boolean, background: Boolean,
    interactive: Boolean, isRoaming: Boolean, inBackground: Boolean): Boolean =
    (screenOff && !interactive) || (roaming && isRoaming) || (background && inBackground)

internal fun validCapture(bytes: ByteArray): Boolean {
    if (bytes.size < 24) return false
    val data = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    if (data.getInt(0) != 0xa1b2c3d4.toInt() || data.getInt(20) !in setOf(113, 276)) return false
    var offset = 24
    var count = 0
    while (offset + 16 <= bytes.size) {
        val length = data.getInt(offset + 8)
        if (length !in 1..36) return false
        offset += 16 + length
        count++
    }
    return count in 1..256 && offset == bytes.size
}

internal fun socketRows(text: String): List<String> {
    val rows = mutableListOf<String>()
    val counters = Regex("""\b(bytes_sent|bytes_received|bytes_acked):(\d+)\b""")
    for (line in text.lineSequence()) {
        val trimmed = line.trim()
        if (trimmed.startsWith("tcp") || trimmed.startsWith("udp")) {
            if (rows.size == 80) break
            rows.add(trimmed)
        } else if (rows.isNotEmpty() && line.firstOrNull()?.isWhitespace() == true) {
            val values = counters.findAll(line).associate { it.groupValues[1] to it.groupValues[2] }
            val received = values["bytes_received"]
            val sent = values["bytes_sent"] ?: values["bytes_acked"]
            if (received != null || sent != null) {
                rows[rows.lastIndex] += "\n↓ ${received ?: "—"} B   ↑ ${sent ?: "—"} B"
            }
        }
    }
    return rows
}
