package com.krillion.core.common

import com.krillion.core.common.shizuku.KrillionShizukuBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KrillionShizukuBridgeTest {
    @Test
    fun parseExecShellResultReturnsSuccessBody() {
        val result = KrillionShizukuBridge.parseExecShellResult("EXIT:0\nSuccess\n")
        assertTrue(result.isSuccess)
        assertEquals("Success", result.getOrNull())
    }

    @Test
    fun parseExecShellResultReturnsFailureOnSignatureMismatch() {
        val result = KrillionShizukuBridge.parseExecShellResult(
            "EXIT:1\nFailure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: signatures do not match]",
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE"))
    }
}
