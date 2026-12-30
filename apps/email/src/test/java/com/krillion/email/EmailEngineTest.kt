package com.krillion.email

import com.krillion.core.common.KrillionFilterItem
import com.krillion.email.data.DirectMailClient
import com.krillion.email.model.ALL_ACCOUNTS_SCOPE
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailFilterEngine
import com.krillion.email.model.EmailJsonCodec
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailPrivacyEngine
import com.krillion.email.model.EmailProviderDirectory
import com.krillion.email.model.EmailSpamEngine
import com.krillion.email.model.EmailSubscriptionEngine
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailEngineTest {
    @Test
    fun detectsTrackingPixelsAndCleansUrls() {
        val html = """
            <p>Hello</p>
            <img src="https://track.example.com/open?id=42" width="1" height="1" />
            <a href="https://example.org/post?id=77&utm_source=mail&fbclid=abc123&gclid=999">Link</a>
        """.trimIndent()
        val pixels = EmailPrivacyEngine.detectTrackingPixels(html)
        assertEquals(1, pixels.size)
        assertTrue(pixels.first().contains("track.example.com"))

        val cleanUrl = EmailPrivacyEngine.cleanTrackingUrl("https://example.org/post?id=77&utm_source=mail&fbclid=abc123&gclid=999")
        assertEquals("https://example.org/post?id=77", cleanUrl)

        val readable = EmailPrivacyEngine.htmlToReadableText(html)
        assertTrue(readable.contains("Hello"))
        assertTrue(readable.contains("[Blocked remote image]"))
    }

    @Test
    fun evaluatesEditableEmailFilters() {
        val msg = EmailMessage(
            id = "m1",
            accountId = "acc1",
            folder = MailFolder.INBOX,
            fromAddress = "Alice <alice@example.org>",
            toAddress = "me@krillion.local",
            subject = "Quarterly Report",
            rawBody = "<p>See attached</p><img src=\"https://beacon.test/p.gif\" width=\"1\" height=\"1\" />",
            timestampMillis = 12345L,
            isRead = false,
            isStarred = true,
            tags = listOf("work"),
            attachments = listOf("report.pdf"),
        )
        assertTrue(EmailFilterEngine.matches(msg, KrillionFilterItem("f1", "Unread", "state:unread")))
        assertTrue(EmailFilterEngine.matches(msg, KrillionFilterItem("f2", "Starred", "tag:starred")))
        assertTrue(EmailFilterEngine.matches(msg, KrillionFilterItem("f3", "Attach", "has_attach:true")))
        assertTrue(EmailFilterEngine.matches(msg, KrillionFilterItem("f4", "Trackers", "trackers:true")))
        assertTrue(EmailFilterEngine.matches(msg, KrillionFilterItem("f5", "From Alice", "from:alice")))
        assertFalse(EmailFilterEngine.matches(msg, KrillionFilterItem("f6", "Read", "state:read")))
    }

    @Test
    fun redactsPasswordsOnSafeBackupAndParsesImapFetch() {
        val db = EmailDatabase(
            accounts = listOf(
                MailAccount(
                    id = "a1",
                    displayName = "Work",
                    emailAddress = "user@example.org",
                    imapHost = "imap.example.org",
                    smtpHost = "smtp.example.org",
                    username = "user@example.org",
                    password = "super-secret-password",
                    oauthAccessToken = "oauth-secret-token",
                ),
            ),
        )
        val safeJson = EmailJsonCodec.encode(db, redactSecrets = true)
        assertFalse(safeJson.contains("super-secret-password"))
        assertFalse(safeJson.contains("oauth-secret-token"))
        val decoded = EmailJsonCodec.decode(safeJson)
        assertNotNull(decoded)
        assertEquals("", decoded?.accounts?.firstOrNull()?.password)
        assertEquals("", decoded?.accounts?.firstOrNull()?.oauthAccessToken)
        assertEquals("imap.example.org", decoded?.accounts?.firstOrNull()?.imapHost)

        val parsed = DirectMailClient.parseImapFetchLines(
            accountId = "a1",
            lines = listOf(
                "* 1 FETCH (FLAGS (\\Seen \\Flagged) BODY[HEADER.FIELDS (FROM TO SUBJECT DATE MESSAGE-ID LIST-UNSUBSCRIBE)] {120}",
                "From: Bob <bob@example.org>",
                "To: user@example.org",
                "Subject: Test IMAP",
                "Message-ID: <msg-1@example.org>",
                "List-Unsubscribe: <https://example.org/unsub?u=1>, <mailto:unsub@example.org>",
                "",
                "Hello from raw socket!",
                ")",
                "A3 OK Fetch completed",
            ),
        )
        assertEquals(1, parsed.size)
        assertEquals("Test IMAP", parsed.first().subject)
        assertTrue(parsed.first().isRead)
        assertTrue(parsed.first().isStarred)
        assertTrue(parsed.first().rawBody.contains("Hello from raw socket!"))
        assertEquals("https://example.org/unsub?u=1", parsed.first().unsubscribeUrl)
        assertEquals("unsub@example.org", parsed.first().unsubscribeMailto)
    }

    @Test
    fun extractCleanLinksRemovesTrackingParamsAndDeduplicates() {
        val raw = """
            Check https://example.org/a?utm_source=news&id=1 and https://example.org/a?utm_source=news&id=1
            plus https://example.com/b?fbclid=xyz
        """.trimIndent()
        val links = EmailPrivacyEngine.extractCleanLinks(raw, stripTrackers = true)
        assertEquals(2, links.size)
        assertTrue(links.any { it == "https://example.org/a?id=1" })
        assertTrue(links.any { it == "https://example.com/b" })
    }

    @Test
    fun jsonCodecPreservesSecretsWhenRedactionDisabled() {
        val db = EmailDatabase(
            accounts = listOf(
                MailAccount(
                    id = "a1",
                    displayName = "Personal",
                    emailAddress = "me@example.org",
                    imapHost = "imap.example.org",
                    smtpHost = "smtp.example.org",
                    username = "me@example.org",
                    password = "app-password-123",
                ),
            ),
        )
        val rawJson = EmailJsonCodec.encode(db, redactSecrets = false)
        val decoded = EmailJsonCodec.decode(rawJson)
        assertEquals("app-password-123", decoded?.accounts?.firstOrNull()?.password)
    }

    @Test
    fun jsonCodecReturnsNullOnCorruptedData() {
        assertEquals(null, EmailJsonCodec.decode("[]"))
        assertEquals(null, EmailJsonCodec.decode(""))
        assertEquals(null, EmailJsonCodec.decode("   "))
    }

    @Test
    fun providerDirectoryAutoDetectsKnownAndCustomDomains() {
        val gmail = EmailProviderDirectory.resolveForEmail("alice@gmail.com")
        assertTrue(gmail.isAutoDetected)
        assertEquals("imap.gmail.com", gmail.imapHost)
        assertEquals(993, gmail.imapPort)
        assertTrue(gmail.profile.requiresAppPassword)

        val outlook = EmailProviderDirectory.resolveForEmail("bob@hotmail.com.br")
        assertTrue(outlook.isAutoDetected)
        assertEquals("outlook.office365.com", outlook.imapHost)
        assertEquals(587, outlook.smtpPort)
        assertFalse(outlook.smtpUseSsl)

        val uol = EmailProviderDirectory.resolveForEmail("carlos@uol.com.br")
        assertTrue(uol.isAutoDetected)
        assertEquals("imap.uol.com.br", uol.imapHost)

        val icloud = EmailProviderDirectory.resolveForEmail("diana@icloud.com")
        assertTrue(icloud.isAutoDetected)
        assertEquals("imap.mail.me.com", icloud.imapHost)

        val fastmail = EmailProviderDirectory.resolveForEmail("eve@fastmail.com")
        assertTrue(fastmail.isAutoDetected)
        assertEquals("imap.fastmail.com", fastmail.imapHost)

        val custom = EmailProviderDirectory.resolveForEmail("admin@minhaempresa.com.br")
        assertFalse(custom.isAutoDetected)
        assertTrue(custom.isGuessed)
        assertEquals("imap.minhaempresa.com.br", custom.imapHost)
        assertEquals("smtp.minhaempresa.com.br", custom.smtpHost)
    }

    @Test
    fun spamEngineHandlesBlocklistsTrustAndPhishingHeuristics() {
        val db = EmailDatabase(
            blockedSenders = listOf("spammer@bad.example"),
            blockedDomains = listOf("junkmail.test"),
            trustedSenders = listOf("vip@junkmail.test"),
            spamKeywords = listOf("secret scam phrase"),
            spamSensitivity = 1,
        )

        val blockedMsg = EmailMessage(
            id = "s1", accountId = "a1", folder = MailFolder.INBOX,
            fromAddress = "Bad <spammer@bad.example>", toAddress = "me@x.com",
            subject = "Hello", rawBody = "Normal text", timestampMillis = 1L,
        )
        assertTrue(EmailSpamEngine.evaluate(blockedMsg, db).isSpam)

        val blockedDomainMsg = blockedMsg.copy(id = "s2", fromAddress = "promo@news.junkmail.test")
        assertTrue(EmailSpamEngine.evaluate(blockedDomainMsg, db).isSpam)

        val trustedOverride = blockedMsg.copy(id = "s3", fromAddress = "VIP <vip@junkmail.test>")
        assertFalse(EmailSpamEngine.evaluate(trustedOverride, db).isSpam)

        val customKw = blockedMsg.copy(id = "s4", fromAddress = "ok@good.org", subject = "Has secret scam phrase")
        assertTrue(EmailSpamEngine.evaluate(customKw, db.copy(spamSensitivity = 2)).isSpam)

        val phishingSpoof = EmailMessage(
            id = "s5", accountId = "a1", folder = MailFolder.INBOX,
            fromAddress = "Nubank Seguranca <alerta@fake-bank-999.net>",
            toAddress = "me@x.com",
            subject = "CONTA BLOQUEADA!!!",
            rawBody = """<a href="http://192.168.1.9/login">https://nubank.com.br</a>""",
            timestampMillis = 2L,
        )
        val phishingEval = EmailSpamEngine.evaluate(phishingSpoof, db)
        assertTrue(phishingEval.isPhishingRisk)
        assertTrue(phishingEval.isSpam)

        val dangerousAttach = EmailMessage(
            id = "s6", accountId = "a1", folder = MailFolder.INBOX,
            fromAddress = "unknown@sender.org", toAddress = "me@x.com",
            subject = "Invoice", rawBody = "Open file",
            attachments = listOf("invoice.exe"), timestampMillis = 3L,
        )
        val attachEval = EmailSpamEngine.evaluate(dangerousAttach, db)
        assertTrue(attachEval.isPhishingRisk)
    }

    @Test
    fun subscriptionEngineGroupsNewslettersAndScopesByAccount() {
        val db = EmailDatabase(unsubscribedSenders = listOf("old@news.example"))
        val messages = listOf(
            EmailMessage(
                id = "n1", accountId = "accA", folder = MailFolder.INBOX,
                fromAddress = "Daily News <digest@news.example>", toAddress = "a@x.com",
                subject = "Edition 1", rawBody = "Read more https://news.example/1",
                timestampMillis = 100L, isRead = false,
                unsubscribeUrl = "https://news.example/unsub",
            ),
            EmailMessage(
                id = "n2", accountId = "accA", folder = MailFolder.INBOX,
                fromAddress = "Daily News <digest@news.example>", toAddress = "a@x.com",
                subject = "Edition 2", rawBody = "<a href=\"https://news.example/cancel\">Cancelar inscrição</a>",
                timestampMillis = 200L, isRead = true,
            ),
            EmailMessage(
                id = "n3", accountId = "accB", folder = MailFolder.INBOX,
                fromAddress = "Promo <promo@store.example>", toAddress = "b@x.com",
                subject = "Sale", rawBody = "https://store.example/unsubscribe?id=5",
                timestampMillis = 300L, isRead = false,
            ),
            EmailMessage(
                id = "n4", accountId = "accA", folder = MailFolder.TRASH,
                fromAddress = "TrashNews <trash@news.example>", toAddress = "a@x.com",
                subject = "Ignored", rawBody = "https://news.example/unsubscribe",
                timestampMillis = 400L,
            ),
        )
        val allGroups = EmailSubscriptionEngine.buildSubscriptions(messages, ALL_ACCOUNTS_SCOPE, db)
        assertEquals(2, allGroups.size)
        assertEquals("digest@news.example", allGroups.first().senderEmail)
        assertEquals(2, allGroups.first().messageCount)
        assertEquals(1, allGroups.first().unreadCount)

        val scopedA = EmailSubscriptionEngine.buildSubscriptions(messages, "accA", db)
        assertEquals(1, scopedA.size)
        assertEquals("digest@news.example", scopedA.first().senderEmail)

        val scopedB = EmailSubscriptionEngine.buildSubscriptions(messages, "accB", db)
        assertEquals(1, scopedB.size)
        assertEquals("promo@store.example", scopedB.first().senderEmail)
        assertEquals("https://store.example/unsubscribe?id=5", scopedB.first().unsubscribeUrl)
    }

    @Test
    fun privacyEngineStrictModeAndMismatchedLinkDetection() {
        val messy = "https://example.com/p?id=10&utm_medium=email&si=abc&trk=xyz&hsa_cam=9&pk_source=mail"
        assertEquals(
            "https://example.com/p?id=10&si=abc&trk=xyz&hsa_cam=9&pk_source=mail",
            EmailPrivacyEngine.cleanTrackingUrl(messy, strict = false),
        )
        assertEquals(
            "https://example.com/p?id=10",
            EmailPrivacyEngine.cleanTrackingUrl(messy, strict = true),
        )
        assertEquals(5, EmailPrivacyEngine.countStrippedParams(messy, strict = true))
        assertTrue(EmailPrivacyEngine.isIpAddressUrl("http://198.51.100.42/login"))
        assertFalse(EmailPrivacyEngine.isIpAddressUrl("https://example.com/login"))

        val spoofHtml = """<a href="https://evil.example/steal">https://paypal.com</a>"""
        val mismatches = EmailPrivacyEngine.detectMismatchedLinks(spoofHtml)
        assertEquals(1, mismatches.size)
        assertEquals("paypal.com", mismatches.first().first)
        assertEquals("evil.example", mismatches.first().second)
    }

    @Test
    fun jsonCodecRoundTripsAllNewSpamAndPrivacyFields() {
        val db = EmailDatabase(
            blockRemoteImages = false,
            autoStripUrlTrackers = true,
            stripTrackingParamsStrict = false,
            preferPlainText = true,
            phishingWarnings = false,
            confirmExternalLinks = false,
            blockReadReceipts = false,
            minimalOutgoingHeaders = false,
            autoFilterSpam = false,
            spamSensitivity = 2,
            blockedSenders = listOf("a@spam.test"),
            blockedDomains = listOf("spam.test"),
            trustedSenders = listOf("ok@friend.test"),
            spamKeywords = listOf("jackpot"),
            unsubscribedSenders = listOf("news@list.test"),
            accounts = listOf(
                MailAccount(
                    id = "acc1",
                    displayName = "Main",
                    emailAddress = "me@gmail.com",
                    imapHost = "imap.gmail.com",
                    smtpHost = "smtp.gmail.com",
                    username = "me@gmail.com",
                    password = "pw",
                    notificationsEnabled = false,
                    lastSyncedMillis = 999999L,
                ),
            ),
            messages = listOf(
                EmailMessage(
                    id = "m1",
                    accountId = "acc1",
                    folder = MailFolder.SPAM,
                    fromAddress = "a@spam.test",
                    toAddress = "me@gmail.com",
                    subject = "Win",
                    rawBody = "Body",
                    timestampMillis = 1234L,
                    unsubscribeUrl = "https://list.test/u",
                    unsubscribeMailto = "u@list.test",
                ),
            ),
        )
        val encoded = EmailJsonCodec.encode(db, redactSecrets = false)
        val decoded = EmailJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(false, decoded?.blockRemoteImages)
        assertEquals(false, decoded?.stripTrackingParamsStrict)
        assertEquals(true, decoded?.preferPlainText)
        assertEquals(false, decoded?.phishingWarnings)
        assertEquals(false, decoded?.confirmExternalLinks)
        assertEquals(false, decoded?.blockReadReceipts)
        assertEquals(false, decoded?.minimalOutgoingHeaders)
        assertEquals(false, decoded?.autoFilterSpam)
        assertEquals(2, decoded?.spamSensitivity)
        assertEquals(listOf("a@spam.test"), decoded?.blockedSenders)
        assertEquals(listOf("spam.test"), decoded?.blockedDomains)
        assertEquals(listOf("ok@friend.test"), decoded?.trustedSenders)
        assertEquals(listOf("jackpot"), decoded?.spamKeywords)
        assertEquals(listOf("news@list.test"), decoded?.unsubscribedSenders)
        assertEquals(false, decoded?.accounts?.first()?.notificationsEnabled)
        assertEquals(999999L, decoded?.accounts?.first()?.lastSyncedMillis)
        assertEquals(MailFolder.SPAM, decoded?.messages?.first()?.folder)
        assertEquals("https://list.test/u", decoded?.messages?.first()?.unsubscribeUrl)
        assertEquals("u@list.test", decoded?.messages?.first()?.unsubscribeMailto)
    }
}
