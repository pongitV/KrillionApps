package com.krillion.email.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Avaliador puro de filtros editáveis para mensagens de e-mail.
 */
object EmailFilterEngine {
    fun matches(message: EmailMessage, filter: KrillionFilterItem): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.any { token ->
            when {
                token == "state:unread" -> !message.isRead
                token == "state:read" -> message.isRead
                token == "has_attach:true" -> message.attachments.isNotEmpty()
                token == "trackers:true" -> EmailPrivacyEngine.detectTrackingPixels(message.rawBody).isNotEmpty()
                token == "spam:true" -> message.folder == MailFolder.SPAM
                token == "sub:true" -> EmailSubscriptionEngine.isSubscriptionMessage(message)
                token.startsWith("tag:") -> {
                    val tag = token.removePrefix("tag:").trim()
                    if (tag == "starred") {
                        message.isStarred || message.tags.any { it.equals("starred", ignoreCase = true) }
                    } else {
                        message.tags.any { it.equals(tag, ignoreCase = true) }
                    }
                }
                token.startsWith("from:") -> {
                    val q = token.removePrefix("from:").trim()
                    q.isNotEmpty() && message.fromAddress.lowercase().contains(q)
                }
                token.startsWith("account:") -> {
                    val q = token.removePrefix("account:").trim()
                    q.isNotEmpty() && message.accountId.lowercase() == q
                }
                token.startsWith("keyword:") -> {
                    val q = token.removePrefix("keyword:").trim()
                    q.isNotEmpty() && matchesText(message, q)
                }
                else -> matchesText(message, token)
            }
        }
    }

    private fun matchesText(message: EmailMessage, query: String): Boolean {
        return message.subject.lowercase().contains(query) ||
            message.fromAddress.lowercase().contains(query) ||
            message.toAddress.lowercase().contains(query) ||
            message.rawBody.lowercase().contains(query)
    }
}
