package com.krillion.manager.data

import com.krillion.core.common.KrillionFormatters

import com.krillion.manager.model.KrillionAppSpec
import java.util.Locale

/**
 * Situação de atualização de um aplicativo comparada às releases disponíveis.
 */
enum class AppUpdateStatus {
    NOT_INSTALLED_AVAILABLE,
    UPDATE_AVAILABLE,
    UP_TO_DATE,
}

/**
 * Associação entre um aplicativo do catálogo Krillion e um APK publicado em uma release do GitHub.
 */
data class MatchedAppRelease(
    val appId: String,
    val releaseTag: String,
    val asset: GitHubReleaseAsset,
    val status: AppUpdateStatus,
)

/**
 * Motor puro de comparação semântica de versões e correspondência de `.apk` de releases.
 */
object ReleaseUpdateMatcher {
    private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9]+")
    private val PRERELEASE_KEYWORDS = setOf("alpha", "beta", "rc", "pre", "dev", "snapshot")
    private val APP_PATCH_SUFFIX_REGEX = Regex("^([A-Za-z]+)-?(\\d+)$")

    /**
     * Compara duas versões semânticas (ex.: `"v0.2.14-MUSIC-1"`, `"v0.2.1-WEATHER1"`, `"v0.2.0"` ou `"0.1.5-beta"`).
     * Sufixos de patch individual (`x.x.x-NOMEAPP-Y` ou legado `x.x.x-NOMEAPPY`, com `Y` numérico) ficam acima da versão base `x.x.x`.
     * Pré-releases padrão (`-alpha`, `-beta`, `-rc`, `-pre`, `-dev`, `-snapshot`) ficam abaixo da versão base.
     * Retorna > 0 quando [a] for mais recente que [b], 0 se equivalentes, < 0 se anterior.
     */
    fun compareSemver(a: String, b: String): Int {
        val partsA = parseNumericSegments(a)
        val partsB = parseNumericSegments(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (idx in 0 until maxLen) {
            val va = partsA.getOrElse(idx) { 0 }
            val vb = partsB.getOrElse(idx) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        val rankA = parseSuffixRank(a)
        val rankB = parseSuffixRank(b)
        val kindCmp = rankA.first.compareTo(rankB.first)
        if (kindCmp != 0) return kindCmp
        return rankA.second.compareTo(rankB.second)
    }

    private fun parseSuffixRank(raw: String): Pair<Int, Int> {
        val trimmed = raw.trim()
        val dashIdx = trimmed.indexOf('-')
        if (dashIdx < 0) return 0 to 0
        val suffix = trimmed.substring(dashIdx + 1).trim()
        if (suffix.isEmpty()) return 0 to 0
        val appMatch = APP_PATCH_SUFFIX_REGEX.matchEntire(suffix)
        if (appMatch != null && appMatch.groupValues[1].lowercase(Locale.US) !in PRERELEASE_KEYWORDS) {
            return 1 to (appMatch.groupValues[2].toIntOrNull() ?: 0)
        }
        val trailingDigits = suffix.takeLastWhile { it.isDigit() }.toIntOrNull() ?: 0
        return -1 to trailingDigits
    }

    private fun parseNumericSegments(raw: String): List<Int> {
        val core = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        if (core.isEmpty()) return listOf(0)
        return core.split('.').map { seg ->
            val clean = seg.trim()
            if (clean.isNotEmpty() && (clean[0] in 'A'..'Z' || clean[0] in 'a'..'z')) {
                val letterIdx = (clean[0].uppercaseChar() - 'A') + 1
                val tail = clean.substring(1)
                if (tail.isEmpty()) {
                    letterIdx
                } else {
                    val cycle = tail.toIntOrNull()
                    if (cycle != null && cycle >= 0) cycle * 26 + letterIdx else letterIdx
                }
            } else {
                clean.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
        }
    }

    /**
     * Identifica qual aplicativo do catálogo corresponde ao nome do arquivo `.apk` da release.
     */
    fun matchAssetToApp(
        assetName: String,
        apps: List<KrillionAppSpec>,
    ): KrillionAppSpec? {
        val lower = assetName.lowercase(Locale.US)
        if (!lower.endsWith(".apk")) return null

        // Primeiro tenta correspondência direta pelo packageName completo
        apps.sortedByDescending { it.packageName.length }.firstOrNull { app ->
            lower.contains(app.packageName.lowercase(Locale.US))
        }?.let { return it }

        // Em seguida compara tokens exatos para evitar colisões (ex.: "appmanager" vs "manager")
        val tokens = lower.removeSuffix(".apk")
            .split(TOKEN_SPLIT_REGEX)
            .filter { it.isNotEmpty() }
            .toSet()

        return apps.sortedByDescending { it.id.length }.firstOrNull { app ->
            val cleanId = app.id.lowercase(Locale.US)
            cleanId in tokens || lower.startsWith("$cleanId-") || lower.startsWith("krillion-$cleanId")
        }
    }

    /**
     * Calcula o mapa `appId -> MatchedAppRelease` considerando a release mais relevante para cada app.
     */
    fun computeMatchedUpdates(
        apps: List<KrillionAppSpec>,
        installedMap: Map<String, InstalledAppInfo>,
        releases: List<GitHubRelease>,
    ): Map<String, MatchedAppRelease> {
        val result = LinkedHashMap<String, MatchedAppRelease>()
        for (release in releases) {
            // O feed Atom não inclui o indicador de pré-release do GitHub.
            if (release.isPrerelease || parseSuffixRank(release.tagName).first < 0) continue
            for (asset in release.apkAssets) {
                val app = matchAssetToApp(asset.name, apps) ?: continue
                val existing = result[app.id]
                if (existing != null && compareSemver(release.tagName, existing.releaseTag) <= 0) continue

                val installed = installedMap[app.packageName]
                val status = if (installed == null || !installed.installed) {
                    AppUpdateStatus.NOT_INSTALLED_AVAILABLE
                } else {
                    val currentVer = installed.versionName.orEmpty()
                    if (compareSemver(release.tagName, currentVer) > 0) {
                        AppUpdateStatus.UPDATE_AVAILABLE
                    } else {
                        AppUpdateStatus.UP_TO_DATE
                    }
                }
                result[app.id] = MatchedAppRelease(
                    appId = app.id,
                    releaseTag = release.tagName,
                    asset = asset,
                    status = status,
                )
            }
        }
        return result
    }

    /**
     * Formata tamanhos de APK em KB ou MB para exibição limpa na interface.
     */
    fun formatSize(bytes: Long): String = KrillionFormatters.formatKilobytesOrMegabytes(bytes)
}
