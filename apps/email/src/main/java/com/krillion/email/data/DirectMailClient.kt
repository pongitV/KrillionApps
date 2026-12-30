package com.krillion.email.data

import android.util.Base64
import com.krillion.core.common.KrillionSanitizer
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.Charset
import java.util.UUID
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class MailSyncResult(
    val ok: Boolean,
    val messages: List<EmailMessage> = emptyList(),
    val statusMessage: String = "",
)

/**
 * Cliente IMAP/SMTP direto usando apenas sockets TLS/TCP da biblioteca padrão, sem SDK externo.
 */
object DirectMailClient {
    private const val TIMEOUT_MS = 12_000
    private val MIME_WORD_REGEX = Regex("""=\?([^?]+)\?([BbQq])\?([^?]*)\?=""")
    private val ANGLE_URI_REGEX = Regex("""<([^>]+)>""")

    private fun openVerifiedSslSocket(host: String, port: Int): SSLSocket {
        val cleanHost = KrillionSanitizer.stripControlChars(host)
        val socket = (SSLSocketFactory.getDefault().createSocket() as SSLSocket).apply {
            soTimeout = TIMEOUT_MS
            sslParameters = sslParameters.apply {
                endpointIdentificationAlgorithm = "HTTPS"
            }
            connect(InetSocketAddress(cleanHost, port), TIMEOUT_MS)
            startHandshake()
        }
        val verified = HttpsURLConnection.getDefaultHostnameVerifier().verify(cleanHost, socket.session)
        if (!verified) {
            runCatching { socket.close() }
            throw SSLPeerUnverifiedException("TLS hostname verification failed for $cleanHost")
        }
        return socket
    }

    private fun upgradeVerifiedStartTls(existing: Socket, host: String, port: Int): SSLSocket {
        val cleanHost = KrillionSanitizer.stripControlChars(host)
        val upgraded = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(
            existing,
            cleanHost,
            port,
            true,
        ) as SSLSocket
        upgraded.soTimeout = TIMEOUT_MS
        upgraded.sslParameters = upgraded.sslParameters.apply {
            endpointIdentificationAlgorithm = "HTTPS"
        }
        upgraded.startHandshake()
        val verified = HttpsURLConnection.getDefaultHostnameVerifier().verify(cleanHost, upgraded.session)
        if (!verified) {
            runCatching { upgraded.close() }
            throw SSLPeerUnverifiedException("STARTTLS hostname verification failed for $cleanHost")
        }
        return upgraded
    }

    suspend fun testConnection(account: MailAccount): MailSyncResult =
        withContext(Dispatchers.IO) {
            val hasOAuth = account.oauthAccessToken.isNotBlank()
            if (account.imapHost.isBlank() || account.username.isBlank() || (account.password.isBlank() && !hasOAuth)) {
                return@withContext MailSyncResult(ok = false, statusMessage = "Missing IMAP host or credentials")
            }
            runCatching {
                val socket = openVerifiedSslSocket(account.imapHost, account.imapPort)
                socket.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.inputStream, Charsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(s.outputStream, Charsets.UTF_8))
                    reader.readLine() // greeting

                    if (hasOAuth) {
                        val xoauth = encodeBase64("user=${account.username}\u0001auth=Bearer ${account.oauthAccessToken}\u0001\u0001")
                        writeImapCmd(writer, "A1", "AUTHENTICATE XOAUTH2 $xoauth")
                    } else {
                        writeImapCmd(writer, "A1", "LOGIN ${quoteImap(account.username)} ${quoteImap(account.password)}")
                    }
                    val loginLines = readUntilTag(reader, "A1")
                    if (loginLines.none { it.startsWith("A1 OK", ignoreCase = true) }) {
                        val detail = loginLines.lastOrNull()?.substringAfter("A1 ")?.trim().orEmpty()
                        return@runCatching MailSyncResult(
                            ok = false,
                            statusMessage = detail.ifBlank { "IMAP login rejected" },
                        )
                    }

                    writeImapCmd(writer, "A2", "SELECT INBOX")
                    readUntilTag(reader, "A2")
                    writeImapCmd(writer, "A9", "LOGOUT")
                    MailSyncResult(ok = true, statusMessage = "Connected to ${account.imapHost.trim()}")
                }
            }.getOrElse { err ->
                MailSyncResult(ok = false, statusMessage = err.message ?: "IMAP connection failed")
            }
        }

    suspend fun syncInbox(account: MailAccount, maxMessages: Int = 20): MailSyncResult =
        withContext(Dispatchers.IO) {
            val hasOAuth = account.oauthAccessToken.isNotBlank()
            if (account.imapHost.isBlank() || account.username.isBlank() || (account.password.isBlank() && !hasOAuth)) {
                return@withContext MailSyncResult(ok = false, statusMessage = "Missing IMAP host or credentials")
            }
            runCatching {
                val socket = openVerifiedSslSocket(account.imapHost, account.imapPort)
                socket.use { s ->
                    val reader = BufferedReader(InputStreamReader(s.inputStream, Charsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(s.outputStream, Charsets.UTF_8))

                    reader.readLine() // greeting

                    if (hasOAuth) {
                        val xoauth = encodeBase64("user=${account.username}\u0001auth=Bearer ${account.oauthAccessToken}\u0001\u0001")
                        writeImapCmd(writer, "A1", "AUTHENTICATE XOAUTH2 $xoauth")
                    } else {
                        writeImapCmd(writer, "A1", "LOGIN ${quoteImap(account.username)} ${quoteImap(account.password)}")
                    }
                    val loginLines = readUntilTag(reader, "A1")
                    if (loginLines.none { it.startsWith("A1 OK", ignoreCase = true) }) {
                        return@runCatching MailSyncResult(ok = false, statusMessage = "IMAP login rejected")
                    }

                    writeImapCmd(writer, "A2", "SELECT INBOX")
                    val selectLines = readUntilTag(reader, "A2")
                    val exists = selectLines
                        .firstOrNull { it.contains(" EXISTS", ignoreCase = true) }
                        ?.trim()
                        ?.removePrefix("*")
                        ?.trim()
                        ?.substringBefore(' ')
                        ?.toIntOrNull()
                        ?: 0

                    if (exists <= 0) {
                        writeImapCmd(writer, "A9", "LOGOUT")
                        return@runCatching MailSyncResult(ok = true, messages = emptyList(), statusMessage = "Inbox empty")
                    }

                    val startSeq = (exists - maxMessages + 1).coerceAtLeast(1)
                    writeImapCmd(
                        writer,
                        "A3",
                        "FETCH $startSeq:$exists (FLAGS BODY.PEEK[HEADER.FIELDS (FROM TO SUBJECT DATE MESSAGE-ID LIST-UNSUBSCRIBE LIST-UNSUBSCRIBE-POST)] BODY.PEEK[TEXT]<0.4096>)",
                    )
                    val fetchLines = readUntilTag(reader, "A3")
                    writeImapCmd(writer, "A9", "LOGOUT")

                    val parsed = parseImapFetchLines(account.id, fetchLines)
                    MailSyncResult(ok = true, messages = parsed, statusMessage = "Synced ${parsed.size} messages")
                }
            }.getOrElse { err ->
                MailSyncResult(ok = false, statusMessage = err.message ?: "IMAP connection failed")
            }
        }

    suspend fun sendEmail(
        account: MailAccount,
        toAddress: String,
        subject: String,
        body: String,
        minimalHeaders: Boolean = true,
    ): MailSyncResult = withContext(Dispatchers.IO) {
        val hasOAuth = account.oauthAccessToken.isNotBlank()
        if (account.smtpHost.isBlank() || account.username.isBlank() || (account.password.isBlank() && !hasOAuth)) {
            return@withContext MailSyncResult(ok = false, statusMessage = "Missing SMTP host or credentials")
        }
        val cleanTo = KrillionSanitizer.stripControlChars(toAddress)
        val cleanFrom = KrillionSanitizer.stripControlChars(account.emailAddress.ifBlank { account.username })
        val cleanDisplay = KrillionSanitizer.stripControlChars(account.displayName.ifBlank { cleanFrom })
        val cleanSubject = KrillionSanitizer.stripControlChars(subject)
        if (cleanTo.isEmpty()) {
            return@withContext MailSyncResult(ok = false, statusMessage = "Recipient address required")
        }
        runCatching {
            val plainSocket = if (account.smtpUseSsl) {
                openVerifiedSslSocket(account.smtpHost, account.smtpPort)
            } else {
                Socket().apply {
                    soTimeout = TIMEOUT_MS
                    connect(InetSocketAddress(KrillionSanitizer.stripControlChars(account.smtpHost), account.smtpPort), TIMEOUT_MS)
                }
            }

            plainSocket.use { initial ->
                var currentSocket: Socket = initial
                var reader = BufferedReader(InputStreamReader(currentSocket.getInputStream(), Charsets.UTF_8))
                var writer = BufferedWriter(OutputStreamWriter(currentSocket.getOutputStream(), Charsets.UTF_8))

                val ehloHost = if (minimalHeaders) "localhost" else "krillion.local"
                readSmtpMultiline(reader)
                writeLineCrlf(writer, "EHLO $ehloHost")
                readSmtpMultiline(reader)

                if (!account.smtpUseSsl) {
                    writeLineCrlf(writer, "STARTTLS")
                    val startTlsResp = readSmtpMultiline(reader)
                    if (!startTlsResp.startsWith("220")) {
                        return@runCatching MailSyncResult(
                            ok = false,
                            statusMessage = "SMTP server refused STARTTLS (cleartext login blocked)",
                        )
                    }
                    val upgraded = upgradeVerifiedStartTls(currentSocket, account.smtpHost, account.smtpPort)
                    currentSocket = upgraded
                    reader = BufferedReader(InputStreamReader(currentSocket.getInputStream(), Charsets.UTF_8))
                    writer = BufferedWriter(OutputStreamWriter(currentSocket.getOutputStream(), Charsets.UTF_8))
                    writeLineCrlf(writer, "EHLO $ehloHost")
                    readSmtpMultiline(reader)
                }

                val authResp = if (hasOAuth) {
                    val xoauth = encodeBase64("user=${KrillionSanitizer.stripControlChars(account.username)}\u0001auth=Bearer ${KrillionSanitizer.stripControlChars(account.oauthAccessToken)}\u0001\u0001")
                    writeLineCrlf(writer, "AUTH XOAUTH2 $xoauth")
                    readSmtpMultiline(reader)
                } else {
                    writeLineCrlf(writer, "AUTH LOGIN")
                    readSmtpMultiline(reader)
                    writeLineCrlf(writer, encodeBase64(account.username))
                    readSmtpMultiline(reader)
                    writeLineCrlf(writer, encodeBase64(account.password))
                    readSmtpMultiline(reader)
                }
                if (!authResp.startsWith("235")) {
                    return@runCatching MailSyncResult(ok = false, statusMessage = "SMTP auth failed: $authResp")
                }

                writeLineCrlf(writer, "MAIL FROM:<$cleanFrom>")
                readSmtpMultiline(reader)
                writeLineCrlf(writer, "RCPT TO:<$cleanTo>")
                readSmtpMultiline(reader)
                writeLineCrlf(writer, "DATA")
                readSmtpMultiline(reader)

                val fullBody = buildString {
                    append("From: ").append(cleanDisplay).append(" <").append(cleanFrom).append(">\r\n")
                    append("To: <").append(cleanTo).append(">\r\n")
                    append("Subject: ").append(cleanSubject).append("\r\n")
                    append("MIME-Version: 1.0\r\n")
                    append("Content-Type: text/plain; charset=UTF-8\r\n\r\n")
                    val normalizedBody = body.replace("\r\n", "\n").lines().joinToString("\r\n") { line ->
                        if (line.startsWith(".")) ".$line" else line
                    }
                    append(normalizedBody)
                    val isDefaultSig = account.signature.equals("Sent from Krillion Email", ignoreCase = true)
                    if (account.signature.isNotBlank() && (!minimalHeaders || !isDefaultSig)) {
                        append("\r\n\r\n").append(account.signature)
                    }
                    append("\r\n.")
                }
                writeLineCrlf(writer, fullBody)
                val sendResp = readSmtpMultiline(reader)
                writeLineCrlf(writer, "QUIT")
                val ok = sendResp.startsWith("250")
                MailSyncResult(ok = ok, statusMessage = if (ok) "Sent via SMTP" else sendResp)
            }
        }.getOrElse { err ->
            MailSyncResult(ok = false, statusMessage = err.message ?: "SMTP send failed")
        }
    }

    internal fun parseImapFetchLines(accountId: String, lines: List<String>): List<EmailMessage> {
        val result = mutableListOf<EmailMessage>()
        val blocks = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        for (line in lines) {
            if (line.startsWith("* ") && line.contains(" FETCH ", ignoreCase = true)) {
                if (current.isNotEmpty()) blocks += current
                current = mutableListOf(line)
            } else {
                current += line
            }
        }
        if (current.isNotEmpty()) blocks += current

        val now = System.currentTimeMillis()
        blocks.forEachIndexed { idx, block ->
            val joined = block.joinToString("\n")
            val from = decodeMimeWord(extractHeaderUnfolded(block, "From") ?: "Unknown sender")
            val to = decodeMimeWord(extractHeaderUnfolded(block, "To").orEmpty())
            val subject = decodeMimeWord(extractHeaderUnfolded(block, "Subject") ?: "(No subject)")
            val msgId = extractHeaderUnfolded(block, "Message-ID")?.trim('<', '>') ?: "${accountId}_${UUID.randomUUID()}"
            val listUnsubRaw = extractHeaderUnfolded(block, "List-Unsubscribe")
            val (unsubUrl, unsubMailto) = parseListUnsubscribeHeader(listUnsubRaw)
            val isRead = joined.contains("\\Seen", ignoreCase = true)
            val isStarred = joined.contains("\\Flagged", ignoreCase = true)
            val bodyStart = block.indexOfFirst { it.isBlank() }
            val bodyText = if (bodyStart >= 0 && bodyStart + 1 < block.size) {
                block.drop(bodyStart + 1)
                    .dropLastWhile { it.trim() == ")" || it.startsWith("A3 OK", ignoreCase = true) }
                    .joinToString("\n")
            } else {
                ""
            }
            result += EmailMessage(
                id = msgId,
                accountId = accountId,
                folder = MailFolder.INBOX,
                fromAddress = from,
                toAddress = to,
                subject = subject,
                rawBody = bodyText.trim(),
                timestampMillis = now - idx * 60_000L,
                isRead = isRead,
                isStarred = isStarred,
                unsubscribeUrl = unsubUrl,
                unsubscribeMailto = unsubMailto,
            )
        }
        return result
    }

    internal fun parseListUnsubscribeHeader(headerValue: String?): Pair<String, String> {
        if (headerValue.isNullOrBlank()) return "" to ""
        var httpsUrl = ""
        var mailto = ""
        ANGLE_URI_REGEX.findAll(headerValue).forEach { match ->
            val target = match.groupValues[1].trim()
            if ((target.startsWith("https://", true) || target.startsWith("http://", true)) && httpsUrl.isEmpty()) {
                httpsUrl = target
            } else if (target.startsWith("mailto:", true) && mailto.isEmpty()) {
                mailto = target.removePrefix("mailto:").removePrefix("MAILTO:").substringBefore('?').trim()
            }
        }
        return httpsUrl to mailto
    }

    internal fun decodeMimeWord(raw: String): String {
        if (!raw.contains("=?")) return raw
        return MIME_WORD_REGEX.replace(raw) { match ->
            val charsetName = match.groupValues[1].trim()
            val encoding = match.groupValues[2].uppercase()
            val encodedText = match.groupValues[3]
            val charset = runCatching { Charset.forName(charsetName) }.getOrDefault(Charsets.UTF_8)
            runCatching {
                val bytes = if (encoding == "B") {
                    java.util.Base64.getDecoder().decode(encodedText)
                } else {
                    decodeQuotedPrintableBytes(encodedText.replace('_', ' '))
                }
                String(bytes, charset)
            }.getOrDefault(match.value)
        }
    }

    private fun decodeQuotedPrintableBytes(input: String): ByteArray {
        val out = ArrayList<Byte>(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '=' && i + 2 < input.length) {
                val hex = input.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out += hex.toByte()
                    i += 3
                    continue
                }
            }
            out += ch.code.toByte()
            i++
        }
        return out.toByteArray()
    }

    private fun extractHeaderUnfolded(lines: List<String>, name: String): String? {
        val prefix = "$name:"
        val idx = lines.indexOfFirst { it.startsWith(prefix, ignoreCase = true) }
        if (idx < 0) return null
        val sb = StringBuilder(lines[idx].substringAfter(':').trim())
        var next = idx + 1
        while (next < lines.size) {
            val cont = lines[next]
            if (cont.startsWith(' ') || cont.startsWith('\t')) {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(cont.trim())
                next++
            } else {
                break
            }
        }
        return sb.toString().trim()
    }

    private fun writeImapCmd(writer: BufferedWriter, tag: String, cmd: String) {
        writer.write("$tag $cmd\r\n")
        writer.flush()
    }

    private fun readUntilTag(reader: BufferedReader, tag: String): List<String> {
        val out = mutableListOf<String>()
        while (true) {
            val line = reader.readLine() ?: break
            out += line
            if (line.startsWith("$tag ")) break
        }
        return out
    }

    private fun writeLineCrlf(writer: BufferedWriter, text: String) {
        writer.write(text)
        writer.write("\r\n")
        writer.flush()
    }

    private fun readSmtpMultiline(reader: BufferedReader): String {
        val sb = StringBuilder()
        while (true) {
            val line = reader.readLine() ?: break
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(line)
            if (line.length >= 4 && line[3] == ' ') break
            if (line.length < 4) break
        }
        return sb.toString()
    }

    private fun quoteImap(value: String): String {
        val clean = KrillionSanitizer.stripControlChars(value)
        return "\"" + clean.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    private fun encodeBase64(text: String): String =
        Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
}
