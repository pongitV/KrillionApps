package com.krillion.vpn

import com.krillion.vpn.model.DnsPreset
import com.krillion.vpn.model.Ipv4UdpPacketCodec
import com.krillion.vpn.model.ShieldLevel
import com.krillion.vpn.model.SplitTunnelMode
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnDatabase
import com.krillion.vpn.model.VpnJsonCodec
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.VpnSecurityConfig
import com.krillion.vpn.model.VpnShieldConfig
import com.krillion.vpn.model.VpnShieldEngine
import com.krillion.vpn.model.WireGuardConfigEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.Base64

class VpnEngineTest {
    private val samplePrivKey = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 1).toByte() })
    private val samplePubKey = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 33).toByte() })
    private val samplePsk = Base64.getEncoder().encodeToString(ByteArray(32) { (it + 65).toByte() })

    @Test
    fun parsesStandardAndAmneziaWireGuardConfig() {
        val raw = """
            # Proton CH #1
            [Interface]
            PrivateKey = $samplePrivKey
            Address = 10.2.0.2/32
            DNS = 10.2.0.1
            MTU = 1420
            Jc = 4
            Jmin = 40
            Jmax = 70
            S1 = 15
            S2 = 25
            H1 = 1001
            H2 = 1002
            H3 = 1003
            H4 = 1004

            [Peer]
            PublicKey = $samplePubKey
            PresharedKey = $samplePsk
            Endpoint = 185.159.157.10:51820
            AllowedIPs = 0.0.0.0/0, ::/0
            PersistentKeepalive = 25
        """.trimIndent()

        val parsed = WireGuardConfigEngine.parseWgQuick(raw, "ch-node.conf")
        assertNotNull(parsed)
        assertEquals("ch-node", parsed!!.name)
        assertEquals(samplePrivKey, parsed.privateKey)
        assertEquals(samplePubKey, parsed.peerPublicKey)
        assertEquals(samplePsk, parsed.presharedKey)
        assertEquals(1420, parsed.mtu)
        assertEquals(25, parsed.persistentKeepalive)
        assertTrue(parsed.amnezia.isActive)
        assertEquals("4", parsed.amnezia.jc)
        assertEquals("1004", parsed.amnezia.h4)
        assertTrue(WireGuardConfigEngine.isValidBase64Key(samplePrivKey))
        assertFalse(WireGuardConfigEngine.isValidBase64Key("invalid-key"))
    }

    @Test
    fun buildsEffectiveConfigWithShieldDnsSplitTunnelAndLanBypass() {
        val profile = VpnProfile(
            name = "Zurich",
            privateKey = samplePrivKey,
            address = "10.2.0.2/32",
            dns = "10.2.0.1",
            peerPublicKey = samplePubKey,
            endpoint = "185.159.157.10:51820",
            allowedIps = "0.0.0.0/0",
        )
        val shield = VpnShieldConfig(
            level = ShieldLevel.STANDARD,
            dnsPreset = DnsPreset.ADGUARD,
            overrideTunnelDns = true,
        )
        val security = VpnSecurityConfig(
            splitTunnelMode = SplitTunnelMode.EXCLUDE_APPS,
            splitTunnelPackages = listOf("com.bank.app"),
            blockIpv6Leaks = true,
            allowLanBypass = true,
        )
        val built = WireGuardConfigEngine.buildEffectiveWgQuick(
            profile = profile,
            shield = shield,
            security = security,
            ownPackageName = "com.krillion.vpn",
            includeAmneziaKeys = false,
        )
        assertTrue(built.contains("DNS = 94.140.14.14, 94.140.15.15"))
        assertTrue(built.contains("ExcludedApplications = com.bank.app, com.krillion.vpn"))
        assertTrue(built.contains("::/0"))
        assertTrue(built.contains("192.0.0.0/9"))

        val redacted = WireGuardConfigEngine.exportWgQuick(profile, includePrivateKey = false)
        assertTrue(redacted.contains("PrivateKey = REDACTED"))
        assertFalse(redacted.contains(samplePrivKey))
    }

    @Test
    fun evaluatesShieldDomainPrecedenceAndSubdomains() {
        val cfg = VpnShieldConfig(
            level = ShieldLevel.STANDARD,
            customBlockedDomains = listOf("custom-bad.example"),
            customAllowedDomains = listOf("doubleclick.net"),
        )
        assertEquals(false to "allowlist", VpnShieldEngine.evaluateDomain("sub.doubleclick.net", cfg))
        assertEquals(true to "custom", VpnShieldEngine.evaluateDomain("api.custom-bad.example", cfg))
        assertEquals(true to "ad", VpnShieldEngine.evaluateDomain("ads.googlesyndication.com", cfg))
        assertEquals(true to "tracker", VpnShieldEngine.evaluateDomain("www.google-analytics.com", cfg))
        assertEquals(false to "clean", VpnShieldEngine.evaluateDomain("telemetry.microsoft.com", cfg))
        assertEquals(
            true to "telemetry",
            VpnShieldEngine.evaluateDomain("telemetry.microsoft.com", cfg.copy(level = ShieldLevel.STRICT)),
        )
        assertEquals(false to "clean", VpnShieldEngine.evaluateDomain("doubleclick.net", cfg.copy(level = ShieldLevel.MALWARE, customAllowedDomains = emptyList())))
        assertEquals(false to "off", VpnShieldEngine.evaluateDomain("coinhive.com", cfg.copy(level = ShieldLevel.OFF)))
    }

    @Test
    fun parsesDnsQueryBuildsNxDomainAndRoundTripsIpv4UdpPacket() {
        val dnsQuery = buildDnsQueryPacket("ads.doubleclick.net")
        assertEquals("ads.doubleclick.net", VpnShieldEngine.extractDnsQueryDomain(dnsQuery, 0, dnsQuery.size))

        val nx = VpnShieldEngine.buildNxDomainResponse(dnsQuery, 0, dnsQuery.size)
        assertNotNull(nx)
        assertEquals(0x83, nx!![3].toInt() and 0xFF) // RA=1, RCODE=3 (NXDOMAIN)
        assertEquals("ads.doubleclick.net", VpnShieldEngine.extractDnsQueryDomain(nx, 0, nx.size))

        val src = byteArrayOf(10, 215.toByte(), 173.toByte(), 1)
        val dst = byteArrayOf(10, 215.toByte(), 173.toByte(), 2)
        val ipPacket = Ipv4UdpPacketCodec.buildResponse(src, dst, 53123, 53, dnsQuery)
        val decoded = Ipv4UdpPacketCodec.decode(ipPacket, ipPacket.size)
        assertNotNull(decoded)
        assertEquals(53123, decoded!!.srcPort)
        assertEquals(53, decoded.dstPort)
        assertEquals(dnsQuery.size, decoded.payloadLength)
        assertEquals(
            "ads.doubleclick.net",
            VpnShieldEngine.extractDnsQueryDomain(ipPacket, decoded.payloadOffset, decoded.payloadLength),
        )
    }

    @Test
    fun jsonCodecRoundTripsFullDatabaseAndSanitizesSecrets() {
        val profile = VpnProfile(
            id = "p1",
            name = "Swiss Hop",
            countryLabel = "CH",
            isFavorite = true,
            isMultiHop = true,
            entryHopLabel = "Iceland",
            privateKey = samplePrivKey,
            peerPublicKey = samplePubKey,
            presharedKey = samplePsk,
            endpoint = "185.159.157.10:51820",
        )
        val db = VpnDatabase(
            profiles = listOf(profile),
            selectedProfileId = "p1",
            activeMode = VpnConnectionMode.SHIELD_DNS,
            shield = VpnShieldConfig(
                level = ShieldLevel.STRICT,
                dnsPreset = DnsPreset.MULLVAD_ADBLOCK,
                customBlockedDomains = listOf("bad.example"),
                customAllowedDomains = listOf("good.example"),
            ),
            security = VpnSecurityConfig(
                splitTunnelMode = SplitTunnelMode.EXCLUDE_APPS,
                splitTunnelPackages = listOf("com.bank.app"),
                firewallBlockedPackages = listOf("com.noisy.app"),
                blockIpv6Leaks = true,
                allowLanBypass = false,
                autoConnectUntrustedWifi = true,
            ),
        )

        val decoded = VpnJsonCodec.decode(VpnJsonCodec.encode(db, includeSecrets = true))
        assertNotNull(decoded)
        assertEquals(db, decoded)

        val sanitized = VpnJsonCodec.decode(VpnJsonCodec.encode(db, includeSecrets = false))
        assertNotNull(sanitized)
        assertEquals("", sanitized!!.profiles.first().privateKey)
        assertEquals("", sanitized.profiles.first().presharedKey)
        assertEquals("Swiss Hop", sanitized.profiles.first().name)
    }

    private fun buildDnsQueryPacket(domain: String): ByteArray {
        val out = ByteArrayOutputStream()
        // Header: ID=0x1234, RD=1, QDCOUNT=1
        out.write(byteArrayOf(0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        domain.split('.').forEach { label ->
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0)
        // QTYPE=A (1), QCLASS=IN (1)
        out.write(byteArrayOf(0x00, 0x01, 0x00, 0x01))
        return out.toByteArray()
    }
}
