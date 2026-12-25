package com.krillion.core.common

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class KrillionHttpResponse(
    val code: Int,
    val body: String,
    val errorMessage: String? = null,
) {
    val isSuccessful: Boolean
        get() = code in 200..299 && errorMessage == null
}

/**
 * Shared on-demand HTTP GET client with bounded timeouts, retry with exponential
 * backoff for transient 5xx/I/O failures, and cooperative coroutine handling.
 */
object KrillionHttpClient {
    const val DEFAULT_CONNECT_TIMEOUT_MS = 10_000
    const val DEFAULT_READ_TIMEOUT_MS = 12_000

    fun isRetryableStatusCode(code: Int): Boolean = code == 429 || code in 500..599

    fun backoffDelayMs(attempt: Int, baseDelayMs: Long = 350L): Long {
        val safeAttempt = attempt.coerceIn(0, 4)
        return baseDelayMs shl safeAttempt
    }

    fun isValidHttpUrl(url: String): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS,
        maxRetries: Int = 1,
    ): KrillionHttpResponse = withContext(Dispatchers.IO) {
        if (!isValidHttpUrl(url)) {
            return@withContext KrillionHttpResponse(code = -1, body = "", errorMessage = "Invalid HTTP URL")
        }

        val totalAttempts = maxRetries.coerceIn(0, 3) + 1
        var lastResponse = KrillionHttpResponse(code = -1, body = "", errorMessage = "Request failed")

        for (attempt in 0 until totalAttempts) {
            val response = executeSingleGet(url, headers, connectTimeoutMs, readTimeoutMs)
            if (response.isSuccessful) return@withContext response
            lastResponse = response
            val shouldRetry = attempt < totalAttempts - 1 &&
                (response.code == -1 || isRetryableStatusCode(response.code))
            if (!shouldRetry) return@withContext response
            delay(backoffDelayMs(attempt))
        }
        lastResponse
    }

    private fun executeSingleGet(
        urlString: String,
        headers: Map<String, String>,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): KrillionHttpResponse {
        val conn = try {
            (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                headers.forEach { (key, value) -> setRequestProperty(key, value) }
            }
        } catch (e: IOException) {
            return KrillionHttpResponse(code = -1, body = "", errorMessage = e.localizedMessage ?: e.javaClass.simpleName)
        }

        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            KrillionHttpResponse(code = code, body = body)
        } catch (e: IOException) {
            KrillionHttpResponse(code = -1, body = "", errorMessage = e.localizedMessage ?: e.javaClass.simpleName)
        } finally {
            conn.disconnect()
        }
    }
}
