package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class UncaughtExceptionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = try {
        chain.proceed(chain.request())
    } catch (error: RuntimeException) {
        // OkHttp forwards IOExceptions to the asynchronous callback.
        throw IOException(error.message ?: error.javaClass.simpleName, error)
    }
}

class UserAgentInterceptor(private val userAgent: () -> String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        return chain.proceed(if (request.header("User-Agent") == null)
            request.newBuilder().header("User-Agent", userAgent()).build() else request)
    }
}

class CloudflareInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.header("cf-mitigated").equals("challenge", ignoreCase = true)) {
            response.close()
            throw IOException("Cloudflare • ${chain.request().url.host} • HTTP ${response.code}")
        }
        return response
    }
}
