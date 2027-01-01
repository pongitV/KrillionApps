@file:Suppress("FunctionName")

package eu.kanade.tachiyomi.network

import eu.kanade.tachiyomi.network.interceptor.UncaughtExceptionInterceptor
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import eu.kanade.tachiyomi.network.interceptor.CloudflareInterceptor
import android.content.Context
import android.os.SystemClock
import android.webkit.CookieManager
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CompressionInterceptor
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.Gzip
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.brotli.Brotli
import okhttp3.zstd.Zstd
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.Source
import okio.buffer
import rx.Observable
import rx.Producer
import rx.Subscription
import java.io.File
import java.io.IOException
import java.util.ArrayDeque
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toDuration
import kotlin.time.toDurationUnit

class HttpException(val code: Int) : IllegalStateException("HTTP error $code")

interface ProgressListener {
    fun update(bytesRead: Long, contentLength: Long, done: Boolean)
}

class ProgressResponseBody(
    private val responseBody: ResponseBody,
    private val progressListener: ProgressListener,
    private val existingSize: Long = 0L,
) : ResponseBody() {
    private var bufferedSource: BufferedSource? = null
    override fun contentType(): MediaType? = responseBody.contentType()
    override fun contentLength(): Long = responseBody.contentLength()
    override fun source(): BufferedSource {
        if (bufferedSource == null) bufferedSource = source(responseBody.source()).buffer()
        return bufferedSource!!
    }

    private fun source(source: Source): Source = object : ForwardingSource(source) {
        var totalBytesRead = existingSize
        override fun read(sink: Buffer, byteCount: Long): Long {
            val bytesRead = super.read(sink, byteCount)
            totalBytesRead += if (bytesRead != -1L) bytesRead else 0
            val fullLength = responseBody.contentLength()
            progressListener.update(
                totalBytesRead,
                if (fullLength > 0) fullLength + existingSize else fullLength,
                bytesRead == -1L,
            )
            return bytesRead
        }
    }
}

val jsonMime = "application/json; charset=utf-8".toMediaType()
private val DEFAULT_CACHE_CONTROL = CacheControl.Builder().maxAge(10.minutes).build()
private val DEFAULT_HEADERS = Headers.Builder().build()
private val DEFAULT_BODY: RequestBody = FormBody.Builder().build()

fun GET(url: String, headers: Headers = DEFAULT_HEADERS, cache: CacheControl = DEFAULT_CACHE_CONTROL): Request =
    GET(url.toHttpUrl(), headers, cache)

fun GET(url: HttpUrl, headers: Headers = DEFAULT_HEADERS, cache: CacheControl = DEFAULT_CACHE_CONTROL): Request =
    Request.Builder().url(url).headers(headers).cacheControl(cache).build()

fun POST(
    url: String,
    headers: Headers = DEFAULT_HEADERS,
    body: RequestBody = DEFAULT_BODY,
    cache: CacheControl = DEFAULT_CACHE_CONTROL,
): Request = Request.Builder().url(url).post(body).headers(headers).cacheControl(cache).build()

fun PUT(
    url: String,
    headers: Headers = DEFAULT_HEADERS,
    body: RequestBody = DEFAULT_BODY,
    cache: CacheControl = DEFAULT_CACHE_CONTROL,
): Request = Request.Builder().url(url).put(body).headers(headers).cacheControl(cache).build()

fun DELETE(
    url: String,
    headers: Headers = DEFAULT_HEADERS,
    body: RequestBody = DEFAULT_BODY,
    cache: CacheControl = DEFAULT_CACHE_CONTROL,
): Request = Request.Builder().url(url).delete(body).headers(headers).cacheControl(cache).build()

@Deprecated("Use suspend APIs instead")
fun Call.asObservable(): Observable<Response> = Observable.unsafeCreate { subscriber ->
    val call = clone()
    val arbiter = object : Producer, Subscription {
        val started = AtomicBoolean(false)
        override fun request(n: Long) {
            if (n == 0L || !started.compareAndSet(false, true)) return
            try {
                val response = call.execute()
                if (!subscriber.isUnsubscribed) {
                    subscriber.onNext(response)
                    subscriber.onCompleted()
                }
            } catch (e: Exception) {
                if (!subscriber.isUnsubscribed) subscriber.onError(e)
            }
        }
        override fun unsubscribe() { call.cancel() }
        override fun isUnsubscribed(): Boolean = call.isCanceled()
    }
    subscriber.add(arbiter)
    subscriber.setProducer(arbiter)
}

@Deprecated("Use suspend APIs instead")
fun Call.asObservableSuccess(): Observable<Response> {
    @Suppress("DEPRECATION")
    return asObservable().doOnNext { response ->
        if (!response.isSuccessful) {
            response.close()
            throw HttpException(response.code)
        }
    }
}

private suspend fun Call.awaitInternal(callStack: Array<StackTraceElement>): Response =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation {
            runCatching { cancel() }
        }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isCancelled) return
                continuation.resumeWithException(IOException(e.message, e).apply { stackTrace = callStack })
            }
            @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
            override fun onResponse(call: Call, response: Response) {
                continuation.resume(response) { _, unused, _ ->
                    unused.close()
                }
            }
        })
    }

suspend fun Call.await(): Response =
    awaitInternal(Exception().stackTrace.run { copyOfRange(1, size) })

suspend fun Call.awaitSuccess(): Response {
    val callStack = Exception().stackTrace.run { copyOfRange(1, size) }
    val response = awaitInternal(callStack)
    if (!response.isSuccessful) {
        response.close()
        throw HttpException(response.code).apply { stackTrace = callStack }
    }
    return response
}

fun OkHttpClient.newCachelessCallWithProgress(
    request: Request,
    listener: ProgressListener,
    existingSize: Long = 0L,
): Call {
    val progressClient = newBuilder()
        .apply {
            // Sources can replace the default client or prepend their own interceptors.
            // Keep the error boundary outermost on the copy used for this image only.
            val chain = interceptors()
            if (chain.firstOrNull() !is UncaughtExceptionInterceptor) {
                chain.removeAll { it is UncaughtExceptionInterceptor }
                chain.add(0, UncaughtExceptionInterceptor())
            }
        }
        .cache(null)
        .addNetworkInterceptor { chain ->
            val req = chain.request().newBuilder().apply {
                if (existingSize > 0 && chain.request().header("Range") == null) {
                    header("Range", "bytes=$existingSize-")
                }
            }.build()
            val originalResponse = chain.proceed(req)
            val actualExisting = if (originalResponse.code == 206) existingSize else 0L
            originalResponse.newBuilder()
                .body(ProgressResponseBody(originalResponse.body, listener, actualExisting))
                .build()
        }
        .build()
    return progressClient.newCall(request)
}

class AndroidCookieJar : CookieJar {
    private val manager: CookieManager? = runCatching { CookieManager.getInstance() }.getOrNull()
    private val memoryFallback = mutableMapOf<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val urlString = url.toString()
        val cm = manager
        if (cm != null) {
            runCatching { cookies.forEach { cm.setCookie(urlString, it.toString()) } }
        } else {
            synchronized(memoryFallback) {
                val list = memoryFallback.getOrPut(url.host) { mutableListOf() }
                cookies.forEach { c ->
                    list.removeAll { it.name == c.name && it.path == c.path }
                    list += c
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val cm = manager
        if (cm != null) {
            val raw = runCatching { cm.getCookie(url.toString()) }.getOrNull().orEmpty()
            if (raw.isNotEmpty()) {
                return raw.split(";").mapNotNull { Cookie.parse(url, it.trim()) }
            }
            return emptyList()
        }
        return synchronized(memoryFallback) { memoryFallback[url.host]?.toList().orEmpty() }
    }
}

class NetworkHelper(private val context: Context) {
    val cookieJar = AndroidCookieJar()

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(30.seconds)
            .readTimeout(30.seconds)
            .callTimeout(2.minutes)
            .cache(Cache(File(context.cacheDir, "reader_http_cache"), 16L * 1024 * 1024))
            .withSourceInterceptors(::defaultUserAgentProvider)
            .build()
    }

    @Deprecated("Use client directly")
    val cloudflareClient: OkHttpClient get() = client

    fun defaultUserAgentProvider(): String =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
}

// Extensions inspect application interceptor simple names before deriving their own clients.
internal fun OkHttpClient.Builder.withSourceInterceptors(userAgent: () -> String): OkHttpClient.Builder =
    addInterceptor(UncaughtExceptionInterceptor())
        .addInterceptor(UserAgentInterceptor(userAgent))
        .addInterceptor(CloudflareInterceptor())
        .addInterceptor(CompressionInterceptor(Brotli, Zstd, Gzip))
