package com.krillion.core.common.backup

import com.krillion.core.common.KrillionJson
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupFileBlob(
    val relativePath: String,
    val contentBase64: String,
    val sha256Hex: String,
    val sizeBytes: Long,
)

data class AppBackupSnapshot(
    val appId: String,
    val packageName: String,
    val versionName: String,
    val exportedAtMillis: Long,
    val files: List<BackupFileBlob>,
) {
    val totalBytes: Long get() = files.sumOf { it.sizeBytes }
}

data class AppBackupSummary(
    val appId: String,
    val packageName: String,
    val versionName: String,
    val fileCount: Int,
    val totalBytes: Long,
)

data class SuiteBackupManifest(
    val formatVersion: Int = 1,
    val createdAtMillis: Long,
    val encrypted: Boolean,
    val apps: List<AppBackupSummary>,
)

/**
 * Empacotador puro (testável em JVM) de backup universal `.krillion-backup`.
 * Gera um ZIP com `manifest.json` + `apps/<appId>.json`, com criptografia opcional
 * AES-256-GCM derivada via PBKDF2WithHmacSHA256 (120.000 iterações).
 */
object KrillionSuiteBackupArchive {
    private val MAGIC_HEADER = "KRB1".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.startsWith("\\")) return false
        if (path.contains('\\') || path.contains('\u0000')) return false
        val segments = path.split('/')
        return segments.none { it.isEmpty() || it == "." || it == ".." }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    fun encodeBase64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun decodeBase64(raw: String): ByteArray = Base64.getDecoder().decode(raw)

    fun isEncryptedArchive(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC_HEADER.size) return false
        return MAGIC_HEADER.indices.all { bytes[it] == MAGIC_HEADER[it] }
    }

    fun encodeAppSnapshot(snapshot: AppBackupSnapshot): String {
        val sb = StringBuilder(256 + snapshot.files.size * 128)
        sb.append("{\"appId\":")
        KrillionJson.appendQuoted(sb, snapshot.appId)
        sb.append(",\"packageName\":")
        KrillionJson.appendQuoted(sb, snapshot.packageName)
        sb.append(",\"versionName\":")
        KrillionJson.appendQuoted(sb, snapshot.versionName)
        sb.append(",\"exportedAtMillis\":")
        sb.append(snapshot.exportedAtMillis)
        sb.append(",\"files\":[")
        snapshot.files.forEachIndexed { idx, file ->
            if (idx > 0) sb.append(',')
            sb.append("{\"path\":")
            KrillionJson.appendQuoted(sb, file.relativePath)
            sb.append(",\"data\":")
            KrillionJson.appendQuoted(sb, file.contentBase64)
            sb.append(",\"sha256\":")
            KrillionJson.appendQuoted(sb, file.sha256Hex)
            sb.append(",\"size\":")
            sb.append(file.sizeBytes)
            sb.append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    fun decodeAppSnapshot(raw: String): AppBackupSnapshot? = runCatching {
        val root = KrillionJson.parseObject(raw) ?: return null
        val appId = (root["appId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val packageName = (root["packageName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val versionName = (root["versionName"] as? String).orEmpty()
        val exportedAt = (root["exportedAtMillis"] as? Number)?.toLong() ?: 0L
        val files = (root["files"] as? List<*>)?.mapNotNull { el ->
            val o = el as? Map<*, *> ?: return@mapNotNull null
            val path = (o["path"] as? String)?.takeIf { isSafeRelativePath(it) } ?: return@mapNotNull null
            val data = (o["data"] as? String) ?: return@mapNotNull null
            val hash = (o["sha256"] as? String).orEmpty()
            val size = (o["size"] as? Number)?.toLong() ?: 0L
            BackupFileBlob(path, data, hash, size)
        }.orEmpty()
        AppBackupSnapshot(appId, packageName, versionName, exportedAt, files)
    }.getOrNull()

    fun encodeManifest(manifest: SuiteBackupManifest): String {
        val sb = StringBuilder()
        sb.append("{\"formatVersion\":")
        sb.append(manifest.formatVersion)
        sb.append(",\"createdAtMillis\":")
        sb.append(manifest.createdAtMillis)
        sb.append(",\"encrypted\":")
        sb.append(manifest.encrypted)
        sb.append(",\"apps\":[")
        manifest.apps.forEachIndexed { idx, app ->
            if (idx > 0) sb.append(',')
            sb.append("{\"appId\":")
            KrillionJson.appendQuoted(sb, app.appId)
            sb.append(",\"packageName\":")
            KrillionJson.appendQuoted(sb, app.packageName)
            sb.append(",\"versionName\":")
            KrillionJson.appendQuoted(sb, app.versionName)
            sb.append(",\"fileCount\":")
            sb.append(app.fileCount)
            sb.append(",\"totalBytes\":")
            sb.append(app.totalBytes)
            sb.append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    fun decodeManifest(raw: String): SuiteBackupManifest? = runCatching {
        val root = KrillionJson.parseObject(raw) ?: return null
        val version = (root["formatVersion"] as? Number)?.toInt() ?: 1
        val createdAt = (root["createdAtMillis"] as? Number)?.toLong() ?: 0L
        val encrypted = (root["encrypted"] as? Boolean) ?: false
        val apps = (root["apps"] as? List<*>)?.mapNotNull { el ->
            val o = el as? Map<*, *> ?: return@mapNotNull null
            val appId = (o["appId"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val pkg = (o["packageName"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            AppBackupSummary(
                appId = appId,
                packageName = pkg,
                versionName = (o["versionName"] as? String).orEmpty(),
                fileCount = (o["fileCount"] as? Number)?.toInt() ?: 0,
                totalBytes = (o["totalBytes"] as? Number)?.toLong() ?: 0L,
            )
        }.orEmpty()
        SuiteBackupManifest(version, createdAt, encrypted, apps)
    }.getOrNull()

    fun writeSuiteArchive(
        snapshots: List<AppBackupSnapshot>,
        passphrase: String?,
        output: OutputStream,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val encrypted = !passphrase.isNullOrBlank()
        val manifest = SuiteBackupManifest(
            formatVersion = 1,
            createdAtMillis = nowMillis,
            encrypted = encrypted,
            apps = snapshots.map {
                AppBackupSummary(
                    appId = it.appId,
                    packageName = it.packageName,
                    versionName = it.versionName,
                    fileCount = it.files.size,
                    totalBytes = it.totalBytes,
                )
            },
        )

        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(encodeManifest(manifest).toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                for (snap in snapshots) {
                    val safeId = snap.appId.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    zos.putNextEntry(ZipEntry("apps/$safeId.json"))
                    zos.write(encodeAppSnapshot(snap).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
            baos.toByteArray()
        }

        if (!encrypted) {
            output.write(zipBytes)
            output.flush()
            return
        }

        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase!!, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        val ciphertext = cipher.doFinal(zipBytes)
        output.write(MAGIC_HEADER)
        output.write(salt)
        output.write(iv)
        output.write(ciphertext)
        output.flush()
    }

    fun readSuiteArchive(
        rawBytes: ByteArray,
        passphrase: String?,
    ): Result<Pair<SuiteBackupManifest, List<AppBackupSnapshot>>> = runCatching {
        val zipBytes = if (isEncryptedArchive(rawBytes)) {
            require(!passphrase.isNullOrBlank()) { "Passphrase required" }
            require(rawBytes.size > MAGIC_HEADER.size + SALT_BYTES + IV_BYTES) { "Corrupted archive" }
            val saltStart = MAGIC_HEADER.size
            val ivStart = saltStart + SALT_BYTES
            val dataStart = ivStart + IV_BYTES
            val salt = rawBytes.copyOfRange(saltStart, ivStart)
            val iv = rawBytes.copyOfRange(ivStart, dataStart)
            val ciphertext = rawBytes.copyOfRange(dataStart, rawBytes.size)
            val key = deriveKey(passphrase, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            cipher.doFinal(ciphertext)
        } else {
            rawBytes
        }

        var manifest: SuiteBackupManifest? = null
        val snapshots = mutableListOf<AppBackupSnapshot>()

        var totalDecompressed = 0L
        val maxEntryBytes = 16L * 1024L * 1024L
        val maxTotalBytes = 64L * 1024L * 1024L

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name
                if (!entry.isDirectory && isSafeRelativePath(name)) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var entryBytes = 0L
                    while (true) {
                        val read = zis.read(buf)
                        if (read <= 0) break
                        entryBytes += read
                        totalDecompressed += read
                        require(entryBytes <= maxEntryBytes && totalDecompressed <= maxTotalBytes) {
                            "Archive exceeds safe decompression limit"
                        }
                        out.write(buf, 0, read)
                    }
                    val content = out.toByteArray().toString(Charsets.UTF_8)
                    when {
                        name == "manifest.json" -> manifest = decodeManifest(content)
                        name.startsWith("apps/") && name.endsWith(".json") -> {
                            decodeAppSnapshot(content)?.let { snapshots += it }
                        }
                    }
                }
                zis.closeEntry()
            }
        }

        val resolvedManifest = manifest ?: error("Missing manifest.json in archive")
        resolvedManifest to snapshots
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            val secretBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            SecretKeySpec(secretBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
