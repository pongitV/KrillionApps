package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionHttpClientTest {
    @Test
    fun validatesHttpUrlsAndRetryableStatusCodes() {
        assertTrue(KrillionHttpClient.isValidHttpUrl("https://api.open-meteo.com/v1/forecast"))
        assertTrue(KrillionHttpClient.isValidHttpUrl("http://localhost:8080/health"))
        assertFalse(KrillionHttpClient.isValidHttpUrl("file:///etc/passwd"))
        assertFalse(KrillionHttpClient.isValidHttpUrl(""))

        assertTrue(KrillionHttpClient.isRetryableStatusCode(429))
        assertTrue(KrillionHttpClient.isRetryableStatusCode(500))
        assertTrue(KrillionHttpClient.isRetryableStatusCode(503))
        assertFalse(KrillionHttpClient.isRetryableStatusCode(404))
        assertFalse(KrillionHttpClient.isRetryableStatusCode(200))
    }

    @Test
    fun computesBoundedExponentialBackoff() {
        assertEquals(350L, KrillionHttpClient.backoffDelayMs(0))
        assertEquals(700L, KrillionHttpClient.backoffDelayMs(1))
        assertEquals(1400L, KrillionHttpClient.backoffDelayMs(2))
        assertEquals(5600L, KrillionHttpClient.backoffDelayMs(10))
        assertEquals(350L, KrillionHttpClient.backoffDelayMs(-3))
    }

    @Test
    fun responseSuccessChecksCodeAndError() {
        assertTrue(KrillionHttpResponse(200, "ok").isSuccessful)
        assertFalse(KrillionHttpResponse(200, "ok", errorMessage = "err").isSuccessful)
        assertFalse(KrillionHttpResponse(404, "").isSuccessful)
        assertFalse(KrillionHttpResponse(-1, "", errorMessage = "timeout").isSuccessful)
    }
}
