package com.krillion.music.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson
import com.krillion.core.common.KrillionSecretBox
import com.krillion.music.dsp.ParametricBand
import com.krillion.music.dsp.ParametricFilterType

/**
 * Codec JSON puro para filas múltiplas, filtros editáveis, favoritos, posições salvas e letras `.lrc`.
 */
object MusicJsonCodec {
    fun encode(db: MusicDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"activeQueueId\": "); KrillionJson.appendQuoted(sb, db.activeQueueId)
        sb.append(",\n  \"eqPreset\": "); KrillionJson.appendQuoted(sb, db.eqPreset.name)
        sb.append(",\n  \"eqEnabled\": ").append(db.eqEnabled)
        sb.append(",\n  \"bassBoostStrength\": ").append(db.bassBoostStrength)
        sb.append(",\n  \"hiResEngineEnabled\": ").append(db.hiResEngineEnabled)
        sb.append(",\n  \"bitPerfectUsbDac\": ").append(db.bitPerfectUsbDac)
        sb.append(",\n  \"replayGainEnabled\": ").append(db.replayGainEnabled)
        sb.append(",\n  \"replayGainMode\": "); KrillionJson.appendQuoted(sb, db.replayGainMode.name)
        sb.append(",\n  \"universalReplayGainDb\": ").append(db.universalReplayGainDb)
        sb.append(",\n  \"limiterEnabled\": ").append(db.limiterEnabled)
        sb.append(",\n  \"crossfeedEnabled\": ").append(db.crossfeedEnabled)
        sb.append(",\n  \"dopOutputEnabled\": ").append(db.dopOutputEnabled)
        sb.append(",\n  \"autoFetchLyricsOnline\": ").append(db.autoFetchLyricsOnline)
        sb.append(",\n  \"audioDefaultsVersion\": ").append(db.audioDefaultsVersion)
        sb.append(",\n  \"folderFilterCustomized\": ").append(db.folderFilterCustomized)
        sb.append(",\n  \"includedFolderPaths\": "); KrillionJson.appendStringList(sb, db.includedFolderPaths)
        sb.append(",\n  \"ditherEnabled\": ").append(db.ditherEnabled)
        sb.append(",\n  \"irEnabled\": ").append(db.irEnabled)
        sb.append(",\n  \"irName\": "); KrillionJson.appendQuoted(sb, db.irName)
        sb.append(",\n  \"irTaps\": [")
        db.irTaps.forEachIndexed { idx, v -> if (idx > 0) sb.append(','); sb.append(v) }
        sb.append("]")
        sb.append(",\n  \"subsonicUrl\": "); KrillionJson.appendQuoted(sb, db.subsonicUrl)
        sb.append(",\n  \"subsonicUser\": "); KrillionJson.appendQuoted(sb, db.subsonicUser)
        sb.append(",\n  \"subsonicPass\": "); KrillionJson.appendQuoted(sb, db.subsonicPass.takeIf { it.isNotEmpty() }?.let { KrillionSecretBox.encrypt(it) }.orEmpty())
        sb.append(",\n  \"scannedReplayGainDb\": {\n")
        val rgEntries = db.scannedReplayGainDb.entries.toList()
        rgEntries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": ").append(v)
        }
        sb.append("\n  }")
        sb.append(",\n  \"preampDb\": ").append(db.preampDb)
        sb.append(",\n  \"balance\": ").append(db.balance)
        sb.append(",\n  \"shuffleEnabled\": ").append(db.shuffleEnabled)
        sb.append(",\n  \"repeatMode\": "); KrillionJson.appendQuoted(sb, db.repeatMode.name)
        sb.append(",\n  \"autoEqName\": "); KrillionJson.appendQuoted(sb, db.autoEqName)
        sb.append(",\n  \"parametricBands\": [\n")
        db.parametricBands.forEachIndexed { idx, b ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"frequencyHz\": ").append(b.frequencyHz)
            sb.append(", \"gainDb\": ").append(b.gainDb)
            sb.append(", \"q\": ").append(b.q)
            sb.append(", \"type\": "); KrillionJson.appendQuoted(sb, b.type.name)
            sb.append(", \"enabled\": ").append(b.enabled).append('}')
        }
        sb.append("\n  ],\n  \"customCoverPaths\": {\n")
        val coverEntries = db.customCoverPaths.entries.toList()
        coverEntries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": "); KrillionJson.appendQuoted(sb, v)
        }
        sb.append("\n  },\n  \"customEqBandsMb\": [")
        db.customEqBandsMb.forEachIndexed { idx, v -> if (idx > 0) sb.append(','); sb.append(v) }
        sb.append("],\n  \"customEq10BandsDb\": [")
        db.customEq10BandsDb.forEachIndexed { idx, v -> if (idx > 0) sb.append(','); sb.append(v) }
        sb.append("],\n  \"filters\": "); KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"favoriteUris\": "); KrillionJson.appendStringList(sb, db.favoriteUris)
        sb.append(",\n  \"queues\": [\n")
        db.queues.forEachIndexed { idx, q ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, q.id)
            sb.append(", \"name\": "); KrillionJson.appendQuoted(sb, q.name)
            sb.append(", \"trackUris\": "); KrillionJson.appendStringList(sb, q.trackUris)
            sb.append('}')
        }
        sb.append("\n  ],\n  \"playlists\": [\n")
        db.playlists.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {\"id\": "); KrillionJson.appendQuoted(sb, p.id)
            sb.append(", \"name\": "); KrillionJson.appendQuoted(sb, p.name)
            sb.append(", \"trackUris\": "); KrillionJson.appendStringList(sb, p.trackUris)
            sb.append('}')
        }
        sb.append("\n  ],\n  \"tagOverrides\": {\n")
        val overrideEntries = db.tagOverrides.entries.toList()
        overrideEntries.forEachIndexed { idx, (uri, ov) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, uri)
            sb.append(": {\"title\": "); KrillionJson.appendNullableString(sb, ov.title)
            sb.append(", \"artist\": "); KrillionJson.appendNullableString(sb, ov.artist)
            sb.append(", \"album\": "); KrillionJson.appendNullableString(sb, ov.album)
            sb.append(", \"genre\": "); KrillionJson.appendNullableString(sb, ov.genre)
            sb.append(", \"year\": ").append(ov.year ?: 0)
            sb.append(", \"trackNumber\": ").append(ov.trackNumber ?: 0)
            sb.append('}')
        }
        sb.append("\n  },\n  \"trackTags\": {\n")
        val tagEntries = db.trackTags.entries.toList()
        tagEntries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": "); KrillionJson.appendStringList(sb, v)
        }
        sb.append("\n  },\n  \"savedPositionsMs\": {\n")
        val posEntries = db.savedPositionsMs.entries.toList()
        posEntries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": ").append(v)
        }
        sb.append("\n  },\n  \"lyricsByUri\": {\n")
        val lrcEntries = db.lyricsByUri.entries.toList()
        lrcEntries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, k)
            sb.append(": "); KrillionJson.appendQuoted(sb, v)
        }
        sb.append("\n  }\n}")
        return sb.toString()
    }

    fun decode(raw: String): MusicDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultMusicFilters() }
            val queues = (root["queues"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MusicQueue(
                    id = id,
                    name = (o["name"] as? String).orEmpty().ifBlank { "Queue" },
                    trackUris = (o["trackUris"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                )
            }.orEmpty().ifEmpty { listOf(MusicQueue("main", "Main Queue")) }
            val activeQueueId = (root["activeQueueId"] as? String)?.takeIf { id -> queues.any { it.id == id } }
                ?: queues.first().id
            val eqPreset = runCatching { EqPresetId.valueOf((root["eqPreset"] as? String).orEmpty()) }
                .getOrDefault(EqPresetId.FLAT)
            val customEq = (root["customEqBandsMb"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }
                ?.takeIf { it.size == 5 } ?: listOf(0, 0, 0, 0, 0)
            val customEq10 = (root["customEq10BandsDb"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }
                ?.takeIf { it.size == 10 } ?: List(10) { 0f }
            val favs = (root["favoriteUris"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            val playlists = (root["playlists"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val id = (o["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MusicPlaylist(
                    id = id,
                    name = (o["name"] as? String).orEmpty().ifBlank { "Playlist" },
                    trackUris = (o["trackUris"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                )
            }.orEmpty()
            val tagOverrides = buildMap<String, TrackTagOverride> {
                (root["tagOverrides"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val o = v as? Map<*, *> ?: return@forEach
                    put(
                        uri,
                        TrackTagOverride(
                            title = (o["title"] as? String)?.takeIf { it.isNotBlank() },
                            artist = (o["artist"] as? String)?.takeIf { it.isNotBlank() },
                            album = (o["album"] as? String)?.takeIf { it.isNotBlank() },
                            genre = (o["genre"] as? String)?.takeIf { it.isNotBlank() },
                            year = (o["year"] as? Number)?.toInt()?.takeIf { it > 0 },
                            trackNumber = (o["trackNumber"] as? Number)?.toInt()?.takeIf { it > 0 },
                        ),
                    )
                }
            }
            val repeatMode = runCatching { RepeatMode.valueOf((root["repeatMode"] as? String).orEmpty()) }
                .getOrDefault(RepeatMode.OFF)
            val parametricBands = (root["parametricBands"] as? List<*>)?.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val freq = (o["frequencyHz"] as? Number)?.toFloat() ?: return@mapNotNull null
                val type = runCatching { ParametricFilterType.valueOf((o["type"] as? String).orEmpty()) }
                    .getOrDefault(ParametricFilterType.PEAKING)
                ParametricBand(
                    frequencyHz = freq,
                    gainDb = (o["gainDb"] as? Number)?.toFloat() ?: 0f,
                    q = (o["q"] as? Number)?.toFloat() ?: 1.414f,
                    type = type,
                    enabled = (o["enabled"] as? Boolean) ?: true,
                )
            }.orEmpty()
            val coverPathsMap = buildMap<String, String> {
                (root["customCoverPaths"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val path = v as? String ?: return@forEach
                    if (path.isNotBlank()) put(uri, path)
                }
            }
            val tagsMap = buildMap<String, List<String>> {
                (root["trackTags"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val list = (v as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    if (list.isNotEmpty()) put(uri, list)
                }
            }
            val posMap = buildMap<String, Long> {
                (root["savedPositionsMs"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val ms = (v as? Number)?.toLong() ?: return@forEach
                    if (ms > 0L) put(uri, ms)
                }
            }
            val lrcMap = buildMap<String, String> {
                (root["lyricsByUri"] as? Map<*, *>)?.forEach { (k, v) ->
                    val uri = k as? String ?: return@forEach
                    val txt = v as? String ?: return@forEach
                    if (txt.isNotBlank()) put(uri, txt)
                }
            }
            MusicDatabase(
                filters = filters,
                queues = queues,
                activeQueueId = activeQueueId,
                favoriteUris = favs,
                trackTags = tagsMap,
                savedPositionsMs = posMap,
                lyricsByUri = lrcMap,
                eqPreset = eqPreset,
                eqEnabled = (root["eqEnabled"] as? Boolean) ?: false,
                customEqBandsMb = customEq,
                bassBoostStrength = (root["bassBoostStrength"] as? Number)?.toInt() ?: 0,
                hiResEngineEnabled = (root["hiResEngineEnabled"] as? Boolean) ?: true,
                bitPerfectUsbDac = (root["bitPerfectUsbDac"] as? Boolean) ?: true,
                replayGainEnabled = (root["replayGainEnabled"] as? Boolean) ?: true,
                replayGainMode = runCatching { ReplayGainMode.valueOf((root["replayGainMode"] as? String).orEmpty()) }
                    .getOrDefault(ReplayGainMode.TRACK),
                universalReplayGainDb = ((root["universalReplayGainDb"] as? Number)?.toFloat() ?: 0f).coerceIn(-18f, 18f),
                limiterEnabled = (root["limiterEnabled"] as? Boolean) ?: true,
                crossfeedEnabled = (root["crossfeedEnabled"] as? Boolean) ?: false,
                preampDb = ((root["preampDb"] as? Number)?.toFloat() ?: 0f).coerceIn(-12f, 12f),
                balance = ((root["balance"] as? Number)?.toFloat() ?: 0f).coerceIn(-1f, 1f),
                customEq10BandsDb = customEq10,
                playlists = playlists,
                tagOverrides = tagOverrides,
                shuffleEnabled = (root["shuffleEnabled"] as? Boolean) ?: false,
                repeatMode = repeatMode,
                autoEqName = (root["autoEqName"] as? String).orEmpty(),
                parametricBands = parametricBands,
                customCoverPaths = coverPathsMap,
                ditherEnabled = (root["ditherEnabled"] as? Boolean) ?: true,
                irEnabled = (root["irEnabled"] as? Boolean) ?: false,
                irName = (root["irName"] as? String).orEmpty(),
                irTaps = (root["irTaps"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }.orEmpty(),
                scannedReplayGainDb = buildMap {
                    (root["scannedReplayGainDb"] as? Map<*, *>)?.forEach { (k, v) ->
                        val uri = k as? String ?: return@forEach
                        val gain = (v as? Number)?.toFloat() ?: return@forEach
                        put(uri, gain)
                    }
                },
                subsonicUrl = (root["subsonicUrl"] as? String).orEmpty(),
                subsonicUser = (root["subsonicUser"] as? String).orEmpty(),
                subsonicPass = (root["subsonicPass"] as? String).orEmpty().takeIf { it.isNotEmpty() }?.let { KrillionSecretBox.decrypt(it) }.orEmpty(),
                dopOutputEnabled = (root["dopOutputEnabled"] as? Boolean) ?: true,
                autoFetchLyricsOnline = (root["autoFetchLyricsOnline"] as? Boolean) ?: true,
                audioDefaultsVersion = (root["audioDefaultsVersion"] as? Number)?.toInt() ?: 0,
                includedFolderPaths = (root["includedFolderPaths"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                folderFilterCustomized = (root["folderFilterCustomized"] as? Boolean) ?: false,
            )
        }.getOrNull()
    }
}
