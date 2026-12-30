package com.krillion.keyboard.model

import java.util.Locale

/**
 * Motor local de sugestões PT-BR / EN-US combinado com palavras aprendidas localmente no dispositivo.
 */
object KeyboardSuggestionEngine {
    private val ptBrVocab = listOf(
        "de", "que", "não", "para", "uma", "com", "por", "mais", "como", "mas", "está", "você", "isso",
        "sobre", "muito", "agora", "também", "pode", "fazer", "tudo", "bom", "dia", "boa", "noite",
        "obrigado", "obrigada", "favor", "quando", "onde", "porque", "ainda", "depois", "antes",
        "amanhã", "hoje", "ontem", "sempre", "nunca", "melhor", "arquivo", "mensagem", "telefone",
        "configurações", "teclado", "privacidade", "backup", "gravador", "leitor", "câmera", "música",
    )

    private val enUsVocab = listOf(
        "the", "and", "that", "have", "for", "not", "with", "you", "this", "but", "from", "they",
        "will", "would", "there", "their", "what", "about", "which", "when", "make", "can", "like",
        "time", "just", "know", "take", "people", "into", "year", "your", "good", "some", "could",
        "them", "other", "than", "then", "now", "only", "hello", "thanks", "please", "today", "tomorrow",
        "settings", "keyboard", "privacy", "backup", "local", "document", "audio", "message",
    )

    fun suggest(
        prefix: String,
        language: KeyboardLanguage,
        userWords: List<String>,
        limit: Int = 3,
        useBuiltInDictionary: Boolean = true,
        usePersonalDictionary: Boolean = true,
    ): List<String> {
        if (!useBuiltInDictionary && !usePersonalDictionary) return emptyList()
        val clean = prefix.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return emptyList()
        val base = if (useBuiltInDictionary) {
            if (language == KeyboardLanguage.PT_BR) ptBrVocab else enUsVocab
        } else {
            emptyList()
        }
        val personal = if (usePersonalDictionary) userWords else emptyList()
        val combined = (personal + base).distinctBy { it.lowercase(Locale.ROOT) }
        val matchUpper = prefix.firstOrNull()?.isUpperCase() == true
        return combined
            .filter { it.lowercase(Locale.ROOT).startsWith(clean) && !it.equals(prefix, ignoreCase = false) }
            .sortedWith(
                compareBy<String> { w -> if (personal.any { it.equals(w, ignoreCase = true) }) 0 else 1 }
                    .thenBy { it.length },
            )
            .take(limit)
            .map { word ->
                if (matchUpper) word.replaceFirstChar { it.titlecase(Locale.ROOT) } else word
            }
    }

    fun extractTrailingWord(beforeCursor: CharSequence?): String {
        if (beforeCursor.isNullOrEmpty()) return ""
        var end = beforeCursor.length
        while (end > 0 && !beforeCursor[end - 1].isLetterOrDigit() && beforeCursor[end - 1] != '\'') {
            return ""
        }
        var start = end
        while (start > 0 && (beforeCursor[start - 1].isLetterOrDigit() || beforeCursor[start - 1] == '\'')) {
            start--
        }
        return beforeCursor.subSequence(start, end).toString()
    }
}
