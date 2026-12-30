package com.krillion.core.common

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Helpers thread-safe de hash criptográfico SHA-256 em hexadecimal minúsculo.
 */
object KrillionDigest {
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return bytesToHex(digest)
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun sha256Hex(input: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            md.update(buf, 0, read)
        }
        return bytesToHex(md.digest())
    }

    fun sha256Hex(file: File): String? = runCatching {
        if (!file.exists() || !file.isFile) return@runCatching null
        file.inputStream().use { sha256Hex(it) }
    }.getOrNull()

    fun bytesToHex(bytes: ByteArray): String {
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[v ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(chars)
    }
}
