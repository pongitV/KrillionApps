package com.krillion.vpn.data

import org.junit.Assert.*
import org.junit.Test

class NativeNetworkTest {
    @Test fun ratesUseElapsedTimeAndHandleCounterReset() {
        val previous = NetworkSnapshot(100, mapOf("krillion0" to LinkUsage(100, 200)))
        val links = parseLinks("krillion0: 500 0 0 0 0 0 0 0 150\nlo: 500 0 0 0 0 0 0 0 800", previous, 2100)
        assertEquals(mapOf("krillion0" to LinkUsage(500, 150, 200, 0)), links)
    }

    @Test fun migratesBothAndSeparatesTransportRules() {
        val raw = """
            -A OUTPUT -m owner --uid-owner 10200 -m comment --comment krillion_net -j REJECT
            -A OUTPUT -o wlan+ -m owner --uid-owner 10201 -m comment --comment krillion_net_wifi -j REJECT
            -A OUTPUT -o rmnet+ -m owner --uid-owner 10202 -m comment --comment krillion_net_mobile -j REJECT
            -A OUTPUT -m owner --uid-owner 10203 -j REJECT
        """.trimIndent()
        assertEquals(mapOf(10200 to BOTH, 10201 to WIFI, 10202 to MOBILE), parseRules(raw))
        val wifi = firewallChange(10200, BOTH, WIFI)
        assertTrue(wifi.contains("ip6tables -I OUTPUT -o wlan+"))
        assertFalse(wifi.contains("rmnet+"))
        assertTrue(wifi.indexOf("-I OUTPUT") < wifi.indexOf("-D OUTPUT"))
        assertTrue(firewallChange(10200, 0, MOBILE).contains("iptables -I OUTPUT -o rmnet+"))
        assertTrue(firewallChange(10200, 0, BOTH).contains("ip6tables -I OUTPUT -m owner"))
    }

    @Test fun rejectsHooksAndDuplicateFields() {
        val valid = "[Interface]\nPrivateKey = x=\nAddress = 10.0.0.2/32\n[Peer]\nPublicKey = y=\nEndpoint = wg.example:5000\nAllowedIPs = ::/0\n"
        assertTrue(validNativeConfig(valid))
        assertFalse(validNativeConfig(valid + "PostUp = echo test"))
        assertFalse(validNativeConfig(valid + "Endpoint = other.example:5000"))
        assertFalse(validNativeConfig(valid + "DNS = 1.1.1.1; echo test"))
    }
}
