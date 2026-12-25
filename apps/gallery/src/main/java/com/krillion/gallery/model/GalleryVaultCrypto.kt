package com.krillion.gallery.model

import com.krillion.core.common.KrillionPinCrypto
import java.security.MessageDigest

/**
 * Utilitário criptográfico local (PBKDF2-HMAC-SHA256 com salt) para proteção do Cofre Privado
 * da galeria, com verificação retrocompatível para hashes SHA-256 legados.
 */
object GalleryVaultCrypto {
    private fun legacySha256(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val payload = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(payload).joinToString("") { "%02x".format(it) }
    }

    fun generateSaltHex(): String = KrillionPinCrypto.generateSaltHex(16)

    fun hashPin(pin: String, saltHex: String): String =
        KrillionPinCrypto.hashPin(pin, saltHex)

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank() || saltHex.isBlank()) return false
        return KrillionPinCrypto.verifyPin(pin, saltHex, expectedHash, ::legacySha256)
    }

    fun needsRehash(expectedHash: String): Boolean =
        KrillionPinCrypto.needsRehash(expectedHash)
}
