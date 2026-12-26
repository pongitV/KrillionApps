package com.krillion.freezer.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.freezer.model.FreezeMode
import com.krillion.freezer.model.FreezerAppEntry
import com.krillion.freezer.model.FreezerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Controlador local para leitura de estado (habilitado/suspenso) e execução via Root/ADB.
 */
object FreezerController {
    suspend fun scanPackages(context: Context): List<FreezerAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val list = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
        }.getOrDefault(emptyList())

        list.mapNotNull { pkg ->
            val info = pkg.applicationInfo ?: return@mapNotNull null
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isSuspended = (info.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg.packageName)
            FreezerAppEntry(
                packageName = pkg.packageName,
                label = label,
                isSystem = isSystem,
                isEnabled = info.enabled,
                isSuspended = isSuspended,
            )
        }.sortedWith(compareBy<FreezerAppEntry> { !it.isFrozen }.thenBy { it.label.lowercase() })
    }

    fun isRootAvailable(): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su", "/su/bin/su")
        return paths.any { File(it).exists() }
    }

    suspend fun runScriptWithRoot(script: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val proc = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val output = proc.inputStream.bufferedReader().use { it.readText() }
            val exitCode = proc.waitFor()
            if (exitCode != 0) error(output.ifBlank { "Exit $exitCode" })
            output
        }
    }

    suspend fun runSingleWithRoot(packageName: String, mode: FreezeMode, freeze: Boolean): Result<String> {
        val cmd = if (freeze) {
            FreezerEngine.buildFreezeCommand(packageName, mode)
        } else {
            FreezerEngine.buildUnfreezeCommand(packageName, mode)
        }
        return runScriptWithRoot(cmd)
    }

    suspend fun executeBatch(context: Context, script: String): Result<String> =
        KrillionShizukuBridge.runPrivilegedCommand(context, script)

    suspend fun executeSingle(
        context: Context,
        packageName: String,
        mode: FreezeMode,
        freeze: Boolean,
    ): Result<String> {
        val cmd = if (freeze) {
            FreezerEngine.buildFreezeCommand(packageName, mode)
        } else {
            FreezerEngine.buildUnfreezeCommand(packageName, mode)
        }
        return KrillionShizukuBridge.runPrivilegedCommand(context, cmd)
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
