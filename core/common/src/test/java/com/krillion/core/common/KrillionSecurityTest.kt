package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class KrillionSecurityTest {
    @Test
    fun pbkdf2PinHashVerifiesAndRejectsWrongPin() {
        val salt = KrillionPinCrypto.generateSaltHex(16)
        assertEquals(32, salt.length)

        val hash = KrillionPinCrypto.hashPin("1234", salt, iterations = 10_000)
        assertTrue(hash.startsWith("pbkdf2v1:10000:"))
        assertTrue(KrillionPinCrypto.verifyPin("1234", salt, hash))
        assertFalse(KrillionPinCrypto.verifyPin("9999", salt, hash))
        assertFalse(KrillionPinCrypto.verifyPin("1234", "other_salt", hash))
        assertTrue(KrillionPinCrypto.needsRehash(hash))

        val strongHash = KrillionPinCrypto.hashPin("5678", salt)
        assertFalse(KrillionPinCrypto.needsRehash(strongHash))
        assertTrue(KrillionPinCrypto.verifyPin("5678", salt, strongHash))
    }

    @Test
    fun legacySha256HashVerifiesAndFlagsRehash() {
        val legacyFn: (String, String) -> String = { pin, salt ->
            MessageDigest.getInstance("SHA-256")
                .digest("$salt::$pin".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
        val legacyStored = legacyFn("4321", "note-id-1")
        assertTrue(KrillionPinCrypto.needsRehash(legacyStored))
        assertTrue(KrillionPinCrypto.verifyPin("4321", "note-id-1", legacyStored, legacyFn))
        assertFalse(KrillionPinCrypto.verifyPin("0000", "note-id-1", legacyStored, legacyFn))
        assertFalse(KrillionPinCrypto.verifyPin("4321", "note-id-1", legacyStored))
    }

    @Test
    fun secretBoxPassesThroughPlaintextOnJvmFallback() {
        val plain = "app-password-demo"
        assertFalse(KrillionSecretBox.isEncrypted(plain))
        assertEquals(plain, KrillionSecretBox.decrypt(plain))
        val encoded = KrillionSecretBox.encrypt(plain)
        assertEquals(plain, KrillionSecretBox.decrypt(encoded))
        assertEquals("", KrillionSecretBox.encrypt(""))
        assertEquals("", KrillionSecretBox.decrypt(""))
        assertNotEquals("abc", "def")
    }
}
