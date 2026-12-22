package com.krillion.phone.model

import java.text.Normalizer

/**
 * Motor T9 offline para buscar contatos por dígitos correspondentes ao nome ou ao número.
 */
object T9DialerEngine {
    fun toT9Digits(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                'a', 'b', 'c' -> sb.append('2')
                'd', 'e', 'f' -> sb.append('3')
                'g', 'h', 'i' -> sb.append('4')
                'j', 'k', 'l' -> sb.append('5')
                'm', 'n', 'o' -> sb.append('6')
                'p', 'q', 'r', 's' -> sb.append('7')
                't', 'u', 'v' -> sb.append('8')
                'w', 'x', 'y', 'z' -> sb.append('9')
            }
        }
        return sb.toString()
    }

    fun normalizePhoneDigits(number: String): String = number.filter { it.isDigit() }

    fun matchContacts(queryInput: String, contacts: List<DialContactEntry>): List<DialContactEntry> {
        val digits = queryInput.filter { it.isDigit() }
        if (digits.isEmpty()) return contacts.take(15)
        return contacts.filter { c ->
            normalizePhoneDigits(c.number).contains(digits) ||
                toT9Digits(c.name).contains(digits)
        }
    }
}
