package com.krillion.phone.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro para bloqueio de chamadas, discagem rápida, filtros editáveis e gravações de ligação.
 */
object PhoneJsonCodec {
    val SUPPORTED_SAMPLE_RATES = setOf(16000, 44100, 48000)

    fun encode(db: PhoneDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"blockUnknownNumbers\": ").append(db.blockUnknownNumbers)
        sb.append(",\n  \"callRecordFormat\": "); KrillionJson.appendQuoted(sb, db.callRecordFormat.name)
        sb.append(",\n  \"callRecordSampleRateHz\": ").append(db.callRecordSampleRateHz)
        sb.append(",\n  \"callRecordGainMultiplier\": ").append(db.callRecordGainMultiplier)
        sb.append(",\n  \"autoRecordCalls\": ").append(db.autoRecordCalls)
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
        sb.append("\n  ],\n  \"callRecordings\": [\n")
        db.callRecordings.forEachIndexed { idx, rec ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, rec.id)
            sb.append(", \"title\": "); KrillionJson.appendQuoted(sb, rec.title)
            sb.append(", \"fileName\": "); KrillionJson.appendQuoted(sb, rec.fileName)
            sb.append(", \"format\": "); KrillionJson.appendQuoted(sb, rec.format.name)
            sb.append(", \"sampleRateHz\": ").append(rec.sampleRateHz)
            sb.append(", \"channels\": ").append(rec.channels)
            sb.append(", \"durationMs\": ").append(rec.durationMs)
            sb.append(", \"sizeBytes\": ").append(rec.sizeBytes)
            sb.append(", \"createdAtMillis\": ").append(rec.createdAtMillis)
            sb.append(", \"callerName\": "); KrillionJson.appendQuoted(sb, rec.callerName)
            sb.append(", \"callerNumber\": "); KrillionJson.appendQuoted(sb, rec.callerNumber)
            sb.append(", \"chapters\": "); appendChapters(sb, rec.chapters)
            sb.append(", \"waveformPreview\": [")
            rec.waveformPreview.forEachIndexed { wIdx, v ->
                if (wIdx > 0) sb.append(',')
                sb.append(v)
            }
            sb.append("]}")
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    fun encodeChaptersJson(chapters: List<CallChapterBookmark>): String {
        val sb = StringBuilder()
        appendChapters(sb, chapters)
        return sb.toString()
    }

    private fun appendChapters(sb: StringBuilder, chapters: List<CallChapterBookmark>) {
        sb.append('[')
        chapters.forEachIndexed { cIdx, c ->
            if (cIdx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, c.id)
            sb.append(",\"label\":"); KrillionJson.appendQuoted(sb, c.label)
            sb.append(",\"positionMs\":").append(c.positionMs)
            sb.append('}')
        }
        sb.append(']')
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
            val callRecs = (root["callRecordings"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val fileName = (o["fileName"] as? String)?.takeIf {
                    it.isNotBlank() && !it.contains('/') && !it.contains('\\') && !it.contains("..")
                } ?: return@mapNotNull null
                val fmt = CallRecordingFormat.entries.firstOrNull {
                    it.name == (o["format"] as? String).orEmpty()
                } ?: CallRecordingFormat.M4A
                val chapters = (o["chapters"] as? List<*>)?.mapNotNull { cItem ->
                    val cm = cItem as? Map<*, *> ?: return@mapNotNull null
                    val cid = (cm["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    CallChapterBookmark(
                        id = cid,
                        label = (cm["label"] as? String).orEmpty().ifBlank { "Marker" },
                        positionMs = ((cm["positionMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                    )
                }.orEmpty()
                val wave = (o["waveformPreview"] as? List<*>)?.mapNotNull {
                    (it as? Number)?.toFloat()?.coerceIn(0f, 1f)
                }.orEmpty()
                CallRecordingMeta(
                    id = id,
                    title = (o["title"] as? String).orEmpty().ifBlank { fileName },
                    fileName = fileName,
                    format = fmt,
                    sampleRateHz = (o["sampleRateHz"] as? Number)?.toInt() ?: 44100,
                    channels = ((o["channels"] as? Number)?.toInt() ?: 1).coerceIn(1, 2),
                    durationMs = ((o["durationMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                    sizeBytes = ((o["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                    createdAtMillis = (o["createdAtMillis"] as? Number)?.toLong() ?: 0L,
                    callerName = (o["callerName"] as? String).orEmpty(),
                    callerNumber = (o["callerNumber"] as? String).orEmpty(),
                    chapters = chapters,
                    waveformPreview = wave,
                )
            }.orEmpty()
            val dismissed = (root["dismissedSpamNumbers"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val recFmt = CallRecordingFormat.entries.firstOrNull {
                it.name == (root["callRecordFormat"] as? String).orEmpty()
            } ?: CallRecordingFormat.M4A
            val recRate = ((root["callRecordSampleRateHz"] as? Number)?.toInt() ?: 44100)
                .let { if (it in SUPPORTED_SAMPLE_RATES) it else 44100 }
            val recGain = ((root["callRecordGainMultiplier"] as? Number)?.toFloat() ?: 1.4f).coerceIn(0.5f, 3.0f)

            PhoneDatabase(
                filters = filters,
                blockRules = rules,
                blockUnknownNumbers = (root["blockUnknownNumbers"] as? Boolean) ?: false,
                speedDials = speeds,
                dismissedSpamNumbers = dismissed,
                callRecordFormat = recFmt,
                callRecordSampleRateHz = recRate,
                callRecordGainMultiplier = recGain,
                autoRecordCalls = (root["autoRecordCalls"] as? Boolean) ?: false,
                callRecordings = callRecs,
            )
        }.getOrNull()
    }
}
