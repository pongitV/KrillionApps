package com.krillion.messages.wifi

import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class WifiIdentityKeys(
    val publicKeyBase64: String,
    val privateKeyBase64: String,
)

/**
 * Criptografia ponta a ponta (E2EE) em Kotlin/JDK puro para o Krillion Wi-Fi Chat:
 * - Par de chaves EC (secp256r1) gerado localmente por dispositivo
 * - Acordo de chave ECDH + SHA-256 -> AES-256-GCM (IV 12 bytes, tag 128 bits)
 * - Zero bibliotecas externas e zero servidores intermediários
 */
object KrillionWifiCrypto {
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private val secureRandom = SecureRandom()

    fun generateKeyPair(): WifiIdentityKeys {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        val kp = kpg.generateKeyPair()
        val encoder = Base64.getEncoder()
        return WifiIdentityKeys(
            publicKeyBase64 = encoder.encodeToString(kp.public.encoded),
            privateKeyBase64 = encoder.encodeToString(kp.private.encoded),
        )
    }

    fun deriveSharedKey(myPrivateKeyBase64: String, peerPublicKeyBase64: String): ByteArray? = runCatching {
        val decoder = Base64.getDecoder()
        val kf = KeyFactory.getInstance("EC")
        val myPriv = kf.generatePrivate(PKCS8EncodedKeySpec(decoder.decode(myPrivateKeyBase64)))
        val peerPub = kf.generatePublic(X509EncodedKeySpec(decoder.decode(peerPublicKeyBase64)))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(myPriv)
        ka.doPhase(peerPub, true)
        val secret = ka.generateSecret()
        MessageDigest.getInstance("SHA-256").digest(secret)
    }.getOrNull()

    fun encrypt(plainBytes: ByteArray, sharedKey: ByteArray): String {
        val iv = ByteArray(GCM_IV_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(sharedKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plainBytes)
        val combined = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ct, 0, combined, iv.size, ct.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    fun decrypt(payloadBase64: String, sharedKey: ByteArray): ByteArray? = runCatching {
        val combined = Base64.getDecoder().decode(payloadBase64)
        if (combined.size <= GCM_IV_BYTES) return null
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ct = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(sharedKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(ct)
    }.getOrNull()

    fun encryptText(plainText: String, sharedKey: ByteArray): String =
        encrypt(plainText.toByteArray(Charsets.UTF_8), sharedKey)

    fun decryptText(payloadBase64: String, sharedKey: ByteArray): String? =
        decrypt(payloadBase64, sharedKey)?.toString(Charsets.UTF_8)

    fun fingerprint(publicKeyBase64: String): String {
        if (publicKeyBase64.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(runCatching { Base64.getDecoder().decode(publicKeyBase64) }.getOrElse { publicKeyBase64.toByteArray() })
        return digest.take(8)
            .joinToString("") { "%02X".format(it) }
            .chunked(4)
            .joinToString("-")
    }
}
