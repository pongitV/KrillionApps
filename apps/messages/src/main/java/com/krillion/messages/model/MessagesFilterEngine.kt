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
        folderName: String? = null,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.any { token ->
            when {
                token == "state:unread" -> thread.unreadCount > 0 && !isArchived && !isSpam
                token == "otp:true" -> thread.detectedOtp != null
                token == "tag:pinned" -> isPinned
                token == "has_link:true" -> OtpAndSpamEngine.hasUrl(thread.lastBody)
                token == "state:spam" -> isSpam
                token == "state:archived" -> isArchived
                token.startsWith("folder:") -> {
                    val target = token.removePrefix("folder:").trim()
                    target.isNotEmpty() && folderName?.trim()?.lowercase() == target
                }
                else -> thread.displayName.lowercase().contains(token) ||
                    thread.address.lowercase().contains(token) ||
                    thread.lastBody.lowercase().contains(token)
            }
        }
    }

    /**
     * Filtra contatos por nome ou dígitos de telefone (ignorando espaços e pontuação).
     */
    fun filterContacts(contacts: List<SmsContactOption>, query: String): List<SmsContactOption> {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return contacts
        val queryDigits = clean.filter { it.isDigit() }
        return contacts.filter { contact ->
            val nameMatch = contact.name.lowercase().contains(clean)
            val rawMatch = contact.number.lowercase().contains(clean)
            val digitsMatch = queryDigits.isNotEmpty() &&
                contact.number.filter { it.isDigit() }.contains(queryDigits)
            nameMatch || rawMatch || digitsMatch
        }
    }
}
