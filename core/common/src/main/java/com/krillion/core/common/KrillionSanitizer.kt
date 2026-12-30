package com.krillion.core.common

import java.text.Normalizer

/**
 * Sanitizadores e validadores puros reutilizáveis (nomes de pacote, arquivos, HTML, SMTP/IMAP, telefones).
 */
object KrillionSanitizer {
    val SAFE_PACKAGE_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    private val UNSAFE_FILE_CHARS_REGEX = Regex("[^A-Za-z0-9._-]")
    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val CONTROL_CHARS_REGEX = Regex("[\\r\\n\\u0000]")

    fun isValidPackageName(pkg: String): Boolean =
        pkg.isNotBlank() && pkg.length <= 255 && SAFE_PACKAGE_REGEX.matches(pkg)

    fun sanitizeFileName(raw: String, fallback: String = "file"): String {
        val cleaned = raw.trim()
            .replace(UNSAFE_FILE_CHARS_REGEX, "_")
            .trim('.', '_', ' ')
        return cleaned.ifBlank { fallback }
    }

    fun foldDiacritics(raw: String): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return COMBINING_MARKS_REGEX.replace(normalized, "")
    }

    fun normalizePhoneDigits(raw: String): String =
        raw.filter { it.isDigit() || it == '+' }

    fun phoneLookupKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 7) digits.takeLast(8) else raw.trim().lowercase()
    }

    fun escapeHtml(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    fun stripControlChars(raw: String): String =
        CONTROL_CHARS_REGEX.replace(raw, "").trim()
}
