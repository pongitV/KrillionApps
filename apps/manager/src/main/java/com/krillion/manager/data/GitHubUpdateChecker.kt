package com.krillion.manager.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.krillion.core.common.KrillionHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection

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

    private val REPO_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun isValidRepoSlug(slug: String): Boolean = REPO_REGEX.matches(slug.trim())

    suspend fun checkReleases(repoSlug: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim()
        if (cleanSlug.isEmpty()) {
            return@withContext UpdateCheckResult.RepoNotConfigured
        }
        if (!isValidRepoSlug(cleanSlug)) {
            return@withContext UpdateCheckResult.Error(UpdateError.InvalidFormat)
        }

        val allReleases = mutableListOf<GitHubRelease>()
        val perPage = 100
        val maxPages = 3

        for (page in 1..maxPages) {
            val response = KrillionHttpClient.get(
                url = "https://api.github.com/repos/$cleanSlug/releases?per_page=$perPage&page=$page",
                headers = mapOf(
                    "Accept" to "application/vnd.github+json",
                    "User-Agent" to "KrillionManager/${com.krillion.manager.BuildConfig.VERSION_NAME}",
                ),
                connectTimeoutMs = 15_000,
                readTimeoutMs = 15_000,
            )

            try {
                val code = response.code
                if (code == -1) {
                    if (page == 1) return@withContext UpdateCheckResult.Error(UpdateError.NetworkError(response.errorMessage))
                    break
                }
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    if (page == 1) return@withContext UpdateCheckResult.Error(UpdateError.NotFound(cleanSlug))
                    break
                }
                if (!response.isSuccessful) {
                    if (page == 1) return@withContext UpdateCheckResult.Error(UpdateError.HttpError(code))
                    break
                }

                val jsonArray = JSONArray(response.body)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    if (obj.optBoolean("draft", false)) continue
                    val assetsJson = obj.optJSONArray("assets") ?: JSONArray()
                    val apkAssets = buildList {
                        for (j in 0 until assetsJson.length()) {
                            val asset = assetsJson.getJSONObject(j)
                            val name = asset.optString("name")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                add(
                                    GitHubReleaseAsset(
                                        name = name,
                                        downloadUrl = asset.optString("browser_download_url"),
                                        sizeBytes = asset.optLong("size", 0L),
                                    ),
                                )
                            }
                        }
                    }
                    allReleases += GitHubRelease(
                        tagName = obj.optString("tag_name"),
                        title = obj.optString("name").ifBlank { obj.optString("tag_name") },
                        publishedAt = obj.optString("published_at").take(10),
                        htmlUrl = obj.optString("html_url"),
                        isPrerelease = obj.optBoolean("prerelease", false),
                        apkAssets = apkAssets,
                        body = obj.optString("body").trim(),
                    )
                }
                if (jsonArray.length() < perPage) break
            } catch (e: Exception) {
                if (page == 1) return@withContext UpdateCheckResult.Error(UpdateError.NetworkError(e.localizedMessage))
                break
            }
        }
        UpdateCheckResult.Success(allReleases)
    }
}
