package com.krillion.messages

import com.krillion.core.common.KrillionFilterItem
import com.krillion.messages.model.MessageFolder
import com.krillion.messages.model.MessagesDatabase
import com.krillion.messages.model.MessagesFilterEngine
import com.krillion.messages.model.MessagesJsonCodec
import com.krillion.messages.model.OtpAndSpamEngine
import com.krillion.messages.model.ScheduledSmsItem
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsThreadSummary
import com.krillion.messages.model.SpamRuleItem
import com.krillion.messages.wifi.KrillionWifiCrypto
import com.krillion.messages.wifi.WifiChatJsonCodec
import com.krillion.messages.wifi.WifiChatMessage
import com.krillion.messages.wifi.WifiChatStore
import com.krillion.messages.wifi.WifiMsgStatus
import com.krillion.messages.wifi.WifiPeer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class MessagesEngineTest {
    @Test
    fun extractsOtpCodesInEnglishAndPortuguese() {
        assertEquals("849201", OtpAndSpamEngine.extractOtpCode("Your verification code: 849201"))
        assertEquals("441092", OtpAndSpamEngine.extractOtpCode("Seu código de verificação é G-441092 para entrar"))
        assertEquals("7731", OtpAndSpamEngine.extractOtpCode("7731 is your login PIN"))
        assertNull(OtpAndSpamEngine.extractOtpCode("Meeting moved to Thursday afternoon"))
    }

    @Test
    fun detectsLinksAndSpamRules() {
        val rules = listOf(
            SpamRuleItem(id = "r1", label = "Lottery", pattern = "congratulations", isRegex = false, enabled = true),
            SpamRuleItem(id = "r2", label = "Shortlink", pattern = "https?://bit\\.ly/\\w+", isRegex = true, enabled = true),
            SpamRuleItem(id = "r3", label = "Disabled", pattern = "bank", isRegex = false, enabled = false),
        )
        assertEquals("r1", OtpAndSpamEngine.matchesSpam("+551199", "CONGRATULATIONS you won!", rules)?.id)
        assertEquals("r2", OtpAndSpamEngine.matchesSpam("Promo", "Claim at https://bit.ly/abc12", rules)?.id)
        assertNull(OtpAndSpamEngine.matchesSpam("My Bank", "Statement ready", rules))
        assertTrue(OtpAndSpamEngine.hasUrl("Check https://example.org/order"))
        assertFalse(OtpAndSpamEngine.hasUrl("No link here"))
    }

    @Test
    fun evaluatesEditableThreadFiltersIncludingFolders() {
        val otpThread = SmsThreadSummary(
            threadId = 10L,
            address = "+551190001000",
            displayName = "Security",
            lastBody = "Your OTP code is 551122 at https://krillion.local",
            lastDateMillis = 1000L,
            unreadCount = 2,
            messageCount = 3,
            detectedOtp = "551122",
        )
        assertTrue(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f1", "OTP", "otp:true")))
        assertTrue(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f2", "Unread", "state:unread")))
        assertTrue(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f3", "Links", "has_link:true")))
        assertFalse(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f4", "Pinned", "tag:pinned")))
        assertTrue(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f5", "Banks", "folder:banks"), folderName = "Banks"))
        assertFalse(MessagesFilterEngine.matches(otpThread, isPinned = false, isArchived = false, isSpam = false, filter = KrillionFilterItem("f5", "Banks", "folder:banks"), folderName = "Family"))
    }

    @Test
    fun serializesAndDeserializesMessagesDatabaseWithFolders() {
        val db = MessagesDatabase(
            pinnedAddresses = listOf("+551199999"),
            archivedThreads = listOf(42L),
            deletedThreadIds = listOf(99L),
            deletedAddresses = listOf("+55117777"),
            spamRules = listOf(SpamRuleItem("r1", "Promo", "win", isRegex = false, enabled = true)),
            scheduledMessages = listOf(ScheduledSmsItem("s1", "+55118888", "Hello later", 999999L)),
            quickTemplates = listOf("On my way."),
            folders = listOf(MessageFolder("fld1", "Work", 0xFFFF6D1AL)),
            threadFolderMap = mapOf("90001000" to "fld1"),
        )
        val decoded = MessagesJsonCodec.decode(MessagesJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(listOf("+551199999"), decoded?.pinnedAddresses)
        assertEquals(listOf(42L), decoded?.archivedThreads)
        assertEquals(listOf(99L), decoded?.deletedThreadIds)
        assertEquals(listOf("+55117777"), decoded?.deletedAddresses)
        assertEquals("Promo", decoded?.spamRules?.firstOrNull()?.label)
        assertEquals("+55118888", decoded?.scheduledMessages?.firstOrNull()?.recipient)
        assertEquals("Work", decoded?.folders?.firstOrNull()?.name)
        assertEquals("fld1", decoded?.threadFolderMap?.get("90001000"))
    }

    @Test
    fun findsOnlyExpiredUnpinnedUnarchivedOtpThreads() {
        val now = 100L * 3_600_000L
        val oldTime = now - (30L * 3_600_000L)
        val freshTime = now - (2L * 3_600_000L)
        val threads = listOf(
            SmsThreadSummary(1L, "Bank", "Bank", "Your OTP code is 123456", oldTime, 0, 1),
            SmsThreadSummary(2L, "Fresh", "Fresh", "Your OTP code is 654321", freshTime, 0, 1),
            SmsThreadSummary(3L, "Pinned", "Pinned", "Your OTP code is 111222", oldTime, 0, 1),
            SmsThreadSummary(4L, "Archived", "Archived", "Your OTP code is 333444", oldTime, 0, 1),
            SmsThreadSummary(5L, "Chat", "Chat", "See you tomorrow at 9", oldTime, 0, 1),
        )
        val expired = OtpAndSpamEngine.findExpiredOtpThreadIds(
            threads = threads,
            archivedThreadIds = setOf(4L),
            pinnedAddresses = setOf("Pinned"),
            nowMillis = now,
            maxAgeHours = 24,
        )
        assertEquals(listOf(1L), expired)
    }

    @Test
    fun filtersContactsByNameAndPhoneDigits() {
        val contacts = listOf(
            SmsContactOption(name = "Ana Silva", number = "+55 (11) 98765-4321"),
            SmsContactOption(name = "Bruno Costa", number = "11999990000"),
            SmsContactOption(name = "Carlos", number = "+55 21 3333-4444"),
        )
        assertEquals(listOf("Ana Silva"), MessagesFilterEngine.filterContacts(contacts, "ana").map { it.name })
        assertEquals(listOf("Ana Silva"), MessagesFilterEngine.filterContacts(contacts, "987654321").map { it.name })
        assertEquals(listOf("Bruno Costa"), MessagesFilterEngine.filterContacts(contacts, "999900").map { it.name })
        assertEquals(3, MessagesFilterEngine.filterContacts(contacts, " ").size)
    }

    @Test
    fun wifiCryptoEcdhRoundtripAndTamperDetection() {
        val alice = KrillionWifiCrypto.generateKeyPair()
        val bob = KrillionWifiCrypto.generateKeyPair()
        val aliceShared = KrillionWifiCrypto.deriveSharedKey(alice.privateKeyBase64, bob.publicKeyBase64)
        val bobShared = KrillionWifiCrypto.deriveSharedKey(bob.privateKeyBase64, alice.publicKeyBase64)
        assertNotNull(aliceShared)
        assertNotNull(bobShared)
        assertTrue(aliceShared!!.contentEquals(bobShared!!))

        val secretMsg = "Olá pelo Krillion Wi-Fi Chat E2EE!"
        val cipher = KrillionWifiCrypto.encryptText(secretMsg, aliceShared)
        assertNotEquals(secretMsg, cipher)
        assertEquals(secretMsg, KrillionWifiCrypto.decryptText(cipher, bobShared))

        // Corrupt last byte of ciphertext -> must fail GCM verification and return null
        val bytes = Base64.getDecoder().decode(cipher)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0xFF).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)
        assertNull(KrillionWifiCrypto.decryptText(tampered, bobShared))

        val fp = KrillionWifiCrypto.fingerprint(alice.publicKeyBase64)
        assertTrue(fp.contains("-"))
        assertEquals(19, fp.length)
    }

    @Test
    fun wifiChatJsonCodecRoundtrip() {
        val store = WifiChatStore(
            enabled = true,
            alias = "Pixel Teste",
            myPhone = "+5511999990000",
            peers = listOf(
                WifiPeer("p1", "Notebook", "+5511888880000", "192.168.1.42", 47622, "PUBKEY", 12345L, isManual = true),
            ),
            messages = listOf(
                WifiChatMessage(
                    id = "m1",
                    peerId = "p1",
                    text = "Oi via LAN",
                    timestampMillis = 12346L,
                    isIncoming = true,
                    status = WifiMsgStatus.DELIVERED,
                    isRead = false,
                    attachmentName = "foto.jpg",
                    attachmentPath = "/tmp/foto.jpg",
                    attachmentMime = "image/jpeg",
                    reactionKey = "thumbs_up",
                ),
            ),
        )
        val decoded = WifiChatJsonCodec.decode(WifiChatJsonCodec.encode(store))
        assertNotNull(decoded)
        assertTrue(decoded!!.enabled)
        assertEquals("Pixel Teste", decoded.alias)
        assertEquals(1, decoded.peers.size)
        assertEquals("192.168.1.42", decoded.peers.first().ip)
        assertEquals(1, decoded.messages.size)
        assertEquals("thumbs_up", decoded.messages.first().reactionKey)
        assertEquals(WifiMsgStatus.DELIVERED, decoded.messages.first().status)
    }
}
