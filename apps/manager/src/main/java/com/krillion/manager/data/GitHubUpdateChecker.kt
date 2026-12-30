package com.krillion.manager.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionHttpClient
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URLEncoder

private val Context.managerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "krillion_manager_prefs",
)

const val DEFAULT_GITHUB_REPO = "pongitV/KrillionApps"

class ManagerPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val AUTO_DELETE_APK = booleanPreferencesKey("auto_delete_apk")
    }

    val githubRepo: Flow<String> = context.managerDataStore.data.map { prefs ->
        prefs[Keys.GITHUB_REPO] ?: DEFAULT_GITHUB_REPO
    }

    val autoDeleteApkAfterInstall: Flow<Boolean> = context.managerDataStore.data.map { prefs ->
        prefs[Keys.AUTO_DELETE_APK] ?: true
    }

    suspend fun setGithubRepo(repoSlug: String) {
        context.managerDataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repoSlug.trim()
        }
    }

    suspend fun setAutoDeleteApkAfterInstall(enabled: Boolean) {
        context.managerDataStore.edit { prefs ->
            prefs[Keys.AUTO_DELETE_APK] = enabled
        }
    }
}

data class GitHubReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

data class GitHubRelease(
    val tagName: String,
    val title: String,
    val publishedAt: String,
    val htmlUrl: String,
    val isPrerelease: Boolean,
    val apkAssets: List<GitHubReleaseAsset>,
    val body: String = "",
)

sealed interface UpdateError {
    data object InvalidFormat : UpdateError
    data class NotFound(val repoSlug: String) : UpdateError
    data class HttpError(val code: Int) : UpdateError
    data class NetworkError(val detail: String?) : UpdateError
}

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Loading : UpdateCheckResult
    data object RepoNotConfigured : UpdateCheckResult
    data class Success(val releases: List<GitHubRelease>) : UpdateCheckResult
    data class Error(val error: UpdateError) : UpdateCheckResult
}

object GitHubUpdateChecker {
    private const val CACHE_FILE = "github_releases_cache.json"
    private val REPO_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val ATOM_ENTRY_REGEX = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
    private val ATOM_TITLE_REGEX = Regex("<title>([^<]+)</title>")
    private val ATOM_UPDATED_REGEX = Regex("<updated>([^<]+)</updated>")
    private val ATOM_HREF_REGEX = Regex("""href="([^"]*/releases/tag/([^"]+))"""")

    fun isValidRepoSlug(slug: String): Boolean = REPO_REGEX.matches(slug.trim())

    fun parseReleasesJson(raw: String): List<GitHubRelease> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return runCatching {
            val wrapped = KrillionJson.parseObject("{\"items\":$trimmed}") ?: return emptyList()
            val arr = wrapped["items"] as? List<*> ?: return emptyList()
            arr.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                if (obj["draft"] == true) return@mapNotNull null
                val tagName = (obj["tag_name"] as? String).orEmpty().trim()
                if (tagName.isEmpty()) return@mapNotNull null
                val rawAssets = obj["assets"] as? List<*> ?: emptyList<Any>()
                val apkAssets = rawAssets.mapNotNull { a ->
                    val ao = a as? Map<*, *> ?: return@mapNotNull null
                    val name = (ao["name"] as? String).orEmpty().trim()
                    if (!name.endsWith(".apk", ignoreCase = true)) return@mapNotNull null
                    val url = (ao["browser_download_url"] as? String).orEmpty().trim()
                    val size = (ao["size"] as? Number)?.toLong() ?: 0L
                    GitHubReleaseAsset(name = name, downloadUrl = url, sizeBytes = size)
                }
                val title = (obj["name"] as? String).orEmpty().trim().ifBlank { tagName }
                val publishedAt = (obj["published_at"] as? String).orEmpty().take(10)
                val htmlUrl = (obj["html_url"] as? String).orEmpty().trim()
                val isPrerelease = obj["prerelease"] == true
                val body = (obj["body"] as? String).orEmpty().trim()
                GitHubRelease(
                    tagName = tagName,
                    title = title,
                    publishedAt = publishedAt,
                    htmlUrl = htmlUrl,
                    isPrerelease = isPrerelease,
                    apkAssets = apkAssets,
                    body = body,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseReleasesAtomEntries(xml: String): List<Triple<String, String, String>> {
        return ATOM_ENTRY_REGEX.findAll(xml).mapNotNull { m ->
            val block = m.groupValues[1]
            val hrefMatch = ATOM_HREF_REGEX.find(block) ?: return@mapNotNull null
            val tag = hrefMatch.groupValues[2].trim()
            if (tag.isEmpty()) return@mapNotNull null
            val title = decodeXmlEntities(ATOM_TITLE_REGEX.find(block)?.groupValues?.get(1).orEmpty().trim()).ifBlank { tag }
            val date10 = ATOM_UPDATED_REGEX.find(block)?.groupValues?.get(1).orEmpty().take(10)
            Triple(tag, title, date10)
        }.toList()
    }

    fun parseExpandedAssetsHtml(html: String, repoSlug: String): List<GitHubReleaseAsset> {
        val escapedRepo = Regex.escape(repoSlug.trim())
        val regex = Regex("""href="(/$escapedRepo/releases/download/[^"]+\.apk)"""", RegexOption.IGNORE_CASE)
        val seen = LinkedHashSet<String>()
        val assets = mutableListOf<GitHubReleaseAsset>()
        regex.findAll(html).forEach { match ->
            val relPath = match.groupValues[1]
            if (seen.add(relPath)) {
                val fileName = relPath.substringAfterLast('/')
                assets += GitHubReleaseAsset(
                    name = fileName,
                    downloadUrl = "https://github.com$relPath",
                    sizeBytes = 0L,
                )
            }
        }
        return assets
    }

    private fun decodeXmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    fun loadCachedReleases(context: Context): List<GitHubRelease> {
        val file = File(context.filesDir, CACHE_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return emptyList()
        return parseReleasesJson(raw)
    }

    private fun saveCachedReleases(context: Context, rawJson: String) {
        AtomicFileStore.writeTextAtomic(File(context.filesDir, CACHE_FILE), rawJson)
    }

    suspend fun checkReleases(
        repoSlug: String,
        context: Context? = null,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim()
        if (cleanSlug.isEmpty()) {
            return@withContext UpdateCheckResult.RepoNotConfigured
        }
        if (!isValidRepoSlug(cleanSlug)) {
            return@withContext UpdateCheckResult.Error(UpdateError.InvalidFormat)
        }

        val ua = mapOf("User-Agent" to "KrillionManager/${com.krillion.manager.BuildConfig.VERSION_NAME}")

        // Source 1: Zero-rate-limit CDN index committed in repo
        val indexResp = KrillionHttpClient.get(
            url = "https://raw.githubusercontent.com/$cleanSlug/main/releases-index.json",
            headers = ua,
            connectTimeoutMs = 12_000,
            readTimeoutMs = 15_000,
        )
        if (indexResp.isSuccessful) {
            val indexReleases = parseReleasesJson(indexResp.body)
            if (indexReleases.isNotEmpty()) {
                if (context != null) saveCachedReleases(context, indexResp.body)
                val knownTags = indexReleases.mapTo(HashSet()) { it.tagName }
                val fresh = fetchNewAtomReleases(cleanSlug, knownTags, ua, maxExtra = 10)
                val merged = (fresh + indexReleases).sortedWith(
                    compareByDescending<GitHubRelease> { it.publishedAt }.thenBy { it.tagName },
                )
                return@withContext UpdateCheckResult.Success(merged)
            }
        }

        // Source 2: Official GitHub REST API (when rate limit allows)
        var lastError: UpdateError? = null
        val apiRawReleases = mutableListOf<GitHubRelease>()
        val perPage = 100
        for (page in 1..2) {
            val response = KrillionHttpClient.get(
                url = "https://api.github.com/repos/$cleanSlug/releases?per_page=$perPage&page=$page",
                headers = mapOf(
                    "Accept" to "application/vnd.github+json",
                    "User-Agent" to "KrillionManager/${com.krillion.manager.BuildConfig.VERSION_NAME}",
                ),
                connectTimeoutMs = 15_000,
                readTimeoutMs = 15_000,
            )
            if (response.isSuccessful) {
                val parsed = parseReleasesJson(response.body)
                apiRawReleases += parsed
                if (page == 1 && context != null && parsed.isNotEmpty()) {
                    saveCachedReleases(context, response.body)
                }
                if (parsed.size < perPage) break
            } else {
                lastError = when (response.code) {
                    -1 -> UpdateError.NetworkError(response.errorMessage)
                    HttpURLConnection.HTTP_NOT_FOUND -> UpdateError.NotFound(cleanSlug)
                    else -> UpdateError.HttpError(response.code)
                }
                break
            }
        }
        if (apiRawReleases.isNotEmpty()) {
            return@withContext UpdateCheckResult.Success(apiRawReleases)
        }

        // Source 3: Zero-rate-limit Atom + expanded_assets web fallback
        val webReleases = fetchNewAtomReleases(cleanSlug, emptySet(), ua, maxExtra = 10)
        if (webReleases.isNotEmpty()) {
            return@withContext UpdateCheckResult.Success(webReleases)
        }

        // Source 4: Local offline cache fallback
        if (context != null) {
            val cached = loadCachedReleases(context)
            if (cached.isNotEmpty()) {
                return@withContext UpdateCheckResult.Success(cached)
            }
        }

        UpdateCheckResult.Error(lastError ?: UpdateError.NetworkError("Unavailable"))
    }

    private suspend fun fetchNewAtomReleases(
        repoSlug: String,
        knownTags: Set<String>,
        headers: Map<String, String>,
        maxExtra: Int,
    ): List<GitHubRelease> {
        val atomResp = KrillionHttpClient.get(
            url = "https://github.com/$repoSlug/releases.atom",
            headers = headers,
            connectTimeoutMs = 10_000,
            readTimeoutMs = 12_000,
            maxRetries = 0,
        )
        if (!atomResp.isSuccessful) return emptyList()
        val entries = parseReleasesAtomEntries(atomResp.body)
            .filter { (tag, _, _) -> tag !in knownTags }
            .take(maxExtra)
        val out = mutableListOf<GitHubRelease>()
        for ((tag, title, date10) in entries) {
            val encodedTag = URLEncoder.encode(tag, Charsets.UTF_8.name())
            val assetsResp = KrillionHttpClient.get(
                url = "https://github.com/$repoSlug/releases/expanded_assets/$encodedTag",
                headers = headers,
                connectTimeoutMs = 10_000,
                readTimeoutMs = 12_000,
                maxRetries = 0,
            )
            if (!assetsResp.isSuccessful) continue
            val apkAssets = parseExpandedAssetsHtml(assetsResp.body, repoSlug)
            if (apkAssets.isNotEmpty()) {
                out += GitHubRelease(
                    tagName = tag,
                    title = title,
                    publishedAt = date10,
                    htmlUrl = "https://github.com/$repoSlug/releases/tag/$encodedTag",
                    isPrerelease = false,
                    apkAssets = apkAssets,
                )
            }
        }
        return out
    }
}
