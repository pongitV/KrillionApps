package com.krillion.files.model

import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Criptografia local autenticada AES-256-GCM com derivação de chave PBKDF2WithHmacSHA256.
 * Formato binário: `"KENC1"` (5 bytes) + salt (16 bytes) + IV (12 bytes) + ciphertext + tag GCM (128 bits).
 */
object FileCryptoEngine {
    private val MAGIC = byteArrayOf('K'.code.toByte(), 'E'.code.toByte(), 'N'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encryptBytes(plain: ByteArray, password: String): ByteArray {
        require(password.isNotEmpty()) { "Password must not be empty" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(rng::nextBytes)
        val iv = ByteArray(IV_LEN).also(rng::nextBytes)
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plain)

        return ByteArray(MAGIC.size + SALT_LEN + IV_LEN + encrypted.size).also { out ->
            MAGIC.copyInto(out, 0)
            salt.copyInto(out, MAGIC.size)
            iv.copyInto(out, MAGIC.size + SALT_LEN)
            encrypted.copyInto(out, MAGIC.size + SALT_LEN + IV_LEN)
        }
    }

    fun decryptBytes(payload: ByteArray, password: String): ByteArray {
        require(password.isNotEmpty()) { "Password must not be empty" }
        val minSize = MAGIC.size + SALT_LEN + IV_LEN + 16
        require(payload.size >= minSize) { "Invalid encrypted container" }
        for (i in MAGIC.indices) {
            require(payload[i] == MAGIC[i]) { "Unrecognized encrypted file header" }
        }
        val salt = payload.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = payload.copyOfRange(MAGIC.size + SALT_LEN, MAGIC.size + SALT_LEN + IV_LEN)
        val ciphertext = payload.copyOfRange(MAGIC.size + SALT_LEN + IV_LEN, payload.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun encryptFile(source: File, password: String): File {
        val raw = source.readBytes()
        val encrypted = encryptBytes(raw, password)
        val target = File(source.parentFile ?: source.absoluteFile.parentFile, "${source.name}.kenc")
        target.writeBytes(encrypted)
        return target
    }

    fun decryptFile(source: File, password: String): File {
        val payload = source.readBytes()
        val plain = decryptBytes(payload, password)
        val baseName = if (source.name.endsWith(".kenc", ignoreCase = true)) {
            source.name.dropLast(5).ifBlank { "decrypted.bin" }
        } else {
            "${source.name}.dec"
        }
        val target = File(source.parentFile ?: source.absoluteFile.parentFile, baseName)
        target.writeBytes(plain)
        return target
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
