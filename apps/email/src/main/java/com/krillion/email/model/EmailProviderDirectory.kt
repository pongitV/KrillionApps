package com.krillion.email.model

data class MailProviderProfile(
    val id: String,
    val name: String,
    val domains: List<String>,
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val smtpUseSsl: Boolean,
    val requiresAppPassword: Boolean = false,
    val appPasswordHelpUrl: String = "",
)

data class ResolvedProviderConfig(
    val profile: MailProviderProfile,
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val smtpUseSsl: Boolean,
    val isAutoDetected: Boolean,
    val isGuessed: Boolean,
)

object EmailProviderDirectory {
    val profiles: List<MailProviderProfile> = listOf(
        MailProviderProfile(
            id = "gmail",
            name = "Gmail",
            domains = listOf("gmail.com", "googlemail.com"),
            imapHost = "imap.gmail.com",
            imapPort = 993,
            smtpHost = "smtp.gmail.com",
            smtpPort = 465,
            smtpUseSsl = true,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://myaccount.google.com/apppasswords",
        ),
        MailProviderProfile(
            id = "outlook",
            name = "Outlook / Hotmail",
            domains = listOf("outlook.com", "outlook.com.br", "hotmail.com", "hotmail.com.br", "live.com", "msn.com"),
            imapHost = "outlook.office365.com",
            imapPort = 993,
            smtpHost = "smtp.office365.com",
            smtpPort = 587,
            smtpUseSsl = false,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://account.microsoft.com/security",
        ),
        MailProviderProfile(
            id = "yahoo",
            name = "Yahoo Mail",
            domains = listOf("yahoo.com", "yahoo.com.br", "ymail.com"),
            imapHost = "imap.mail.yahoo.com",
            imapPort = 993,
            smtpHost = "smtp.mail.yahoo.com",
            smtpPort = 465,
            smtpUseSsl = true,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://login.yahoo.com/myaccount/security/app-password",
        ),
        MailProviderProfile(
            id = "icloud",
            name = "iCloud Mail",
            domains = listOf("icloud.com", "me.com", "mac.com"),
            imapHost = "imap.mail.me.com",
            imapPort = 993,
            smtpHost = "smtp.mail.me.com",
            smtpPort = 587,
            smtpUseSsl = false,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://account.apple.com/account/manage",
        ),
        MailProviderProfile(
            id = "uol",
            name = "UOL Mail",
            domains = listOf("uol.com.br"),
            imapHost = "imap.uol.com.br",
            imapPort = 993,
            smtpHost = "smtps.uol.com.br",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
        MailProviderProfile(
            id = "bol",
            name = "BOL Mail",
            domains = listOf("bol.com.br"),
            imapHost = "imap.bol.com.br",
            imapPort = 993,
            smtpHost = "smtps.bol.com.br",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
        MailProviderProfile(
            id = "terra",
            name = "Terra Mail",
            domains = listOf("terra.com.br"),
            imapHost = "imap.terra.com.br",
            imapPort = 993,
            smtpHost = "smtp.terra.com.br",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
        MailProviderProfile(
            id = "globo",
            name = "Globo Mail",
            domains = listOf("globo.com", "globomail.com"),
            imapHost = "imap.globo.com",
            imapPort = 993,
            smtpHost = "smtp.globo.com",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
        MailProviderProfile(
            id = "zoho",
            name = "Zoho Mail",
            domains = listOf("zoho.com", "zohomail.com"),
            imapHost = "imap.zoho.com",
            imapPort = 993,
            smtpHost = "smtp.zoho.com",
            smtpPort = 465,
            smtpUseSsl = true,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://accounts.zoho.com/home#security/app_passwords",
        ),
        MailProviderProfile(
            id = "fastmail",
            name = "Fastmail",
            domains = listOf("fastmail.com", "fastmail.fm", "fastmail.org"),
            imapHost = "imap.fastmail.com",
            imapPort = 993,
            smtpHost = "smtp.fastmail.com",
            smtpPort = 465,
            smtpUseSsl = true,
            requiresAppPassword = true,
            appPasswordHelpUrl = "https://app.fastmail.com/settings/security/apps",
        ),
        MailProviderProfile(
            id = "posteo",
            name = "Posteo",
            domains = listOf("posteo.de", "posteo.net", "posteo.org"),
            imapHost = "posteo.de",
            imapPort = 993,
            smtpHost = "posteo.de",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
        MailProviderProfile(
            id = "disroot",
            name = "Disroot",
            domains = listOf("disroot.org"),
            imapHost = "disroot.org",
            imapPort = 993,
            smtpHost = "disroot.org",
            smtpPort = 587,
            smtpUseSsl = false,
        ),
        MailProviderProfile(
            id = "gmx",
            name = "GMX",
            domains = listOf("gmx.com", "gmx.de", "gmx.net"),
            imapHost = "imap.gmx.com",
            imapPort = 993,
            smtpHost = "mail.gmx.com",
            smtpPort = 587,
            smtpUseSsl = false,
        ),
        MailProviderProfile(
            id = "proton_bridge",
            name = "Proton Bridge",
            domains = listOf("proton.me", "protonmail.com", "pm.me"),
            imapHost = "127.0.0.1",
            imapPort = 1143,
            smtpHost = "127.0.0.1",
            smtpPort = 1025,
            smtpUseSsl = false,
        ),
        MailProviderProfile(
            id = "custom",
            name = "Custom IMAP / SMTP",
            domains = emptyList(),
            imapHost = "",
            imapPort = 993,
            smtpHost = "",
            smtpPort = 465,
            smtpUseSsl = true,
        ),
    )

    val customProfile: MailProviderProfile get() = profiles.last()

    fun findById(id: String): MailProviderProfile =
        profiles.firstOrNull { it.id == id } ?: customProfile

    fun resolveForEmail(email: String): ResolvedProviderConfig {
        val domain = email.trim().lowercase().substringAfter('@', "").substringBefore(' ').trim()
        if (domain.isBlank() || !domain.contains('.')) {
            return ResolvedProviderConfig(
                profile = customProfile,
                imapHost = "",
                imapPort = 993,
                smtpHost = "",
                smtpPort = 465,
                smtpUseSsl = true,
                isAutoDetected = false,
                isGuessed = false,
            )
        }
        val matched = profiles.firstOrNull { profile ->
            profile.domains.any { it.equals(domain, ignoreCase = true) }
        }
        if (matched != null) {
            return ResolvedProviderConfig(
                profile = matched,
                imapHost = matched.imapHost,
                imapPort = matched.imapPort,
                smtpHost = matched.smtpHost,
                smtpPort = matched.smtpPort,
                smtpUseSsl = matched.smtpUseSsl,
                isAutoDetected = true,
                isGuessed = false,
            )
        }
        return ResolvedProviderConfig(
            profile = customProfile,
            imapHost = "imap.$domain",
            imapPort = 993,
            smtpHost = "smtp.$domain",
            smtpPort = 465,
            smtpUseSsl = true,
            isAutoDetected = false,
            isGuessed = true,
        )
    }

    fun providerBadgeForAccount(account: MailAccount): String {
        val byHost = profiles.firstOrNull { profile ->
            profile.imapHost.isNotBlank() && profile.imapHost.equals(account.imapHost, ignoreCase = true)
        }
        if (byHost != null) return byHost.name
        val byDomain = resolveForEmail(account.emailAddress.ifBlank { account.username })
        if (byDomain.isAutoDetected) return byDomain.profile.name
        return "IMAP"
    }

    fun quickSelectProfiles(): List<MailProviderProfile> = listOf(
        findById("gmail"),
        findById("outlook"),
        findById("icloud"),
        findById("yahoo"),
        findById("uol"),
        findById("fastmail"),
        findById("posteo"),
        findById("custom"),
    )
}
