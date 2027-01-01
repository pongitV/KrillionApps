package com.krillion.reader

import eu.kanade.tachiyomi.network.withSourceInterceptors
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
}
