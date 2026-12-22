package com.krillion.messages.model

/**
 * Motor offline para extração de códigos 2FA/OTP (EN/PT-BR), detecção de links e filtro anti-spam por texto/regex.
 */
object OtpAndSpamEngine {
    private val OTP_KEYWORD_REGEX = Regex(
        "(?i)\\b(?:code|c[oó]digo|otp|token|pin|verifica[cç][aã]o|confirma[cç][aã]o|senha|use|confirm)(?:\\s+(?:is|your|the|to|for|é|o|de|do|da|para|seu)|[:=\\-]|\\s){0,10}(?:G-)?(\\d{4,8})\\b",
    )
    private val PREFIX_DIGITS_OTP_REGEX = Regex(
        "(?i)\\b(\\d{4,8})\\b[\\s\\w]{0,18}(?:is your|é o seu|codigo|c[oó]digo|otp|verification)",
    )
    private val URL_REGEX = Regex("(?i)(https?://|www\\.)\\S+")

    fun extractOtpCode(body: String): String? {
        if (body.isBlank()) return null
        OTP_KEYWORD_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return it }
        PREFIX_DIGITS_OTP_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    fun hasUrl(body: String): Boolean = URL_REGEX.containsMatchIn(body)

    fun matchesSpam(address: String, body: String, rules: List<SpamRuleItem>): SpamRuleItem? {
        return rules.firstOrNull { rule ->
            if (!rule.enabled || rule.pattern.isBlank()) return@firstOrNull false
            if (rule.isRegex) {
                val r = runCatching { Regex(rule.pattern, RegexOption.IGNORE_CASE) }.getOrNull() ?: return@firstOrNull false
                r.containsMatchIn(address) || r.containsMatchIn(body)
            } else {
                val p = rule.pattern.trim().lowercase()
                address.lowercase().contains(p) || body.lowercase().contains(p)
            }
        }
    }

    // Identifica conversas com OTP mais antigas que o limite, ignorando fixadas e já arquivadas
    fun findExpiredOtpThreadIds(
        threads: List<SmsThreadSummary>,
        archivedThreadIds: Set<Long>,
        pinnedAddresses: Set<String>,
        nowMillis: Long,
        maxAgeHours: Int = 24,
    ): List<Long> {
        val cutoffMillis = nowMillis - (maxAgeHours.coerceAtLeast(1) * 3_600_000L)
        return threads.filter { thread ->
            thread.threadId !in archivedThreadIds &&
                thread.address !in pinnedAddresses &&
                thread.lastDateMillis < cutoffMillis &&
                extractOtpCode(thread.lastBody) != null
        }.map { it.threadId }
    }
}
