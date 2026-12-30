package com.krillion.core.common

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts small secrets (such as mail account credentials) at rest using an
 * AES-256-GCM key stored in the Android Keystore.
 *
 * Legacy plaintext values pass through [decrypt] unchanged so existing data
 * remains readable and is upgraded on the next save. On pure JVM unit tests
 * where `AndroidKeyStore` is unavailable, operations gracefully fall back to
 * plaintext.
 */
object KrillionSecretBox {
    private const val PREFIX = "encv1:"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val DEFAULT_ALIAS = "krillion_secret_box_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    private fun hasAndroidKeyStore(): Boolean = runCatching {
        KeyStore.getInstance(ANDROID_KEYSTORE)
        true
    }.getOrDefault(false)

    fun encrypt(plainText: String, alias: String = DEFAULT_ALIAS): String {
        if (plainText.isEmpty() || isEncrypted(plainText)) return plainText
        if (!hasAndroidKeyStore()) return plainText
        val key = getOrCreateKey(alias)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
        return PREFIX + Base64.getEncoder().encodeToString(combined)
    }

    fun decrypt(storedValue: String, alias: String = DEFAULT_ALIAS): String {
        if (storedValue.isEmpty() || !isEncrypted(storedValue)) return storedValue
        return runCatching {
            val raw = Base64.getDecoder().decode(storedValue.removePrefix(PREFIX))
            if (raw.size <= GCM_IV_LENGTH) return@runCatching ""
            val iv = raw.copyOfRange(0, GCM_IV_LENGTH)
            val cipherBytes = raw.copyOfRange(GCM_IV_LENGTH, raw.size)
            val key = getOrCreateKey(alias)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrElse { "" }
    }

    private fun getOrCreateKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }
}
