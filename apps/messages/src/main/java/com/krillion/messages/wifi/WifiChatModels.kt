package com.krillion.messages.wifi

import com.krillion.core.common.KrillionJson

enum class WifiMsgStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED,
}

data class WifiPeer(
    val peerId: String,
    val displayName: String,
    val phoneNumber: String = "",
    val ip: String,
    val port: Int,
    val publicKeyBase64: String = "",
    val lastSeenMillis: Long = 0L,
    val isManual: Boolean = false,
) {
    fun isOnline(nowMillis: Long = System.currentTimeMillis()): Boolean =
        lastSeenMillis > 0L && (nowMillis - lastSeenMillis) < 16_000L
}

data class WifiChatMessage(
    val id: String,
    val peerId: String,
    val text: String,
    val timestampMillis: Long,
    val isIncoming: Boolean,
    val status: WifiMsgStatus = WifiMsgStatus.SENT,
    val isRead: Boolean = !isIncoming,
    val attachmentName: String? = null,
    val attachmentPath: String? = null,
    val attachmentMime: String? = null,
    val reactionKey: String? = null,
)

data class WifiChatStore(
    val enabled: Boolean = false,
    val alias: String = "",
    val myPhone: String = "",
    val peers: List<WifiPeer> = emptyList(),
    val messages: List<WifiChatMessage> = emptyList(),
)

/**
 * Codec JSON puro para o banco local de conversas, pares e configurações do Krillion Wi-Fi Chat.
 */
object WifiChatJsonCodec {
    fun encode(store: WifiChatStore): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"enabled\": ").append(store.enabled)
        sb.append(",\n  \"alias\": "); KrillionJson.appendQuoted(sb, store.alias)
        sb.append(",\n  \"myPhone\": "); KrillionJson.appendQuoted(sb, store.myPhone)
        sb.append(",\n  \"peers\": [\n")
        store.peers.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"peerId\": "); KrillionJson.appendQuoted(sb, p.peerId)
            sb.append(", \"displayName\": "); KrillionJson.appendQuoted(sb, p.displayName)
            sb.append(", \"phoneNumber\": "); KrillionJson.appendQuoted(sb, p.phoneNumber)
            sb.append(", \"ip\": "); KrillionJson.appendQuoted(sb, p.ip)
            sb.append(", \"port\": ").append(p.port)
            sb.append(", \"publicKeyBase64\": "); KrillionJson.appendQuoted(sb, p.publicKeyBase64)
            sb.append(", \"lastSeenMillis\": ").append(p.lastSeenMillis)
            sb.append(", \"isManual\": ").append(p.isManual).append('}')
        }
        sb.append("\n  ],\n  \"messages\": [\n")
        store.messages.forEachIndexed { idx, m ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, m.id)
            sb.append(", \"peerId\": "); KrillionJson.appendQuoted(sb, m.peerId)
            sb.append(", \"text\": "); KrillionJson.appendQuoted(sb, m.text)
            sb.append(", \"timestampMillis\": ").append(m.timestampMillis)
            sb.append(", \"isIncoming\": ").append(m.isIncoming)
            sb.append(", \"status\": "); KrillionJson.appendQuoted(sb, m.status.name)
            sb.append(", \"isRead\": ").append(m.isRead)
            sb.append(", \"attachmentName\": "); if (m.attachmentName != null) KrillionJson.appendQuoted(sb, m.attachmentName) else sb.append("null")
            sb.append(", \"attachmentPath\": "); if (m.attachmentPath != null) KrillionJson.appendQuoted(sb, m.attachmentPath) else sb.append("null")
            sb.append(", \"attachmentMime\": "); if (m.attachmentMime != null) KrillionJson.appendQuoted(sb, m.attachmentMime) else sb.append("null")
            sb.append(", \"reactionKey\": "); if (m.reactionKey != null) KrillionJson.appendQuoted(sb, m.reactionKey) else sb.append("null")
            sb.append('}')
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    fun decode(raw: String): WifiChatStore? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val peers = (root["peers"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val peerId = (o["peerId"] as? String).orEmpty()
                val ip = (o["ip"] as? String).orEmpty()
                if (peerId.isBlank() || ip.isBlank()) return@mapNotNull null
                WifiPeer(
                    peerId = peerId,
                    displayName = (o["displayName"] as? String).orEmpty().ifBlank { ip },
                    phoneNumber = (o["phoneNumber"] as? String).orEmpty(),
                    ip = ip,
                    port = (o["port"] as? Number)?.toInt() ?: 47622,
                    publicKeyBase64 = (o["publicKeyBase64"] as? String).orEmpty(),
                    lastSeenMillis = (o["lastSeenMillis"] as? Number)?.toLong() ?: 0L,
                    isManual = (o["isManual"] as? Boolean) ?: false,
                )
            }.orEmpty()
            val messages = (root["messages"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String).orEmpty()
                val peerId = (o["peerId"] as? String).orEmpty()
                if (id.isBlank() || peerId.isBlank()) return@mapNotNull null
                val statusStr = (o["status"] as? String).orEmpty()
                val isIncoming = (o["isIncoming"] as? Boolean) ?: false
                WifiChatMessage(
                    id = id,
                    peerId = peerId,
                    text = (o["text"] as? String).orEmpty(),
                    timestampMillis = (o["timestampMillis"] as? Number)?.toLong() ?: 0L,
                    isIncoming = isIncoming,
                    status = WifiMsgStatus.entries.firstOrNull { it.name == statusStr } ?: WifiMsgStatus.SENT,
                    isRead = (o["isRead"] as? Boolean) ?: !isIncoming,
                    attachmentName = o["attachmentName"] as? String,
                    attachmentPath = o["attachmentPath"] as? String,
                    attachmentMime = o["attachmentMime"] as? String,
                    reactionKey = o["reactionKey"] as? String,
                )
            }.orEmpty()
            WifiChatStore(
                enabled = (root["enabled"] as? Boolean) ?: false,
                alias = (root["alias"] as? String).orEmpty(),
                myPhone = (root["myPhone"] as? String).orEmpty(),
                peers = peers,
                messages = messages,
            )
        }.getOrNull()
    }
}
