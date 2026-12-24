package com.krillion.phone.model

import com.krillion.core.common.KrillionFilterItem

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    UNKNOWN,
}

enum class BlockRuleKind {
    EXACT,
    WILDCARD,
    REGEX,
}

data class CallLogEntry(
    val id: String,
    val number: String,
    val cachedName: String,
    val direction: CallDirection,
    val dateMillis: Long,
    val durationSec: Long,
    val simLabel: String = "",
)

data class DialContactEntry(
    val name: String,
    val number: String,
)

data class CallBlockRule(
    val id: String,
    val pattern: String,
    val kind: BlockRuleKind,
    val label: String,
    val enabled: Boolean = true,
)

data class SpeedDialSlot(
    val digit: Int,
    val label: String,
    val number: String,
)

data class SpamBlockSuggestion(
    val number: String,
    val normalizedKey: String,
    val displayName: String,
    val rejectedCount: Int,
    val missedCount: Int,
    val totalCalls: Int,
    val answeredCount: Int,
    val lastCallMillis: Long,
    val isSavedContact: Boolean,
    val suggestedPrefix: String? = null,
    val score: Int = 0,
)

data class PhoneDatabase(
    val filters: List<KrillionFilterItem> = defaultPhoneFilters(),
    val blockRules: List<CallBlockRule> = emptyList(),
    val blockUnknownNumbers: Boolean = false,
    val speedDials: List<SpeedDialSlot> = emptyList(),
    val dismissedSpamNumbers: List<String> = emptyList(),
)

/**
 * Filtros editáveis padrão para registro de chamadas.
 */
fun defaultPhoneFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "missed", label = "Missed", rule = "type:missed"),
    KrillionFilterItem(id = "incoming", label = "Incoming", rule = "type:incoming"),
    KrillionFilterItem(id = "outgoing", label = "Outgoing", rule = "type:outgoing"),
    KrillionFilterItem(id = "blocked", label = "Blocked", rule = "state:blocked"),
    KrillionFilterItem(id = "long", label = ">5 min", rule = "dur_min:>5"),
    KrillionFilterItem(id = "unknown", label = "Unknown", rule = "unknown:true"),
)
