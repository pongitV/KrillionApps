package com.krillion.phone.model

/**
 * Avaliador offline de bloqueio por correspondência exata, curinga (`*`) ou expressão regular (Regex),
 * além de detecção automática de spam a partir dos números mais recusados no histórico.
 */
object CallBlockerEngine {
    /**
     * Normaliza o número mantendo até os últimos 10 dígitos para agrupar variações com/sem DDI ou pontuação.
     */
    fun normalizeNumberKey(number: String): String {
        val digits = number.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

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

    /**
     * Analisa o histórico de chamadas e sugere números suspeitos de spam (mais recusados ou
     * insistentes sem atendimento), detectando também prefixos compartilhados de telemarketing.
     */
    fun suggestSpamBlockList(
        callLogs: List<CallLogEntry>,
        existingRules: List<CallBlockRule>,
        blockUnknownNumbers: Boolean,
        savedContactNumbers: Set<String> = emptySet(),
        dismissedKeys: Set<String> = emptySet(),
        maxResults: Int = 15,
    ): List<SpamBlockSuggestion> {
        val normalizedContacts = savedContactNumbers.map(::normalizeNumberKey).filter { it.isNotEmpty() }.toSet()
        val normalizedDismissed = dismissedKeys.map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        val grouped = callLogs
            .filter { it.number.isNotBlank() }
            .mapNotNull { entry ->
                val key = normalizeNumberKey(entry.number)
                if (key.isEmpty()) null else key to entry
            }
            .groupBy({ it.first }, { it.second })

        val candidates = mutableListOf<SpamBlockSuggestion>()
        for ((key, entries) in grouped) {
            if (key in normalizedDismissed) continue
            val sorted = entries.sortedByDescending { it.dateMillis }
            val latest = sorted.first()
            if (findMatchingRule(latest.number, existingRules, blockUnknownNumbers) != null) continue

            val cachedName = sorted.firstOrNull { it.cachedName.isNotBlank() }?.cachedName.orEmpty()
            val isSavedContact = key in normalizedContacts || cachedName.isNotBlank()

            val rejectedCount = entries.count {
                it.direction == CallDirection.REJECTED ||
                    (it.direction == CallDirection.INCOMING && it.durationSec == 0L)
            }
            val missedCount = entries.count { it.direction == CallDirection.MISSED }
            val answeredCount = entries.count {
                (it.direction == CallDirection.INCOMING && it.durationSec > 0L) ||
                    it.direction == CallDirection.OUTGOING
            }

            if (answeredCount >= rejectedCount + missedCount) continue
            if (answeredCount >= 2 && rejectedCount <= answeredCount) continue

            val eligible = (!isSavedContact && rejectedCount >= 1) ||
                (isSavedContact && rejectedCount >= 2) ||
                (!isSavedContact && missedCount >= 3 && answeredCount == 0)
            if (!eligible) continue

            val score = (rejectedCount * 10) + (missedCount * 3) - (answeredCount * 8) + (if (!isSavedContact) 4 else 0)
            if (score <= 0) continue

            candidates += SpamBlockSuggestion(
                number = latest.number.trim(),
                normalizedKey = key,
                displayName = cachedName,
                rejectedCount = rejectedCount,
                missedCount = missedCount,
                totalCalls = entries.size,
                answeredCount = answeredCount,
                lastCallMillis = latest.dateMillis,
                isSavedContact = isSavedContact,
                suggestedPrefix = null,
                score = score,
            )
        }

        // Detecta prefixos comuns (mínimo 2 números desconhecidos com os mesmos dígitos iniciais)
        val prefixGroups = candidates
            .filter { !it.isSavedContact }
            .mapNotNull { cand ->
                val compactDigits = cand.number.filter { it.isDigit() }
                if (compactDigits.length >= 8) compactDigits.dropLast(4) to cand.normalizedKey else null
            }
            .groupBy({ it.first }, { it.second })
        val sharedPrefixes = prefixGroups.filterValues { it.distinct().size >= 2 }.keys

        val enriched = candidates.map { cand ->
            val compactDigits = cand.number.filter { it.isDigit() }
            val prefix = if (!cand.isSavedContact && compactDigits.length >= 8) {
                compactDigits.dropLast(4)
            } else {
                null
            }
            if (prefix != null && prefix in sharedPrefixes) {
                cand.copy(suggestedPrefix = "${prefix}*")
            } else {
                cand
            }
        }

        return enriched
            .sortedWith(
                compareByDescending<SpamBlockSuggestion> { it.score }
                    .thenByDescending { it.rejectedCount }
                    .thenByDescending { it.lastCallMillis },
            )
            .take(maxResults.coerceAtLeast(1))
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
