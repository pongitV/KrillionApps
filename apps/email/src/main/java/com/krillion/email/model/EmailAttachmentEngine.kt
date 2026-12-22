package com.krillion.email.model

// Extrai nomes de anexos declarados em cabeçalhos MIME no corpo bruto do e-mail
object EmailAttachmentEngine {
    private val FILENAME_REGEX = Regex("(?i)(?:filename|name)\\s*=\\s*\"?([^\"\\r\\n;]+)\"?")

    fun extractAttachmentNames(rawBody: String): List<String> {
        if (rawBody.isBlank()) return emptyList()
        return FILENAME_REGEX.findAll(rawBody)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() && it.contains('.') }
            .distinct()
            .toList()
    }
}
