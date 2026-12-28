package com.krillion.vpn.model

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class VpnConnectionMode {
    WIREGUARD,
    SHIELD_DNS,
    APP_FIREWALL,
}

enum class VpnConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

enum class ShieldLevel {
    OFF,
    MALWARE,
    STANDARD,
    STRICT,
}

enum class DnsPreset(val primary: String, val secondary: String) {
    QUAD9("9.9.9.9", "149.112.112.112"),
    ADGUARD("94.140.14.14", "94.140.15.15"),
    MULLVAD_ADBLOCK("194.242.2.3", "194.242.2.4"),
    CLOUDFLARE_MALWARE("1.1.1.2", "1.0.0.2"),
    CUSTOM("", ""),
}

enum class SplitTunnelMode {
    OFF,
    EXCLUDE_APPS,
    INCLUDE_APPS,
}

/**
 * AmneziaWG anti-DPI obfuscation parameters (equivalent in goal to Stealth mode).
 */
@Immutable
data class AmneziaParams(
    val jc: String = "",
    val jmin: String = "",
    val jmax: String = "",
    val s1: String = "",
    val s2: String = "",
    val h1: String = "",
    val h2: String = "",
    val h3: String = "",
    val h4: String = "",
) {
    val isActive: Boolean
        get() = listOf(jc, jmin, jmax, s1, s2, h1, h2, h3, h4).any { it.isNotBlank() }
}

@Immutable
data class VpnProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val countryLabel: String = "",
    val isFavorite: Boolean = false,
    val isMultiHop: Boolean = false,
    val entryHopLabel: String = "",
    val privateKey: String = "",
    val address: String = "10.2.0.2/32",
    val dns: String = "9.9.9.9",
    val mtu: Int? = null,
    val peerPublicKey: String = "",
    val presharedKey: String = "",
    val endpoint: String = "",
    val allowedIps: String = "0.0.0.0/0, ::/0",
    val persistentKeepalive: Int? = 25,
    val amnezia: AmneziaParams = AmneziaParams(),
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class VpnShieldConfig(
    val level: ShieldLevel = ShieldLevel.STANDARD,
    val dnsPreset: DnsPreset = DnsPreset.QUAD9,
    val customDnsPrimary: String = "",
    val customDnsSecondary: String = "",
    val overrideTunnelDns: Boolean = true,
    val customBlockedDomains: List<String> = emptyList(),
    val customAllowedDomains: List<String> = emptyList(),
) {
    fun effectiveDnsServers(): List<String> {
        val raw = if (dnsPreset == DnsPreset.CUSTOM) {
            listOf(customDnsPrimary, customDnsSecondary)
        } else {
            listOf(dnsPreset.primary, dnsPreset.secondary)
        }
        return raw.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("9.9.9.9") }
    }
}

@Immutable
data class VpnSecurityConfig(
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.OFF,
    val splitTunnelPackages: List<String> = emptyList(),
    val firewallBlockedPackages: List<String> = emptyList(),
    val blockIpv6Leaks: Boolean = true,
    val allowLanBypass: Boolean = true,
    val autoConnectUntrustedWifi: Boolean = false,
    val trustedWifiSsids: List<String> = emptyList(),
)

@Immutable
data class VpnDatabase(
    val profiles: List<VpnProfile> = emptyList(),
    val selectedProfileId: String? = null,
    val activeMode: VpnConnectionMode = VpnConnectionMode.WIREGUARD,
    val shield: VpnShieldConfig = VpnShieldConfig(),
    val security: VpnSecurityConfig = VpnSecurityConfig(),
) {
    val selectedProfile: VpnProfile?
        get() = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
}

@Immutable
data class DnsLogEntry(
    val timestampMillis: Long,
    val domain: String,
    val blocked: Boolean,
    val reason: String,
)

@Immutable
data class VpnRuntimeStats(
    val state: VpnConnectionState = VpnConnectionState.DISCONNECTED,
    val activeMode: VpnConnectionMode = VpnConnectionMode.WIREGUARD,
    val activeProfileId: String? = null,
    val activeProfileName: String = "",
    val connectedSinceMillis: Long = 0L,
    val rxBytes: Long = 0L,
    val txBytes: Long = 0L,
    val rxBps: Long = 0L,
    val txBps: Long = 0L,
    val speedHistoryKbps: List<Float> = emptyList(),
    val blockedDnsCount: Int = 0,
    val recentDnsEvents: List<DnsLogEntry> = emptyList(),
    val errorMessage: String? = null,
)
