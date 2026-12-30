package com.krillion.appmanager.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.krillion.appmanager.model.ComponentEntry
import com.krillion.appmanager.model.ComponentKind
import com.krillion.appmanager.model.DebloatDatabase
import com.krillion.appmanager.model.DebloatTier
import com.krillion.appmanager.model.ManagedAppEntry
import com.krillion.appmanager.model.TrackerScannerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Inspetor local via PackageManager para permissões, componentes, assinatura SHA-256 e shell root opcional.
 */
object PackageInspector {
    suspend fun inspectAll(context: Context): List<ManagedAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val flags = (
            PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
            )
        val packages: List<PackageInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
        }.getOrDefault(emptyList())

        packages.mapNotNull { pkg -> buildEntry(pm, pkg) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun inspectSingle(context: Context, packageName: String): ManagedAppEntry? = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val flags = (
            PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
            )
        val pkg = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull() ?: return@withContext null
        buildEntry(pm, pkg)
    }

    private fun buildEntry(pm: PackageManager, pkg: PackageInfo): ManagedAppEntry? {
            val appInfo = pkg.applicationInfo ?: return null
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val sourcePath = appInfo.publicSourceDir ?: appInfo.sourceDir.orEmpty()
            val apkSize = sourcePath.takeIf { it.isNotBlank() }?.let { File(it).length() } ?: 0L
            val label = runCatching { appInfo.loadLabel(pm).toString() }.getOrDefault(pkg.packageName)

            val components = buildList {
                pkg.activities?.forEach { a ->
                    add(ComponentEntry(a.name.orEmpty(), ComponentKind.ACTIVITY, a.exported, a.enabled))
                }
                pkg.services?.forEach { s ->
                    add(ComponentEntry(s.name.orEmpty(), ComponentKind.SERVICE, s.exported, s.enabled))
                }
                pkg.receivers?.forEach { r ->
                    add(ComponentEntry(r.name.orEmpty(), ComponentKind.RECEIVER, r.exported, r.enabled))
                }
                pkg.providers?.forEach { p ->
                    add(ComponentEntry(p.name.orEmpty(), ComponentKind.PROVIDER, p.exported, p.enabled))
                }
            }

            val rawPerms = pkg.requestedPermissions.orEmpty()
            val flagsArr = pkg.requestedPermissionsFlags
            val grantedPerms = buildList {
                if (flagsArr != null) {
                    rawPerms.forEachIndexed { idx, perm ->
                        val clean = perm?.trim().orEmpty()
                        if (clean.isNotEmpty() && idx < flagsArr.size && (flagsArr[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) {
                            add(clean)
                        }
                    }
                }
            }.distinct()
            val reqPerms = rawPerms.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.distinct()

            val installer = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    pm.getInstallSourceInfo(pkg.packageName).installingPackageName.orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(pkg.packageName).orEmpty()
                }
            }.getOrDefault("")

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }

            val debloat = DebloatDatabase.lookup(pkg.packageName)
            val trackers = TrackerScannerEngine.scanComponents(components)

            return ManagedAppEntry(
                packageName = pkg.packageName,
                label = label,
                versionName = pkg.versionName ?: "?",
                versionCode = versionCode,
                isSystem = isSystem,
                isEnabled = appInfo.enabled,
                isUpdatedSystem = isUpdatedSystem,
                targetSdk = appInfo.targetSdkVersion,
                minSdk = appInfo.minSdkVersion,
                apkSizeBytes = apkSize,
                sourceDir = sourcePath,
                installerPackage = installer,
                firstInstallTime = pkg.firstInstallTime,
                lastUpdateTime = pkg.lastUpdateTime,
                requestedPermissions = reqPerms,
                grantedPermissions = grantedPerms,
                components = components,
                debloatTier = debloat?.tier ?: DebloatTier.UNKNOWN,
                debloatNote = debloat?.description.orEmpty(),
                trackers = trackers,
                uid = appInfo.uid,
            )
    }

    suspend fun computeApkSha256(sourcePath: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(sourcePath)
            if (!file.isFile || !file.canRead()) return@runCatching null
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(8192)
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    digest.update(buf, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    suspend fun exportApkToUri(context: Context, sourcePath: String, uri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = File(sourcePath)
                if (!src.isFile || !src.canRead()) return@runCatching false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(src).use { input -> input.copyTo(out) }
                } ?: error("Output stream unavailable")
                true
            }.getOrDefault(false)
        }

    fun isRootAvailable(): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/vendor/bin/su", "/su/bin/su")
        return paths.any { File(it).exists() }
    }

    suspend fun executeRootShell(script: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val proc = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().use { it.readText() }
            val code = proc.waitFor()
            if (code != 0) error(out.ifBlank { "Exit $code" })
            out
        }
    }

    fun openApp(context: Context, packageName: String): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openSystemSettings(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
