package com.krillion.phone.model

/**
 * Avaliador offline de bloqueio por correspondência exata, curinga (`*`) ou expressão regular (Regex).
 */
object CallBlockerEngine {
    fun findMatchingRule(
        number: String,
        rules: List<CallBlockRule>,
        blockUnknownNumbers: Boolean,
    ): CallBlockRule? {
        val clean = number.trim()
        if (blockUnknownNumbers && (clean.isBlank() || clean.equals("unknown", ignoreCase = true) || clean.equals("private", ignoreCase = true))) {
            return CallBlockRule(
                id = "__unknown__",
                pattern = "unknown",
                kind = BlockRuleKind.EXACT,
                label = "Unknown / Hidden",
            )
        }
        val compact = clean.filter { it.isDigit() || it == '+' }
        return rules.firstOrNull { rule ->
            rule.enabled && matchesRule(clean, compact, rule)
        }
    }

    private fun matchesRule(raw: String, compact: String, rule: CallBlockRule): Boolean {
        val p = rule.pattern.trim()
        if (p.isEmpty()) return false
        return when (rule.kind) {
            BlockRuleKind.EXACT -> raw.equals(p, ignoreCase = true) || compact == p.filter { it.isDigit() || it == '+' }
            BlockRuleKind.WILDCARD -> {
                val regexStr = buildString {
                    append('^')
                    for (ch in p) {
                        when (ch) {
                            '*' -> append(".*")
                            '?' -> append('.')
                            else -> append(Regex.escape(ch.toString()))
                        }
                    }
                    append('$')
                }
                val r = runCatching { Regex(regexStr, RegexOption.IGNORE_CASE) }.getOrNull() ?: return false
                r.matches(raw) || r.matches(compact)
            }
            BlockRuleKind.REGEX -> {
                val r = runCatching { Regex(p) }.getOrNull() ?: return false
                r.containsMatchIn(raw) || r.containsMatchIn(compact)
            }
        }
    }
}
