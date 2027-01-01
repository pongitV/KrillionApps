package com.krillion.vpn.data

import org.junit.Assert.*
import org.junit.Test

class NativeNetworkTest {
    @Test fun ratesUseElapsedTimeAndHandleCounterReset() {
        val previous = NetworkSnapshot(100, mapOf("krillion0" to LinkUsage(100, 200)))
        val links = parseLinks("krillion0: 500 0 0 0 0 0 0 0 150\nlo: 500 0 0 0 0 0 0 0 800", previous, 2100)
        assertEquals(mapOf("krillion0" to LinkUsage(500, 150, 200, 0)), links)
    }

    @Test fun rejectsHooksAndDuplicateFields() {
        val valid = "[Interface]\nPrivateKey = x=\nAddress = 10.0.0.2/32\n[Peer]\nPublicKey = y=\nEndpoint = wg.example:5000\nAllowedIPs = ::/0\n"
        assertTrue(validNativeConfig(valid))
        assertFalse(validNativeConfig(valid + "PostUp = echo test"))
        assertFalse(validNativeConfig(valid + "Endpoint = other.example:5000"))
        assertFalse(validNativeConfig(valid + "DNS = 1.1.1.1; echo test"))
    }
}
