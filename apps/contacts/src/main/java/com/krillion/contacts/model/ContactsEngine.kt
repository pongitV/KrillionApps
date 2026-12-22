package com.krillion.contacts.model

import com.krillion.core.common.KrillionShareHelper
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Motor puro de busca, normalização telefônica, detecção/mesclagem de duplicados e formatação Markdown.
 */
object ContactsEngine {
    /**
     * Filtra e ordena contatos alfabeticamente, com suporte a favoritos e grupos.
     */
    fun filterContacts(
        contacts: List<ContactItem>,
        query: String = "",
        favoritesOnly: Boolean = false,
        selectedGroup: String? = null,
    ): List<ContactItem> {
        val q = query.trim().lowercase()
        val normPhoneQuery = normalizePhone(q)
        return contacts.filter { contact ->
            val matchesFav = !favoritesOnly || contact.isFavorite
            val matchesGroup = selectedGroup.isNullOrBlank() ||
                contact.groups.any { it.equals(selectedGroup, ignoreCase = true) }
            val matchesQuery = q.isEmpty() ||
                contact.displayName.lowercase().contains(q) ||
                contact.organization.lowercase().contains(q) ||
                contact.notes.lowercase().contains(q) ||
                contact.phones.any {
                    it.value.lowercase().contains(q) ||
                        (normPhoneQuery.isNotEmpty() && normalizePhone(it.value).contains(normPhoneQuery))
                } ||
                contact.emails.any { it.value.lowercase().contains(q) } ||
                contact.customFields.any { it.label.lowercase().contains(q) || it.value.lowercase().contains(q) } ||
                contact.groups.any { it.lowercase().contains(q) }
            matchesFav && matchesGroup && matchesQuery
        }.sortedWith(
            compareByDescending<ContactItem> { it.isFavorite }
                .thenBy { it.displayName.lowercase() },
        )
    }

    /**
     * Extrai iniciais em maiúsculo para exibição no avatar.
     */
    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    /**
     * Mantém apenas dígitos para comparação de números equivalentes.
     */
    fun normalizePhone(phone: String): String = phone.filter { it.isDigit() }

    /**
     * Agrupa contatos potencialmente duplicados por nome normalizado ou número de telefone em comum.
     */
    fun findDuplicateClusters(contacts: List<ContactItem>): List<List<ContactItem>> {
        val byKey = LinkedHashMap<String, MutableList<ContactItem>>()
        val assigned = HashSet<String>()

        contacts.groupBy { it.displayName.trim().lowercase() }
            .filter { (name, group) -> name.isNotEmpty() && group.size > 1 }
            .forEach { (name, group) ->
                byKey["name:$name"] = group.toMutableList()
                group.forEach { assigned += it.id }
            }

        val phoneMap = LinkedHashMap<String, MutableList<ContactItem>>()
        for (contact in contacts) {
            if (contact.id in assigned) continue
            for (phone in contact.phones) {
                val norm = normalizePhone(phone.value)
                if (norm.length >= 6) {
                    val key = if (norm.length > 8) norm.takeLast(8) else norm
                    phoneMap.getOrPut(key) { mutableListOf() }.add(contact)
                }
            }
        }
        phoneMap.forEach { (phoneKey, list) ->
            val unique = list.distinctBy { it.id }
            if (unique.size > 1) {
                byKey["phone:$phoneKey"] = unique.toMutableList()
            }
        }
        return byKey.values.toList()
    }

    /**
     * Mescla múltiplos contatos em um único registro preservando telefones, e-mails, grupos e metadados.
     */
    fun mergeContacts(cluster: List<ContactItem>): ContactItem {
        require(cluster.isNotEmpty()) { "Cluster must not be empty" }
        val sorted = cluster.sortedByDescending { it.updatedAt }
        val base = sorted.first()
        val phones = sorted.flatMap { it.phones }
            .filter { it.value.isNotBlank() }
            .distinctBy { normalizePhone(it.value).ifEmpty { it.value.trim() } }
        val emails = sorted.flatMap { it.emails }
            .filter { it.value.isNotBlank() }
            .distinctBy { it.value.trim().lowercase() }
        val org = sorted.firstNotNullOfOrNull { it.organization.takeIf(String::isNotBlank) }.orEmpty()
        val title = sorted.firstNotNullOfOrNull { it.jobTitle.takeIf(String::isNotBlank) }.orEmpty()
        val addr = sorted.firstNotNullOfOrNull { it.address.takeIf(String::isNotBlank) }.orEmpty()
        val bday = sorted.firstNotNullOfOrNull { it.birthday.takeIf(String::isNotBlank) }.orEmpty()
        val notes = sorted.map { it.notes.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
        val customFields = sorted.flatMap { it.customFields }
            .filter { it.value.isNotBlank() }
            .distinctBy { "${it.label.trim().lowercase()}:${it.value.trim().lowercase()}" }
        val groups = sorted.flatMap { it.groups }.toSet()

        return base.copy(
            displayName = base.displayName.ifBlank { sorted.firstNotNullOfOrNull { it.displayName.takeIf(String::isNotBlank) } ?: "?" },
            phones = phones,
            emails = emails,
            customFields = customFields,
            organization = org,
            jobTitle = title,
            address = addr,
            birthday = bday,
            notes = notes,
            groups = groups,
            isFavorite = sorted.any { it.isFavorite },
            updatedAt = System.currentTimeMillis(),
        )
    }

    /**
     * Extrai nome, telefone e e-mail sugeridos a partir de texto recebido via `ACTION_SEND`.
     */
    fun parseSharedText(sharedText: String): ContactItem {
        val lines = sharedText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        val phoneRegex = Regex("\\+?\\d[\\d\\s().-]{6,}\\d")

        val emails = emailRegex.findAll(sharedText).map { LabeledValue("Email", it.value) }.distinctBy { it.value.lowercase() }.toList()
        val phones = phoneRegex.findAll(sharedText).map { LabeledValue("Mobile", it.value.trim()) }.distinctBy { normalizePhone(it.value) }.toList()
        val nameCandidate = lines.firstOrNull { line ->
            !emailRegex.containsMatchIn(line) && normalizePhone(line).length < 7
        }?.removePrefix("#")?.trim().orEmpty()

        return ContactItem(
            displayName = nameCandidate,
            phones = phones,
            emails = emails,
            notes = if (lines.size > 1) sharedText.trim() else "",
        )
    }

    /**
     * Formata um contato em Markdown para envio direto ao Krillion Notes.
     */
    fun toMarkdown(contact: ContactItem): String {
        val details = buildList {
            if (contact.organization.isNotBlank()) add("- Organization: ${contact.organization}")
            if (contact.jobTitle.isNotBlank()) add("- Title: ${contact.jobTitle}")
            contact.phones.forEach { add("- Phone (${it.label}): ${it.value}") }
            contact.emails.forEach { add("- Email (${it.label}): ${it.value}") }
            if (contact.address.isNotBlank()) add("- Address: ${contact.address}")
            if (contact.birthday.isNotBlank()) add("- Birthday: ${contact.birthday}")
            contact.customFields.forEach { add("- ${it.label}: ${it.value}") }
            if (contact.groups.isNotEmpty()) add("- Groups: ${contact.groups.sorted().joinToString(", ")}")
        }.joinToString("\n")

        val sections = mutableListOf<Pair<String, String>>()
        if (details.isNotEmpty()) sections += "Details" to details
        if (contact.notes.isNotBlank()) sections += "Notes" to contact.notes

        return KrillionShareHelper.formatMarkdownDocument(
            title = contact.displayName.ifBlank { "Contact" },
            sections = sections,
        )
    }

    /**
     * Retorna contatos com aniversário nos próximos [withinDays] dias (formatos `YYYY-MM-DD` ou `MM-DD`).
     */
    fun upcomingBirthdays(
        contacts: List<ContactItem>,
        today: LocalDate = LocalDate.now(),
        withinDays: Int = 30,
    ): List<Pair<ContactItem, Long>> = contacts.mapNotNull { contact ->
        val raw = contact.birthday.trim()
        val mdParts = when {
            Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(raw) -> {
                val p = raw.split('-')
                p[1].toIntOrNull() to p[2].toIntOrNull()
            }
            Regex("^\\d{2}-\\d{2}$").matches(raw) -> {
                val p = raw.split('-')
                p[0].toIntOrNull() to p[1].toIntOrNull()
            }
            else -> null
        } ?: return@mapNotNull null

        val month = mdParts.first ?: return@mapNotNull null
        val day = mdParts.second ?: return@mapNotNull null
        val next = runCatching {
            val candidate = LocalDate.of(today.year, month, day)
            if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
        }.getOrNull() ?: return@mapNotNull null

        val days = ChronoUnit.DAYS.between(today, next)
        if (days in 0L..withinDays.toLong()) contact to days else null
    }.sortedBy { it.second }
}
