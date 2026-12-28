package com.krillion.vpn.model

import com.krillion.core.common.KrillionJson

/**
 * Pure JSON codec for encrypted vault storage and sanitized JSON backups.
 */
object VpnJsonCodec {
    fun encode(db: VpnDatabase, includeSecrets: Boolean = true): String = buildString {
        append("{\"selectedProfileId\":")
        if (db.selectedProfileId != null) KrillionJson.appendQuoted(this, db.selectedProfileId) else append("null")
        append(",\"activeMode\":"); KrillionJson.appendQuoted(this, db.activeMode.name)
        append(",\"profiles\":[")
        db.profiles.forEachIndexed { idx, p ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, p.id)
            append(",\"name\":"); KrillionJson.appendQuoted(this, p.name)
            append(",\"countryLabel\":"); KrillionJson.appendQuoted(this, p.countryLabel)
            append(",\"isFavorite\":").append(p.isFavorite)
            append(",\"isMultiHop\":").append(p.isMultiHop)
            append(",\"entryHopLabel\":"); KrillionJson.appendQuoted(this, p.entryHopLabel)
            append(",\"privateKey\":"); KrillionJson.appendQuoted(this, if (includeSecrets) p.privateKey else "")
            append(",\"address\":"); KrillionJson.appendQuoted(this, p.address)
            append(",\"dns\":"); KrillionJson.appendQuoted(this, p.dns)
            append(",\"mtu\":").append(p.mtu?.toString() ?: "null")
            append(",\"peerPublicKey\":"); KrillionJson.appendQuoted(this, p.peerPublicKey)
            append(",\"presharedKey\":"); KrillionJson.appendQuoted(this, if (includeSecrets) p.presharedKey else "")
            append(",\"endpoint\":"); KrillionJson.appendQuoted(this, p.endpoint)
            append(",\"allowedIps\":"); KrillionJson.appendQuoted(this, p.allowedIps)
            append(",\"persistentKeepalive\":").append(p.persistentKeepalive?.toString() ?: "null")
            append(",\"createdAtMillis\":").append(p.createdAtMillis)
            val a = p.amnezia
            append(",\"amnezia\":{\"jc\":"); KrillionJson.appendQuoted(this, a.jc)
            append(",\"jmin\":"); KrillionJson.appendQuoted(this, a.jmin)
            append(",\"jmax\":"); KrillionJson.appendQuoted(this, a.jmax)
            append(",\"s1\":"); KrillionJson.appendQuoted(this, a.s1)
            append(",\"s2\":"); KrillionJson.appendQuoted(this, a.s2)
            append(",\"h1\":"); KrillionJson.appendQuoted(this, a.h1)
            append(",\"h2\":"); KrillionJson.appendQuoted(this, a.h2)
            append(",\"h3\":"); KrillionJson.appendQuoted(this, a.h3)
            append(",\"h4\":"); KrillionJson.appendQuoted(this, a.h4)
            append("}}")
        }
        val sh = db.shield
        append("],\"shield\":{\"level\":"); KrillionJson.appendQuoted(this, sh.level.name)
        append(",\"dnsPreset\":"); KrillionJson.appendQuoted(this, sh.dnsPreset.name)
        append(",\"customDnsPrimary\":"); KrillionJson.appendQuoted(this, sh.customDnsPrimary)
        append(",\"customDnsSecondary\":"); KrillionJson.appendQuoted(this, sh.customDnsSecondary)
        append(",\"overrideTunnelDns\":").append(sh.overrideTunnelDns)
        append(",\"customBlockedDomains\":"); KrillionJson.appendStringList(this, sh.customBlockedDomains)
        append(",\"customAllowedDomains\":"); KrillionJson.appendStringList(this, sh.customAllowedDomains)
        val sec = db.security
        append("},\"security\":{\"splitTunnelMode\":"); KrillionJson.appendQuoted(this, sec.splitTunnelMode.name)
        append(",\"splitTunnelPackages\":"); KrillionJson.appendStringList(this, sec.splitTunnelPackages)
        append(",\"firewallBlockedPackages\":"); KrillionJson.appendStringList(this, sec.firewallBlockedPackages)
        append(",\"blockIpv6Leaks\":").append(sec.blockIpv6Leaks)
        append(",\"allowLanBypass\":").append(sec.allowLanBypass)
        append(",\"autoConnectUntrustedWifi\":").append(sec.autoConnectUntrustedWifi)
        append(",\"trustedWifiSsids\":"); KrillionJson.appendStringList(this, sec.trustedWifiSsids)
        append("}}")
    }

    fun decode(raw: String): VpnDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val profiles = (root["profiles"] as? List<*>)?.mapNotNull { entry ->
                val o = entry as? Map<*, *> ?: return@mapNotNull null
                val name = (o["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val aObj = o["amnezia"] as? Map<*, *>
                VpnProfile(
                    id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString(),
                    name = name,
                    countryLabel = (o["countryLabel"] as? String).orEmpty(),
                    isFavorite = (o["isFavorite"] as? Boolean) ?: false,
                    isMultiHop = (o["isMultiHop"] as? Boolean) ?: false,
                    entryHopLabel = (o["entryHopLabel"] as? String).orEmpty(),
                    privateKey = (o["privateKey"] as? String).orEmpty(),
                    address = (o["address"] as? String).orEmpty().ifBlank { "10.2.0.2/32" },
                    dns = (o["dns"] as? String).orEmpty().ifBlank { "9.9.9.9" },
                    mtu = (o["mtu"] as? Number)?.toInt()?.coerceIn(1200, 1500),
                    peerPublicKey = (o["peerPublicKey"] as? String).orEmpty(),
                    presharedKey = (o["presharedKey"] as? String).orEmpty(),
                    endpoint = (o["endpoint"] as? String).orEmpty(),
                    allowedIps = (o["allowedIps"] as? String).orEmpty().ifBlank { "0.0.0.0/0, ::/0" },
                    persistentKeepalive = (o["persistentKeepalive"] as? Number)?.toInt()?.coerceIn(0, 3600),
                    createdAtMillis = (o["createdAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    amnezia = AmneziaParams(
                        jc = (aObj?.get("jc") as? String).orEmpty(),
                        jmin = (aObj?.get("jmin") as? String).orEmpty(),
                        jmax = (aObj?.get("jmax") as? String).orEmpty(),
                        s1 = (aObj?.get("s1") as? String).orEmpty(),
                        s2 = (aObj?.get("s2") as? String).orEmpty(),
                        h1 = (aObj?.get("h1") as? String).orEmpty(),
                        h2 = (aObj?.get("h2") as? String).orEmpty(),
                        h3 = (aObj?.get("h3") as? String).orEmpty(),
                        h4 = (aObj?.get("h4") as? String).orEmpty(),
                    ),
                )
            }.orEmpty()
            val shObj = root["shield"] as? Map<*, *>
            val secObj = root["security"] as? Map<*, *>
            VpnDatabase(
                profiles = profiles,
                selectedProfileId = root["selectedProfileId"] as? String,
                activeMode = enumOrDefault(root["activeMode"], VpnConnectionMode.WIREGUARD),
                shield = VpnShieldConfig(
                    level = enumOrDefault(shObj?.get("level"), ShieldLevel.STANDARD),
                    dnsPreset = enumOrDefault(shObj?.get("dnsPreset"), DnsPreset.QUAD9),
                    customDnsPrimary = (shObj?.get("customDnsPrimary") as? String).orEmpty(),
                    customDnsSecondary = (shObj?.get("customDnsSecondary") as? String).orEmpty(),
                    overrideTunnelDns = (shObj?.get("overrideTunnelDns") as? Boolean) ?: true,
                    customBlockedDomains = parseStringList(shObj?.get("customBlockedDomains")),
                    customAllowedDomains = parseStringList(shObj?.get("customAllowedDomains")),
                ),
                security = VpnSecurityConfig(
                    splitTunnelMode = enumOrDefault(secObj?.get("splitTunnelMode"), SplitTunnelMode.OFF),
                    splitTunnelPackages = parseStringList(secObj?.get("splitTunnelPackages")),
                    firewallBlockedPackages = parseStringList(secObj?.get("firewallBlockedPackages")),
                    blockIpv6Leaks = (secObj?.get("blockIpv6Leaks") as? Boolean) ?: true,
                    allowLanBypass = (secObj?.get("allowLanBypass") as? Boolean) ?: true,
                    autoConnectUntrustedWifi = (secObj?.get("autoConnectUntrustedWifi") as? Boolean) ?: false,
                    trustedWifiSsids = parseStringList(secObj?.get("trustedWifiSsids")),
                ),
            )
        }.getOrNull()
    }

    private fun parseStringList(raw: Any?): List<String> =
        (raw as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty()

    private inline fun <reified T : Enum<T>> enumOrDefault(value: Any?, fallback: T): T =
        runCatching { enumValueOf<T>((value as? String).orEmpty()) }.getOrDefault(fallback)
}
