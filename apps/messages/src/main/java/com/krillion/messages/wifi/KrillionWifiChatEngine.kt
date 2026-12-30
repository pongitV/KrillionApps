package com.krillion.messages.wifi

import android.content.Context
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.OpenableColumns
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionJson
import com.krillion.messages.receiver.SmsDeliverReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Base64
import java.util.UUID

data class WifiRuntimeState(
    val running: Boolean = false,
    val localIp: String = "",
    val localPort: Int = KrillionWifiChatEngine.DEFAULT_TCP_PORT,
    val deviceId: String = "",
    val fingerprint: String = "",
    val typingPeerIds: Map<String, Long> = emptyMap(),
)

/**
 * Motor próprio P2P E2EE sobre Wi-Fi/LAN/VPN (zero Google, zero servidores externos):
 * - Descoberta UDP Multicast (`224.0.0.168:47621`)
 * - Mensageria direta TCP (`47622` ou porta dinâmica) com troca ECDH e AES-256-GCM
 * - Confirmações de entrega/leitura, indicador "digitando...", reações e anexos até 8 MB
 */
class KrillionWifiChatEngine private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val storeFile = appContext.filesDir.resolve("krillion_wifi_chat.json")
    private val identityFile = appContext.filesDir.resolve("wifi_identity.json")
    private val mediaDir = File(appContext.filesDir, "wifi_media").apply { mkdirs() }

    private val identity: Pair<String, WifiIdentityKeys> = loadOrCreateIdentity()
    val myDeviceId: String = identity.first
    private val myKeys: WifiIdentityKeys = identity.second
    val myFingerprint: String = KrillionWifiCrypto.fingerprint(myKeys.publicKeyBase64)

    private val _store = MutableStateFlow(loadInitialStore())
    val store: StateFlow<WifiChatStore> = _store.asStateFlow()

    private val _runtime = MutableStateFlow(
        WifiRuntimeState(
            running = false,
            localIp = resolveLocalIpv4(),
            localPort = DEFAULT_TCP_PORT,
            deviceId = myDeviceId,
            fingerprint = myFingerprint,
        ),
    )
    val runtime: StateFlow<WifiRuntimeState> = _runtime.asStateFlow()

    @Volatile
    var activePeerId: String? = null

    private var serverSocket: ServerSocket? = null
    private var multicastSocket: MulticastSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var serverJob: Job? = null
    private var discoveryJob: Job? = null
    private var announceJob: Job? = null
    private var lastTypingSentMillis = 0L

    init {
        if (_store.value.enabled) {
            start()
        }
    }

    fun setEnabled(enabled: Boolean) {
        updateStore { it.copy(enabled = enabled) }
        if (enabled) start() else stop()
    }

    fun updateProfile(alias: String, myPhone: String) {
        val cleanAlias = alias.trim().ifBlank { "Krillion ${Build.MODEL}".trim() }
        updateStore { it.copy(alias = cleanAlias, myPhone = myPhone.trim()) }
        if (_runtime.value.running) {
            scope.launch { broadcastBeacon() }
        }
    }

    fun start() {
        if (_runtime.value.running) return
        val ip = resolveLocalIpv4()
        val boundSocket = runCatching { ServerSocket(DEFAULT_TCP_PORT) }.getOrNull()
            ?: runCatching { ServerSocket(0) }.getOrNull()
            ?: return
        serverSocket = boundSocket
        val port = boundSocket.localPort
        _runtime.update {
            it.copy(
                running = true,
                localIp = ip,
                localPort = port,
                deviceId = myDeviceId,
                fingerprint = myFingerprint,
            )
        }

        serverJob = scope.launch {
            while (isActive && !boundSocket.isClosed) {
                val client = runCatching { boundSocket.accept() }.getOrNull() ?: break
                launch { handleIncomingSocket(client) }
            }
        }

        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        multicastLock = runCatching {
            wifiManager?.createMulticastLock("krillion_wifi_chat_mcast")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        val groupAddr = runCatching { InetAddress.getByName(MULTICAST_GROUP) }.getOrNull()
        val mSocket = runCatching {
            MulticastSocket(MULTICAST_PORT).apply {
                reuseAddress = true
                groupAddr?.let { joinGroup(it) }
            }
        }.getOrNull()
        multicastSocket = mSocket

        if (mSocket != null) {
            discoveryJob = scope.launch {
                val buf = ByteArray(4096)
                while (isActive && !mSocket.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val ok = runCatching { mSocket.receive(pkt); true }.getOrDefault(false)
                    if (!ok) break
                    val text = runCatching { String(pkt.data, 0, pkt.length, Charsets.UTF_8) }.getOrNull() ?: continue
                    val senderIp = pkt.address?.hostAddress.orEmpty()
                    handleBeacon(text, senderIp)
                }
            }
        }

        announceJob = scope.launch {
            while (isActive && _runtime.value.running) {
                _runtime.update { it.copy(localIp = resolveLocalIpv4()) }
                broadcastBeacon()
                pruneTypingIndicators()
                delay(4_000L)
            }
        }
    }

    fun stop() {
        announceJob?.cancel()
        discoveryJob?.cancel()
        serverJob?.cancel()
        announceJob = null
        discoveryJob = null
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { multicastSocket?.close() }
        multicastSocket = null
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
        _runtime.update { it.copy(running = false, typingPeerIds = emptyMap()) }
    }

    fun addManualPeer(ip: String, port: Int = DEFAULT_TCP_PORT, displayName: String = "", phoneNumber: String = ""): WifiPeer? {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return null
        val peerId = "manual_${cleanIp}_$port"
        val peer = WifiPeer(
            peerId = peerId,
            displayName = displayName.trim().ifBlank { cleanIp },
            phoneNumber = phoneNumber.trim(),
            ip = cleanIp,
            port = port.coerceIn(1, 65535),
            lastSeenMillis = 0L,
            isManual = true,
        )
        upsertPeer(peer)
        scope.launch { performHandshake(peer) }
        return peer
    }

    fun removePeers(peerIds: Collection<String>) {
        if (peerIds.isEmpty()) return
        updateStore { s ->
            val removedPaths = s.messages.filter { it.peerId in peerIds }.mapNotNull { it.attachmentPath }
            removedPaths.forEach { runCatching { File(it).delete() } }
            s.copy(
                peers = s.peers.filterNot { it.peerId in peerIds },
                messages = s.messages.filterNot { it.peerId in peerIds },
            )
        }
    }

    fun markPeerRead(peerId: String) {
        val unreadIds = _store.value.messages
            .filter { it.peerId == peerId && it.isIncoming && !it.isRead }
            .map { it.id }
        if (unreadIds.isEmpty()) return
        updateStore { s ->
            s.copy(
                messages = s.messages.map { m ->
                    if (m.peerId == peerId && m.isIncoming && !m.isRead) m.copy(isRead = true, status = WifiMsgStatus.READ) else m
                },
            )
        }
        val peer = _store.value.peers.firstOrNull { it.peerId == peerId } ?: return
        scope.launch {
            unreadIds.forEach { msgId ->
                sendPacket(
                    peer,
                    buildJsonPacket(
                        "type" to "READ",
                        "from" to myDeviceId,
                        "msgId" to msgId,
                    ),
                )
            }
        }
    }

    fun sendTyping(peerId: String) {
        val now = System.currentTimeMillis()
        if (now - lastTypingSentMillis < 2_500L) return
        lastTypingSentMillis = now
        val peer = _store.value.peers.firstOrNull { it.peerId == peerId } ?: return
        scope.launch {
            sendPacket(
                peer,
                buildJsonPacket(
                    "type" to "TYPING",
                    "from" to myDeviceId,
                ),
            )
        }
    }

    fun sendTextMessage(peerId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msgId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val localMsg = WifiChatMessage(
            id = msgId,
            peerId = peerId,
            text = clean,
            timestampMillis = now,
            isIncoming = false,
            status = WifiMsgStatus.SENDING,
            isRead = true,
        )
        appendMessage(localMsg)
        scope.launch {
            val peer = ensurePeerKey(peerId)
            if (peer == null) {
                updateMessageStatus(msgId, WifiMsgStatus.FAILED)
                return@launch
            }
            val inner = buildJsonPacket(
                "msgId" to msgId,
                "text" to clean,
                "ts" to now.toString(),
            )
            val ok = sendEncryptedEnvelope(peer, "MSG", inner)
            updateMessageStatus(msgId, if (ok) WifiMsgStatus.SENT else WifiMsgStatus.FAILED)
        }
    }

    fun sendAttachment(peerId: String, uri: Uri, caption: String = "") {
        scope.launch {
            val info = readUriBytes(uri) ?: return@launch
            val (fileName, mime, bytes) = info
            if (bytes.size > MAX_ATTACHMENT_BYTES) return@launch
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file.bin" }
            val localFile = File(mediaDir, "${UUID.randomUUID().toString().take(8)}_$safeName")
            runCatching { localFile.writeBytes(bytes) }.getOrElse { return@launch }

            val msgId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val localMsg = WifiChatMessage(
                id = msgId,
                peerId = peerId,
                text = caption.trim().ifBlank { fileName },
                timestampMillis = now,
                isIncoming = false,
                status = WifiMsgStatus.SENDING,
                isRead = true,
                attachmentName = fileName,
                attachmentPath = localFile.absolutePath,
                attachmentMime = mime,
            )
            appendMessage(localMsg)

            val peer = ensurePeerKey(peerId)
            if (peer == null) {
                updateMessageStatus(msgId, WifiMsgStatus.FAILED)
                return@launch
            }
            val inner = buildJsonPacket(
                "msgId" to msgId,
                "text" to localMsg.text,
                "ts" to now.toString(),
                "attName" to fileName,
                "attMime" to mime,
                "attB64" to Base64.getEncoder().encodeToString(bytes),
            )
            val ok = sendEncryptedEnvelope(peer, "MSG", inner)
            updateMessageStatus(msgId, if (ok) WifiMsgStatus.SENT else WifiMsgStatus.FAILED)
        }
    }

    fun sendReaction(peerId: String, msgId: String, reactionKey: String?) {
        updateStore { s ->
            s.copy(messages = s.messages.map { if (it.id == msgId) it.copy(reactionKey = reactionKey) else it })
        }
        scope.launch {
            val peer = ensurePeerKey(peerId) ?: return@launch
            val inner = buildJsonPacket(
                "msgId" to msgId,
                "reactionKey" to reactionKey.orEmpty(),
            )
            sendEncryptedEnvelope(peer, "REACT", inner)
        }
    }

    fun deleteMessages(peerId: String, messageIds: Collection<String>, notifyPeer: Boolean = true) {
        if (messageIds.isEmpty()) return
        val idSet = messageIds.toSet()
        updateStore { s ->
            s.messages.filter { it.id in idSet }.mapNotNull { it.attachmentPath }.forEach {
                runCatching { File(it).delete() }
            }
            s.copy(messages = s.messages.filterNot { it.id in idSet })
        }
        if (notifyPeer) {
            scope.launch {
                val peer = ensurePeerKey(peerId) ?: return@launch
                idSet.forEach { id ->
                    val inner = buildJsonPacket("msgId" to id)
                    sendEncryptedEnvelope(peer, "DELETE_MSG", inner)
                }
            }
        }
    }

    private suspend fun ensurePeerKey(peerId: String): WifiPeer? {
        val current = _store.value.peers.firstOrNull { it.peerId == peerId } ?: return null
        if (current.publicKeyBase64.isNotBlank()) return current
        return performHandshake(current)
    }

    private suspend fun performHandshake(peer: WifiPeer): WifiPeer? = withContext(Dispatchers.IO) {
        val hello = buildJsonPacket(
            "type" to "HELLO",
            "from" to myDeviceId,
            "alias" to _store.value.alias.ifBlank { "Krillion ${Build.MODEL}".trim() },
            "phone" to _store.value.myPhone,
            "port" to _runtime.value.localPort.toString(),
            "pubKey" to myKeys.publicKeyBase64,
        )
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(peer.ip, peer.port), 3_000)
                socket.soTimeout = 3_000
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                writer.write(hello)
                writer.newLine()
                writer.flush()
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val resp = reader.readLine()
                if (!resp.isNullOrBlank()) {
                    val map = KrillionJson.parseObject(resp)
                    if (map != null && map["type"] == "HELLO") {
                        val realId = (map["from"] as? String).orEmpty().ifBlank { peer.peerId }
                        val updated = WifiPeer(
                            peerId = realId,
                            displayName = (map["alias"] as? String).orEmpty().ifBlank { peer.displayName },
                            phoneNumber = (map["phone"] as? String).orEmpty().ifBlank { peer.phoneNumber },
                            ip = peer.ip,
                            port = (map["port"] as? String)?.toIntOrNull() ?: peer.port,
                            publicKeyBase64 = (map["pubKey"] as? String).orEmpty(),
                            lastSeenMillis = System.currentTimeMillis(),
                            isManual = peer.isManual,
                        )
                        if (realId != peer.peerId) {
                            updateStore { s ->
                                s.copy(
                                    peers = s.peers.filterNot { it.peerId == peer.peerId || it.peerId == realId } + updated,
                                    messages = s.messages.map { if (it.peerId == peer.peerId) it.copy(peerId = realId) else it },
                                )
                            }
                        } else {
                            upsertPeer(updated)
                        }
                        return@withContext updated
                    }
                }
            }
        }
        null
    }

    private suspend fun sendEncryptedEnvelope(peer: WifiPeer, kind: String, innerJson: String): Boolean {
        val sharedKey = if (peer.publicKeyBase64.isNotBlank()) {
            KrillionWifiCrypto.deriveSharedKey(myKeys.privateKeyBase64, peer.publicKeyBase64)
        } else {
            null
        } ?: return false
        val ciphertext = KrillionWifiCrypto.encryptText(innerJson, sharedKey)
        val env = buildJsonPacket(
            "type" to kind,
            "from" to myDeviceId,
            "alias" to _store.value.alias.ifBlank { "Krillion ${Build.MODEL}".trim() },
            "phone" to _store.value.myPhone,
            "port" to _runtime.value.localPort.toString(),
            "pubKey" to myKeys.publicKeyBase64,
            "payload" to ciphertext,
        )
        return sendPacket(peer, env)
    }

    private suspend fun sendPacket(peer: WifiPeer, line: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(peer.ip, peer.port), 4_000)
                socket.soTimeout = 4_000
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
                writer.write(line)
                writer.newLine()
                writer.flush()
                true
            }
        }.getOrDefault(false)
    }

    private fun handleIncomingSocket(socket: Socket) {
        runCatching {
            socket.use { s ->
                s.soTimeout = 8_000
                val senderIp = s.inetAddress?.hostAddress.orEmpty()
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
                val lineBuf = StringBuilder()
                var totalRead = 0
                val maxLineChars = 12 * 1024 * 1024
                while (true) {
                    val ch = reader.read()
                    if (ch == -1 || ch == '\n'.code) break
                    if (ch != '\r'.code) {
                        totalRead++
                        if (totalRead > maxLineChars) return
                        lineBuf.append(ch.toChar())
                    }
                }
                val line = lineBuf.toString()
                if (line.isBlank()) return
                val root = KrillionJson.parseObject(line) ?: return
                val type = (root["type"] as? String).orEmpty()
                val fromId = (root["from"] as? String).orEmpty()
                if (fromId.isBlank() || fromId == myDeviceId) return

                val pubKey = (root["pubKey"] as? String).orEmpty()
                val alias = (root["alias"] as? String).orEmpty()
                val phone = (root["phone"] as? String).orEmpty()
                val port = (root["port"] as? String)?.toIntOrNull()
                    ?: (root["port"] as? Number)?.toInt()
                    ?: DEFAULT_TCP_PORT

                val existingPeer = _store.value.peers.firstOrNull { it.peerId == fromId }
                // TOFU key pinning: reject mismatched public key for an already pinned peer
                if (existingPeer != null &&
                    existingPeer.publicKeyBase64.isNotBlank() &&
                    pubKey.isNotBlank() &&
                    existingPeer.publicKeyBase64 != pubKey
                ) {
                    return
                }
                val updatedPeer = WifiPeer(
                    peerId = fromId,
                    displayName = alias.ifBlank { existingPeer?.displayName ?: senderIp },
                    phoneNumber = phone.ifBlank { existingPeer?.phoneNumber.orEmpty() },
                    ip = senderIp.ifBlank { existingPeer?.ip.orEmpty() },
                    port = port,
                    publicKeyBase64 = existingPeer?.publicKeyBase64?.takeIf { it.isNotBlank() } ?: pubKey,
                    lastSeenMillis = System.currentTimeMillis(),
                    isManual = existingPeer?.isManual ?: false,
                )
                if (updatedPeer.ip.isNotBlank()) upsertPeer(updatedPeer)

                when (type) {
                    "HELLO" -> {
                        val reply = buildJsonPacket(
                            "type" to "HELLO",
                            "from" to myDeviceId,
                            "alias" to _store.value.alias.ifBlank { "Krillion ${Build.MODEL}".trim() },
                            "phone" to _store.value.myPhone,
                            "port" to _runtime.value.localPort.toString(),
                            "pubKey" to myKeys.publicKeyBase64,
                        )
                        val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                        writer.write(reply)
                        writer.newLine()
                        writer.flush()
                    }
                    "TYPING" -> {
                        _runtime.update { rt ->
                            rt.copy(typingPeerIds = rt.typingPeerIds + (fromId to System.currentTimeMillis()))
                        }
                    }
                    "DELIVERED" -> {
                        val msgId = (root["msgId"] as? String).orEmpty()
                        if (msgId.isNotBlank()) updateMessageStatus(msgId, WifiMsgStatus.DELIVERED, onlyForward = true)
                    }
                    "READ" -> {
                        val msgId = (root["msgId"] as? String).orEmpty()
                        if (msgId.isNotBlank()) updateMessageStatus(msgId, WifiMsgStatus.READ, onlyForward = true)
                    }
                    "MSG", "REACT", "DELETE_MSG" -> {
                        val payload = (root["payload"] as? String).orEmpty()
                        val peerPub = updatedPeer.publicKeyBase64
                        val sharedKey = if (peerPub.isNotBlank()) {
                            KrillionWifiCrypto.deriveSharedKey(myKeys.privateKeyBase64, peerPub)
                        } else {
                            null
                        } ?: return
                        val innerText = KrillionWifiCrypto.decryptText(payload, sharedKey) ?: return
                        val inner = KrillionJson.parseObject(innerText) ?: return
                        when (type) {
                            "MSG" -> handleDecryptedMessage(updatedPeer, inner)
                            "REACT" -> {
                                val msgId = (inner["msgId"] as? String).orEmpty()
                                val key = (inner["reactionKey"] as? String)?.takeIf { it.isNotBlank() }
                                if (msgId.isNotBlank()) {
                                    updateStore { st ->
                                        st.copy(messages = st.messages.map { if (it.id == msgId) it.copy(reactionKey = key) else it })
                                    }
                                }
                            }
                            "DELETE_MSG" -> {
                                val msgId = (inner["msgId"] as? String).orEmpty()
                                if (msgId.isNotBlank()) {
                                    deleteMessages(fromId, listOf(msgId), notifyPeer = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleDecryptedMessage(peer: WifiPeer, inner: Map<*, *>) {
        val msgId = (inner["msgId"] as? String).orEmpty().ifBlank { UUID.randomUUID().toString() }
        if (_store.value.messages.any { it.id == msgId }) return
        val text = (inner["text"] as? String).orEmpty()
        val ts = (inner["ts"] as? String)?.toLongOrNull()
            ?: (inner["ts"] as? Number)?.toLong()
            ?: System.currentTimeMillis()
        val attName = (inner["attName"] as? String)?.takeIf { it.isNotBlank() }
        val attMime = (inner["attMime"] as? String)?.takeIf { it.isNotBlank() }
        val attB64 = (inner["attB64"] as? String)?.takeIf { it.isNotBlank() }
        var attPath: String? = null
        if (attName != null && attB64 != null) {
            runCatching {
                val bytes = Base64.getDecoder().decode(attB64)
                val safeName = attName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file.bin" }
                val out = File(mediaDir, "${msgId.take(8)}_$safeName")
                out.writeBytes(bytes)
                attPath = out.absolutePath
            }
        }
        val isViewing = activePeerId == peer.peerId
        val msg = WifiChatMessage(
            id = msgId,
            peerId = peer.peerId,
            text = text,
            timestampMillis = ts,
            isIncoming = true,
            status = if (isViewing) WifiMsgStatus.READ else WifiMsgStatus.DELIVERED,
            isRead = isViewing,
            attachmentName = attName,
            attachmentPath = attPath,
            attachmentMime = attMime,
        )
        appendMessage(msg)

        // Clear typing indicator once message arrives
        _runtime.update { rt -> rt.copy(typingPeerIds = rt.typingPeerIds - peer.peerId) }

        scope.launch {
            sendPacket(
                peer,
                buildJsonPacket(
                    "type" to if (isViewing) "READ" else "DELIVERED",
                    "from" to myDeviceId,
                    "msgId" to msgId,
                ),
            )
        }
        if (!isViewing) {
            SmsDeliverReceiver.postSmsNotification(appContext, peer.displayName, text, null)
        }
    }

    private fun broadcastBeacon() {
        val mSocket = multicastSocket ?: return
        val groupAddr = runCatching { InetAddress.getByName(MULTICAST_GROUP) }.getOrNull() ?: return
        val msg = buildJsonPacket(
            "type" to "BEACON",
            "from" to myDeviceId,
            "alias" to _store.value.alias.ifBlank { "Krillion ${Build.MODEL}".trim() },
            "port" to _runtime.value.localPort.toString(),
            "pubKey" to myKeys.publicKeyBase64,
        )
        val bytes = msg.toByteArray(Charsets.UTF_8)
        runCatching {
            mSocket.send(DatagramPacket(bytes, bytes.size, groupAddr, MULTICAST_PORT))
        }
    }

    private fun handleBeacon(text: String, senderIp: String) {
        if (senderIp.isBlank()) return
        val map = KrillionJson.parseObject(text) ?: return
        if (map["type"] != "BEACON") return
        val fromId = (map["from"] as? String).orEmpty()
        if (fromId.isBlank() || fromId == myDeviceId) return
        val alias = (map["alias"] as? String).orEmpty().ifBlank { senderIp }
        val phone = (map["phone"] as? String).orEmpty()
        val port = (map["port"] as? String)?.toIntOrNull()
            ?: (map["port"] as? Number)?.toInt()
            ?: DEFAULT_TCP_PORT
        val pubKey = (map["pubKey"] as? String).orEmpty()
        upsertPeer(
            WifiPeer(
                peerId = fromId,
                displayName = alias,
                phoneNumber = phone,
                ip = senderIp,
                port = port,
                publicKeyBase64 = pubKey,
                lastSeenMillis = System.currentTimeMillis(),
            ),
        )
    }

    private fun pruneTypingIndicators() {
        val now = System.currentTimeMillis()
        _runtime.update { rt ->
            val filtered = rt.typingPeerIds.filterValues { now - it < 5_000L }
            if (filtered.size == rt.typingPeerIds.size) rt else rt.copy(typingPeerIds = filtered)
        }
    }

    private fun upsertPeer(peer: WifiPeer) {
        updateStore { s ->
            val existing = s.peers.firstOrNull { it.peerId == peer.peerId }
            if (existing != null &&
                existing.publicKeyBase64.isNotBlank() &&
                peer.publicKeyBase64.isNotBlank() &&
                existing.publicKeyBase64 != peer.publicKeyBase64
            ) {
                return@updateStore s
            }
            val next = if (existing == null) {
                s.peers + peer
            } else {
                s.peers.map {
                    if (it.peerId == peer.peerId) {
                        peer.copy(
                            publicKeyBase64 = existing.publicKeyBase64.ifBlank { peer.publicKeyBase64 },
                            isManual = existing.isManual || peer.isManual,
                        )
                    } else {
                        it
                    }
                }
            }
            s.copy(peers = next)
        }
    }

    private fun appendMessage(msg: WifiChatMessage) {
        updateStore { s -> s.copy(messages = s.messages + msg) }
    }

    private fun updateMessageStatus(msgId: String, nextStatus: WifiMsgStatus, onlyForward: Boolean = false) {
        updateStore { s ->
            s.copy(
                messages = s.messages.map { m ->
                    if (m.id != msgId) {
                        m
                    } else if (onlyForward && m.status.ordinal >= nextStatus.ordinal && m.status != WifiMsgStatus.FAILED) {
                        m
                    } else {
                        m.copy(status = nextStatus)
                    }
                },
            )
        }
    }

    private fun updateStore(transform: (WifiChatStore) -> WifiChatStore) {
        val next = transform(_store.value)
        _store.value = next
        AtomicFileStore.writeTextAtomic(storeFile, WifiChatJsonCodec.encode(next))
    }

    private fun loadInitialStore(): WifiChatStore {
        val raw = AtomicFileStore.readTextOrNull(storeFile).orEmpty()
        val parsed = WifiChatJsonCodec.decode(raw)
        val defaultAlias = "Krillion ${Build.MODEL}".trim()
        return if (parsed != null) {
            if (parsed.alias.isBlank()) parsed.copy(alias = defaultAlias) else parsed
        } else {
            WifiChatStore(enabled = false, alias = defaultAlias)
        }
    }

    private fun loadOrCreateIdentity(): Pair<String, WifiIdentityKeys> {
        val raw = AtomicFileStore.readTextOrNull(identityFile).orEmpty()
        if (raw.isNotBlank()) {
            val map = KrillionJson.parseObject(raw)
            val id = map?.get("deviceId") as? String
            val pub = map?.get("publicKeyBase64") as? String
            val storedPriv = map?.get("privateKeyBase64") as? String
            if (!id.isNullOrBlank() && !pub.isNullOrBlank() && !storedPriv.isNullOrBlank()) {
                val priv = com.krillion.core.common.KrillionSecretBox.decrypt(storedPriv)
                if (priv.isNotBlank()) {
                    if (!com.krillion.core.common.KrillionSecretBox.isEncrypted(storedPriv)) {
                        val encPriv = runCatching { com.krillion.core.common.KrillionSecretBox.encrypt(priv) }.getOrDefault(priv)
                        val migrated = buildJsonPacket(
                            "deviceId" to id,
                            "publicKeyBase64" to pub,
                            "privateKeyBase64" to encPriv,
                        )
                        AtomicFileStore.writeTextAtomic(identityFile, migrated)
                    }
                    return id to WifiIdentityKeys(pub, priv)
                }
            }
        }
        val id = UUID.randomUUID().toString()
        val keys = KrillionWifiCrypto.generateKeyPair()
        val encPriv = runCatching { com.krillion.core.common.KrillionSecretBox.encrypt(keys.privateKeyBase64) }
            .getOrDefault(keys.privateKeyBase64)
        val json = buildJsonPacket(
            "deviceId" to id,
            "publicKeyBase64" to keys.publicKeyBase64,
            "privateKeyBase64" to encPriv,
        )
        AtomicFileStore.writeTextAtomic(identityFile, json)
        return id to keys
    }

    private fun readUriBytes(uri: Uri): Triple<String, String, ByteArray>? = runCatching {
        val cr = appContext.contentResolver
        val mime = cr.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        var name = "attachment"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                name = c.getString(0).orEmpty().ifBlank { name }
            }
        }
        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        Triple(name, mime, bytes)
    }.getOrNull()

    private fun buildJsonPacket(vararg pairs: Pair<String, String>): String {
        val sb = StringBuilder()
        sb.append('{')
        pairs.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(',')
            KrillionJson.appendQuoted(sb, k)
            sb.append(':')
            KrillionJson.appendQuoted(sb, v)
        }
        sb.append('}')
        return sb.toString()
    }

    companion object {
        const val MULTICAST_GROUP = "224.0.0.168"
        const val MULTICAST_PORT = 47621
        const val DEFAULT_TCP_PORT = 47622
        const val MAX_ATTACHMENT_BYTES = 8 * 1024 * 1024

        @Volatile
        private var instance: KrillionWifiChatEngine? = null

        fun getInstance(context: Context): KrillionWifiChatEngine =
            instance ?: synchronized(this) {
                instance ?: KrillionWifiChatEngine(context).also { instance = it }
            }

        fun resolveLocalIpv4(): String = runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching ""
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress.orEmpty()
                        if (ip.isNotBlank()) return@runCatching ip
                    }
                }
            }
            ""
        }.getOrDefault("")
    }
}
