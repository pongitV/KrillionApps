package com.krillion.files.lan

import com.krillion.core.common.KrillionJson
import java.io.File

/**
 * Dispositivo descoberto na rede local via protocolo aberto LocalSend v2.
 */
data class LanPeer(
    val fingerprint: String,
    val alias: String,
    val deviceModel: String,
    val ip: String,
    val port: Int,
    val protocol: String = "http",
    val lastSeenMillis: Long = System.currentTimeMillis(),
)

/**
 * Metadados de arquivo anunciado em uma solicitação de recebimento LocalSend v2.
 */
data class IncomingFileMeta(
    val id: String,
    val fileName: String,
    val size: Long,
    val fileType: String,
    val sha256: String? = null,
)

/**
 * Solicitação pendente aguardando confirmação do usuário quando o Salvamento Rápido está desligado.
 */
data class PendingIncomingTransfer(
    val sessionId: String,
    val senderAlias: String,
    val senderIp: String,
    val files: List<IncomingFileMeta>,
)

/**
 * Estado em tempo real do servidor LAN e do modo Web Share.
 */
data class LanServerState(
    val running: Boolean = false,
    val localIp: String = "0.0.0.0",
    val port: Int = 53317,
    val alias: String = "Krillion Android",
    val quickSave: Boolean = true,
    val pin: String = "",
    val stagedFiles: List<File> = emptyList(),
    val peers: List<LanPeer> = emptyList(),
    val pendingIncoming: PendingIncomingTransfer? = null,
    val lastEventMessage: String? = null,
)

/**
 * Serialização e parsing JSON para os endpoints LocalSend Protocol v2 (`224.0.0.167:53317`).
 */
object LocalSendProtocol {
    const val MULTICAST_GROUP = "224.0.0.167"
    const val DEFAULT_PORT = 53317
    const val FALLBACK_PORT = 53318

    fun buildRegisterOrMulticastJson(
        alias: String,
        deviceModel: String,
        fingerprint: String,
        port: Int,
        protocol: String = "http",
        announce: Boolean? = null,
    ): String = buildString {
        append("{\"alias\":"); KrillionJson.appendQuoted(this, alias)
        append(",\"version\":\"2.0\"")
        append(",\"deviceModel\":"); KrillionJson.appendQuoted(this, deviceModel)
        append(",\"deviceType\":\"mobile\"")
        append(",\"fingerprint\":"); KrillionJson.appendQuoted(this, fingerprint)
        append(",\"port\":").append(port)
        append(",\"protocol\":"); KrillionJson.appendQuoted(this, protocol)
        append(",\"download\":true")
        if (announce != null) {
            append(",\"announce\":").append(announce)
        }
        append('}')
    }

    fun parsePeerAnnouncement(rawJson: String, remoteIp: String): LanPeer? {
        val obj = KrillionJson.parseObject(rawJson) ?: return null
        val alias = (obj["alias"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val fingerprint = (obj["fingerprint"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: remoteIp
        val model = (obj["deviceModel"] as? String)?.trim().orEmpty().ifEmpty { "Device" }
        val port = (obj["port"] as? Number)?.toInt() ?: DEFAULT_PORT
        val protocol = (obj["protocol"] as? String)?.lowercase()?.takeIf { it == "http" || it == "https" } ?: "http"
        return LanPeer(
            fingerprint = fingerprint,
            alias = alias,
            deviceModel = model,
            ip = remoteIp,
            port = port,
            protocol = protocol,
            lastSeenMillis = System.currentTimeMillis(),
        )
    }

    fun buildPrepareUploadRequestJson(
        senderAlias: String,
        senderModel: String,
        senderFingerprint: String,
        senderPort: Int,
        files: List<Pair<String, File>>,
        sha256ById: Map<String, String> = emptyMap(),
    ): String = buildString {
        append("{\"info\":")
        append(
            buildRegisterOrMulticastJson(
                alias = senderAlias,
                deviceModel = senderModel,
                fingerprint = senderFingerprint,
                port = senderPort,
            ),
        )
        append(",\"files\":{")
        files.forEachIndexed { idx, (fileId, file) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, fileId)
            append(":{\"id\":"); KrillionJson.appendQuoted(this, fileId)
            append(",\"fileName\":"); KrillionJson.appendQuoted(this, file.name)
            append(",\"size\":").append(file.length())
            append(",\"fileType\":\"application/octet-stream\"")
            val sha = sha256ById[fileId]
            if (!sha.isNullOrBlank()) {
                append(",\"sha256\":"); KrillionJson.appendQuoted(this, sha)
            }
            append('}')
        }
        append("}}")
    }

    fun parsePrepareUploadRequest(
        rawJson: String,
        remoteIp: String,
        sessionId: String,
    ): PendingIncomingTransfer? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val info = root["info"] as? Map<*, *>
        val senderAlias = (info?.get("alias") as? String)?.trim()?.takeIf(String::isNotEmpty) ?: remoteIp
        val filesMap = root["files"] as? Map<*, *> ?: return null
        val files = filesMap.entries.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val fObj = v as? Map<*, *> ?: return@mapNotNull null
            val fileName = (fObj["fileName"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: "file.bin"
            val size = (fObj["size"] as? Number)?.toLong() ?: 0L
            val fileType = (fObj["fileType"] as? String) ?: "application/octet-stream"
            val sha256 = fObj["sha256"] as? String
            IncomingFileMeta(
                id = (fObj["id"] as? String) ?: key,
                fileName = sanitizeFileName(fileName),
                size = size,
                fileType = fileType,
                sha256 = sha256,
            )
        }
        if (files.isEmpty()) return null
        return PendingIncomingTransfer(
            sessionId = sessionId,
            senderAlias = senderAlias,
            senderIp = remoteIp,
            files = files,
        )
    }

    fun buildPrepareUploadResponseJson(sessionId: String, tokensByFileId: Map<String, String>): String = buildString {
        append("{\"sessionId\":"); KrillionJson.appendQuoted(this, sessionId)
        append(",\"files\":{")
        tokensByFileId.entries.forEachIndexed { idx, (fileId, token) ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, fileId)
            append(':')
            KrillionJson.appendQuoted(this, token)
        }
        append("}}")
    }

    fun parsePrepareUploadResponse(rawJson: String): Pair<String, Map<String, String>>? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val sessionId = root["sessionId"] as? String ?: return null
        val filesObj = root["files"] as? Map<*, *> ?: return null
        val map = LinkedHashMap<String, String>()
        filesObj.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val tok = v as? String ?: return@forEach
            map[key] = tok
        }
        return sessionId to map
    }

    fun sanitizeFileName(raw: String): String {
        val stripped = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "")
            .replace(Regex("[\\r\\n\\u0000]"), "")
            .trim()
        return stripped.ifEmpty { "received_file.bin" }
    }
}
