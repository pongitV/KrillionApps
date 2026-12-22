package com.krillion.gallery.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para anotações, filtros editáveis e índice do Cofre Privado da galeria.
 */
object GalleryJsonCodec {
    fun encode(db: GalleryDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"vaultPinHash\": "); KrillionJson.appendQuoted(sb, db.vaultPinHash)
        sb.append(",\n  \"vaultPinSalt\": "); KrillionJson.appendQuoted(sb, db.vaultPinSalt)
        sb.append(",\n  \"filters\": ")
        KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"annotations\": {\n")
        val annEntries = db.annotations.entries.toList()
        annEntries.forEachIndexed { idx, (uri, ann) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, uri)
            sb.append(": {\"rating\": ").append(ann.rating)
            sb.append(", \"tags\": "); KrillionJson.appendStringList(sb, ann.tags)
            sb.append('}')
        }
        sb.append("\n  },\n  \"vaultItems\": [\n")
        db.vaultItems.forEachIndexed { idx, v ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {")
            sb.append("\"id\": "); KrillionJson.appendQuoted(sb, v.id)
            sb.append(", \"fileName\": "); KrillionJson.appendQuoted(sb, v.fileName)
            sb.append(", \"originalName\": "); KrillionJson.appendQuoted(sb, v.originalName)
            sb.append(", \"mimeType\": "); KrillionJson.appendQuoted(sb, v.mimeType)
            sb.append(", \"addedAtMillis\": ").append(v.addedAtMillis)
            sb.append(", \"sizeBytes\": ").append(v.sizeBytes)
            sb.append('}')
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    fun decode(raw: String): GalleryDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultGalleryFilters() }
            val annRaw = root["annotations"] as? Map<*, *>
            val annotations = buildMap<String, MediaAnnotation> {
                annRaw?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val obj = v as? Map<*, *> ?: return@forEach
                    val rating = (obj["rating"] as? Number)?.toInt() ?: 0
                    val tags = (obj["tags"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    if (rating > 0 || tags.isNotEmpty()) {
                        put(key, MediaAnnotation(tags = tags, rating = rating))
                    }
                }
            }
            val vaultItems = (root["vaultItems"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                VaultMediaEntry(
                    id = (o["id"] as? String).orEmpty(),
                    fileName = (o["fileName"] as? String).orEmpty(),
                    originalName = (o["originalName"] as? String).orEmpty(),
                    mimeType = (o["mimeType"] as? String).orEmpty(),
                    addedAtMillis = (o["addedAtMillis"] as? Number)?.toLong() ?: 0L,
                    sizeBytes = (o["sizeBytes"] as? Number)?.toLong() ?: 0L,
                )
            }.orEmpty()
            GalleryDatabase(
                filters = filters,
                annotations = annotations,
                vaultPinHash = (root["vaultPinHash"] as? String).orEmpty(),
                vaultPinSalt = (root["vaultPinSalt"] as? String).orEmpty(),
                vaultItems = vaultItems,
            )
        }.getOrNull()
    }
}
