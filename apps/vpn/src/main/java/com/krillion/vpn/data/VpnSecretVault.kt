package com.krillion.vpn.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.krillion.core.common.AtomicFileStore
import java.io.File
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM vault storing WireGuard private keys
 * and VPN configuration atomically inside app-private storage (allowBackup=false).
 */
class VpnSecretVault(context: Context) {
    private val encFile = File(context.applicationContext.filesDir, "krillion_vpn_db.enc")
    private val plainFallbackFile = File(context.applicationContext.filesDir, "krillion_vpn_db.fallback.json")

    var isHardwareEncrypted: Boolean = false
        private set

    init {
        isHardwareEncrypted = runCatching { getOrCreateKey() != null }.getOrDefault(false)
    }

    fun read(): String? {
        val encPayload = AtomicFileStore.readTextOrNull(encFile)
        if (!encPayload.isNullOrBlank()) {
            val decrypted = runCatching { decrypt(encPayload) }.getOrNull()
            if (decrypted != null) {
                isHardwareEncrypted = true
                return decrypted
            }
        }
        return AtomicFileStore.readTextOrNull(plainFallbackFile)
    }

    fun write(json: String) {
        val encrypted = runCatching { encrypt(json) }.getOrNull()
        if (encrypted != null) {
            isHardwareEncrypted = true
            AtomicFileStore.writeTextAtomic(encFile, encrypted)
            if (plainFallbackFile.exists()) {
                runCatching { plainFallbackFile.delete() }
            }
        } else {
            isHardwareEncrypted = false
            AtomicFileStore.writeTextAtomic(plainFallbackFile, json)
        }
    }

    private fun getOrCreateKey(): SecretKey? {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val key = getOrCreateKey() ?: error("Keystore key unavailable")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun decrypt(encoded: String): String {
        val key = getOrCreateKey() ?: error("Keystore key unavailable")
        val combined = Base64.getDecoder().decode(encoded)
        require(combined.size > 13) { "Invalid ciphertext payload" }
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "krillion_vpn_vault_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
