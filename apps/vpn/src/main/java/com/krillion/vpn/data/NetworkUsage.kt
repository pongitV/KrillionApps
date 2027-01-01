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
