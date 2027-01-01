package com.krillion.reader.extensions

import com.krillion.reader.R
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import dalvik.system.DelegateLastClassLoader
import dalvik.system.PathClassLoader
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

enum class ExtensionInstallMethod {
    SHIZUKU_SILENT,
    PRIVATE_LOADER,
}

data class ExtensionInstallResult(
    val extension: InstalledExtension,
    val method: ExtensionInstallMethod,
)

/**
 * Carregador dinâmico de extensões compatíveis com Komikku/Mihon/Keiyoushi.
 * Suporta:
 * 1. Extensões compartilhadas instaladas no Android (APKs com feature `tachiyomi.extension`).
 * 2. Extensões privadas baixadas pelo próprio Krillion Reader em `filesDir/exts/<pkg>.apk`.
 */
class TachiyomiExtensionLoader(private val context: Context) {
    private val appContext = context.applicationContext
    private val privateExtDir = File(appContext.filesDir, "exts").apply { mkdirs() }
    private val trustedSigsFile = File(appContext.filesDir, "trusted_ext_sigs.json")
    @Volatile
    private var extraTrustedFingerprints: Set<String> = emptySet()

    private fun loadTrustedSignatures(): MutableMap<String, String> = runCatching {
        if (!trustedSigsFile.exists()) return@runCatching LinkedHashMap()
        val root = com.krillion.core.common.KrillionJson.parseObject(trustedSigsFile.readText(Charsets.UTF_8))
            ?: return@runCatching LinkedHashMap()
        val out = LinkedHashMap<String, String>()
        root.forEach { (k, v) ->
            val pkg = k as? String ?: return@forEach
            val sig = v as? String ?: return@forEach
            if (pkg.isNotBlank() && sig.length == 64) out[pkg] = sig.lowercase()
        }
        out
    }.getOrDefault(LinkedHashMap())

    private fun trustSignature(pkgName: String, sha256Hex: String) {
        if (pkgName.isBlank() || sha256Hex.length != 64) return
        val map = loadTrustedSignatures()
        map[pkgName] = sha256Hex.lowercase()
        val sb = StringBuilder("{")
        map.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(',')
            com.krillion.core.common.KrillionJson.appendQuoted(sb, k)
            sb.append(':')
            com.krillion.core.common.KrillionJson.appendQuoted(sb, v)
        }
        sb.append('}')
        com.krillion.core.common.AtomicFileStore.writeTextAtomic(trustedSigsFile, sb.toString())
    }

    private val _installed = MutableStateFlow<List<InstalledExtension>>(emptyList())
    val installed: StateFlow<List<InstalledExtension>> = _installed.asStateFlow()

    private val _lastErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val lastErrors: StateFlow<Map<String, String>> = _lastErrors.asStateFlow()

    @Suppress("DEPRECATION")
    private val packageFlags: Int =
        PackageManager.GET_CONFIGURATIONS or
            PackageManager.GET_META_DATA or
            PackageManager.GET_SIGNATURES or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else 0)

    suspend fun reloadExtensions(repoFingerprints: Set<String>? = null): List<InstalledExtension> = withContext(Dispatchers.IO) {
        if (repoFingerprints != null) {
            extraTrustedFingerprints = repoFingerprints
                .mapNotNull(ExtensionSigner::normalize)
                .toSet()
        }
        runCatching {
            val pm = appContext.packageManager
            val candidates = LinkedHashMap<String, Pair<PackageInfo, Boolean>>()

            // 1) Extensões instaladas no sistema
            val sharedPkgs = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(packageFlags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(packageFlags)
                }
            }.getOrDefault(emptyList())

            sharedPkgs.forEach { pkgInfo ->
                if (isExtensionPackage(pkgInfo)) {
                    candidates[pkgInfo.packageName] = pkgInfo to false
                }
            }

            // Older private installs used .ext, which some Android package parsers reject.
            privateExtDir.listFiles { f -> f.isFile && f.extension == "ext" }?.forEach { legacy ->
                val apk = File(privateExtDir, legacy.nameWithoutExtension + ".apk")
                if (!apk.exists()) legacy.renameTo(apk)
            }
            privateExtDir.listFiles { f -> f.isFile && f.extension in setOf("ext", "apk") }
                ?.forEach { archive ->
                    runCatching { archive.setReadOnly() }
                    val pkgInfo = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageArchiveInfo(
                                archive.absolutePath,
                                PackageManager.PackageInfoFlags.of(packageFlags.toLong()),
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageArchiveInfo(archive.absolutePath, packageFlags)
                        }
                    }.getOrNull() ?: return@forEach
                    pkgInfo.applicationInfo?.sourceDir = archive.absolutePath
                    pkgInfo.applicationInfo?.publicSourceDir = archive.absolutePath
                    if (!isExtensionPackage(pkgInfo)) return@forEach

                    val existing = candidates[pkgInfo.packageName]
                    if (existing == null ||
                        PackageInfoCompat.getLongVersionCode(pkgInfo) >= PackageInfoCompat.getLongVersionCode(existing.first)
                    ) {
                        candidates[pkgInfo.packageName] = pkgInfo to true
                    }
                }

            val loaded = mutableListOf<InstalledExtension>()
            val errors = LinkedHashMap<String, String>()

            candidates.values.forEach { (pkgInfo, isPrivate) ->
                val appInfo = pkgInfo.applicationInfo ?: return@forEach
                runCatching {
                    loadExtensionFromPackage(pm, pkgInfo, appInfo, isPrivate)
                }.onSuccess { ext ->
                    if (ext != null) loaded += ext
                }.onFailure { err ->
                    errors[pkgInfo.packageName] = generateSequence(err) { it.cause }.take(6).last().toString()
                }
            }

            val sorted = loaded.sortedBy { it.name.lowercase() }
            _installed.value = sorted
            _lastErrors.value = errors
            sorted
        }.getOrElse { err ->
            _lastErrors.value = mapOf("loader" to (generateSequence(err) { it.cause }.take(6).last().toString()))
            _installed.value
        }
    }

    private fun loadExtensionFromPackage(
        pm: PackageManager,
        pkgInfo: PackageInfo,
        appInfo: ApplicationInfo,
        isPrivate: Boolean,
    ): InstalledExtension? {
        val meta = appInfo.metaData ?: return null
        val sourceClassAttr = meta.getString(META_SOURCE_CLASS) ?: return null
        val sourceDir = appInfo.sourceDir ?: return null
        val apkFile = File(sourceDir)
        if (!apkFile.exists()) return null
        val actualSig = firstSignatureSha256(pkgInfo)
        val trusted = loadTrustedSignatures()[pkgInfo.packageName]
        val lineage = verifiedLineage(pkgInfo, actualSig)
        val trustedSigner = if (trusted != null) ExtensionSigner.matches(lineage, "", trusted)
            else lineage.any { it in extraTrustedFingerprints }
        if (!trustedSigner) {
            error("Extension signature not trusted")
        }
        if (isPrivate) {
            runCatching { apkFile.setReadOnly() }
        }

        val classLoader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            DelegateLastClassLoader(apkFile.absolutePath, appInfo.nativeLibraryDir, appContext.classLoader)
        } else {
            PathClassLoader(apkFile.absolutePath, appInfo.nativeLibraryDir, appContext.classLoader)
        }

        val sources = mutableListOf<Source>()
        sourceClassAttr.split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { rawClassName ->
                val fullName = if (rawClassName.startsWith(".")) pkgInfo.packageName + rawClassName else rawClassName
                val clazz = Class.forName(fullName, false, classLoader)
                val instance = clazz.getDeclaredConstructor().newInstance()
                when (instance) {
                    is Source -> sources += instance
                    is SourceFactory -> sources += instance.createSources()
                }
            }
        require(sources.isNotEmpty()) { "No sources in $sourceClassAttr" }
        sources.forEach { it.id }

        val rawName = meta.getString(META_NAME)
            ?: runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgInfo.packageName)
        val cleanName = rawName.removePrefix("Tachiyomi: ").trim()
        val libVer = meta.get(META_EXT_LIB)?.toString()
            ?: pkgInfo.versionName?.split('.')?.take(2)?.joinToString(".")
            ?: "1.6"
        val isNsfw = meta.getInt(META_CONTENT_WARNING, 0) >= 2 || meta.getInt(META_NSFW, 0) > 0
        val sigHash = firstSignatureSha256(pkgInfo)

        return InstalledExtension(
            pkgName = pkgInfo.packageName,
            name = cleanName,
            versionName = pkgInfo.versionName.orEmpty(),
            versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo),
            libVersion = libVer,
            isNsfw = isNsfw,
            isPrivate = isPrivate,
            signatureSha256 = sigHash,
            sources = sources,
        )
    }

    suspend fun installExtensionSmart(
        info: RepoExtensionInfo,
        preferShizuku: Boolean = true,
    ): Result<ExtensionInstallResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = Injekt.get<NetworkHelper>().client
            require(info.apkUrl.startsWith("https://", ignoreCase = true)) {
                "Only HTTPS extension URLs are allowed"
            }
            val req = Request.Builder().url(info.apkUrl).build()
            val extApkDir = File(appContext.cacheDir, "ext_apks").apply { mkdirs() }
            val safeName = info.pkgName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val tmp = File.createTempFile("ext-$safeName-", ".apk", extApkDir)
            try {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    tmp.outputStream().use { out -> resp.body.byteStream().copyTo(out) }
                }
                val pm = appContext.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(tmp.absolutePath, PackageManager.PackageInfoFlags.of(packageFlags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(tmp.absolutePath, packageFlags)
                } ?: error("Invalid extension APK")
                if (!isExtensionPackage(pkgInfo)) error("APK is not a valid extension")

                require(pkgInfo.packageName == info.pkgName) {
                    appContext.getString(R.string.reader_package_conflict, info.pkgName)
                }
                val actualSig = firstSignatureSha256(pkgInfo)
                if (actualSig.length != 64) {
                    error("Extension APK signature could not be verified")
                }
                val previous = loadTrustedSignatures()[info.pkgName]
                val lineage = verifiedLineage(pkgInfo, actualSig)
                if (!ExtensionSigner.matches(lineage, info.repoFingerprint, previous)) {
                    val pinned = previous?.takeIf { ExtensionSigner.normalize(it) !in lineage } ?: info.repoFingerprint
                    val expected = ExtensionSigner.normalize(pinned)?.take(12) ?: "?"
                    error(appContext.getString(R.string.reader_signature_conflict, info.pkgName, expected, actualSig.take(12)))
                }
                trustSignature(pkgInfo.packageName, actualSig)

                if (preferShizuku && KrillionShizukuBridge.isReady()) {
                    val shizukuRes = KrillionShizukuBridge.installApkSilently(
                        context = appContext,
                        apkFile = tmp,
                        allowDowngrade = false,
                        selfUpdate = false,
                    )
                    if (shizukuRes.isSuccess) {
                        val reloaded = reloadExtensions()
                        val installedExt = reloaded.firstOrNull { it.pkgName == pkgInfo.packageName }
                        if (installedExt != null) {
                            return@runCatching ExtensionInstallResult(installedExt, ExtensionInstallMethod.SHIZUKU_SILENT)
                        }
                    }
                }

                val target = File(privateExtDir, "${pkgInfo.packageName}.apk")
                check(tmp.setReadOnly())
                android.system.Os.rename(tmp.absolutePath, target.absolutePath)

                val list = reloadExtensions()
                val ext = list.firstOrNull { it.pkgName == pkgInfo.packageName }
                    ?: error(_lastErrors.value[info.pkgName] ?: "No sources in ${info.pkgName}")
                ExtensionInstallResult(ext, ExtensionInstallMethod.PRIVATE_LOADER)
            } finally {
                runCatching { tmp.delete() }
            }
        }
    }

    suspend fun installPrivateExtension(info: RepoExtensionInfo): Result<InstalledExtension> =
        installExtensionSmart(info, preferShizuku = false).map { it.extension }

    suspend fun uninstallPrivateExtension(pkgName: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(privateExtDir, "$pkgName.apk")
        require(pkgName.matches(Regex("[A-Za-z0-9_.]+")))
        val legacy = File(privateExtDir, "$pkgName.ext")
        val deleted = listOf(target, legacy).filter { it.isFile }.map { it.delete() }.any { it }
        reloadExtensions()
        deleted
    }

    fun sourceById(sourceId: Long): Source? =
        _installed.value.asSequence()
            .flatMap { it.sources.asSequence() }
            .firstOrNull { it.id == sourceId }

    fun allSources(): List<LoadedSourceEntry> =
        _installed.value.flatMap { ext ->
            ext.sources.map { s ->
                @Suppress("DEPRECATION")
                LoadedSourceEntry(
                    id = s.id,
                    name = s.name,
                    lang = s.lang.ifBlank { s.language },
                    pkgName = ext.pkgName,
                    source = s,
                )
            }
        }

    private fun isExtensionPackage(pkgInfo: PackageInfo): Boolean {
        val hasFeature = pkgInfo.reqFeatures?.any { it.name == EXTENSION_FEATURE } == true
        val hasMeta = pkgInfo.applicationInfo?.metaData?.containsKey(META_SOURCE_CLASS) == true
        return hasFeature || hasMeta
    }

    private fun digest(signature: android.content.pm.Signature): String =
        ExtensionSigner.fingerprint(signature.toByteArray())

    @Suppress("DEPRECATION")
    private fun firstSignatureSha256(pkgInfo: PackageInfo): String {
        val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners
        } else pkgInfo.signatures
        return signers?.singleOrNull()?.let(::digest).orEmpty()
    }

    private fun verifiedLineage(info: PackageInfo, current: String): Set<String> {
        if (current.isEmpty()) return emptySet()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo
            if (signing != null && !signing.hasMultipleSigners() && signing.hasPastSigningCertificates()) {
                val history = signing.signingCertificateHistory?.map(::digest)
                if (history?.lastOrNull() == current) return history.toSet()
            }
        }
        return setOf(current)
    }

    companion object {
        private const val EXTENSION_FEATURE = "tachiyomi.extension"
        private const val META_SOURCE_CLASS = "tachiyomi.extension.class"
        private const val META_NAME = "tachiyomix.name"
        private const val META_EXT_LIB = "tachiyomix.extensionLib"
        private const val META_CONTENT_WARNING = "tachiyomix.contentWarning"
        private const val META_NSFW = "tachiyomi.extension.nsfw"
    }
}
