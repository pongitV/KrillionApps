package com.krillion.recorder.model

import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro em Kotlin para metadados, capítulos e preferências do Krillion Recorder.
 */
object RecorderJsonCodec {
    fun encode(db: RecorderDatabase): String {
        val sb = StringBuilder(1024)
        sb.append('{')
        sb.append("\"settings\":{")
        sb.append("\"format\":"); KrillionJson.appendQuoted(sb, db.settings.format.name)
        sb.append(",\"sampleRateHz\":").append(db.settings.sampleRateHz)
        sb.append(",\"gainMultiplier\":").append(db.settings.gainMultiplier)
        sb.append(",\"playbackSpeed\":").append(db.settings.playbackSpeed)
        sb.append("},\"entries\":[")
        db.entries.forEachIndexed { idx, entry ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":"); KrillionJson.appendQuoted(sb, entry.id)
            sb.append(",\"title\":"); KrillionJson.appendQuoted(sb, entry.title)
            sb.append(",\"fileName\":"); KrillionJson.appendQuoted(sb, entry.fileName)
            sb.append(",\"format\":"); KrillionJson.appendQuoted(sb, entry.format.name)
            sb.append(",\"sampleRateHz\":").append(entry.sampleRateHz)
            sb.append(",\"channels\":").append(entry.channels)
            sb.append(",\"durationMs\":").append(entry.durationMs)
            sb.append(",\"sizeBytes\":").append(entry.sizeBytes)
            sb.append(",\"createdAtMillis\":").append(entry.createdAtMillis)
            sb.append(",\"trashedAtMillis\":").append(entry.trashedAtMillis ?: "null")
            sb.append(",\"chapters\":[")
            entry.chapters.forEachIndexed { cIdx, chapter ->
                if (cIdx > 0) sb.append(',')
                sb.append('{')
                sb.append("\"id\":"); KrillionJson.appendQuoted(sb, chapter.id)
                sb.append(",\"label\":"); KrillionJson.appendQuoted(sb, chapter.label)
                sb.append(",\"positionMs\":").append(chapter.positionMs)
                sb.append('}')
            }
            sb.append("],\"isCallRecording\":").append(entry.isCallRecording)
            sb.append(",\"waveformPreview\":[")
            entry.waveformPreview.forEachIndexed { wIdx, sample ->
                if (wIdx > 0) sb.append(',')
                sb.append(sample)
            }
            sb.append("]}")
        }
        sb.append("],\"dismissedCallRecordingIds\":")
        KrillionJson.appendStringList(sb, db.dismissedCallRecordingIds)
        sb.append('}')
        return sb.toString()
    }

    fun decode(rawJson: String): RecorderDatabase? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val settingsMap = root["settings"] as? Map<*, *>
        val formatName = settingsMap?.get("format") as? String
        val format = RecordingFormat.entries.firstOrNull { it.name == formatName } ?: RecordingFormat.WAV
        val sampleRate = ((settingsMap?.get("sampleRateHz") as? Number)?.toInt() ?: 44100)
            .let { if (it in SUPPORTED_SAMPLE_RATES) it else 44100 }
        val gain = ((settingsMap?.get("gainMultiplier") as? Number)?.toFloat() ?: 1.0f).coerceIn(0.5f, 4.0f)
        val speed = ((settingsMap?.get("playbackSpeed") as? Number)?.toFloat() ?: 1.0f).coerceIn(0.75f, 2.0f)

        val entriesRaw = root["entries"] as? List<*> ?: emptyList<Any?>()
        val entries = entriesRaw.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val fileName = m["fileName"] as? String ?: return@mapNotNull null
            if (fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) return@mapNotNull null
            val title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: fileName
            val fmt = RecordingFormat.entries.firstOrNull { it.name == m["format"] as? String } ?: RecordingFormat.WAV
            val chapters = (m["chapters"] as? List<*>)?.mapNotNull { cItem ->
                val cm = cItem as? Map<*, *> ?: return@mapNotNull null
                val cid = cm["id"] as? String ?: return@mapNotNull null
                val label = cm["label"] as? String ?: return@mapNotNull null
                val pos = (cm["positionMs"] as? Number)?.toLong() ?: 0L
                ChapterBookmark(id = cid, label = label, positionMs = pos.coerceAtLeast(0L))
            } ?: emptyList()
            val preview = (m["waveformPreview"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat()?.coerceIn(0f, 1f) }
                ?: emptyList()
            RecordingEntry(
                id = id,
                title = title,
                fileName = fileName,
                format = fmt,
                sampleRateHz = (m["sampleRateHz"] as? Number)?.toInt() ?: 44100,
                channels = ((m["channels"] as? Number)?.toInt() ?: 1).coerceIn(1, 2),
                durationMs = ((m["durationMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                sizeBytes = ((m["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                createdAtMillis = (m["createdAtMillis"] as? Number)?.toLong() ?: 0L,
                trashedAtMillis = (m["trashedAtMillis"] as? Number)?.toLong(),
                chapters = chapters,
                waveformPreview = preview,
                isCallRecording = (m["isCallRecording"] as? Boolean) ?: false,
            )
        }
        val dismissedIds = (root["dismissedCallRecordingIds"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.distinct()
            .orEmpty()
        return RecorderDatabase(
            entries = entries,
            settings = RecorderSettings(
                format = format,
                sampleRateHz = sampleRate,
                gainMultiplier = gain,
                playbackSpeed = speed,
            ),
            dismissedCallRecordingIds = dismissedIds,
        )
    }

    val SUPPORTED_SAMPLE_RATES = setOf(16000, 44100, 48000)
}
