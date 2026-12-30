package com.krillion.core.common.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.krillion.core.common.AtomicFileStore
import java.io.File

/**
 * ContentProvider compartilhado em `:core:common` para exportar e restaurar snapshots locais
 * de dados do app exclusivamente para o Krillion Manager com a mesma assinatura digital.
 */
class KrillionSuiteBackupProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context ?: return Bundle().apply { putString(KrillionSuiteBackupContract.KEY_ERROR, "No context") }
        ensureAuthorizedCaller(ctx)

        return when (method) {
            KrillionSuiteBackupContract.METHOD_EXPORT_SNAPSHOT -> {
                val appId = extras?.getString(KrillionSuiteBackupContract.KEY_APP_ID)
                    ?.takeIf { it.isNotBlank() }
                    ?: ctx.packageName.substringAfterLast('.')
                val snapshot = exportLocalSnapshot(ctx, appId)
                Bundle().apply {
                    putString(
                        KrillionSuiteBackupContract.KEY_SNAPSHOT_JSON,
                        KrillionSuiteBackupArchive.encodeAppSnapshot(snapshot),
                    )
                }
            }
            KrillionSuiteBackupContract.METHOD_RESTORE_SNAPSHOT -> {
                val rawJson = extras?.getString(KrillionSuiteBackupContract.KEY_SNAPSHOT_JSON).orEmpty()
                val snapshot = KrillionSuiteBackupArchive.decodeAppSnapshot(rawJson)
                    ?: return Bundle().apply { putString(KrillionSuiteBackupContract.KEY_ERROR, "Invalid snapshot") }
                if (snapshot.packageName != ctx.packageName) {
                    return Bundle().apply { putString(KrillionSuiteBackupContract.KEY_ERROR, "Package mismatch") }
                }
                val restored = restoreLocalSnapshot(ctx, snapshot)
                Bundle().apply { putInt(KrillionSuiteBackupContract.KEY_RESTORED_COUNT, restored) }
            }
            else -> Bundle().apply { putString(KrillionSuiteBackupContract.KEY_ERROR, "Unsupported method: $method") }
        }
    }

    private fun ensureAuthorizedCaller(ctx: Context) {
        val caller = callingPackage ?: throw SecurityException("Unknown caller package")
        if (caller == ctx.packageName) return
        if (caller != KrillionSuiteBackupContract.ALLOWED_CALLER_PACKAGE) {
            throw SecurityException("Caller not allowed: $caller")
        }
        val sigMatch = ctx.packageManager.checkSignatures(caller, ctx.packageName)
        if (sigMatch != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("Signature mismatch for caller: $caller")
        }
    }

    private fun exportLocalSnapshot(ctx: Context, appId: String): AppBackupSnapshot {
        val rootDir = ctx.filesDir
        val files = mutableListOf<BackupFileBlob>()
        walkSnapshotFiles(rootDir, rootDir, depth = 0, out = files)
        val versionName = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            }
            info.versionName.orEmpty()
        }.getOrDefault("")
        return AppBackupSnapshot(
            appId = appId,
            packageName = ctx.packageName,
            versionName = versionName,
            exportedAtMillis = System.currentTimeMillis(),
            files = files,
        )
    }

    private fun walkSnapshotFiles(
        rootDir: File,
        currentDir: File,
        depth: Int,
        out: MutableList<BackupFileBlob>,
    ) {
        if (depth > MAX_DEPTH || out.size >= MAX_FILES) return
        val entries = currentDir.listFiles() ?: return
        for (entry in entries) {
            if (out.size >= MAX_FILES) break
            if (entry.isDirectory) {
                if (entry.name.lowercase() in SKIPPED_DIRS) continue
                walkSnapshotFiles(rootDir, entry, depth + 1, out)
            } else if (entry.isFile && entry.length() in 1..MAX_SINGLE_FILE_BYTES) {
                if (entry.name.lowercase() in EXCLUDED_FILES) continue
                val ext = entry.extension.lowercase()
                if (ext !in ALLOWED_EXTENSIONS) continue
                val rel = entry.relativeTo(rootDir).path.replace('\\', '/')
                if (!KrillionSuiteBackupArchive.isSafeRelativePath(rel)) continue
                val bytes = runCatching { entry.readBytes() }.getOrNull() ?: continue
                out += BackupFileBlob(
                    relativePath = rel,
                    contentBase64 = KrillionSuiteBackupArchive.encodeBase64(bytes),
                    sha256Hex = KrillionSuiteBackupArchive.sha256Hex(bytes),
                    sizeBytes = bytes.size.toLong(),
                )
            }
        }
    }

    private fun restoreLocalSnapshot(ctx: Context, snapshot: AppBackupSnapshot): Int {
        val rootCanonical = ctx.filesDir.canonicalFile
        var count = 0
        for (blob in snapshot.files) {
            if (!KrillionSuiteBackupArchive.isSafeRelativePath(blob.relativePath)) continue
            val bytes = runCatching { KrillionSuiteBackupArchive.decodeBase64(blob.contentBase64) }.getOrNull()
                ?: continue
            if (blob.sha256Hex.isNotBlank() && KrillionSuiteBackupArchive.sha256Hex(bytes) != blob.sha256Hex) {
                continue
            }
            val target = File(rootCanonical, blob.relativePath).canonicalFile
            if (!target.path.startsWith(rootCanonical.path + File.separator)) continue
            runCatching {
                AtomicFileStore.writeBytesAtomic(target, bytes)
                count++
            }
        }
        return count
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        private const val MAX_DEPTH = 2
        private const val MAX_FILES = 64
        private const val MAX_SINGLE_FILE_BYTES = 4L * 1024L * 1024L
        private val SKIPPED_DIRS = setOf("backups", "apks", "smart_faces", "vault", "cache", "clean_share", "recordings", "books")
        private val EXCLUDED_FILES = setOf("wifi_identity.json", "krillion_vpn_db.fallback.json", "trusted_ext_sigs.json")
        private val ALLOWED_EXTENSIONS = setOf("json", "txt", "lrc", "cfg", "conf", "md", "ics")
    }
}
