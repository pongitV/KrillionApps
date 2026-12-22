package com.krillion.video.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para favoritos, posições de retomada, filtros editáveis e preferências de legenda.
 */
object VideoJsonCodec {
    fun encode(db: VideoDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"subtitleFontScale\": ").append(db.subtitleFontScale)
        sb.append(",\n  \"defaultSpeed\": ").append(db.defaultSpeed)
        sb.append(",\n  \"filters\": "); KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"favoriteUris\": "); KrillionJson.appendStringList(sb, db.favoriteUris)
        sb.append(",\n  \"resumePositionsMs\": {\n")
        val entries = db.resumePositionsMs.entries.toList()
        entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": ").append(v)
        }
        sb.append("\n  }\n}")
        return sb.toString()
    }

    fun decode(raw: String): VideoDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultVideoFilters() }
            val favs = (root["favoriteUris"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val posMap = buildMap<String, Long> {
                (root["resumePositionsMs"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val ms = (v as? Number)?.toLong() ?: return@forEach
                    if (ms > 0L) put(uri, ms)
                }
            }
            VideoDatabase(
                filters = filters,
                favoriteUris = favs,
                resumePositionsMs = posMap,
                subtitleFontScale = (root["subtitleFontScale"] as? Number)?.toFloat() ?: 1.0f,
                defaultSpeed = (root["defaultSpeed"] as? Number)?.toFloat() ?: 1.0f,
            )
        }.getOrNull()
    }
}
