package com.krillion.files.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON em Kotlin puro usando [KrillionJson] para favoritos, filtros editáveis e pastas SAF.
 */
object FilesJsonCodec {
    fun encode(db: FilesDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"bookmarks\":[")
        db.bookmarks.forEachIndexed { idx, bm ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, bm.id)
            append(",\"label\":"); KrillionJson.appendQuoted(this, bm.label)
            append(",\"isSafTree\":").append(bm.isSafTree)
            append(",\"target\":"); KrillionJson.appendQuoted(this, bm.target)
            append(",\"createdAt\":").append(bm.createdAt)
            append('}')
        }
        append("],\"filters\":")
        KrillionFilterJson.appendFilterList(this, db.filters)
        append(",\"showHiddenFiles\":").append(db.showHiddenFiles)
        append('}')
    }

    fun decode(rawJson: String): FilesDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return FilesDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
        val bookmarks = (root["bookmarks"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            val target = (obj["target"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
            FileBookmark(
                id = id,
                label = obj["label"] as? String ?: target.substringAfterLast('/'),
                isSafTree = obj["isSafTree"] as? Boolean ?: false,
                target = target,
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            )
        } ?: emptyList()

        val filters = if (root.containsKey("filters")) {
            KrillionFilterJson.parseFilterList(root["filters"])
        } else {
            defaultFileFilters()
        }

        val showHiddenFiles = root["showHiddenFiles"] as? Boolean ?: false

        return FilesDatabase(
            schemaVersion = schemaVersion,
            bookmarks = bookmarks,
            filters = filters,
            showHiddenFiles = showHiddenFiles,
        )
    }
}
