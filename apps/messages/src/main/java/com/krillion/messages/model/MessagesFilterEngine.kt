package com.krillion.messages.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Avaliador puro de filtros editáveis para conversas SMS no Krillion Messages.
 */
object MessagesFilterEngine {
    fun matches(
        thread: SmsThreadSummary,
        isPinned: Boolean,
        isArchived: Boolean,
        isSpam: Boolean,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.any { token ->
            when (token) {
                "state:unread" -> thread.unreadCount > 0 && !isArchived && !isSpam
                "otp:true" -> thread.detectedOtp != null
                "tag:pinned" -> isPinned
                "has_link:true" -> OtpAndSpamEngine.hasUrl(thread.lastBody)
                "state:spam" -> isSpam
                "state:archived" -> isArchived
                else -> thread.displayName.lowercase().contains(token) ||
                    thread.address.lowercase().contains(token) ||
                    thread.lastBody.lowercase().contains(token)
            }
        }
    }
}
