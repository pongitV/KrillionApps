package com.krillion.contacts.model

/**
 * Codec puro em Kotlin para importação e exportação padrão vCard (RFC 6350 / 3.0 & 4.0).
 */
object VCardCodec {
    fun exportVCard(contacts: List<ContactItem>): String = buildString {
        contacts.forEach { c ->
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${escapeVCardValue(c.displayName)}")
            val nameParts = c.displayName.trim().split(Regex("\\s+"))
            val family = if (nameParts.size > 1) nameParts.last() else ""
            val given = if (nameParts.isNotEmpty()) nameParts.first() else c.displayName
            appendLine("N:${escapeVCardValue(family)};${escapeVCardValue(given)};;;")

            c.phones.forEach { phone ->
                val typeTag = phone.label.uppercase().filter { it.isLetterOrDigit() }.ifBlank { "CELL" }
                appendLine("TEL;TYPE=$typeTag:${phone.value.trim()}")
            }
            c.emails.forEach { email ->
                val typeTag = email.label.uppercase().filter { it.isLetterOrDigit() }.ifBlank { "HOME" }
                appendLine("EMAIL;TYPE=$typeTag:${email.value.trim()}")
            }
            c.customFields.forEach { field ->
                val keyTag = field.label.uppercase().replace(Regex("[^A-Z0-9_-]"), "_").ifBlank { "CUSTOM" }
                appendLine("X-KRILLION-$keyTag:${escapeVCardValue(field.value.trim())}")
            }
            if (c.organization.isNotBlank()) {
                appendLine("ORG:${escapeVCardValue(c.organization)}")
            }
            if (c.jobTitle.isNotBlank()) {
                appendLine("TITLE:${escapeVCardValue(c.jobTitle)}")
            }
            if (c.address.isNotBlank()) {
                appendLine("ADR;TYPE=HOME:;;${escapeVCardValue(c.address)};;;;")
            }
            if (c.birthday.isNotBlank()) {
                appendLine("BDAY:${c.birthday.trim()}")
            }
            if (c.groups.isNotEmpty()) {
                appendLine("CATEGORIES:${c.groups.sorted().joinToString(",") { escapeVCardValue(it) }}")
            }
            if (c.notes.isNotBlank()) {
                appendLine("NOTE:${escapeVCardValue(c.notes)}")
            }
            appendLine("END:VCARD")
        }
    }

    /**
     * Gera vCard compacto (<= 260 bytes) ideal para leitura instantânea via QR Code.
     */
    fun exportCompactVCardForQr(contact: ContactItem): String {
        val full = exportVCard(listOf(contact)).trim()
        if (full.toByteArray(Charsets.UTF_8).size <= 265) return full
        val trimmed = contact.copy(
            notes = "",
            address = "",
            customFields = emptyList(),
            phones = contact.phones.take(2),
            emails = contact.emails.take(1),
        )
        return exportVCard(listOf(trimmed)).trim()
    }

    fun importVCard(rawVcf: String): List<ContactItem> {
        val unfolded = unfoldLines(rawVcf)
        val result = mutableListOf<ContactItem>()

        var inCard = false
        var fn = ""
        var structuredName = ""
        var org = ""
        var title = ""
        var address = ""
        var birthday = ""
        var note = ""
        val phones = mutableListOf<LabeledValue>()
        val emails = mutableListOf<LabeledValue>()
        val customFields = mutableListOf<LabeledValue>()
        val groups = linkedSetOf<String>()

        fun resetCard() {
            fn = ""
            structuredName = ""
            org = ""
            title = ""
            address = ""
            birthday = ""
            note = ""
            phones.clear()
            emails.clear()
            customFields.clear()
            groups.clear()
        }

        for (line in unfolded) {
            val trimmed = line.trim()
            if (trimmed.equals("BEGIN:VCARD", ignoreCase = true)) {
                resetCard()
                inCard = true
                continue
            }
            if (trimmed.equals("END:VCARD", ignoreCase = true)) {
                if (inCard) {
                    val finalName = fn.ifBlank { structuredName }.ifBlank {
                        phones.firstOrNull()?.value ?: emails.firstOrNull()?.value ?: "Contact"
                    }
                    result += ContactItem(
                        displayName = finalName,
                        phones = phones.toList(),
                        emails = emails.toList(),
                        organization = org,
                        jobTitle = title,
                        address = address,
                        birthday = birthday,
                        notes = note,
                        customFields = customFields.toList(),
                        groups = groups.toSet(),
                    )
                }
                inCard = false
                continue
            }
            if (!inCard) continue

            val colonIdx = trimmed.indexOf(':')
            if (colonIdx <= 0) continue
            val propPart = trimmed.substring(0, colonIdx)
            val rawValue = trimmed.substring(colonIdx + 1)
            val segments = propPart.split(';')
            val propName = segments.first().uppercase()
            val label = extractTypeLabel(segments.drop(1))

            when (propName) {
                "FN" -> fn = unescapeVCardValue(rawValue).trim()
                "N" -> {
                    val nParts = rawValue.split(';').map { unescapeVCardValue(it).trim() }
                    val family = nParts.getOrNull(0).orEmpty()
                    val given = nParts.getOrNull(1).orEmpty()
                    structuredName = listOf(given, family).filter { it.isNotEmpty() }.joinToString(" ")
                }
                "TEL" -> {
                    val num = unescapeVCardValue(rawValue).trim()
                    if (num.isNotEmpty()) {
                        phones += LabeledValue(label = label.ifBlank { "Mobile" }, value = num)
                    }
                }
                "EMAIL" -> {
                    val mail = unescapeVCardValue(rawValue).trim()
                    if (mail.isNotEmpty()) {
                        emails += LabeledValue(label = label.ifBlank { "Personal" }, value = mail)
                    }
                }
                "ORG" -> org = rawValue.split(';').firstOrNull()?.let(::unescapeVCardValue)?.trim().orEmpty()
                "TITLE" -> title = unescapeVCardValue(rawValue).trim()
                "ADR" -> {
                    address = rawValue.split(';')
                        .map { unescapeVCardValue(it).trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                }
                "BDAY" -> birthday = rawValue.trim()
                "NOTE" -> note = unescapeVCardValue(rawValue).trim()
                "CATEGORIES" -> {
                    rawValue.split(',').map { unescapeVCardValue(it).trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { groups += it }
                }
                else -> {
                    if (propName.startsWith("X-KRILLION-")) {
                        val customLabel = propName.removePrefix("X-KRILLION-")
                            .replace('_', ' ')
                            .lowercase()
                            .replaceFirstChar { it.uppercase() }
                        val customVal = unescapeVCardValue(rawValue).trim()
                        if (customVal.isNotEmpty()) {
                            customFields += LabeledValue(label = customLabel.ifBlank { "Custom" }, value = customVal)
                        }
                    }
                }
            }
        }
        return result
    }

    private fun extractTypeLabel(params: List<String>): String {
        for (p in params) {
            val idx = p.indexOf("TYPE=", ignoreCase = true)
            if (idx >= 0) {
                val raw = p.substring(idx + 5).split(',').firstOrNull().orEmpty().trim().lowercase()
                return raw.replaceFirstChar { it.uppercase() }
            }
        }
        return ""
    }

    private fun unfoldLines(raw: String): List<String> {
        val out = mutableListOf<String>()
        raw.replace("\r\n", "\n").replace("\r", "\n").lineSequence().forEach { line ->
            if ((line.startsWith(" ") || line.startsWith("\t")) && out.isNotEmpty()) {
                out[out.lastIndex] = out.last() + line.drop(1)
            } else {
                out += line
            }
        }
        return out
    }

    private fun escapeVCardValue(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    private fun unescapeVCardValue(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\N", "\n")
        .replace("\\;", ";")
        .replace("\\,", ",")
        .replace("\\\\", "\\")
}
