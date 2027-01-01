package com.krillion.reader

import eu.kanade.tachiyomi.network.withSourceInterceptors
import eu.kanade.tachiyomi.network.interceptor.verification
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.coroutines.runBlocking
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
}
