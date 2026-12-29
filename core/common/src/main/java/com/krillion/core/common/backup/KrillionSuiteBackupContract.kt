package com.krillion.core.common.backup

import android.net.Uri

/**
 * Contrato IPC local para backup e restauração universal entre o Krillion Manager e os apps da suíte.
 */
object KrillionSuiteBackupContract {
    fun authorityFor(packageName: String): String = "$packageName.krillion_backup"

    fun contentUriFor(packageName: String): Uri = Uri.parse("content://${authorityFor(packageName)}")

    const val METHOD_EXPORT_SNAPSHOT = "export_snapshot"
    const val METHOD_RESTORE_SNAPSHOT = "restore_snapshot"
    const val KEY_APP_ID = "app_id"
    const val KEY_SNAPSHOT_JSON = "snapshot_json"
    const val KEY_RESTORED_COUNT = "restored_count"
    const val KEY_ERROR = "error"
    const val ALLOWED_CALLER_PACKAGE = "com.krillion.manager"
}
