package com.krillion.contacts.model

import com.krillion.core.common.KrillionJson

/**
 * Serializador JSON puro usando [KrillionJson] para backup e persistência local de contatos.
 */
object ContactsJsonCodec {
    fun encode(db: ContactsDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"groups\":[")
        db.groups.forEachIndexed { idx, group ->
            if (idx > 0) append(',')
            KrillionJson.appendQuoted(this, group)
        }
        append("],\"contacts\":[")
        db.contacts.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, c.id)
            append(",\"displayName\":"); KrillionJson.appendQuoted(this, c.displayName)
            append(",\"organization\":"); KrillionJson.appendQuoted(this, c.organization)
            append(",\"jobTitle\":"); KrillionJson.appendQuoted(this, c.jobTitle)
            append(",\"address\":"); KrillionJson.appendQuoted(this, c.address)
            append(",\"birthday\":"); KrillionJson.appendQuoted(this, c.birthday)
            append(",\"notes\":"); KrillionJson.appendQuoted(this, c.notes)
            append(",\"isFavorite\":").append(c.isFavorite)
            append(",\"updatedAt\":").append(c.updatedAt)
            append(",\"groups\":[")
            c.groups.sorted().forEachIndexed { gIdx, g ->
                if (gIdx > 0) append(',')
                KrillionJson.appendQuoted(this, g)
            }
            append("],\"phones\":[")
            c.phones.forEachIndexed { pIdx, p ->
                if (pIdx > 0) append(',')
                append("{\"label\":"); KrillionJson.appendQuoted(this, p.label)
                append(",\"value\":"); KrillionJson.appendQuoted(this, p.value)
                append('}')
            }
            append("],\"emails\":[")
            c.emails.forEachIndexed { eIdx, e ->
                if (eIdx > 0) append(',')
                append("{\"label\":"); KrillionJson.appendQuoted(this, e.label)
                append(",\"value\":"); KrillionJson.appendQuoted(this, e.value)
                append('}')
            }
            append("],\"customFields\":[")
            c.customFields.forEachIndexed { fIdx, f ->
                if (fIdx > 0) append(',')
                append("{\"label\":"); KrillionJson.appendQuoted(this, f.label)
                append(",\"value\":"); KrillionJson.appendQuoted(this, f.value)
                append('}')
            }
            append("]}")
        }
        append("]}")
    }

    fun decode(rawJson: String): ContactsDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return ContactsDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
        val groups = (root["groups"] as? List<*>)?.mapNotNull {
            (it as? String)?.trim()?.takeIf(String::isNotEmpty)
        }?.distinct() ?: ContactsDatabase().groups

        val contacts = (root["contacts"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            val name = obj["displayName"] as? String ?: ""
            ContactItem(
                id = id,
                displayName = name,
                organization = obj["organization"] as? String ?: "",
                jobTitle = obj["jobTitle"] as? String ?: "",
                address = obj["address"] as? String ?: "",
                birthday = obj["birthday"] as? String ?: "",
                notes = obj["notes"] as? String ?: "",
                isFavorite = obj["isFavorite"] as? Boolean ?: false,
                updatedAt = (obj["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                groups = (obj["groups"] as? List<*>)?.mapNotNull {
                    (it as? String)?.trim()?.takeIf(String::isNotEmpty)
                }?.toSet() ?: emptySet(),
                phones = decodeLabeledList(obj["phones"]),
                emails = decodeLabeledList(obj["emails"]),
                customFields = decodeLabeledList(obj["customFields"]),
            )
        } ?: emptyList()

        return ContactsDatabase(
            schemaVersion = schemaVersion,
            contacts = contacts,
            groups = groups,
        )
    }

    private fun decodeLabeledList(raw: Any?): List<LabeledValue> =
        (raw as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val value = (obj["value"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
            val label = (obj["label"] as? String)?.trim().orEmpty().ifBlank { "Other" }
            LabeledValue(label = label, value = value)
        } ?: emptyList()
}
