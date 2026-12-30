package com.krillion.messages.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para regras anti-spam, agendamentos, fixados, pastas, modelos e filtros editáveis.
 */
object MessagesJsonCodec {
    fun encode(db: MessagesDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"filters\": "); KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"pinnedAddresses\": "); KrillionJson.appendStringList(sb, db.pinnedAddresses)
        sb.append(",\n  \"quickTemplates\": "); KrillionJson.appendStringList(sb, db.quickTemplates)
        sb.append(",\n  \"archivedThreads\": [")
        db.archivedThreads.forEachIndexed { idx, id -> if (idx > 0) sb.append(','); sb.append(id) }
        sb.append("],\n  \"deletedThreadIds\": [")
        db.deletedThreadIds.forEachIndexed { idx, id -> if (idx > 0) sb.append(','); sb.append(id) }
        sb.append("],\n  \"deletedAddresses\": "); KrillionJson.appendStringList(sb, db.deletedAddresses)
        sb.append(",\n  \"spamRules\": [\n")
        db.spamRules.forEachIndexed { idx, r ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, r.id)
            sb.append(", \"label\": "); KrillionJson.appendQuoted(sb, r.label)
            sb.append(", \"pattern\": "); KrillionJson.appendQuoted(sb, r.pattern)
            sb.append(", \"isRegex\": ").append(r.isRegex)
            sb.append(", \"enabled\": ").append(r.enabled).append('}')
        }
        sb.append("\n  ],\n  \"scheduledMessages\": [\n")
        db.scheduledMessages.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, s.id)
            sb.append(", \"recipient\": "); KrillionJson.appendQuoted(sb, s.recipient)
            sb.append(", \"body\": "); KrillionJson.appendQuoted(sb, s.body)
            sb.append(", \"scheduledAtMillis\": ").append(s.scheduledAtMillis).append('}')
        }
        sb.append("\n  ],\n  \"folders\": [\n")
        db.folders.forEachIndexed { idx, f ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, f.id)
            sb.append(", \"name\": "); KrillionJson.appendQuoted(sb, f.name)
            sb.append(", \"colorArgb\": ").append(f.colorArgb).append('}')
        }
        sb.append("\n  ],\n  \"threadFolderMap\": {")
        db.threadFolderMap.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(", ")
            KrillionJson.appendQuoted(sb, k)
            sb.append(": ")
            KrillionJson.appendQuoted(sb, v)
        }
        sb.append("}\n}")
        return sb.toString()
    }

    fun decode(raw: String): MessagesDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultMessagesFilters() }
            val pinned = (root["pinnedAddresses"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val templates = (root["quickTemplates"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                .ifEmpty { listOf("On my way.", "I'll call you back soon.", "OK, thanks!") }
            val archived = (root["archivedThreads"] as? List<*>)?.mapNotNull { (it as? Number)?.toLong() }.orEmpty()
            val deletedThreadIds = (root["deletedThreadIds"] as? List<*>)?.mapNotNull { (it as? Number)?.toLong() }.orEmpty()
            val deletedAddresses = (root["deletedAddresses"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val spamRules = (root["spamRules"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                SpamRuleItem(
                    id = (o["id"] as? String).orEmpty(),
                    label = (o["label"] as? String).orEmpty(),
                    pattern = (o["pattern"] as? String).orEmpty(),
                    isRegex = (o["isRegex"] as? Boolean) ?: false,
                    enabled = (o["enabled"] as? Boolean) ?: true,
                )
            }.orEmpty()
            val scheduled = (root["scheduledMessages"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                ScheduledSmsItem(
                    id = (o["id"] as? String).orEmpty(),
                    recipient = (o["recipient"] as? String).orEmpty(),
                    body = (o["body"] as? String).orEmpty(),
                    scheduledAtMillis = (o["scheduledAtMillis"] as? Number)?.toLong() ?: 0L,
                )
            }.orEmpty()
            val folders = (root["folders"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String).orEmpty()
                val name = (o["name"] as? String).orEmpty()
                if (id.isBlank() || name.isBlank()) return@mapNotNull null
                MessageFolder(
                    id = id,
                    name = name,
                    colorArgb = (o["colorArgb"] as? Number)?.toLong() ?: 0xFFFF6D1AL,
                )
            }.orEmpty()
            val folderMap = LinkedHashMap<String, String>()
            (root["threadFolderMap"] as? Map<*, *>)?.forEach { (k, v) ->
                val key = k as? String
                val value = v as? String
                if (!key.isNullOrBlank() && !value.isNullOrBlank()) {
                    folderMap[key] = value
                }
            }
            MessagesDatabase(
                filters = filters,
                pinnedAddresses = pinned,
                archivedThreads = archived,
                deletedThreadIds = deletedThreadIds,
                deletedAddresses = deletedAddresses,
                spamRules = spamRules,
                scheduledMessages = scheduled,
                quickTemplates = templates,
                folders = folders,
                threadFolderMap = folderMap,
            )
        }.getOrNull()
    }
}
