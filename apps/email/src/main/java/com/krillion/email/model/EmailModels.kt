package com.krillion.email.model

import com.krillion.core.common.KrillionFilterItem

enum class MailFolder {
    INBOX,
    SENT,
    DRAFTS,
    ARCHIVE,
    TRASH,
}

data class MailAccount(
    val id: String,
    val displayName: String,
    val emailAddress: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String,
    val smtpPort: Int = 465,
    val smtpUseSsl: Boolean = true,
    val username: String,
    val password: String,
    val oauthAccessToken: String = "",
    val signature: String = "Sent from Krillion Email",
)

data class MailProviderPreset(
    val id: String,
    val name: String,
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val smtpUseSsl: Boolean,
)

fun mailProviderPresets(): List<MailProviderPreset> = listOf(
    MailProviderPreset("fastmail", "Fastmail", "imap.fastmail.com", 993, "smtp.fastmail.com", 465, true),
    MailProviderPreset("posteo", "Posteo", "posteo.de", 993, "posteo.de", 465, true),
    MailProviderPreset("disroot", "Disroot", "disroot.org", 993, "disroot.org", 587, false),
    MailProviderPreset("gmail", "Gmail (App Password)", "imap.gmail.com", 993, "smtp.gmail.com", 465, true),
    MailProviderPreset("custom", "Custom IMAP / SMTP", "", 993, "", 465, true),
)

data class EmailMessage(
    val id: String,
    val accountId: String,
    val folder: MailFolder = MailFolder.INBOX,
    val fromAddress: String,
    val toAddress: String,
    val subject: String,
    val rawBody: String,
    val timestampMillis: Long,
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val tags: List<String> = emptyList(),
    val attachments: List<String> = emptyList(),
)

data class EmailDatabase(
    val filters: List<KrillionFilterItem> = defaultEmailFilters(),
    val blockRemoteImages: Boolean = true,
    val autoStripUrlTrackers: Boolean = true,
    val accounts: List<MailAccount> = emptyList(),
    val messages: List<EmailMessage> = defaultSampleEmails(),
)

/**
 * Filtros editáveis padrão da caixa de entrada do Krillion Email.
 */
fun defaultEmailFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "unread", label = "Unread", rule = "state:unread"),
    KrillionFilterItem(id = "starred", label = "Starred", rule = "tag:starred"),
    KrillionFilterItem(id = "attach", label = "Attachments", rule = "has_attach:true"),
    KrillionFilterItem(id = "trackers", label = "Trackers", rule = "trackers:true"),
    KrillionFilterItem(id = "work", label = "Work", rule = "tag:work"),
)

fun defaultSampleEmails(): List<EmailMessage> = listOf(
    EmailMessage(
        id = "welcome-krillion-mail",
        accountId = "local",
        folder = MailFolder.INBOX,
        fromAddress = "Krillion Suite <noreply@krillion.local>",
        toAddress = "you@krillion.local",
        subject = "Welcome to Krillion Email (Privacy Shield Active)",
        rawBody = """
            <p>Add any standard <b>IMAP/SMTP</b> mailbox in the Accounts tab.</p>
            <p>Remote tracking pixels are neutralized automatically before rendering. Example tracker below:</p>
            <img src="https://metrics.example.org/pixel?open=1" width="1" height="1" />
            <p>Clean link check: https://krillion.local/docs?page=mail&utm_source=newsletter&fbclid=xyz99</p>
        """.trimIndent(),
        timestampMillis = 1765929600000L,
        isRead = false,
        isStarred = true,
        tags = listOf("work"),
        attachments = listOf("privacy-checklist.txt"),
    ),
)
