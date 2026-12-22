package com.krillion.gallery.model

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Utilitário criptográfico local (SHA-256 com salt) para proteção do Cofre Privado da galeria.
 */
object GalleryVaultCrypto {
    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val payload = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(payload).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank() || saltHex.isBlank()) return false
        return MessageDigest.isEqual(
            hashPin(pin, saltHex).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }
}
