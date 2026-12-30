package com.krillion.email.model

data class SpamAssessment(
    val score: Int,
    val isSpam: Boolean,
    val isPhishingRisk: Boolean,
    val reasons: List<String>,
)

/**
 * Motor local offline de detecção de spam e phishing com allowlist/blocklist e heurísticas PT-BR/EN.
 */
object EmailSpamEngine {
    private val EMAIL_IN_BRACKETS = Regex("""<([^>]+@[^>]+)>""")
    private val BARE_EMAIL = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val URL_REGEX = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)

    private val DANGEROUS_EXTENSIONS = setOf(
        ".exe", ".scr", ".bat", ".cmd", ".apk", ".js", ".vbs", ".hta",
    )

    private val SPAM_PHRASES = listOf(
        "you have won", "claim your prize", "lottery winner", "free money",
        "urgent action required", "verify your account immediately", "account suspended",
        "double your bitcoin", "crypto giveaway", "casino bonus", "hot singles",
        "wire transfer", "nigerian prince", "click here to claim", "limited time offer",
        "voce ganhou", "você ganhou", "resgate seu premio", "resgate seu prêmio",
        "conta suspensa", "conta bloqueada", "atualize seus dados", "clique aqui urgente",
        "pix premiado", "emprestimo facil", "empréstimo fácil", "dinheiro facil",
        "sorteio exclusivo", "aposta garantida", "cassino online", "cpf irregular",
    )

    private val BRAND_DOMAINS: Map<String, List<String>> = mapOf(
        "paypal" to listOf("paypal.com", "paypal.com.br"),
        "google" to listOf("google.com", "googlemail.com", "gmail.com", "youtube.com"),
        "apple" to listOf("apple.com", "icloud.com"),
        "microsoft" to listOf("microsoft.com", "outlook.com", "live.com", "office.com", "office365.com"),
        "banco do brasil" to listOf("bb.com.br"),
        "itau" to listOf("itau.com.br", "itaubank.com.br"),
        "itaú" to listOf("itau.com.br", "itaubank.com.br"),
        "bradesco" to listOf("bradesco.com.br"),
        "nubank" to listOf("nubank.com.br"),
        "caixa" to listOf("caixa.gov.br"),
        "santander" to listOf("santander.com.br"),
        "correios" to listOf("correios.com.br"),
        "receita federal" to listOf("gov.br", "receita.fazenda.gov.br"),
        "amazon" to listOf("amazon.com", "amazon.com.br"),
        "netflix" to listOf("netflix.com"),
        "mercado livre" to listOf("mercadolivre.com.br", "mercadopago.com.br", "mercadopago.com"),
    )

    fun extractSenderEmail(fromHeader: String): String {
        val bracket = EMAIL_IN_BRACKETS.find(fromHeader)?.groupValues?.getOrNull(1)?.trim()
        if (!bracket.isNullOrBlank()) return bracket.lowercase()
        return BARE_EMAIL.find(fromHeader)?.value?.lowercase().orEmpty()
    }

    fun extractSenderDisplayName(fromHeader: String): String {
        val trimmed = fromHeader.trim()
        val beforeBracket = trimmed.substringBefore('<').trim().trim('"')
        if (trimmed.contains('<') && beforeBracket.isNotBlank()) return beforeBracket
        val email = extractSenderEmail(trimmed)
        return email.substringBefore('@').ifBlank { trimmed }
    }

    fun extractSenderDomain(fromHeader: String): String {
        val email = extractSenderEmail(fromHeader)
        return email.substringAfter('@', "").lowercase()
    }

    fun thresholdForSensitivity(sensitivity: Int): Int = when (sensitivity) {
        0 -> 75
        2 -> 35
        else -> 55
    }

    fun evaluate(message: EmailMessage, db: EmailDatabase): SpamAssessment {
        val senderEmail = extractSenderEmail(message.fromAddress)
        val senderName = extractSenderDisplayName(message.fromAddress).lowercase()
        val senderDomain = extractSenderDomain(message.fromAddress)

        if (senderEmail.isNotEmpty() && db.trustedSenders.any { it.equals(senderEmail, ignoreCase = true) }) {
            return SpamAssessment(score = 0, isSpam = false, isPhishingRisk = false, reasons = emptyList())
        }
        if (senderEmail.isNotEmpty() && db.blockedSenders.any { it.equals(senderEmail, ignoreCase = true) }) {
            return SpamAssessment(score = 100, isSpam = true, isPhishingRisk = false, reasons = listOf("blocked_sender"))
        }
        if (senderDomain.isNotEmpty() && db.blockedDomains.any {
                val blocked = it.lowercase().removePrefix("@").trim()
                blocked.isNotEmpty() && (senderDomain == blocked || senderDomain.endsWith(".$blocked"))
            }
        ) {
            return SpamAssessment(score = 100, isSpam = true, isPhishingRisk = false, reasons = listOf("blocked_domain"))
        }

        var score = 0
        var isPhishing = false
        val reasons = linkedSetOf<String>()
        val combinedText = "${message.subject} ${EmailPrivacyEngine.htmlToPlainTextStrict(message.rawBody)}".lowercase()

        if (db.spamKeywords.any { kw -> kw.isNotBlank() && combinedText.contains(kw.trim().lowercase()) }) {
            score += 45
            reasons += "custom_keyword"
        }

        var phraseHits = 0
        for (phrase in SPAM_PHRASES) {
            if (combinedText.contains(phrase)) {
                phraseHits++
                if (phraseHits >= 2) break
            }
        }
        if (phraseHits > 0) {
            score += phraseHits * 30
            reasons += "spam_keywords"
        }

        val subject = message.subject.trim()
        val letters = subject.filter { it.isLetter() }
        val isAllCaps = letters.length >= 6 && letters.all { it.isUpperCase() }
        if (isAllCaps || subject.contains("!!!") || subject.contains("$$$")) {
            score += 15
            reasons += "shouting_subject"
        }

        val allAttachments = message.attachments + EmailAttachmentEngine.extractAttachmentNames(message.rawBody)
        if (allAttachments.any { name -> DANGEROUS_EXTENSIONS.any { name.trim().lowercase().endsWith(it) } }) {
            score += 35
            isPhishing = true
            reasons += "dangerous_attachment"
        }

        if (senderDomain.isNotEmpty() && senderName.isNotEmpty()) {
            for ((brand, validDomains) in BRAND_DOMAINS) {
                if (senderName.contains(brand)) {
                    val matchesBrand = validDomains.any { valid ->
                        senderDomain == valid || senderDomain.endsWith(".$valid")
                    }
                    if (!matchesBrand) {
                        score += 40
                        isPhishing = true
                        reasons += "brand_spoofing"
                        break
                    }
                }
            }
        }

        val urls = URL_REGEX.findAll(message.rawBody).map { it.value }.toList()
        if (senderDomain.contains("xn--") || urls.any { EmailPrivacyEngine.isIpAddressUrl(it) || EmailPrivacyEngine.extractDomain(it).contains("xn--") }) {
            score += 35
            isPhishing = true
            reasons += "suspicious_link"
        }

        if (EmailPrivacyEngine.detectMismatchedLinks(message.rawBody).isNotEmpty()) {
            score += 45
            isPhishing = true
            reasons += "mismatched_link"
        }

        val finalScore = score.coerceAtMost(100)
        val threshold = thresholdForSensitivity(db.spamSensitivity)
        return SpamAssessment(
            score = finalScore,
            isSpam = finalScore >= threshold,
            isPhishingRisk = isPhishing,
            reasons = reasons.toList(),
        )
    }
}
