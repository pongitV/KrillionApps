package com.krillion.reader

import eu.kanade.tachiyomi.network.withSourceInterceptors
import eu.kanade.tachiyomi.network.interceptor.verification
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.newCachelessCallWithProgress
import eu.kanade.tachiyomi.source.model.Page
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import okhttp3.Dispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class SourceClientTest {
    private val client = OkHttpClient.Builder().withSourceInterceptors { "Reader" }.build()
    private val request = Request.Builder().url("https://example.invalid").build()

    @Test fun extensionCanResumePageListWithItsCompiledCallbackSignature() = runBlocking {
        // Resolve the same descriptor the extension's onResponse uses, independent of Kotlin overload resolution.
        val result = suspendCancellableCoroutine<List<Page>> { continuation ->
            val method = continuation.javaClass.getMethod("resume", Any::class.java, Function3::class.java)
            val onCancel: (Throwable, List<Page>, kotlin.coroutines.CoroutineContext) -> Unit = { _, _, _ -> }
            method.invoke(continuation, listOf(Page(0), Page(1)), onCancel)
        }
        assertEquals(listOf(0, 1), result.map { it.index })
    }

    @Test fun derivedClientHasRequiredInterceptorsAndPreservesUserAgent() {
        val derived = client.newBuilder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK").body("ok".toResponseBody()).build()
        }.build()
        val names = derived.interceptors.map { it.javaClass.simpleName }
        for (name in listOf("UncaughtExceptionInterceptor", "UserAgentInterceptor", "CloudflareInterceptor")) {
            assertEquals(1, names.count { it == name })
        }
        assertFalse("BrotliInterceptor" in names)
        assertFalse(derived.networkInterceptors.any { it.javaClass.simpleName == "IgnoreGzipInterceptor" })
        derived.newCall(request).execute().use { assertEquals("Reader", it.request.header("User-Agent")) }
        derived.newCall(request.newBuilder().header("User-Agent", "Source").build()).execute().use {
            assertEquals("Source", it.request.header("User-Agent"))
        }
    }

    @Test fun forwardsSourceFailureToOkHttp() {
        val derived = client.newBuilder().addInterceptor { error("source") }.build()
        try {
            derived.newCall(request).execute().close()
            fail()
        } catch (error: IOException) {
            assertTrue(error.cause is IllegalStateException)
        }
    }

    @Test fun challengeSurvivesAsyncWrappingWithoutExposingQuery() {
        val derived = client.newBuilder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(403).message("Forbidden").header("cf-mitigated", "challenge")
                .body("verify".toResponseBody()).build()
        }.build()
        val call = derived.newCall(request.newBuilder().url("https://example.invalid/chapter?key=secret").build())
        val error = assertThrows(IOException::class.java) { call.execute().close() }
        val challenge = requireNotNull(IOException(error).verification())
        assertEquals("https://example.invalid/chapter", challenge.url)
        assertEquals("Reader", challenge.userAgent)
        assertNull(IOException("403").verification())
    }

    @Test fun incompatibleExtensionIsReportedAsNetworkFailure() {
        val derived = client.newBuilder().addInterceptor { throw NoSuchMethodError("extension") }.build()
        val error = assertThrows(IOException::class.java) { derived.newCall(request).execute().close() }
        assertTrue(error.cause is NoSuchMethodError)
    }

    @Test fun asynchronousExtensionErrorsReachReaderWithoutEscapingDispatcher() {
        for (failure in listOf(NotImplementedError("extension"), AssertionError("image"), Exception("parser"))) {
            val derived = client.newBuilder().addInterceptor { throw failure }.build()
            val received = assertThrows(IOException::class.java) {
                runBlocking { derived.newCall(request).awaitSuccess().close() }
            }
            assertSame(failure, generateSequence<Throwable>(received) { it.cause }.last())
        }
    }

    @Test fun imageFailureCannotEscapeAnExtensionsCustomClient() {
        val uncaught = AtomicReference<Throwable>()
        val workers = java.util.concurrent.CopyOnWriteArrayList<Thread>()
        val executor = Executors.newSingleThreadExecutor { job ->
            Thread {
                // Record what would reach Android's uncaught exception handler.
                try { job.run() } catch (error: Throwable) { uncaught.set(error) }
            }.also { workers.add(it) }
        }
        val custom = OkHttpClient.Builder().dispatcher(Dispatcher(executor))
            .addInterceptor { throw AssertionError("image interceptor") }.build()
        try {
            val call = custom.newCachelessCallWithProgress(request, Page(0))
            assertThrows(IOException::class.java) { runBlocking { call.awaitSuccess().close() } }
        } finally {
            executor.shutdown()
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS))
            workers.forEach { it.join(5000) }
        }
        assertNull(uncaught.get())
    }
}
