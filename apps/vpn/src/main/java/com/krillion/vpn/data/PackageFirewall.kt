package com.krillion.vpn.data

import android.content.Context
import android.provider.Settings
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class PackageRules(val supported: Boolean, val denied: Set<Int>)

internal object ConnectivityCommands {
    val validPackage = Regex("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+")
    const val probe = "cmd connectivity help; cmd connectivity get-chain3-enabled 2>/dev/null || :"

    fun supported(output: String) =
        ("set-chain3-enabled" in output && "set-package-networking-enabled" in output) ||
            output.lineSequence().any { it == "chain:enabled" || it == "chain:disabled" }

    fun change(pkg: String, block: Boolean): String {
        require(validPackage.matches(pkg))
        return buildList {
            // Chain 3 is shared. Never turn it off when removing one package rule.
            if (block) add("cmd connectivity set-chain3-enabled true || exit 1")
            add("cmd connectivity set-package-networking-enabled ${!block} $pkg || exit 1")
            add("cmd connectivity get-package-networking-enabled $pkg 2>/dev/null || :")
            if (block) add("cmd connectivity get-chain3-enabled 2>/dev/null || :")
        }.joinToString("\n")
    }

    fun confirmed(pkg: String, block: Boolean, output: String): Boolean {
        val lines = output.lines()
        if (block && "chain:disabled" in lines) return false
        val readback = lines.firstOrNull { it == "$pkg:deny" || it == "$pkg:allow" }
        if (readback != null) return readback == if (block) "$pkg:deny" else "$pkg:allow"
        // Android versions without a getter still report the accepted package on write.
        val status = if (block) "Disabled" else "Enabled"
        return lines.any { it.startsWith("$status networking for $pkg,") || it == "$status networking for $pkg" }
    }
}

internal class PackageFirewall(private val context: Context) {
    private val prefs = context.getSharedPreferences("package_firewall", Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val current = MutableStateFlow<PackageRules?>(null)
    val state = current.asStateFlow()

    private fun boot() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    private fun installedUid(pkg: String): Int? {
        if (!ConnectivityCommands.validPackage.matches(pkg) || pkg == context.packageName) return null
        return runCatching { context.packageManager.getApplicationInfo(pkg, 0).uid }.getOrNull()
            ?.takeIf { it >= 10000 && it != android.os.Process.myUid() }
    }

    private fun saved(): Map<String, Int> {
        val generation = boot()
        if (generation < 0 || prefs.getInt("boot", -1) != generation) return emptyMap()
        return prefs.getStringSet("packages", emptySet()).orEmpty().mapNotNull { entry ->
            val pkg = entry.substringBefore(':')
            val uid = entry.substringAfter(':').toIntOrNull() ?: return@mapNotNull null
            if (installedUid(pkg) == uid) pkg to uid else null
        }.toMap()
    }

    suspend fun refresh() = withContext(Dispatchers.IO) {
        lock.withLock {
            val output = KrillionShizukuBridge.runShizukuCommand(context, ConnectivityCommands.probe).getOrNull()
            if (output == null) {
                current.value = null
                return@withLock
            }
            val supported = ConnectivityCommands.supported(output)
            val denied = saved().toMutableMap()
            if (supported && output.lines().contains("chain:disabled")) denied.clear()
            if (supported && "get-package-networking-enabled" in output) {
                // Only recheck rules managed here, never probe every installed package.
                for (chunk in denied.keys.toList().chunked(32)) {
                    val query = chunk.joinToString("\n") { "cmd connectivity get-package-networking-enabled $it 2>/dev/null || :" }
                    val replies = KrillionShizukuBridge.runShizukuCommand(context, query).getOrNull()?.lines() ?: continue
                    chunk.forEach { if ("$it:allow" in replies) denied.remove(it) }
                }
            }
            current.value = PackageRules(supported, denied.values.toSet())
        }
    }

    suspend fun change(app: VpnInstalledApp, block: Boolean): Boolean = withContext(Dispatchers.IO + NonCancellable) {
        lock.withLock {
            val pkg = app.packageName
            if (installedUid(pkg) != app.uid || current.value?.supported != true) return@withLock false
            val command = ConnectivityCommands.change(pkg, block)
            val response = KrillionShizukuBridge.runShizukuCommand(context, command).getOrNull() ?: return@withLock false
            if (!ConnectivityCommands.confirmed(pkg, block, response)) return@withLock false
            val denied = saved().filterValues { it != app.uid }.toMutableMap()
            if (block) denied[pkg] = app.uid
            prefs.edit().putInt("boot", boot()).putStringSet("packages",
                denied.map { "${it.key}:${it.value}" }.toSet()).apply()
            current.value = PackageRules(true, denied.values.toSet())
            true
        }
    }
}
