package com.krillion.core.common

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Shared PIN hashing utility backed by PBKDF2-HMAC-SHA256 with constant-time comparison
 * and seamless verification fallback for legacy single-round SHA-256 hashes.
 */
object KrillionPinCrypto {
    private const val PREFIX = "pbkdf2v1"
    const val DEFAULT_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount.coerceAtLeast(8))
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hashPin(
        pin: String,
        salt: String,
        iterations: Int = DEFAULT_ITERATIONS,
    ): String {
        val safeIterations = iterations.coerceAtLeast(10_000)
        val saltBytes = salt.toByteArray(Charsets.UTF_8)
        val spec = PBEKeySpec(pin.toCharArray(), saltBytes, safeIterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val derived = factory.generateSecret(spec).encoded
            "$PREFIX:$safeIterations:${derived.toHex()}"
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPin(
        pin: String,
        salt: String,
        storedHash: String?,
        legacyHash: ((pin: String, salt: String) -> String)? = null,
    ): Boolean {
        if (storedHash.isNullOrBlank()) return false
        if (storedHash.startsWith("$PREFIX:")) {
            val parts = storedHash.split(':')
            if (parts.size != 3) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            val expectedHex = parts[2]
            val candidateHex = hashPin(pin, salt, iterations).substringAfterLast(':')
            return constantTimeEquals(candidateHex, expectedHex)
        }
        val legacy = legacyHash?.invoke(pin, salt) ?: return false
        return constantTimeEquals(legacy, storedHash)
    }

    fun needsRehash(storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        if (!storedHash.startsWith("$PREFIX:")) return true
        val iterations = storedHash.split(':').getOrNull(1)?.toIntOrNull() ?: return true
        return iterations < DEFAULT_ITERATIONS
    }

    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    private fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }
}
