package com.krillion.email

import com.krillion.core.common.KrillionFilterItem
import com.krillion.email.data.DirectMailClient
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailFilterEngine
import com.krillion.email.model.EmailJsonCodec
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailPrivacyEngine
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
                ),
            ),
        )
        val safeJson = EmailJsonCodec.encode(db, redactSecrets = true)
        assertFalse(safeJson.contains("super-secret-password"))
        val decoded = EmailJsonCodec.decode(safeJson)
        assertNotNull(decoded)
        assertEquals("", decoded?.accounts?.firstOrNull()?.password)
        assertEquals("imap.example.org", decoded?.accounts?.firstOrNull()?.imapHost)

        val parsed = DirectMailClient.parseImapFetchLines(
            accountId = "a1",
            lines = listOf(
                "* 1 FETCH (FLAGS (\\Seen \\Flagged) BODY[HEADER.FIELDS (FROM TO SUBJECT DATE MESSAGE-ID)] {88}",
                "From: Bob <bob@example.org>",
                "To: user@example.org",
                "Subject: Test IMAP",
                "Message-ID: <msg-1@example.org>",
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
}
