package com.krillion.phone.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para bloqueio de chamadas, discagem rápida e filtros editáveis.
 */
object PhoneJsonCodec {
    fun encode(db: PhoneDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"blockUnknownNumbers\": ").append(db.blockUnknownNumbers)
        sb.append(",\n  \"dismissedSpamNumbers\": "); KrillionJson.appendStringList(sb, db.dismissedSpamNumbers)
        sb.append(",\n  \"filters\": "); KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"blockRules\": [\n")
        db.blockRules.forEachIndexed { idx, r ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, r.id)
            sb.append(", \"pattern\": "); KrillionJson.appendQuoted(sb, r.pattern)
            sb.append(", \"kind\": "); KrillionJson.appendQuoted(sb, r.kind.name)
            sb.append(", \"label\": "); KrillionJson.appendQuoted(sb, r.label)
            sb.append(", \"enabled\": ").append(r.enabled).append('}')
        }
        sb.append("\n  ],\n  \"speedDials\": [\n")
        db.speedDials.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"digit\": ").append(s.digit)
            sb.append(", \"label\": "); KrillionJson.appendQuoted(sb, s.label)
            sb.append(", \"number\": "); KrillionJson.appendQuoted(sb, s.number); sb.append('}')
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    fun decode(raw: String): PhoneDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultPhoneFilters() }
            val rules = (root["blockRules"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val kind = runCatching { BlockRuleKind.valueOf((o["kind"] as? String).orEmpty()) }
                    .getOrDefault(BlockRuleKind.EXACT)
                CallBlockRule(
                    id = id,
                    pattern = (o["pattern"] as? String).orEmpty(),
                    kind = kind,
                    label = (o["label"] as? String).orEmpty(),
                    enabled = (o["enabled"] as? Boolean) ?: true,
                )
            }.orEmpty()
            val speeds = (root["speedDials"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val d = (o["digit"] as? Number)?.toInt() ?: return@mapNotNull null
                SpeedDialSlot(
                    digit = d,
                    label = (o["label"] as? String).orEmpty(),
                    number = (o["number"] as? String).orEmpty(),
                )
            }.orEmpty()
            val dismissed = (root["dismissedSpamNumbers"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            PhoneDatabase(
                filters = filters,
                blockRules = rules,
                blockUnknownNumbers = (root["blockUnknownNumbers"] as? Boolean) ?: false,
                speedDials = speeds,
                dismissedSpamNumbers = dismissed,
            )
        }.getOrNull()
    }
}
