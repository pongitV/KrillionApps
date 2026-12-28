package com.krillion.vpn.model

import java.util.Base64
import java.util.Locale

/**
 * Pure JVM WireGuard and AmneziaWG configuration parser, generator, and formatter.
 * Supports importing .conf exports from Proton VPN, Mullvad, IVPN, and self-hosted servers.
 */
object WireGuardConfigEngine {
    // Public IPv4 ranges excluding RFC 1918 private LAN (10/8, 172.16/12, 192.168/16), loopback, and link-local.
    val lanBypassIpv4AllowedIps: List<String> = listOf(
        "0.0.0.0/5",
        "8.0.0.0/7",
        "11.0.0.0/8",
        "12.0.0.0/6",
        "16.0.0.0/4",
        "32.0.0.0/3",
        "64.0.0.0/2",
        "128.0.0.0/3",
        "160.0.0.0/5",
        "168.0.0.0/6",
        "172.0.0.0/12",
        "172.32.0.0/11",
        "172.64.0.0/10",
        "172.128.0.0/9",
        "173.0.0.0/8",
        "174.0.0.0/7",
        "176.0.0.0/4",
        "192.0.0.0/9",
        "192.128.0.0/11",
        "192.160.0.0/13",
        "192.169.0.0/16",
        "192.170.0.0/15",
        "192.172.0.0/14",
        "192.176.0.0/12",
        "192.192.0.0/10",
        "193.0.0.0/8",
        "194.0.0.0/7",
        "196.0.0.0/6",
        "200.0.0.0/5",
        "208.0.0.0/4",
    )

    fun parseWgQuick(raw: String, fallbackName: String = "WireGuard"): VpnProfile? {
        if (raw.isBlank()) return null
        var section = ""
        var privateKey = ""
        var address = ""
        var dns = ""
        var mtu: Int? = null
        var peerPublicKey = ""
        var presharedKey = ""
        var endpoint = ""
        var allowedIps = ""
        var keepalive: Int? = null
        var jc = ""
        var jmin = ""
        var jmax = ""
        var s1 = ""
        var s2 = ""
        var h1 = ""
        var h2 = ""
        var h3 = ""
        var h4 = ""
        var commentName = ""

        raw.lineSequence().forEach { origLine ->
            val trimmed = origLine.trim()
            if (trimmed.isEmpty()) return@forEach
            if (trimmed.startsWith("#")) {
                val hint = trimmed.removePrefix("#").trim()
                if (commentName.isEmpty() && hint.length in 2..40 && !hint.contains("=")) {
                    commentName = hint
                }
                return@forEach
            }
            val withoutInlineComment = trimmed.substringBefore(" #").trim()
            if (withoutInlineComment.startsWith("[") && withoutInlineComment.endsWith("]")) {
                section = withoutInlineComment.substring(1, withoutInlineComment.length - 1).trim().lowercase(Locale.US)
                return@forEach
            }
            val eqIdx = withoutInlineComment.indexOf('=')
            if (eqIdx <= 0) return@forEach
            val key = withoutInlineComment.substring(0, eqIdx).trim().lowercase(Locale.US)
            val value = withoutInlineComment.substring(eqIdx + 1).trim()
            if (section == "interface") {
                when (key) {
                    "privatekey" -> privateKey = value
                    "address" -> address = value
                    "dns" -> dns = value
                    "mtu" -> mtu = value.toIntOrNull()?.coerceIn(1200, 1500)
                    "jc" -> jc = value
                    "jmin" -> jmin = value
                    "jmax" -> jmax = value
                    "s1" -> s1 = value
                    "s2" -> s2 = value
                    "h1" -> h1 = value
                    "h2" -> h2 = value
                    "h3" -> h3 = value
                    "h4" -> h4 = value
                }
            } else if (section == "peer") {
                when (key) {
                    "publickey" -> if (peerPublicKey.isEmpty()) peerPublicKey = value
                    "presharedkey" -> if (presharedKey.isEmpty()) presharedKey = value
                    "endpoint" -> if (endpoint.isEmpty()) endpoint = value
                    "allowedips" -> if (allowedIps.isEmpty()) allowedIps = value
                    "persistentkeepalive" -> if (keepalive == null) keepalive = value.toIntOrNull()?.coerceIn(0, 3600)
                }
            }
        }

        if (privateKey.isBlank() || address.isBlank() || peerPublicKey.isBlank() || endpoint.isBlank()) {
            return null
        }

        val cleanName = fallbackName.removeSuffix(".conf").trim()
            .ifBlank { commentName }
            .ifBlank { endpoint.substringBefore(':') }

        return VpnProfile(
            name = cleanName,
            privateKey = privateKey,
            address = address,
            dns = dns.ifBlank { "9.9.9.9" },
            mtu = mtu,
            peerPublicKey = peerPublicKey,
            presharedKey = presharedKey,
            endpoint = endpoint,
            allowedIps = allowedIps.ifBlank { "0.0.0.0/0, ::/0" },
            persistentKeepalive = keepalive,
            amnezia = AmneziaParams(jc, jmin, jmax, s1, s2, h1, h2, h3, h4),
        )
    }

    fun buildEffectiveWgQuick(
        profile: VpnProfile,
        shield: VpnShieldConfig,
        security: VpnSecurityConfig,
        ownPackageName: String,
        includeAmneziaKeys: Boolean = false,
    ): String = buildString {
        appendLine("[Interface]")
        appendLine("PrivateKey = ${profile.privateKey.trim()}")
        appendLine("Address = ${profile.address.trim()}")

        val effectiveDns = if (shield.overrideTunnelDns && shield.level != ShieldLevel.OFF) {
            shield.effectiveDnsServers().joinToString(", ")
        } else {
            profile.dns.trim().ifBlank { "9.9.9.9" }
        }
        if (effectiveDns.isNotBlank()) {
            appendLine("DNS = $effectiveDns")
        }
        profile.mtu?.let { appendLine("MTU = ${it.coerceIn(1200, 1500)}") }

        when (security.splitTunnelMode) {
            SplitTunnelMode.EXCLUDE_APPS -> {
                val excluded = (security.splitTunnelPackages + ownPackageName)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                if (excluded.isNotEmpty()) {
                    appendLine("ExcludedApplications = ${excluded.joinToString(", ")}")
                }
            }
            SplitTunnelMode.INCLUDE_APPS -> {
                val included = security.splitTunnelPackages
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it != ownPackageName }
                    .distinct()
                if (included.isNotEmpty()) {
                    appendLine("IncludedApplications = ${included.joinToString(", ")}")
                }
            }
            SplitTunnelMode.OFF -> Unit
        }

        if (includeAmneziaKeys && profile.amnezia.isActive) {
            appendAmneziaLines(this, profile.amnezia)
        }

        appendLine()
        appendLine("[Peer]")
        appendLine("PublicKey = ${profile.peerPublicKey.trim()}")
        if (profile.presharedKey.isNotBlank()) {
            appendLine("PresharedKey = ${profile.presharedKey.trim()}")
        }
        appendLine("Endpoint = ${profile.endpoint.trim()}")
        appendLine("AllowedIPs = ${computeEffectiveAllowedIps(profile.allowedIps, security)}")
        profile.persistentKeepalive?.takeIf { it > 0 }?.let {
            appendLine("PersistentKeepalive = $it")
        }
    }.trimEnd()

    fun computeEffectiveAllowedIps(rawAllowedIps: String, security: VpnSecurityConfig): String {
        val tokens = rawAllowedIps.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf("0.0.0.0/0", "::/0") }
        val isFullV4 = tokens.any { it == "0.0.0.0/0" }
        val out = mutableListOf<String>()
        if (isFullV4 && security.allowLanBypass) {
            out.addAll(lanBypassIpv4AllowedIps)
            tokens.filterNot { it == "0.0.0.0/0" }.forEach { tok ->
                if (tok !in out) out.add(tok)
            }
        } else {
            out.addAll(tokens)
        }
        if (security.blockIpv6Leaks && out.none { it == "::/0" }) {
            out.add("::/0")
        }
        return out.distinct().joinToString(", ")
    }

    fun exportWgQuick(profile: VpnProfile, includePrivateKey: Boolean): String = buildString {
        appendLine("# ${profile.name}")
        appendLine("[Interface]")
        appendLine("PrivateKey = ${if (includePrivateKey) profile.privateKey.trim() else "REDACTED"}")
        appendLine("Address = ${profile.address.trim()}")
        if (profile.dns.isNotBlank()) appendLine("DNS = ${profile.dns.trim()}")
        profile.mtu?.let { appendLine("MTU = $it") }
        if (profile.amnezia.isActive) {
            appendAmneziaLines(this, profile.amnezia)
        }
        appendLine()
        appendLine("[Peer]")
        appendLine("PublicKey = ${profile.peerPublicKey.trim()}")
        if (profile.presharedKey.isNotBlank()) {
            appendLine("PresharedKey = ${if (includePrivateKey) profile.presharedKey.trim() else "REDACTED"}")
        }
        appendLine("Endpoint = ${profile.endpoint.trim()}")
        appendLine("AllowedIPs = ${profile.allowedIps.trim().ifBlank { "0.0.0.0/0, ::/0" }}")
        profile.persistentKeepalive?.takeIf { it > 0 }?.let {
            appendLine("PersistentKeepalive = $it")
        }
    }.trimEnd()

    private fun appendAmneziaLines(sb: StringBuilder, amnezia: AmneziaParams) {
        if (amnezia.jc.isNotBlank()) sb.appendLine("Jc = ${amnezia.jc.trim()}")
        if (amnezia.jmin.isNotBlank()) sb.appendLine("Jmin = ${amnezia.jmin.trim()}")
        if (amnezia.jmax.isNotBlank()) sb.appendLine("Jmax = ${amnezia.jmax.trim()}")
        if (amnezia.s1.isNotBlank()) sb.appendLine("S1 = ${amnezia.s1.trim()}")
        if (amnezia.s2.isNotBlank()) sb.appendLine("S2 = ${amnezia.s2.trim()}")
        if (amnezia.h1.isNotBlank()) sb.appendLine("H1 = ${amnezia.h1.trim()}")
        if (amnezia.h2.isNotBlank()) sb.appendLine("H2 = ${amnezia.h2.trim()}")
        if (amnezia.h3.isNotBlank()) sb.appendLine("H3 = ${amnezia.h3.trim()}")
        if (amnezia.h4.isNotBlank()) sb.appendLine("H4 = ${amnezia.h4.trim()}")
    }

    fun isValidBase64Key(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.length != 44 || !clean.endsWith("=")) return false
        return runCatching {
            val bytes = Base64.getDecoder().decode(clean)
            bytes.size == 32
        }.getOrDefault(false)
    }

    fun formatThroughput(bytesPerSec: Long): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        }
    }

    fun formatDuration(millis: Long): String {
        val totalSec = (millis.coerceAtLeast(0L)) / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }
}
