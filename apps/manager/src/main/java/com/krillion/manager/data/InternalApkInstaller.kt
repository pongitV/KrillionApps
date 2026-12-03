package com.krillion.manager.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Resultado de um APK baixado localmente com resumo criptográfico SHA-256 calculado em streaming.
 */
data class DownloadedApk(
    val file: File,
    val sha256: String,
    val sizeBytes: Long,
)

/**
 * Instalador interno do Krillion Manager: baixa APKs via HTTPS com progresso e aciona o
 * instalador nativo do Android usando [FileProvider] seguro (zero root / zero telemetria).
 */
object InternalApkInstaller {
    private const val APK_CACHE_DIR = "apks"

    fun canRequestPackageInstalls(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Baixa um APK de [downloadUrl] para o cache privado calculando o SHA-256 durante a transferência.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<DownloadedApk> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
            val targetDir = File(context.cacheDir, APK_CACHE_DIR).apply { mkdirs() }
            val tempFile = File(targetDir, "$safeName.part")
            val finalFile = File(targetDir, safeName)

            val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "KrillionManager/0.1.0")
            }

            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val totalLength = connection.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            if (totalLength > 0L) {
                                onProgress((downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(1f)

                val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                DownloadedApk(
                    file = finalFile,
                    sha256 = shaHex,
                    sizeBytes = finalFile.length(),
                )
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * Abre a tela nativa de confirmação do instalador de pacotes do Android para [apkFile].
     */
    fun launchInstaller(context: Context, apkFile: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun getDownloadCacheSizeBytes(context: Context): Long {
        val dir = File(context.cacheDir, APK_CACHE_DIR)
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearDownloadCache(context: Context): Long {
        val dir = File(context.cacheDir, APK_CACHE_DIR)
        if (!dir.exists()) return 0L
        var removedBytes = 0L
        dir.listFiles()?.forEach { file ->
            val len = file.length()
            if (file.delete()) removedBytes += len
        }
        return removedBytes
    }
}
