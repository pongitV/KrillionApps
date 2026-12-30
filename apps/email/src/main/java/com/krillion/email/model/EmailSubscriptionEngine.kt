package com.krillion.email.model

data class EmailSubscriptionGroup(
    val senderEmail: String,
    val senderDisplayName: String,
    val senderDomain: String,
    val accountIds: List<String>,
    val messageCount: Int,
    val unreadCount: Int,
    val latestTimestampMillis: Long,
    val latestSubject: String,
    val unsubscribeUrl: String,
    val unsubscribeMailto: String,
    val isUnsubscribed: Boolean,
    val isBlocked: Boolean,
)

/**
 * Extrator e agrupador offline de newsletters e inscrições de e-mail.
 */
object EmailSubscriptionEngine {
    private val URL_REGEX = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)
    private val ANCHOR_REGEX = Regex(
        """<a\b[^>]*href\s*=\s*["']?(https?://[^"'\s>]+)["']?[^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val UNSUB_URL_KEYWORDS = listOf(
        "unsubscribe", "optout", "opt-out", "descadastrar",
        "cancelar", "manage-preferences", "email-preferences",
    )
    private val BULK_LOCAL_PARTS = listOf(
        "noreply", "no-reply", "newsletter", "news", "digest",
        "marketing", "promo", "offers", "updates", "mailing",
    )

    fun extractUnsubscribeLinkFromBody(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        ANCHOR_REGEX.findAll(rawBody).forEach { match ->
            val href = match.groupValues[1].trimEnd('.', ',', ';')
            val anchorText = match.groupValues[2].replace(Regex("<[^>]+>"), "").lowercase()
            if (anchorText.contains("unsubscribe") ||
                anchorText.contains("cancelar inscrição") ||
                anchorText.contains("cancelar inscricao") ||
                anchorText.contains("descadastrar") ||
                anchorText.contains("opt out") ||
                anchorText.contains("opt-out")
            ) {
                return href
            }
        }
        URL_REGEX.findAll(rawBody).forEach { match ->
            val url = match.value.trimEnd('.', ',', ';')
            val lower = url.lowercase()
            if (UNSUB_URL_KEYWORDS.any { lower.contains(it) }) {
                return url
            }
        }
        return ""
    }

    fun isSubscriptionMessage(msg: EmailMessage): Boolean {
        if (msg.unsubscribeUrl.isNotBlank() || msg.unsubscribeMailto.isNotBlank()) return true
        if (extractUnsubscribeLinkFromBody(msg.rawBody).isNotBlank()) return true
        val senderEmail = EmailSpamEngine.extractSenderEmail(msg.fromAddress)
        val localPart = senderEmail.substringBefore('@')
        val looksBulk = BULK_LOCAL_PARTS.any { localPart.contains(it) }
        return looksBulk && URL_REGEX.containsMatchIn(msg.rawBody)
    }

    fun buildSubscriptions(
        messages: List<EmailMessage>,
        accountScope: String?,
        db: EmailDatabase,
    ): List<EmailSubscriptionGroup> {
        val scoped = messages.filter { msg ->
            msg.folder != MailFolder.SENT &&
                msg.folder != MailFolder.DRAFTS &&
                msg.folder != MailFolder.TRASH &&
                (accountScope == null || accountScope == ALL_ACCOUNTS_SCOPE || msg.accountId == accountScope) &&
                isSubscriptionMessage(msg)
        }
        return scoped
            .groupBy { EmailSpamEngine.extractSenderEmail(it.fromAddress).ifBlank { it.fromAddress.lowercase() } }
            .map { (senderEmail, group) ->
                val sorted = group.sortedByDescending { it.timestampMillis }
                val latest = sorted.first()
                val unsubUrl = sorted.firstNotNullOfOrNull {
                    it.unsubscribeUrl.ifBlank { extractUnsubscribeLinkFromBody(it.rawBody) }.takeIf(String::isNotBlank)
                }.orEmpty()
                val unsubMailto = sorted.firstNotNullOfOrNull { it.unsubscribeMailto.takeIf(String::isNotBlank) }.orEmpty()
                val domain = EmailSpamEngine.extractSenderDomain(latest.fromAddress)
                val isBlocked = db.blockedSenders.any { it.equals(senderEmail, ignoreCase = true) } ||
                    (domain.isNotEmpty() && db.blockedDomains.any {
                        val b = it.lowercase().removePrefix("@").trim()
                        b.isNotEmpty() && (domain == b || domain.endsWith(".$b"))
                    })
                EmailSubscriptionGroup(
                    senderEmail = senderEmail,
                    senderDisplayName = EmailSpamEngine.extractSenderDisplayName(latest.fromAddress),
                    senderDomain = domain,
                    accountIds = group.map { it.accountId }.distinct(),
                    messageCount = group.size,
                    unreadCount = group.count { !it.isRead },
                    latestTimestampMillis = latest.timestampMillis,
                    latestSubject = latest.subject,
                    unsubscribeUrl = unsubUrl,
                    unsubscribeMailto = unsubMailto,
                    isUnsubscribed = db.unsubscribedSenders.any { it.equals(senderEmail, ignoreCase = true) },
                    isBlocked = isBlocked,
                )
            }
            .sortedWith(compareByDescending<EmailSubscriptionGroup> { it.messageCount }.thenByDescending { it.latestTimestampMillis })
    }
}
