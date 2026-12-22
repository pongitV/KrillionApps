package com.krillion.contacts.model

import java.util.UUID

/**
 * Valor rotulado (telefone, e-mail ou campo personalizado definido pelo usuário).
 */
data class LabeledValue(
    val label: String = "Mobile",
    val value: String,
)

/**
 * Registro de contato armazenado localmente sem envio externo.
 */
data class ContactItem(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val phones: List<LabeledValue> = emptyList(),
    val emails: List<LabeledValue> = emptyList(),
    val customFields: List<LabeledValue> = emptyList(),
    val organization: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val groups: Set<String> = emptySet(),
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Grupos padrão iniciais do Krillion Contacts.
 */
fun defaultContactGroups(): List<String> = listOf("Family", "Friends", "Work")

/**
 * Banco local do Krillion Contacts persistido em JSON via AtomicFileStore.
 */
data class ContactsDatabase(
    val schemaVersion: Int = 2,
    val contacts: List<ContactItem> = emptyList(),
    val groups: List<String> = defaultContactGroups(),
)
