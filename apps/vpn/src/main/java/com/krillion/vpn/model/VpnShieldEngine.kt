package com.krillion.vpn.model

import java.util.Locale

/**
 * Pure JVM domain blocklist evaluator and RFC 1035 DNS / IPv4-UDP packet codec
 * for local Krillion Shield DNS filtering.
 */
object VpnShieldEngine {
    val malwareDomains: Set<String> = setOf(
        "malware-test.invalid",
        "phishing-check.invalid",
        "coinhive.com",
        "coin-hive.com",
        "jsecoin.com",
        "crypto-loot.com",
        "authedmine.com",
        "cryptoloot.pro",
        "webminepool.com",
        "miner.pr0gramm.com",
        "ppoi.org",
        "monerominer.rocks",
    )

    val adDomains: Set<String> = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "adnxs.com",
        "adsrvr.org",
        "admob.com",
        "unityads.unity3d.com",
        "applovin.com",
        "applvn.com",
        "chartboost.com",
        "vungle.com",
        "inmobi.com",
        "ironsrc.com",
        "tapjoy.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "propellerads.com",
    )

    val trackerDomains: Set<String> = setOf(
        "google-analytics.com",
        "googletagmanager.com",
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "adjust.com",
        "appsflyer.com",
        "branch.io",
        "braze.com",
        "kochava.com",
        "singular.net",
        "bugsnag.com",
        "sentry.io",
        "fullstory.com",
        "mouseflow.com",
        "crazyegg.com",
        "pixel.facebook.com",
        "an.facebook.com",
        "graph.instagram.com",
    )

    val telemetryDomains: Set<String> = setOf(
        "telemetry.microsoft.com",
        "vortex.data.microsoft.com",
        "settings-win.data.microsoft.com",
        "watson.telemetry.microsoft.com",
        "events.data.microsoft.com",
        "metrics.icloud.com",
        "app-measurement.com",
        "crashlytics.com",
        "firebase-settings.crashlytics.com",
        "firebaselogging-pa.googleapis.com",
        "metrics.data.hicloud.com",
        "log.umsns.com",
        "data.mistat.xiaomi.com",
        "ad.xiaomi.com",
        "tracking.miui.com",
        "analytics.s3.amazonaws.com",
    )

    fun normalizeDomain(raw: String): String =
        raw.trim().lowercase(Locale.US).trimEnd('.')

    private fun matchesAnySuffix(domain: String, list: Collection<String>): Boolean {
        if (domain.isEmpty() || list.isEmpty()) return false
        for (rule in list) {
            val clean = normalizeDomain(rule)
            if (clean.isEmpty()) continue
            if (domain == clean || domain.endsWith(".$clean")) return true
        }
        return false
    }

    /**
     * Returns (blocked, reasonTag) honoring custom allowlist first, then custom blocklist,
     * then built-in category sets matching [config.level].
     */
    fun evaluateDomain(rawDomain: String, config: VpnShieldConfig): Pair<Boolean, String> {
        val domain = normalizeDomain(rawDomain)
        if (domain.isEmpty()) return false to "empty"
        if (matchesAnySuffix(domain, config.customAllowedDomains)) {
            return false to "allowlist"
        }
        if (matchesAnySuffix(domain, config.customBlockedDomains)) {
            return true to "custom"
        }
        if (config.level == ShieldLevel.OFF) {
            return false to "off"
        }
        if (matchesAnySuffix(domain, malwareDomains)) {
            return true to "malware"
        }
        if (config.level == ShieldLevel.MALWARE) {
            return false to "clean"
        }
        if (matchesAnySuffix(domain, adDomains)) {
            return true to "ad"
        }
        if (matchesAnySuffix(domain, trackerDomains)) {
            return true to "tracker"
        }
        if (config.level == ShieldLevel.STRICT && matchesAnySuffix(domain, telemetryDomains)) {
            return true to "telemetry"
        }
        return false to "clean"
    }

    /**
     * Parses the first QNAME from an RFC 1035 DNS message starting at [offset].
     */
    fun extractDnsQueryDomain(packet: ByteArray, offset: Int, length: Int): String? {
        if (length < 13 || offset < 0 || offset + length > packet.size) return null
        val qdCount = ((packet[offset + 4].toInt() and 0xFF) shl 8) or (packet[offset + 5].toInt() and 0xFF)
        if (qdCount <= 0) return null
        var idx = offset + 12
        val end = offset + length
        val labels = mutableListOf<String>()
        var safety = 0
        while (idx < end && safety < 64) {
            safety++
            val labelLen = packet[idx].toInt() and 0xFF
            if (labelLen == 0) break
            // Reject compression pointers in question section
            if ((labelLen and 0xC0) != 0) return null
            idx++
            if (idx + labelLen > end) return null
            labels.add(String(packet, idx, labelLen, Charsets.US_ASCII))
            idx += labelLen
        }
        if (labels.isEmpty()) return null
        return labels.joinToString(".").lowercase(Locale.US)
    }

    /**
     * Constructs an RFC 1035 NXDOMAIN (RCODE=3) response matching the query ID and question.
     */
    fun buildNxDomainResponse(query: ByteArray, offset: Int, length: Int): ByteArray? {
        if (length < 13 || offset < 0 || offset + length > query.size) return null
        var qEnd = offset + 12
        val end = offset + length
        while (qEnd < end) {
            val len = query[qEnd].toInt() and 0xFF
            if (len == 0) {
                qEnd++
                break
            }
            if ((len and 0xC0) != 0) return null
            qEnd += 1 + len
        }
        // Include QTYPE (2 bytes) + QCLASS (2 bytes)
        qEnd += 4
        if (qEnd > end) return null
        val respLen = qEnd - offset
        val out = ByteArray(respLen)
        System.arraycopy(query, offset, out, 0, respLen)
        // Flags: QR=1, OPCODE=copy, RD=copy, RA=1, RCODE=3 (NXDOMAIN)
        val reqRd = query[offset + 2].toInt() and 0x01
        out[2] = (0x80 or reqRd).toByte()
        out[3] = 0x83.toByte()
        // QDCOUNT=1, ANCOUNT=0, NSCOUNT=0, ARCOUNT=0
        out[4] = 0x00; out[5] = 0x01
        out[6] = 0x00; out[7] = 0x00
        out[8] = 0x00; out[9] = 0x00
        out[10] = 0x00; out[11] = 0x00
        return out
    }
}

/**
 * Pure JVM IPv4 + UDP packet decoder and response builder for local DNS TUN interception.
 */
object Ipv4UdpPacketCodec {
    data class DecodedUdpPacket(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val payloadOffset: Int,
        val payloadLength: Int,
    )

    fun decode(packet: ByteArray, length: Int): DecodedUdpPacket? {
        if (length < 28 || length > packet.size) return null
        val version = (packet[0].toInt() and 0xF0) ushr 4
        if (version != 4) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only
        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        val udpLen = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
        if (udpLen < 8 || ihl + udpLen > length) return null
        return DecodedUdpPacket(
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            payloadOffset = ihl + 8,
            payloadLength = udpLen - 8,
        )
    }

    fun buildResponse(
        srcIp: ByteArray,
        dstIp: ByteArray,
        srcPort: Int,
        dstPort: Int,
        payload: ByteArray,
        payloadLength: Int = payload.size,
    ): ByteArray {
        val ipHeaderLen = 20
        val udpLen = 8 + payloadLength
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 header
        out[0] = 0x45.toByte()
        out[1] = 0x00
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = 0x00; out[5] = 0x00 // ID
        out[6] = 0x40; out[7] = 0x00 // Don't fragment
        out[8] = 64 // TTL
        out[9] = 17 // UDP
        // Checksum initially 0
        System.arraycopy(srcIp, 0, out, 12, 4)
        System.arraycopy(dstIp, 0, out, 16, 4)
        val ipChecksum = computeIpv4HeaderChecksum(out, ipHeaderLen)
        out[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
        out[11] = (ipChecksum and 0xFF).toByte()

        // UDP header
        out[20] = ((srcPort ushr 8) and 0xFF).toByte()
        out[21] = (srcPort and 0xFF).toByte()
        out[22] = ((dstPort ushr 8) and 0xFF).toByte()
        out[23] = (dstPort and 0xFF).toByte()
        out[24] = ((udpLen ushr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0x00; out[27] = 0x00 // Optional checksum in IPv4 UDP
        System.arraycopy(payload, 0, out, 28, payloadLength)
        return out
    }

    private fun computeIpv4HeaderChecksum(header: ByteArray, length: Int): Int {
        var sum = 0
        var i = 0
        while (i < length) {
            val word = ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            sum += word
            if ((sum and 0xFFFF0000.toInt()) != 0) {
                sum = (sum and 0xFFFF) + (sum ushr 16)
            }
            i += 2
        }
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }
}
