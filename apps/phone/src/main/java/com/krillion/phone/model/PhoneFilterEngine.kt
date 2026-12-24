package com.krillion.phone.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Motor puro de filtros editáveis para registro de chamadas.
 */
object PhoneFilterEngine {
    fun matches(
        entry: CallLogEntry,
        isBlocked: Boolean,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.any { token ->
            when {
                token == "type:missed" -> entry.direction == CallDirection.MISSED
                token == "type:rejected" -> entry.direction == CallDirection.REJECTED
                token == "type:incoming" -> entry.direction == CallDirection.INCOMING
                token == "type:outgoing" -> entry.direction == CallDirection.OUTGOING
                token == "state:blocked" -> isBlocked || entry.direction == CallDirection.BLOCKED
                token.startsWith("dur_min:>") -> {
                    val min = token.removePrefix("dur_min:>").toLongOrNull() ?: 0L
                    entry.durationSec >= min * 60L
                }
                token == "unknown:true" -> entry.cachedName.isBlank()
                else -> entry.number.lowercase().contains(token) ||
                    entry.cachedName.lowercase().contains(token) ||
                    entry.simLabel.lowercase().contains(token)
            }
        }
    }
}
