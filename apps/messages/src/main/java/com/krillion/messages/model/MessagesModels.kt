package com.krillion.messages.model

import com.krillion.core.common.KrillionFilterItem

data class SmsItem(
    val id: String,
    val threadId: Long,
    val address: String,
    val body: String,
    val dateMillis: Long,
    val isIncoming: Boolean,
    val isRead: Boolean,
)

data class SmsContactOption(
    val name: String,
    val number: String,
)

data class SmsThreadSummary(
    val threadId: Long,
    val address: String,
    val displayName: String,
    val lastBody: String,
    val lastDateMillis: Long,
    val unreadCount: Int,
    val messageCount: Int,
    val detectedOtp: String? = null,
)

data class SpamRuleItem(
    val id: String,
    val label: String,
    val pattern: String,
    val isRegex: Boolean = false,
    val enabled: Boolean = true,
)

data class ScheduledSmsItem(
    val id: String,
    val recipient: String,
    val body: String,
    val scheduledAtMillis: Long,
)

data class MessagesDatabase(
    val filters: List<KrillionFilterItem> = defaultMessagesFilters(),
    val pinnedAddresses: List<String> = emptyList(),
    val archivedThreads: List<Long> = emptyList(),
    val deletedThreadIds: List<Long> = emptyList(),
    val deletedAddresses: List<String> = emptyList(),
    val spamRules: List<SpamRuleItem> = emptyList(),
    val scheduledMessages: List<ScheduledSmsItem> = emptyList(),
    val quickTemplates: List<String> = listOf("On my way.", "I'll call you back soon.", "OK, thanks!"),
)

/**
 * Filtros editáveis padrão para caixa de entrada de SMS/MMS.
 */
fun defaultMessagesFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "unread", label = "Unread", rule = "state:unread"),
    KrillionFilterItem(id = "otp", label = "OTP / Codes", rule = "otp:true"),
    KrillionFilterItem(id = "pinned", label = "Pinned", rule = "tag:pinned"),
    KrillionFilterItem(id = "links", label = "Links", rule = "has_link:true"),
    KrillionFilterItem(id = "spam", label = "Spam", rule = "state:spam"),
    KrillionFilterItem(id = "archived", label = "Archived", rule = "state:archived"),
)
