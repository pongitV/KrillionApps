package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class UncaughtExceptionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = try {
        chain.proceed(chain.request())
    } catch (error: LinkageError) {
        // An incompatible extension must not terminate the OkHttp dispatcher thread.
        throw IOException(error.message ?: error.javaClass.simpleName, error)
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

internal class SiteVerification(val url: String, val userAgent: String?, host: String, code: Int) :
    IOException("Cloudflare • $host • HTTP $code")

internal fun Throwable.verification(): SiteVerification? =
    generateSequence(this) { it.cause }.take(12).filterIsInstance<SiteVerification>().firstOrNull()

class CloudflareInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.header("cf-mitigated").equals("challenge", ignoreCase = true)) {
            response.close()
            val request = response.request
            val url = request.url.newBuilder().username("").password("").query(null).fragment(null).build()
            throw SiteVerification(url.toString(), request.header("User-Agent"), url.host, response.code)
        }
        return response
    }
}
