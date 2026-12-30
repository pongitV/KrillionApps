package com.krillion.manager.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionHttpClient
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection

data class GitHubCommitItem(
    val sha: String,
    val shortSha: String,
    val title: String,
    val body: String,
    val authorName: String,
    val dateIso: String,
    val htmlUrl: String,
    val changeKind: String,
    val scopeTag: String,
)

sealed interface CommitHistoryResult {
    data object Idle : CommitHistoryResult
    data object Loading : CommitHistoryResult
    data object RepoNotConfigured : CommitHistoryResult
    data class Success(val commits: List<GitHubCommitItem>, val fromCache: Boolean = false) : CommitHistoryResult
    data class Error(val error: UpdateError) : CommitHistoryResult
}

/**
 * Cliente para consultar e fazer cache local do histórico de commits do repositório no GitHub.
 */
object GitHubHistoryClient {
    private const val CACHE_FILE = "github_commits_cache.json"
    private val CONVENTIONAL_HEADER_REGEX = Regex("^([a-zA-Z]+)(?:\\(([^)]+)\\))?!?:\\s*(.+)$")

    fun parseConventionalHeader(firstLine: String): Triple<String, String, String> {
        val clean = firstLine.trim()
        val match = CONVENTIONAL_HEADER_REGEX.matchEntire(clean) ?: return Triple("", "", clean)
        val kind = match.groupValues[1].lowercase()
        val scope = match.groupValues[2].trim()
        val title = match.groupValues[3].trim()
        return Triple(kind, scope, title)
    }

    fun parseCommitsJson(raw: String): List<GitHubCommitItem> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return runCatching {
            val wrapped = KrillionJson.parseObject("{\"items\":$trimmed}") ?: return emptyList()
            val arr = wrapped["items"] as? List<*> ?: return emptyList()
            arr.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val sha = (obj["sha"] as? String).orEmpty().trim()
                if (sha.isEmpty()) return@mapNotNull null
                val htmlUrl = (obj["html_url"] as? String).orEmpty().trim()
                val commitObj = obj["commit"] as? Map<*, *>
                val message = (commitObj?.get("message") as? String).orEmpty().trim()
                val lines = message.lines()
                val headerLine = lines.firstOrNull().orEmpty().trim()
                val bodyText = lines.drop(1).joinToString("\n").trim()
                val (changeKind, scopeTag, cleanTitle) = parseConventionalHeader(headerLine)
                val authorObj = commitObj?.get("author") as? Map<*, *>
                val authorName = (authorObj?.get("name") as? String).orEmpty().ifBlank { "GitHub" }
                val dateIso = (authorObj?.get("date") as? String).orEmpty().take(10)
                GitHubCommitItem(
                    sha = sha,
                    shortSha = sha.take(7),
                    title = cleanTitle.ifBlank { headerLine },
                    body = bodyText,
                    authorName = authorName,
                    dateIso = dateIso,
                    htmlUrl = htmlUrl,
                    changeKind = changeKind,
                    scopeTag = scopeTag,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadCachedCommits(context: Context): List<GitHubCommitItem> {
        val file = File(context.filesDir, CACHE_FILE)
        val raw = AtomicFileStore.readTextOrNull(file) ?: return emptyList()
        return parseCommitsJson(raw)
    }

    suspend fun fetchCommits(
        context: Context,
        repoSlug: String,
        perPage: Int = 50,
    ): CommitHistoryResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim()
        if (cleanSlug.isEmpty()) return@withContext CommitHistoryResult.RepoNotConfigured
        if (!GitHubUpdateChecker.isValidRepoSlug(cleanSlug)) {
            return@withContext CommitHistoryResult.Error(UpdateError.InvalidFormat)
        }

        val response = KrillionHttpClient.get(
            url = "https://api.github.com/repos/$cleanSlug/commits?per_page=$perPage",
            headers = mapOf(
                "Accept" to "application/vnd.github+json",
                "User-Agent" to "KrillionManager/${com.krillion.manager.BuildConfig.VERSION_NAME}",
            ),
            connectTimeoutMs = 15_000,
            readTimeoutMs = 15_000,
        )

        if (response.isSuccessful) {
            val parsed = parseCommitsJson(response.body)
            if (parsed.isNotEmpty()) {
                AtomicFileStore.writeTextAtomic(File(context.filesDir, CACHE_FILE), response.body)
            }
            return@withContext CommitHistoryResult.Success(parsed, fromCache = false)
        }

        val cached = loadCachedCommits(context)
        if (cached.isNotEmpty()) {
            return@withContext CommitHistoryResult.Success(cached, fromCache = true)
        }

        val err = when (response.code) {
            -1 -> UpdateError.NetworkError(response.errorMessage)
            HttpURLConnection.HTTP_NOT_FOUND -> UpdateError.NotFound(cleanSlug)
            else -> UpdateError.HttpError(response.code)
        }
        CommitHistoryResult.Error(err)
    }
}
