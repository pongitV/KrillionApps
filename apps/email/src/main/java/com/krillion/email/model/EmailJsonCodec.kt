package com.krillion.email.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para contas IMAP/SMTP, preferências de privacidade, regras anti-spam, mensagens e filtros editáveis.
 */
object EmailJsonCodec {
    fun encode(db: EmailDatabase, redactSecrets: Boolean = false): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"blockRemoteImages\": ").append(db.blockRemoteImages)
        sb.append(",\n  \"autoStripUrlTrackers\": ").append(db.autoStripUrlTrackers)
        sb.append(",\n  \"stripTrackingParamsStrict\": ").append(db.stripTrackingParamsStrict)
        sb.append(",\n  \"preferPlainText\": ").append(db.preferPlainText)
        sb.append(",\n  \"phishingWarnings\": ").append(db.phishingWarnings)
        sb.append(",\n  \"confirmExternalLinks\": ").append(db.confirmExternalLinks)
        sb.append(",\n  \"blockReadReceipts\": ").append(db.blockReadReceipts)
        sb.append(",\n  \"minimalOutgoingHeaders\": ").append(db.minimalOutgoingHeaders)
        sb.append(",\n  \"autoFilterSpam\": ").append(db.autoFilterSpam)
        sb.append(",\n  \"spamSensitivity\": ").append(db.spamSensitivity)
        sb.append(",\n  \"blockedSenders\": "); KrillionJson.appendStringList(sb, db.blockedSenders)
        sb.append(",\n  \"blockedDomains\": "); KrillionJson.appendStringList(sb, db.blockedDomains)
        sb.append(",\n  \"trustedSenders\": "); KrillionJson.appendStringList(sb, db.trustedSenders)
        sb.append(",\n  \"spamKeywords\": "); KrillionJson.appendStringList(sb, db.spamKeywords)
        sb.append(",\n  \"unsubscribedSenders\": "); KrillionJson.appendStringList(sb, db.unsubscribedSenders)
        sb.append(",\n  \"filters\": "); KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"accounts\": [\n")
        db.accounts.forEachIndexed { idx, a ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, a.id)
            sb.append(", \"displayName\": "); KrillionJson.appendQuoted(sb, a.displayName)
            sb.append(", \"emailAddress\": "); KrillionJson.appendQuoted(sb, a.emailAddress)
            sb.append(", \"imapHost\": "); KrillionJson.appendQuoted(sb, a.imapHost)
            sb.append(", \"imapPort\": ").append(a.imapPort)
            sb.append(", \"smtpHost\": "); KrillionJson.appendQuoted(sb, a.smtpHost)
            sb.append(", \"smtpPort\": ").append(a.smtpPort)
            sb.append(", \"smtpUseSsl\": ").append(a.smtpUseSsl)
            sb.append(", \"username\": "); KrillionJson.appendQuoted(sb, a.username)
            sb.append(", \"password\": "); KrillionJson.appendQuoted(sb, if (redactSecrets) "" else a.password)
            sb.append(", \"oauthAccessToken\": "); KrillionJson.appendQuoted(sb, if (redactSecrets) "" else a.oauthAccessToken)
            sb.append(", \"signature\": "); KrillionJson.appendQuoted(sb, a.signature)
            sb.append(", \"notificationsEnabled\": ").append(a.notificationsEnabled)
            sb.append(", \"lastSyncedMillis\": ").append(a.lastSyncedMillis)
            sb.append('}')
        }
        sb.append("\n  ],\n  \"messages\": [\n")
        db.messages.forEachIndexed { idx, m ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, m.id)
            sb.append(", \"accountId\": "); KrillionJson.appendQuoted(sb, m.accountId)
            sb.append(", \"folder\": "); KrillionJson.appendQuoted(sb, m.folder.name)
            sb.append(", \"fromAddress\": "); KrillionJson.appendQuoted(sb, m.fromAddress)
            sb.append(", \"toAddress\": "); KrillionJson.appendQuoted(sb, m.toAddress)
            sb.append(", \"subject\": "); KrillionJson.appendQuoted(sb, m.subject)
            sb.append(", \"rawBody\": "); KrillionJson.appendQuoted(sb, m.rawBody)
            sb.append(", \"timestampMillis\": ").append(m.timestampMillis)
            sb.append(", \"isRead\": ").append(m.isRead)
            sb.append(", \"isStarred\": ").append(m.isStarred)
            sb.append(", \"tags\": "); KrillionJson.appendStringList(sb, m.tags)
            sb.append(", \"attachments\": "); KrillionJson.appendStringList(sb, m.attachments)
            sb.append(", \"unsubscribeUrl\": "); KrillionJson.appendQuoted(sb, m.unsubscribeUrl)
            sb.append(", \"unsubscribeMailto\": "); KrillionJson.appendQuoted(sb, m.unsubscribeMailto)
            sb.append('}')
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    fun decode(raw: String): EmailDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultEmailFilters() }
            val accounts = (root["accounts"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MailAccount(
                    id = id,
                    displayName = (o["displayName"] as? String).orEmpty(),
                    emailAddress = (o["emailAddress"] as? String).orEmpty(),
                    imapHost = (o["imapHost"] as? String).orEmpty(),
                    imapPort = (o["imapPort"] as? Number)?.toInt() ?: 993,
                    smtpHost = (o["smtpHost"] as? String).orEmpty(),
                    smtpPort = (o["smtpPort"] as? Number)?.toInt() ?: 465,
                    smtpUseSsl = (o["smtpUseSsl"] as? Boolean) ?: true,
                    username = (o["username"] as? String).orEmpty(),
                    password = (o["password"] as? String).orEmpty(),
                    oauthAccessToken = (o["oauthAccessToken"] as? String).orEmpty(),
                    signature = (o["signature"] as? String).orEmpty(),
                    notificationsEnabled = (o["notificationsEnabled"] as? Boolean) ?: true,
                    lastSyncedMillis = (o["lastSyncedMillis"] as? Number)?.toLong() ?: 0L,
                )
            }.orEmpty()
            val messages = (root["messages"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val folder = runCatching { MailFolder.valueOf((o["folder"] as? String).orEmpty()) }
                    .getOrDefault(MailFolder.INBOX)
                EmailMessage(
                    id = id,
                    accountId = (o["accountId"] as? String).orEmpty(),
                    folder = folder,
                    fromAddress = (o["fromAddress"] as? String).orEmpty(),
                    toAddress = (o["toAddress"] as? String).orEmpty(),
                    subject = (o["subject"] as? String).orEmpty(),
                    rawBody = (o["rawBody"] as? String).orEmpty(),
                    timestampMillis = (o["timestampMillis"] as? Number)?.toLong() ?: 0L,
                    isRead = (o["isRead"] as? Boolean) ?: false,
                    isStarred = (o["isStarred"] as? Boolean) ?: false,
                    tags = (o["tags"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                    attachments = (o["attachments"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                    unsubscribeUrl = (o["unsubscribeUrl"] as? String).orEmpty(),
                    unsubscribeMailto = (o["unsubscribeMailto"] as? String).orEmpty(),
                )
            }.orEmpty()
            EmailDatabase(
                filters = filters,
                blockRemoteImages = (root["blockRemoteImages"] as? Boolean) ?: true,
                autoStripUrlTrackers = (root["autoStripUrlTrackers"] as? Boolean) ?: true,
                stripTrackingParamsStrict = (root["stripTrackingParamsStrict"] as? Boolean) ?: true,
                preferPlainText = (root["preferPlainText"] as? Boolean) ?: false,
                phishingWarnings = (root["phishingWarnings"] as? Boolean) ?: true,
                confirmExternalLinks = (root["confirmExternalLinks"] as? Boolean) ?: true,
                blockReadReceipts = (root["blockReadReceipts"] as? Boolean) ?: true,
                minimalOutgoingHeaders = (root["minimalOutgoingHeaders"] as? Boolean) ?: true,
                autoFilterSpam = (root["autoFilterSpam"] as? Boolean) ?: true,
                spamSensitivity = ((root["spamSensitivity"] as? Number)?.toInt() ?: 1).coerceIn(0, 2),
                blockedSenders = (root["blockedSenders"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                blockedDomains = (root["blockedDomains"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                trustedSenders = (root["trustedSenders"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                spamKeywords = (root["spamKeywords"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                unsubscribedSenders = (root["unsubscribedSenders"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                accounts = accounts,
                messages = messages,
            )
        }.getOrNull()
    }
}
