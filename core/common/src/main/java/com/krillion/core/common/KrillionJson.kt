package com.krillion.core.common

/**
 * Codec JSON leve em Kotlin puro sem dependências do Android (`org.json`), garantindo
 * compatibilidade idêntica entre dispositivo e testes unitários na JVM.
 */
object KrillionJson {
    /**
     * Faz o parsing de uma string JSON e retorna um objeto raiz (`Map<*, *>`), ou `null` se inválida.
     */
    fun parseObject(rawJson: String): Map<*, *>? {
        if (rawJson.isBlank()) return null
        return JsonReader(rawJson).readValue() as? Map<*, *>
    }

    /**
     * Escapa e envolve [text] entre aspas JSON padrão diretamente em [sb].
     */
    fun appendQuoted(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch < ' ') {
                        sb.append("\\u%04x".format(ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    /**
     * Escreve uma string opcional (`null` ou entre aspas) em [sb].
     */
    fun appendNullableString(sb: StringBuilder, text: String?) {
        if (text == null) sb.append("null") else appendQuoted(sb, text)
    }

    /**
     * Escreve um array JSON de strings em [sb].
     */
    fun appendStringList(sb: StringBuilder, values: Collection<String>) {
        sb.append('[')
        values.forEachIndexed { idx, value ->
            if (idx > 0) sb.append(',')
            appendQuoted(sb, value)
        }
        sb.append(']')
    }

    private class JsonReader(private val input: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) return null
            return when (val ch = input[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> error("Caractere JSON inesperado '$ch' na posição $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (pos < input.length) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                if (pos < input.length && input[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else {
                    if (pos < input.length && input[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (pos < input.length) {
                list += readValue()
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else {
                    if (pos < input.length && input[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun readString(): String {
            pos++ // '"' inicial
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) break
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= input.length) {
                                    val code = input.substring(pos, pos + 4).toIntOrNull(16) ?: 0
                                    sb.append(code.toChar())
                                    pos += 4
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < input.length) {
                val c = input[pos]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            val token = input.substring(start, pos)
            return if (token.contains('.') || token.contains('e') || token.contains('E')) {
                token.toDoubleOrNull() ?: 0.0
            } else {
                token.toLongOrNull() ?: 0L
            }
        }

        private fun readLiteral(literal: String, value: Any?): Any? {
            if (input.startsWith(literal, pos)) {
                pos += literal.length
                return value
            }
            error("Literal JSON inválido na posição $pos")
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
