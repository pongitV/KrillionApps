package com.krillion.phone.model

import java.util.UUID

// Importa listas offline de bloqueio de spam (.txt ou .csv) ignorando comentários e duplicados
object SpamListCodec {
    fun parseSpamBlocklist(raw: String): List<CallBlockRule> {
        val seen = mutableSetOf<String>()
        val result = mutableListOf<CallBlockRule>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val parts = trimmed.split(',', ';')
            val pattern = parts[0].trim()
            if (pattern.isEmpty()) return@forEach
            val label = parts.getOrNull(1)?.trim().orEmpty().ifBlank { pattern }
            val kind = when {
                pattern.startsWith("^") || pattern.contains("\\d") || pattern.contains("[") -> BlockRuleKind.REGEX
                pattern.contains("*") -> BlockRuleKind.WILDCARD
                else -> BlockRuleKind.EXACT
            }
            val key = "${kind.name}:$pattern"
            if (seen.add(key)) {
                result.add(
                    CallBlockRule(
                        id = UUID.randomUUID().toString(),
                        pattern = pattern,
                        kind = kind,
                        label = label,
                        enabled = true,
                    ),
                )
            }
        }
        return result
    }
}
