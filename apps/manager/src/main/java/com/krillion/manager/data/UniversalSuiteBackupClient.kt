package com.krillion.manager.data

import android.content.Context
import android.os.Bundle
import com.krillion.core.common.backup.AppBackupSnapshot
import com.krillion.core.common.backup.KrillionSuiteBackupArchive
import com.krillion.core.common.backup.KrillionSuiteBackupContract
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cliente IPC no Krillion Manager para coletar e restaurar snapshots de dados de todos os apps instalados.
 */
object UniversalSuiteBackupClient {
    val legacy = mapOf("appmanager" to ("freezer" to "krillion_freezer_db.json"),
        "systemtools" to ("sysinfo" to "krillion_sysinfo_filters.json"))

    suspend fun migrate(context: Context, app: KrillionAppSpec): Boolean = withContext(Dispatchers.IO) {
        val (old, path) = legacy.getValue(app.id)
        val pkg = "com.krillion.$old"
        val pm = context.packageManager
        val signature = android.content.pm.PackageManager.SIGNATURE_MATCH
        if (pm.checkSignatures(context.packageName, pkg) != signature ||
            pm.checkSignatures(context.packageName, app.packageName) != signature) return@withContext false
        fun readSnapshot(name: String): AppBackupSnapshot? {
            val response = context.contentResolver.call(KrillionSuiteBackupContract.contentUriFor(name),
                KrillionSuiteBackupContract.METHOD_EXPORT_SNAPSHOT, null, null)
            return response?.getString(KrillionSuiteBackupContract.KEY_SNAPSHOT_JSON)
                ?.let(KrillionSuiteBackupArchive::decodeAppSnapshot)?.takeIf { it.packageName == name }
        }
        val source = readSnapshot(pkg) ?: return@withContext false
        val dest = readSnapshot(app.packageName) ?: return@withContext false
        val file = source.files.singleOrNull { it.relativePath == path } ?: return@withContext false
        if (dest.files.any { it.relativePath == path }) return@withContext false
        restoreSnapshots(context, listOf(dest.copy(files = listOf(file)))).second == 1
    }

    suspend fun exportAllInstalledApps(
        context: Context,
        apps: List<KrillionAppSpec>,
        installedMap: Map<String, InstalledAppInfo>,
    ): List<AppBackupSnapshot> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val snapshots = mutableListOf<AppBackupSnapshot>()
        for (spec in apps) {
            val installed = installedMap[spec.packageName]?.installed == true
            if (!installed && spec.packageName != context.packageName) continue
            val res = runCatching {
                val args = Bundle().apply {
                    putString(KrillionSuiteBackupContract.KEY_APP_ID, spec.id)
                }
                resolver.call(
                    KrillionSuiteBackupContract.contentUriFor(spec.packageName),
                    KrillionSuiteBackupContract.METHOD_EXPORT_SNAPSHOT,
                    null,
                    args,
                )
            }.getOrNull() ?: continue
            val raw = res.getString(KrillionSuiteBackupContract.KEY_SNAPSHOT_JSON) ?: continue
            KrillionSuiteBackupArchive.decodeAppSnapshot(raw)?.let { snapshots += it }
        }
        snapshots
    }

    suspend fun restoreSnapshots(
        context: Context,
        snapshots: List<AppBackupSnapshot>,
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var restoredApps = 0
        var restoredFiles = 0
        for (snap in snapshots) {
            val res = runCatching {
                val args = Bundle().apply {
                    putString(
                        KrillionSuiteBackupContract.KEY_SNAPSHOT_JSON,
                        KrillionSuiteBackupArchive.encodeAppSnapshot(snap),
                    )
                }
                resolver.call(
                    KrillionSuiteBackupContract.contentUriFor(snap.packageName),
                    KrillionSuiteBackupContract.METHOD_RESTORE_SNAPSHOT,
                    null,
                    args,
                )
            }.getOrNull() ?: continue
            val error = res.getString(KrillionSuiteBackupContract.KEY_ERROR)
            if (error.isNullOrBlank()) {
                restoredApps++
                restoredFiles += res.getInt(KrillionSuiteBackupContract.KEY_RESTORED_COUNT, 0)
            }
        }
        restoredApps to restoredFiles
    }
}
