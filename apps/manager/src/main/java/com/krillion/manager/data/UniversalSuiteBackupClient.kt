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
