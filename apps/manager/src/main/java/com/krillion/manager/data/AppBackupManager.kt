package com.krillion.manager.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Registro de um backup local de APK salvo em `filesDir/backups/`.
 */
data class ApkBackupEntry(
    val file: File,
    val appId: String,
    val displayName: String,
    val versionName: String,
    val sizeBytes: Long,
    val createdAtMillis: Long,
)

/**
 * Gerenciador offline de backup e manutenção de APKs instalados (sem necessidade de root).
 */
object AppBackupManager {
    private const val BACKUPS_DIR = "backups"

    private fun backupsDir(context: Context): File =
        File(context.applicationContext.filesDir, BACKUPS_DIR).apply { mkdirs() }

    /**
     * Copia o APK base instalado de [spec] para o armazenamento local de backups.
     */
    suspend fun backupInstalledApk(
        context: Context,
        spec: KrillionAppSpec,
        installedInfo: InstalledAppInfo,
    ): Result<ApkBackupEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(spec.packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(spec.packageName, 0)
            }
            val sourcePath = appInfo.publicSourceDir ?: appInfo.sourceDir
                ?: error("APK source unavailable")
            val sourceFile = File(sourcePath)
            val version = (installedInfo.versionName ?: "0.1.0")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val timestamp = System.currentTimeMillis()
            val targetFile = File(
                backupsDir(context),
                "${spec.id}_v${version}_${timestamp}.apk",
            )

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }

            ApkBackupEntry(
                file = targetFile,
                appId = spec.id,
                displayName = spec.id.replaceFirstChar { it.uppercase() },
                versionName = version,
                sizeBytes = targetFile.length(),
                createdAtMillis = targetFile.lastModified(),
            )
        }
    }

    /**
     * Faz backup em lote de todos os aplicativos Krillion detectados no dispositivo.
     */
    suspend fun backupAllInstalled(
        context: Context,
        apps: List<KrillionAppSpec>,
        installedMap: Map<String, InstalledAppInfo>,
    ): Int {
        var successCount = 0
        for (spec in apps) {
            val info = installedMap[spec.packageName] ?: continue
            if (!info.installed) continue
            if (backupInstalledApk(context, spec, info).isSuccess) {
                successCount++
            }
        }
        return successCount
    }

    /**
     * Lista os backups de APK salvos localmente ordenados do mais recente ao mais antigo.
     */
    suspend fun listBackups(context: Context): List<ApkBackupEntry> = withContext(Dispatchers.IO) {
        val dir = backupsDir(context)
        val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
            ?: return@withContext emptyList()

        files.map { file ->
            val base = file.nameWithoutExtension
            val parts = base.split('_')
            val appId = parts.getOrNull(0).orEmpty().ifBlank { base }
            val version = parts.getOrNull(1)?.removePrefix("v").orEmpty().ifBlank { "?" }
            ApkBackupEntry(
                file = file,
                appId = appId,
                displayName = appId.replaceFirstChar { it.uppercase() },
                versionName = version,
                sizeBytes = file.length(),
                createdAtMillis = file.lastModified(),
            )
        }.sortedByDescending { it.createdAtMillis }
    }

    fun deleteBackup(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)

    /**
     * Copia um arquivo `.apk` escolhido pelo usuário via SAF para o cache seguro e permite instalá-lo.
     */
    suspend fun copyApkFromUriToCache(
        context: Context,
        sourceUri: Uri,
        fallbackName: String = "local-package.apk",
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = File(context.cacheDir, "apks").apply { mkdirs() }
            val safeName = fallbackName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
            val targetFile = File(cacheDir, safeName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Input stream unavailable")
            targetFile
        }
    }

    /**
     * Exporta um backup de APK local para um destino escolhido via SAF.
     */
    suspend fun exportFileToUri(
        context: Context,
        sourceFile: File,
        targetUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            } ?: error("Output stream unavailable")
        }.isSuccess
    }
}
