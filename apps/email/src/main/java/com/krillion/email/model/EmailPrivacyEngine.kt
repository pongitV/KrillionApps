package com.krillion.email.model

import java.net.URI

/**
 * Motor local de privacidade: detecta pixels de rastreamento, remove parâmetros UTM/tracking de URLs e converte HTML em texto legível.
 */
object EmailPrivacyEngine {
    private val IMG_TAG_REGEX = Regex("<img\\b[^>]*>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val SRC_ATTR_REGEX = Regex("""src\s*=\s*["']?([^"'\s>]+)["']?""", RegexOption.IGNORE_CASE)
    private val TINY_DIM_REGEX = Regex("""(?:width|height)\s*=\s*["']?[01](?:px)?["']?""", RegexOption.IGNORE_CASE)
    private val URL_REGEX = Regex("""https?://[^\s<>"'()]+""", RegexOption.IGNORE_CASE)
    private val TRACKING_PARAM_NAMES = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "yclid",
        "mc_cid", "mc_eid", "igshid", "mkt_tok", "vero_id",
        "_hsenc", "_hsmi", "ref", "ref_src", "spm",
    )

    fun detectTrackingPixels(rawHtml: String): List<String> {
        if (rawHtml.isBlank()) return emptyList()
        val found = linkedSetOf<String>()
        IMG_TAG_REGEX.findAll(rawHtml).forEach { match ->
            val tag = match.value
            val src = SRC_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
            val lower = tag.lowercase()
            val looksLikePixel = TINY_DIM_REGEX.containsMatchIn(tag) ||
                lower.contains("pixel") ||
                lower.contains("beacon") ||
                lower.contains("track") ||
                lower.contains("open=") ||
                lower.contains("mailtrack") ||
                lower.contains("sendgrid") ||
                lower.contains("hubspot") ||
                src.startsWith("http://", ignoreCase = true) ||
                src.startsWith("https://", ignoreCase = true)
            if (looksLikePixel) {
                found += src.ifBlank { tag.take(48) }
            }
        }
        return found.toList()
    }

    fun cleanTrackingUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val query = uri.rawQuery ?: return@runCatching trimmed
            val kept = query.split('&')
                .filter { pair ->
                    val key = pair.substringBefore('=').lowercase()
                    key.isNotEmpty() && !key.startsWith("utm_") && key !in TRACKING_PARAM_NAMES
                }
            val cleanQuery = if (kept.isEmpty()) null else kept.joinToString("&")
            URI(uri.scheme, uri.rawAuthority, uri.rawPath, cleanQuery, uri.rawFragment).toString()
        }.getOrDefault(trimmed)
    }

    fun extractCleanLinks(raw: String, stripTrackers: Boolean = true): List<String> {
        if (raw.isBlank()) return emptyList()
        return URL_REGEX.findAll(raw)
            .map { m ->
                val url = m.value.trimEnd('.', ',', ';')
                if (stripTrackers) cleanTrackingUrl(url) else url
            }
            .distinct()
            .toList()
    }

    fun htmlToReadableText(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        var text = rawHtml
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(IMG_TAG_REGEX, "\n[Blocked remote image]\n")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(?:p|div|tr|h[1-6])>"), "\n")
            .replace(Regex("(?i)<li[^>]*>"), "\n- ")
            .replace(Regex("<[^>]+>"), "")
        text = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}
