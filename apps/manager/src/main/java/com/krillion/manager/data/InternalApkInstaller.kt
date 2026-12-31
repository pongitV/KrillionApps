package com.krillion.manager.data

import kotlinx.coroutines.ensureActive
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Resultado de um APK baixado localmente com resumo criptográfico SHA-256 calculado em streaming.
 */
data class DownloadedApk(
    val file: File,
    val sha256: String,
    val sizeBytes: Long,
)

/**
 * Resultado da tentativa de instalação de um APK (via Shizuku silencioso ou instalador nativo).
 */
data class ApkInstallOutcome(
    val ok: Boolean,
    val silentShizuku: Boolean = false,
    val selfUpdateScheduled: Boolean = false,
    val errorDetail: String? = null,
)

/**
 * Instalador interno do Krillion Manager: baixa APKs via HTTPS com redirecionamentos manuais
 * entre domínios (GitHub Releases -> S3/CDN), tentativas automáticas, validação de cabeçalho APK
 * e instalação nativa via [FileProvider] seguro (zero root / zero telemetria).
 */
object InternalApkInstaller {
    private const val APK_CACHE_DIR = "apks"
    private const val MAX_REDIRECTS = 8
    private const val MAX_RETRIES = 3

    fun canRequestPackageInstalls(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        }
    }

    /**
     * Abre a conexão seguindo redirecionamentos HTTP/HTTPS manualmente (necessário em alguns
     * aparelhos Android onde [HttpURLConnection] não redireciona entre subdomínios distintos).
     */
    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < MAX_REDIRECTS) {
            if (!currentUrl.startsWith("https://", ignoreCase = true)) {
                error("Only HTTPS downloads are allowed")
            }
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "KrillionManager/${com.krillion.manager.BuildConfig.VERSION_NAME}")
                setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
            }
            val code = connection.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    error("Redirect without Location (HTTP $code)")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            if (code !in 200..299) {
                connection.disconnect()
                error("HTTP $code")
            }
            return connection
        }
        error("Too many redirects")
    }

    internal fun sanitizeApkFileName(fileName: String): String =
        fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

    internal fun isValidApkHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    /**
     * Baixa um APK de [downloadUrl] para o cache privado calculando o SHA-256 durante a transferência.
     */
    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit,
        onBytesProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Result<DownloadedApk> = withContext(Dispatchers.IO) {
        val safeName = sanitizeApkFileName(fileName)
        val targetDir = File(context.cacheDir, APK_CACHE_DIR).apply { mkdirs() }
        val tempFile = File(targetDir, "$safeName.part")
        val finalFile = File(targetDir, safeName)

        var lastError: Throwable? = null
        repeat(MAX_RETRIES) { attempt ->
            val attemptResult = runCatching {
                val connection = openFollowingRedirects(downloadUrl)
                try {
                    val totalLength = connection.contentLengthLong
                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    var lastReportedBytes = 0L
                    if (totalLength <= 0L) {
                        withContext(Dispatchers.Main) {
                            onProgress(-1f)
                            onBytesProgress?.invoke(0L, totalLength)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            onProgress(0f)
                            onBytesProgress?.invoke(0L, totalLength)
                        }
                    }

                    connection.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                kotlin.coroutines.coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                downloaded += read
                                if (downloaded - lastReportedBytes >= 64 * 1024L || (totalLength > 0L && downloaded == totalLength)) {
                                    lastReportedBytes = downloaded
                                    val progress = if (totalLength > 0L) {
                                        (downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        -1f
                                    }
                                    val snapDownloaded = downloaded
                                    withContext(Dispatchers.Main) {
                                        onProgress(progress)
                                        onBytesProgress?.invoke(snapDownloaded, totalLength)
                                    }
                                }
                            }
                        }
                    }

                    if (!isValidApkHeader(tempFile)) {
                        tempFile.delete()
                        error("Downloaded file is not a valid APK")
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }
                    val finalLen = finalFile.length()
                    withContext(Dispatchers.Main) {
                        onProgress(1f)
                        onBytesProgress?.invoke(finalLen, finalLen)
                    }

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
            if (attemptResult.isSuccess) return@withContext attemptResult
            lastError = attemptResult.exceptionOrNull()
            tempFile.delete()
            kotlin.coroutines.coroutineContext.ensureActive()
            if (attempt < MAX_RETRIES - 1) {
                kotlinx.coroutines.delay(600L * (attempt + 1))
            }
        }
        Result.failure(lastError ?: IllegalStateException("Download failed"))
    }

    /**
     * Instala silenciosamente via Shizuku (Binder ParcelFileDescriptor) se disponível,
     * suportando auto-atualização do próprio Manager, com fallback para o instalador padrão.
     */
    suspend fun installApk(
        context: Context,
        apkFile: File,
        isSelfUpdate: Boolean = false,
    ): ApkInstallOutcome = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || !isValidApkHeader(apkFile)) {
            return@withContext ApkInstallOutcome(ok = false, errorDetail = "Invalid APK")
        }
        val sigVerified = verifySuiteSigningCertificate(context, apkFile)
        if (!sigVerified) {
            return@withContext ApkInstallOutcome(
                ok = false,
                errorDetail = "APK signing certificate does not match Krillion Manager",
            )
        }
        if (com.krillion.core.common.shizuku.KrillionShizukuBridge.isReady()) {
            val res = com.krillion.core.common.shizuku.KrillionShizukuBridge.installApkSilently(
                context = context,
                apkFile = apkFile,
                allowDowngrade = false,
                selfUpdate = isSelfUpdate,
            )
            if (res.isSuccess) {
                return@withContext ApkInstallOutcome(
                    ok = true,
                    silentShizuku = true,
                    selfUpdateScheduled = isSelfUpdate,
                )
            }
            val msg = res.exceptionOrNull()?.message.orEmpty()
            if (msg.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE", ignoreCase = true)) {
                return@withContext ApkInstallOutcome(
                    ok = false,
                    silentShizuku = true,
                    errorDetail = "INSTALL_FAILED_UPDATE_INCOMPATIBLE",
                )
            }
        }
        val launched = withContext(Dispatchers.Main) { launchInstaller(context, apkFile) }
        ApkInstallOutcome(ok = launched, silentShizuku = false)
    }

    /**
     * Instala silenciosamente via Shizuku se disponível, com fallback automático para o instalador padrão.
     */
    private fun verifySuiteSigningCertificate(context: Context, apkFile: File): Boolean = runCatching {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            android.content.pm.PackageManager.GET_SIGNATURES
        }
        val selfInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, flags)
        }
        val apkInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } ?: return@runCatching false

        fun certHexes(info: android.content.pm.PackageInfo): Set<String> {
            val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                info.signatures
            } ?: return emptySet()
            return sigs.map { com.krillion.core.common.KrillionDigest.sha256Hex(it.toByteArray()) }.toSet()
        }

        val selfCerts = certHexes(selfInfo)
        val apkCerts = certHexes(apkInfo)
        selfCerts.isNotEmpty() && apkCerts.isNotEmpty() && selfCerts.intersect(apkCerts).isNotEmpty()
    }.getOrDefault(false)

    suspend fun installViaShizukuOrFallback(context: Context, apkFile: File): Boolean =
        installApk(context, apkFile, isSelfUpdate = false).ok

    /**
     * Abre a tela nativa de confirmação do instalador de pacotes do Android para [apkFile].
     */
    fun launchInstaller(context: Context, apkFile: File): Boolean = runCatching {
        if (!apkFile.exists() || !isValidApkHeader(apkFile)) return@runCatching false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("", uri)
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

    /**
     * Garante que o arquivo está estritamente dentro de `cacheDir/apks/`, nunca em `filesDir/backups/`.
     */
    fun isInsideDownloadCache(context: Context, file: File): Boolean = runCatching {
        val cacheRoot = File(context.cacheDir, APK_CACHE_DIR).canonicalPath + File.separator
        file.canonicalPath.startsWith(cacheRoot)
    }.getOrDefault(false)

    /**
     * Remove um arquivo temporário apenas se ele estiver dentro do cache de downloads.
     */
    fun deleteCachedFile(context: Context, file: File): Long {
        if (!isInsideDownloadCache(context, file) || !file.isFile) return 0L
        val len = file.length()
        return if (runCatching { file.delete() }.getOrDefault(false)) len else 0L
    }

    /**
     * Remove APKs baixados (e parciais `.part`) em `cacheDir/apks/` correspondentes ao pacote instalado.
     */
    fun deleteCachedApksForPackage(
        context: Context,
        packageName: String,
        apps: List<KrillionAppSpec>,
    ): Long {
        val dir = File(context.cacheDir, APK_CACHE_DIR)
        return deleteCachedApksInDir(dir, packageName, apps)
    }

    internal fun deleteCachedApksInDir(
        dir: File,
        packageName: String,
        apps: List<KrillionAppSpec>,
    ): Long {
        if (!dir.exists() || packageName.isBlank()) return 0L
        val pkgLower = packageName.lowercase(Locale.US)
        val matchedApp = apps.firstOrNull { it.packageName.equals(packageName, ignoreCase = true) }
        var removedBytes = 0L
        dir.listFiles().orEmpty().forEach { file ->
            if (!file.isFile) return@forEach
            val lower = file.name.lowercase(Locale.US)
            val normalizedApk = lower.removeSuffix(".part")
            if (!normalizedApk.endsWith(".apk")) return@forEach
            val matches = (matchedApp != null && ReleaseUpdateMatcher.matchAssetToApp(normalizedApk, apps)?.id == matchedApp.id) ||
                normalizedApk.contains(pkgLower)
            if (matches) {
                val len = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    removedBytes += len
                }
            }
        }
        return removedBytes
    }
}
