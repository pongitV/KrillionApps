package com.krillion.core.common

import java.util.UUID

/**
 * Item de filtro personalizável e editável compartilhado entre os aplicativos Krillion.
 */
data class KrillionFilterItem(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val rule: String = "",
)

/**
 * Serialização JSON para listas de [KrillionFilterItem] via [KrillionJson].
 */
object KrillionFilterJson {
    fun appendFilterList(sb: StringBuilder, filters: List<KrillionFilterItem>) {
        sb.append('[')
        filters.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":")
            KrillionJson.appendQuoted(sb, item.id)
            sb.append(",\"label\":")
            KrillionJson.appendQuoted(sb, item.label)
            sb.append(",\"rule\":")
            KrillionJson.appendQuoted(sb, item.rule)
            sb.append('}')
        }
        sb.append(']')
    }

    fun parseFilterList(raw: Any?): List<KrillionFilterItem> {
        val entries = raw as? List<*> ?: return emptyList()
        return entries.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val id = (map["id"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
            val label = (map["label"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
            val rule = (map["rule"] as? String)?.trim().orEmpty()
            KrillionFilterItem(id = id, label = label, rule = rule)
        }
    }
}

/**
 * Operações puras e seguras para criar, editar, reordenar e excluir filtros customizados.
 */
object KrillionFilterMutations {
    fun addFilter(
        filters: List<KrillionFilterItem>,
        label: String,
        rule: String = "",
        id: String = UUID.randomUUID().toString(),
    ): List<KrillionFilterItem> {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return filters
        if (filters.any { it.label.equals(cleanLabel, ignoreCase = true) }) return filters
        return filters + KrillionFilterItem(
            id = id,
            label = cleanLabel,
            rule = rule.trim(),
        )
    }

    fun updateFilter(
        filters: List<KrillionFilterItem>,
        id: String,
        newLabel: String,
        newRule: String,
    ): List<KrillionFilterItem> {
        val cleanLabel = newLabel.trim()
        if (cleanLabel.isEmpty()) return filters
        val conflict = filters.any { it.id != id && it.label.equals(cleanLabel, ignoreCase = true) }
        if (conflict) return filters
        return filters.map { item ->
            if (item.id == id) {
                item.copy(label = cleanLabel, rule = newRule.trim())
            } else {
                item
            }
        }
    }

    fun deleteFilter(
        filters: List<KrillionFilterItem>,
        id: String,
    ): List<KrillionFilterItem> = filters.filterNot { it.id == id }

    fun moveFilter(
        filters: List<KrillionFilterItem>,
        id: String,
        delta: Int,
    ): List<KrillionFilterItem> {
        val currentIdx = filters.indexOfFirst { it.id == id }
        if (currentIdx == -1) return filters
        val targetIdx = (currentIdx + delta).coerceIn(0, filters.lastIndex)
        if (currentIdx == targetIdx) return filters
        val mutable = filters.toMutableList()
        val moved = mutable.removeAt(currentIdx)
        mutable.add(targetIdx, moved)
        return mutable
    }
}
