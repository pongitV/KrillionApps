package com.krillion.files.lan

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import com.krillion.files.model.FilesEngine
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Motor em Kotlin puro para transferência offline na rede local Wi-Fi compatível com
 * LocalSend Protocol v2 (descoberta UDP Multicast + endpoints HTTP de registro e upload)
 * e modo Web Share via navegador comum (sem instalar app no outro dispositivo).
 */
class LocalSendEngine(
    context: Context,
    private val receivedDir: File,
    private val onFilesChanged: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fingerprint = UUID.randomUUID().toString().replace("-", "").take(16)
    private val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    private val _state = MutableStateFlow(
        LanServerState(
            localIp = resolveLocalIpv4(),
            alias = "Krillion ${Build.MODEL}".trim(),
        ),
    )
    val state: StateFlow<LanServerState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var multicastSocket: MulticastSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var serverJob: Job? = null
    private var discoveryJob: Job? = null
    private var announceJob: Job? = null

    private data class UploadSession(
        val sessionId: String,
        val tokensToMeta: Map<String, IncomingFileMeta>,
    )

    private val activeSessions = ConcurrentHashMap<String, UploadSession>()
    private var pendingDecisionDeferred: CompletableDeferred<Boolean>? = null

    fun setAlias(alias: String) {
        val clean = alias.trim().ifEmpty { "Krillion Android" }
        _state.update { it.copy(alias = clean) }
    }

    fun setQuickSave(enabled: Boolean) {
        _state.update { it.copy(quickSave = enabled) }
    }

    fun setPin(pin: String) {
        _state.update { it.copy(pin = pin.trim()) }
    }

    fun stageFiles(files: List<File>) {
        val valid = files.filter { it.exists() && it.isFile }
        _state.update { current ->
            val merged = (current.stagedFiles + valid).distinctBy { it.absolutePath }
            current.copy(stagedFiles = merged)
        }
    }

    fun removeStagedFile(file: File) {
        _state.update { current ->
            current.copy(stagedFiles = current.stagedFiles.filterNot { it.absolutePath == file.absolutePath })
        }
    }

    fun clearStagedFiles() {
        _state.update { it.copy(stagedFiles = emptyList()) }
    }

    fun respondToPendingIncoming(accepted: Boolean) {
        pendingDecisionDeferred?.complete(accepted)
        pendingDecisionDeferred = null
        _state.update { it.copy(pendingIncoming = null) }
    }

    fun addManualPeer(ip: String, port: Int = LocalSendProtocol.DEFAULT_PORT, label: String = ip) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        val peer = LanPeer(
            fingerprint = "manual-$cleanIp:$port",
            alias = label.trim().ifEmpty { cleanIp },
            deviceModel = "Manual",
            ip = cleanIp,
            port = port,
            protocol = "http",
        )
        upsertPeer(peer)
    }

    fun start() {
        if (_state.value.running) return
        receivedDir.mkdirs()
        val ip = resolveLocalIpv4()
        val boundSocket = runCatching { ServerSocket(LocalSendProtocol.DEFAULT_PORT) }.getOrNull()
            ?: runCatching { ServerSocket(LocalSendProtocol.FALLBACK_PORT) }.getOrNull()
            ?: runCatching { ServerSocket(0) }.getOrNull()
            ?: return
        serverSocket = boundSocket

        acquireMulticastLock()
        _state.update {
            it.copy(
                running = true,
                localIp = ip,
                port = boundSocket.localPort,
                lastEventMessage = "LAN server active on $ip:${boundSocket.localPort}",
            )
        }

        serverJob = scope.launch {
            while (isActive && !boundSocket.isClosed) {
                val client = runCatching { boundSocket.accept() }.getOrNull() ?: break
                launch { handleHttpClient(client) }
            }
        }

        discoveryJob = scope.launch { listenMulticastLoop() }
        announceJob = scope.launch {
            while (isActive && _state.value.running) {
                sendMulticastAnnouncement(announce = true)
                delay(4000L)
            }
        }
    }

    fun refreshDiscovery() {
        val ip = resolveLocalIpv4()
        _state.update { it.copy(localIp = ip) }
        if (_state.value.running) {
            scope.launch { sendMulticastAnnouncement(announce = true) }
        }
    }

    fun stop() {
        pendingDecisionDeferred?.complete(false)
        pendingDecisionDeferred = null
        serverJob?.cancel()
        discoveryJob?.cancel()
        announceJob?.cancel()
        runCatching { serverSocket?.close() }
        runCatching { multicastSocket?.close() }
        releaseMulticastLock()
        serverSocket = null
        multicastSocket = null
        activeSessions.clear()
        _state.update {
            it.copy(
                running = false,
                pendingIncoming = null,
                lastEventMessage = null,
            )
        }
    }

    suspend fun sendFilesToPeer(
        peer: LanPeer,
        files: List<File>,
        pinOverride: String = "",
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val sendList = files.filter { it.exists() && it.isFile }
            require(sendList.isNotEmpty()) { "No files selected" }
            val current = _state.value
            val filesWithIds = sendList.map { UUID.randomUUID().toString() to it }
            val shaMap = filesWithIds.associate { (id, f) ->
                id to f.inputStream().use { FilesEngine.sha256Hex(it) }
            }
            val prepJson = LocalSendProtocol.buildPrepareUploadRequestJson(
                senderAlias = current.alias,
                senderModel = deviceModel,
                senderFingerprint = fingerprint,
                senderPort = current.port,
                files = filesWithIds,
                sha256ById = shaMap,
            )

            val pinQuery = if (pinOverride.isNotBlank()) "?pin=${pinOverride.trim()}" else ""
            val prepUrl = "${peer.protocol}://${peer.ip}:${peer.port}/api/localsend/v2/prepare-upload$pinQuery"
            val prepResp = postJson(prepUrl, prepJson)
            val parsed = LocalSendProtocol.parsePrepareUploadResponse(prepResp)
                ?: error("Transfer declined or unexpected prepare-upload response")

            val (sessionId, tokenMap) = parsed
            var uploadedCount = 0
            filesWithIds.forEach { (fileId, file) ->
                val token = tokenMap[fileId] ?: return@forEach
                val uploadUrl = "${peer.protocol}://${peer.ip}:${peer.port}/api/localsend/v2/upload?sessionId=$sessionId&fileId=$fileId&token=$token"
                uploadBinaryFile(uploadUrl, file)
                uploadedCount++
            }
            _state.update { it.copy(lastEventMessage = "Sent $uploadedCount file(s) to ${peer.alias}") }
            uploadedCount
        }
    }

    private suspend fun listenMulticastLoop() {
        runCatching {
            val group = InetAddress.getByName(LocalSendProtocol.MULTICAST_GROUP)
            val socket = MulticastSocket(LocalSendProtocol.DEFAULT_PORT).apply {
                reuseAddress = true
                joinGroup(group)
                soTimeout = 3000
            }
            multicastSocket = socket
            val buf = ByteArray(4096)
            while (_state.value.running) {
                val packet = DatagramPacket(buf, buf.size)
                val ok = runCatching { socket.receive(packet); true }.getOrDefault(false)
                if (!ok) continue
                val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                val remoteIp = packet.address.hostAddress ?: continue
                val peer = LocalSendProtocol.parsePeerAnnouncement(raw, remoteIp) ?: continue
                if (peer.fingerprint == fingerprint) continue
                upsertPeer(peer)
            }
        }
    }

    private fun sendMulticastAnnouncement(announce: Boolean) {
        runCatching {
            val current = _state.value
            val payload = LocalSendProtocol.buildRegisterOrMulticastJson(
                alias = current.alias,
                deviceModel = deviceModel,
                fingerprint = fingerprint,
                port = current.port,
                protocol = "http",
                announce = announce,
            ).toByteArray(Charsets.UTF_8)
            val group = InetAddress.getByName(LocalSendProtocol.MULTICAST_GROUP)
            val packet = DatagramPacket(payload, payload.size, group, LocalSendProtocol.DEFAULT_PORT)
            val socket = multicastSocket
            if (socket != null && !socket.isClosed) {
                socket.send(packet)
            } else {
                MulticastSocket().use { tmp -> tmp.send(packet) }
            }
        }
    }

    private fun upsertPeer(peer: LanPeer) {
        _state.update { current ->
            val filtered = current.peers.filterNot {
                it.fingerprint == peer.fingerprint || (it.ip == peer.ip && it.port == peer.port)
            }
            current.copy(peers = (listOf(peer) + filtered).take(32))
        }
    }

    private suspend fun handleHttpClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 30_000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()
            val remoteIp = sock.inetAddress.hostAddress ?: "unknown"

            val headerBytes = readHeaderBlock(input) ?: return
            val headerText = String(headerBytes, Charsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull() ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullTarget = parts[1]
            val path = fullTarget.substringBefore('?')
            val queryParams = parseQueryParams(fullTarget.substringAfter('?', ""))
            val headers = lines.drop(1).mapNotNull { line ->
                val idx = line.indexOf(':')
                if (idx > 0) line.substring(0, idx).trim().lowercase() to line.substring(idx + 1).trim() else null
            }.toMap()
            val contentLength = headers["content-length"]?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

            when {
                method == "POST" && path == "/api/localsend/v2/register" -> {
                    val body = readExactBytes(input, contentLength.toInt().coerceAtMost(65_536))
                    LocalSendProtocol.parsePeerAnnouncement(String(body, Charsets.UTF_8), remoteIp)?.let { upsertPeer(it) }
                    val cur = _state.value
                    val reply = LocalSendProtocol.buildRegisterOrMulticastJson(
                        alias = cur.alias,
                        deviceModel = deviceModel,
                        fingerprint = fingerprint,
                        port = cur.port,
                    )
                    writeHttpJson(output, 200, "OK", reply)
                }

                method == "POST" && path == "/api/localsend/v2/prepare-upload" -> {
                    val cur = _state.value
                    val providedPin = queryParams["pin"].orEmpty()
                    if (cur.pin.isNotEmpty() && !java.security.MessageDigest.isEqual(providedPin.toByteArray(), cur.pin.toByteArray())) {
                        readExactBytes(input, contentLength.toInt().coerceAtMost(262_144))
                        writeHttpJson(output, 401, "Unauthorized", "{\"error\":\"Invalid PIN\"}")
                        return
                    }
                    val body = readExactBytes(input, contentLength.toInt().coerceAtMost(1_048_576))
                    val sessionId = UUID.randomUUID().toString()
                    val transfer = LocalSendProtocol.parsePrepareUploadRequest(
                        rawJson = String(body, Charsets.UTF_8),
                        remoteIp = remoteIp,
                        sessionId = sessionId,
                    )
                    if (transfer == null) {
                        writeHttpJson(output, 400, "Bad Request", "{\"error\":\"Invalid payload\"}")
                        return
                    }
                    val accepted = if (cur.quickSave) {
                        true
                    } else {
                        val deferred = CompletableDeferred<Boolean>()
                        pendingDecisionDeferred?.complete(false)
                        pendingDecisionDeferred = deferred
                        _state.update { it.copy(pendingIncoming = transfer) }
                        val res = withTimeoutOrNull(30_000L) { deferred.await() } ?: false
                        _state.update { it.copy(pendingIncoming = null) }
                        res
                    }
                    if (!accepted) {
                        writeHttpJson(output, 403, "Forbidden", "{\"error\":\"Transfer declined\"}")
                        return
                    }
                    val tokenMap = LinkedHashMap<String, String>()
                    val metaMap = LinkedHashMap<String, IncomingFileMeta>()
                    transfer.files.forEach { meta ->
                        val token = UUID.randomUUID().toString()
                        tokenMap[meta.id] = token
                        metaMap[token] = meta
                    }
                    activeSessions[sessionId] = UploadSession(sessionId, metaMap)
                    writeHttpJson(output, 200, "OK", LocalSendProtocol.buildPrepareUploadResponseJson(sessionId, tokenMap))
                }

                method == "POST" && path == "/api/localsend/v2/upload" -> {
                    val sessionId = queryParams["sessionId"].orEmpty()
                    val token = queryParams["token"].orEmpty()
                    val session = activeSessions[sessionId]
                    val meta = session?.tokensToMeta?.get(token)
                    if (meta == null) {
                        writeHttpJson(output, 403, "Forbidden", "{\"error\":\"Invalid session or token\"}")
                        return
                    }
                    val maxUploadBytes = 512L * 1024L * 1024L
                    if (contentLength > maxUploadBytes) {
                        writeHttpJson(output, 413, "Payload Too Large", "{\"error\":\"File too large\"}")
                        return
                    }
                    val dest = uniqueTargetFile(receivedDir, meta.fileName)
                    dest.outputStream().use { out ->
                        copyExactBytes(input, out, contentLength)
                    }
                    if (!meta.sha256.isNullOrBlank()) {
                        val actual = com.krillion.core.common.KrillionDigest.sha256Hex(dest).orEmpty()
                        if (!actual.equals(meta.sha256, ignoreCase = true)) {
                            runCatching { dest.delete() }
                            writeHttpJson(output, 400, "Bad Request", "{\"error\":\"SHA-256 mismatch\"}")
                            return
                        }
                    }
                    val remaining = session.tokensToMeta.toMutableMap().apply { remove(token) }
                    if (remaining.isEmpty()) {
                        activeSessions.remove(sessionId)
                    } else {
                        activeSessions[sessionId] = session.copy(tokensToMeta = remaining)
                    }
                    onFilesChanged()
                    _state.update { it.copy(lastEventMessage = "Received ${dest.name}") }
                    writeHttpJson(output, 200, "OK", "{}")
                }

                method == "GET" && (path == "/" || path == "/index.html") -> {
                    val cur = _state.value
                    val providedPin = queryParams["pin"].orEmpty()
                    if (cur.pin.isNotEmpty() && !java.security.MessageDigest.isEqual(providedPin.toByteArray(), cur.pin.toByteArray())) {
                        writeHttpHtml(output, buildWebSharePinHtml(invalid = providedPin.isNotEmpty()))
                    } else {
                        writeHttpHtml(output, buildWebShareHtml(pin = providedPin))
                    }
                }

                method == "GET" && path.startsWith("/download/") -> {
                    val cur = _state.value
                    val providedPin = queryParams["pin"].orEmpty()
                    if (cur.pin.isNotEmpty() && !java.security.MessageDigest.isEqual(providedPin.toByteArray(), cur.pin.toByteArray())) {
                        writeHttpText(output, 401, "Unauthorized", "Invalid PIN")
                        return
                    }
                    val idx = path.removePrefix("/download/").toIntOrNull()
                    val file = idx?.let { cur.stagedFiles.getOrNull(it) }
                    if (file == null || !file.exists() || !file.isFile) {
                        writeHttpText(output, 404, "Not Found", "File not found")
                    } else {
                        val header = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: application/octet-stream\r\n" +
                            "Content-Disposition: attachment; filename=\"${file.name.replace("\"", "")}\"\r\n" +
                            "Content-Length: ${file.length()}\r\n" +
                            "Connection: close\r\n\r\n"
                        output.write(header.toByteArray(Charsets.ISO_8859_1))
                        file.inputStream().use { it.copyTo(output) }
                        output.flush()
                    }
                }

                method == "POST" && path == "/web-upload" -> {
                    val cur = _state.value
                    val providedPin = queryParams["pin"].orEmpty()
                    if (cur.pin.isNotEmpty() && !java.security.MessageDigest.isEqual(providedPin.toByteArray(), cur.pin.toByteArray())) {
                        writeHttpText(output, 401, "Unauthorized", "Invalid PIN")
                        return
                    }
                    if (!cur.quickSave && cur.pin.isEmpty()) {
                        writeHttpText(output, 403, "Forbidden", "Enable Quick Save or set a PIN to allow Web Upload")
                        return
                    }
                    val contentType = headers["content-type"].orEmpty()
                    val boundary = contentType.substringAfter("boundary=", "").trim().trim('"')
                    val savedName = if (boundary.isNotEmpty() && contentLength in 1..64_000_000L) {
                        saveMultipartUpload(input, contentLength.toInt(), boundary)
                    } else {
                        null
                    }
                    if (savedName != null) {
                        onFilesChanged()
                        _state.update { it.copy(lastEventMessage = "Web upload: $savedName") }
                        writeHttpHtml(output, buildWebShareHtml(banner = "Uploaded: $savedName", pin = providedPin))
                    } else {
                        writeHttpHtml(output, buildWebShareHtml(banner = "Upload failed", pin = providedPin))
                    }
                }

                else -> {
                    writeHttpText(output, 404, "Not Found", "Not found")
                }
            }
        }
    }

    private fun saveMultipartUpload(input: BufferedInputStream, length: Int, boundary: String): String? {
        val raw = readExactBytes(input, length)
        val sep = "--$boundary".toByteArray(Charsets.ISO_8859_1)
        val startPart = indexOfBytes(raw, sep, 0)
        if (startPart < 0) return null
        val headerStart = startPart + sep.size + 2
        val headerEndMarker = "\r\n\r\n".toByteArray(Charsets.ISO_8859_1)
        val headerEnd = indexOfBytes(raw, headerEndMarker, headerStart)
        if (headerEnd < 0) return null

        val partHeaders = String(raw, headerStart, headerEnd - headerStart, Charsets.UTF_8)
        val rawFileName = Regex("filename=\"([^\"]+)\"").find(partHeaders)?.groupValues?.getOrNull(1)
            ?: "web_${System.currentTimeMillis()}.bin"
        val safeName = LocalSendProtocol.sanitizeFileName(rawFileName)

        val bodyStart = headerEnd + headerEndMarker.size
        val nextBoundary = indexOfBytes(raw, sep, bodyStart)
        val bodyEnd = if (nextBoundary >= 2) nextBoundary - 2 else raw.size
        if (bodyEnd < bodyStart) return null

        val dest = uniqueTargetFile(receivedDir, safeName)
        dest.outputStream().use { it.write(raw, bodyStart, bodyEnd - bodyStart) }
        return dest.name
    }

    private fun buildWebSharePinHtml(invalid: Boolean): String {
        val err = if (invalid) "<p style='color:#ff6b6b'>Invalid PIN. Please try again.</p>" else ""
        return """
            <!doctype html>
            <html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>
            <title>Krillion Files - Web Share PIN</title>
            <style>
              body{background:#000;color:#fff;font-family:system-ui,sans-serif;max-width:420px;margin:48px auto;padding:0 16px}
              h2{color:#ff6d1a}.card{background:#121212;border:1px solid #2b2b2b;border-radius:14px;padding:16px}
              input{width:100%;padding:10px;border-radius:8px;border:1px solid #444;background:#1e1e1e;color:#fff;margin:8px 0 12px;box-sizing:border-box}
              .btn{background:#ff6d1a;color:#000;padding:8px 16px;border-radius:8px;font-weight:600;border:none;cursor:pointer}
            </style></head><body>
              <h2>Krillion Files</h2>
              <div class='card'><h3>Enter PIN to continue</h3>$err
                <form method='GET' action='/'>
                  <input type='password' name='pin' placeholder='PIN' required/>
                  <button class='btn' type='submit'>Unlock</button>
                </form>
              </div>
            </body></html>
        """.trimIndent()
    }

    private fun buildWebShareHtml(banner: String? = null, pin: String = ""): String {
        val cur = _state.value
        val pinQuery = if (cur.pin.isNotEmpty() && pin.isNotEmpty()) {
            "?pin=" + java.net.URLEncoder.encode(pin, "UTF-8")
        } else {
            ""
        }
        val escAlias = com.krillion.core.common.KrillionSanitizer.escapeHtml(cur.alias)
        val itemsHtml = if (cur.stagedFiles.isEmpty()) {
            "<p style='color:#9e9e9e'>No shared files staged right now.</p>"
        } else {
            cur.stagedFiles.mapIndexed { idx, file ->
                val escName = com.krillion.core.common.KrillionSanitizer.escapeHtml(file.name)
                "<div class='row'><span>$escName (${FilesEngine.formatSize(file.length())})</span>" +
                    "<a class='btn' href='/download/$idx$pinQuery'>Download</a></div>"
            }.joinToString("\n")
        }
        val bannerHtml = if (banner != null) {
            "<div class='banner'>${com.krillion.core.common.KrillionSanitizer.escapeHtml(banner)}</div>"
        } else {
            ""
        }
        return """
            <!doctype html>
            <html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>
            <title>Krillion Files - Web Share</title>
            <style>
              body{background:#000;color:#fff;font-family:system-ui,sans-serif;max-width:640px;margin:24px auto;padding:0 16px}
              h2{color:#ff6d1a;margin-bottom:4px}.card{background:#121212;border:1px solid #2b2b2b;border-radius:14px;padding:16px;margin:14px 0}
              .row{display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid #222}
              .btn{background:#ff6d1a;color:#000;text-decoration:none;padding:6px 12px;border-radius:8px;font-weight:600;border:none;cursor:pointer}
              .banner{background:#1f2e1f;border:1px solid #3a6b3a;padding:10px;border-radius:8px;margin-bottom:12px}
            </style></head><body>
              <h2>Krillion Files - Web Share</h2>
              <p style='color:#b0b0b0'>Device: $escAlias (${cur.localIp}:${cur.port})</p>
              $bannerHtml
              <div class='card'><h3>Files to Download</h3>$itemsHtml</div>
              <div class='card'><h3>Send File to Phone</h3>
                <form method='POST' action='/web-upload$pinQuery' enctype='multipart/form-data'>
                  <input type='file' name='file' required style='margin-bottom:12px;display:block;color:#fff'/>
                  <button class='btn' type='submit'>Upload to Phone</button>
                </form>
              </div>
            </body></html>
        """.trimIndent()
    }

    private fun readHeaderBlock(input: BufferedInputStream): ByteArray? {
        val buf = ByteArrayOutputStream()
        var matched = 0
        while (buf.size() < 32_768) {
            val b = input.read()
            if (b == -1) return null
            buf.write(b)
            matched = when {
                (matched == 0 || matched == 2) && b == '\r'.code -> matched + 1
                matched == 1 && b == '\n'.code -> 2
                matched == 3 && b == '\n'.code -> return buf.toByteArray()
                else -> if (b == '\r'.code) 1 else 0
            }
        }
        return null
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(out, offset, length - offset)
            if (read <= 0) break
            offset += read
        }
        return if (offset == length) out else out.copyOf(offset)
    }

    private fun copyExactBytes(input: BufferedInputStream, output: OutputStream, length: Long) {
        val buffer = ByteArray(16 * 1024)
        var remaining = length
        while (remaining > 0L) {
            val toRead = minOf(buffer.size.toLong(), remaining).toInt()
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            output.write(buffer, 0, read)
            remaining -= read
        }
        output.flush()
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray, fromIndex: Int): Int {
        if (needle.isEmpty() || fromIndex >= haystack.size) return -1
        outer@ for (i in fromIndex..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun parseQueryParams(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else URLDecoder.decode(pair.substring(0, idx), "UTF-8") to URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
        }.toMap()
    }

    private fun uniqueTargetFile(dir: File, fileName: String): File {
        dir.mkdirs()
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val dotIdx = fileName.lastIndexOf('.')
        val base = if (dotIdx > 0) fileName.substring(0, dotIdx) else fileName
        val ext = if (dotIdx > 0) fileName.substring(dotIdx) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$counter$ext")
            counter++
        }
        return candidate
    }

    private fun writeHttpJson(output: OutputStream, status: Int, reason: String, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $status $reason\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(header.toByteArray(Charsets.ISO_8859_1))
        output.write(bytes)
        output.flush()
    }

    private fun writeHttpHtml(output: OutputStream, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(header.toByteArray(Charsets.ISO_8859_1))
        output.write(bytes)
        output.flush()
    }

    private fun writeHttpText(output: OutputStream, status: Int, reason: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $status $reason\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        output.write(header.toByteArray(Charsets.ISO_8859_1))
        output.write(bytes)
        output.flush()
    }

    private fun postJson(urlStr: String, body: String): String {
        val conn = openLanConnection(urlStr).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 35_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.readText().orEmpty()
            if (code !in 200..299) error("HTTP $code: $text")
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadBinaryFile(urlStr: String, file: File) {
        val conn = openLanConnection(urlStr).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 60_000
            setFixedLengthStreamingMode(file.length())
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            conn.outputStream.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            val code = conn.responseCode
            if (code !in 200..299) error("Upload HTTP $code")
        } finally {
            conn.disconnect()
        }
    }

    private fun openLanConnection(urlStr: String): HttpURLConnection {
        val url = URL(urlStr)
        val hostAddr = InetAddress.getByName(url.host)
        require(hostAddr.isSiteLocalAddress || hostAddr.isLinkLocalAddress || hostAddr.isLoopbackAddress) {
            "LocalSend only connects to private LAN addresses"
        }
        val conn = url.openConnection() as HttpURLConnection
        if (conn is HttpsURLConnection) {
            // Aceita certificado autoassinado de pares LocalSend exclusivamente na LAN privada validada acima
            val trustLocal = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                },
            )
            val sslCtx = SSLContext.getInstance("TLS").apply { init(null, trustLocal, SecureRandom()) }
            conn.sslSocketFactory = sslCtx.socketFactory
            conn.hostnameVerifier = HostnameVerifier { _, _ -> true }
        }
        return conn
    }

    private fun resolveLocalIpv4(): String {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() }.getOrDefault(emptyList())
        val candidates = interfaces.asSequence()
            .filter { runCatching { it.isUp && !it.isLoopback }.getOrDefault(false) }
            .sortedByDescending { if (it.name.startsWith("wlan")) 1 else 0 }
            .flatMap { it.inetAddresses.toList().asSequence() }
            .filterIsInstance<Inet4Address>()
            .filter { !it.isLoopbackAddress }
            .toList()
        return candidates.firstOrNull { it.isSiteLocalAddress }?.hostAddress
            ?: candidates.firstOrNull()?.hostAddress
            ?: "0.0.0.0"
    }

    private fun acquireMulticastLock() {
        runCatching {
            val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lock = wm.createMulticastLock("krillion_files_localsend").apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            multicastLock?.takeIf { it.isHeld }?.release()
        }
        multicastLock = null
    }
}
