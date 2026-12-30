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
    private val ANCHOR_REGEX = Regex(
        """<a\b[^>]*href\s*=\s*["']?([^"'\s>]+)["']?[^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val IPV4_HOST_REGEX = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")
    private val TRACKING_PARAM_NAMES = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "yclid",
        "mc_cid", "mc_eid", "igshid", "mkt_tok", "vero_id",
        "_hsenc", "_hsmi", "ref", "ref_src", "spm",
    )
    private val STRICT_TRACKING_PARAM_NAMES = setOf(
        "si", "s", "t", "trk", "trkemail", "lipi", "midtoken",
        "oly_enc_id", "_ke", "ck_subscriber_id", "vero_conv",
    )
    private val STRICT_TRACKING_PREFIXES = listOf("hsa_", "pk_", "mtm_", "wt_")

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

    private fun isTrackingParam(key: String, strict: Boolean): Boolean {
        if (key.isEmpty()) return false
        if (key.startsWith("utm_") || key in TRACKING_PARAM_NAMES) return true
        if (!strict) return false
        return key in STRICT_TRACKING_PARAM_NAMES || STRICT_TRACKING_PREFIXES.any { key.startsWith(it) }
    }

    fun cleanTrackingUrl(rawUrl: String, strict: Boolean = false): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val query = uri.rawQuery ?: return@runCatching trimmed
            val kept = query.split('&')
                .filter { pair ->
                    val key = pair.substringBefore('=').lowercase()
                    key.isNotEmpty() && !isTrackingParam(key, strict)
                }
            val cleanQuery = if (kept.isEmpty()) null else kept.joinToString("&")
            URI(uri.scheme, uri.rawAuthority, uri.rawPath, cleanQuery, uri.rawFragment).toString()
        }.getOrDefault(trimmed)
    }

    fun countStrippedParams(rawUrl: String, strict: Boolean = true): Int {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return 0
        return runCatching {
            val uri = URI(trimmed)
            val query = uri.rawQuery ?: return@runCatching 0
            query.split('&').count { pair ->
                val key = pair.substringBefore('=').lowercase()
                isTrackingParam(key, strict)
            }
        }.getOrDefault(0)
    }

    fun extractDomain(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            URI(withScheme).host.orEmpty().lowercase().removePrefix("www.")
        }.getOrDefault("")
    }

    fun isIpAddressUrl(url: String): Boolean {
        val host = extractDomain(url)
        return IPV4_HOST_REGEX.matches(host)
    }

    fun detectMismatchedLinks(rawHtml: String): List<Pair<String, String>> {
        if (rawHtml.isBlank()) return emptyList()
        val mismatches = mutableListOf<Pair<String, String>>()
        ANCHOR_REGEX.findAll(rawHtml).forEach { match ->
            val href = match.groupValues[1].trim()
            val visible = match.groupValues[2].replace(Regex("<[^>]+>"), "").trim()
            if (!href.startsWith("http://", true) && !href.startsWith("https://", true)) return@forEach
            val visibleUrlMatch = URL_REGEX.find(visible)
            val visibleCandidate = visibleUrlMatch?.value ?: if (
                !visible.contains(' ') &&
                visible.contains('.') &&
                visible.matches(Regex("""[A-Za-z0-9.-]+\.[A-Za-z]{2,}(?:/\S*)?"""))
            ) {
                visible
            } else {
                null
            }
            if (visibleCandidate != null) {
                val hrefDomain = extractDomain(href)
                val visibleDomain = extractDomain(visibleCandidate)
                if (hrefDomain.isNotEmpty() && visibleDomain.isNotEmpty() &&
                    hrefDomain != visibleDomain &&
                    !hrefDomain.endsWith(".$visibleDomain") &&
                    !visibleDomain.endsWith(".$hrefDomain")
                ) {
                    mismatches += visibleDomain to hrefDomain
                }
            }
        }
        return mismatches
    }

    fun extractCleanLinks(raw: String, stripTrackers: Boolean = true, strict: Boolean = false): List<String> {
        if (raw.isBlank()) return emptyList()
        return URL_REGEX.findAll(raw)
            .map { m ->
                val url = m.value.trimEnd('.', ',', ';')
                if (stripTrackers) cleanTrackingUrl(url, strict = strict) else url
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
        text = decodeHtmlEntities(text)
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    fun htmlToPlainTextStrict(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        var text = rawHtml
            .replace(Regex("(?is)<(script|style|head|iframe|object|embed)[^>]*>.*?</\\1>"), " ")
            .replace(IMG_TAG_REGEX, " ")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(?:p|div|tr|h[1-6]|li)>"), "\n")
            .replace(Regex("(?i)<li[^>]*>"), "- ")
            .replace(Regex("<[^>]+>"), "")
        text = decodeHtmlEntities(text)
        return text.lines()
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun decodeHtmlEntities(raw: String): String =
        raw.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
}
