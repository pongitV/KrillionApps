package com.krillion.manager.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.krillion.manager.model.KrillionAppSpec
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

data class InstalledAppInfo(
    val installed: Boolean,
    val versionName: String? = null,
    val versionCode: Long? = null,
    val isLaunchable: Boolean = false,
    val sourceDir: String? = null,
)

object InstalledAppsInspector {

    fun inspectAll(context: Context, apps: List<KrillionAppSpec>): Map<String, InstalledAppInfo> {
        val pm = context.packageManager
        return apps.associate { spec ->
            spec.packageName to inspectSingle(pm, spec.packageName)
        }
    }

    private fun inspectSingle(pm: PackageManager, packageName: String): InstalledAppInfo {
        val packageInfo: PackageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            return InstalledAppInfo(installed = false)
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }

        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        val apkPath = packageInfo.applicationInfo?.publicSourceDir
            ?: packageInfo.applicationInfo?.sourceDir
        return InstalledAppInfo(
            installed = true,
            versionName = packageInfo.versionName ?: "?",
            versionCode = versionCode,
            isLaunchable = launchIntent != null,
            sourceDir = apkPath,
        )
    }

    fun computeSha256(filePath: String): String? = runCatching {
        val file = File(filePath)
        if (!file.isFile || !file.canRead()) return@runCatching null
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    fun openApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppSystemSettings(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
