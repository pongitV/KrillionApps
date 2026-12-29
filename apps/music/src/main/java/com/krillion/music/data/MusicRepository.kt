package com.krillion.music.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.music.dsp.AutoEqProfile
import com.krillion.music.model.AbRepeatEngine
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicJsonCodec
import com.krillion.music.model.MusicPlaylist
import com.krillion.music.model.MusicQueue
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.TrackTagOverride
import com.krillion.music.model.defaultMusicFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Repositório local para filas múltiplas estilo Musicolet, letras `.lrc`, filtros editáveis e presets de EQ.
 */
class MusicRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_music_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<MusicDatabase> = _database.asStateFlow()

    fun addFilter(label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    fun deleteFilter(id: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    fun moveFilter(id: String, delta: Int) {
        update { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    fun resetFilters() {
        update { db -> db.copy(filters = defaultMusicFilters()) }
    }

    fun toggleFavorite(uriString: String) {
        update { db ->
            val next = if (uriString in db.favoriteUris) db.favoriteUris - uriString else db.favoriteUris + uriString
            db.copy(favoriteUris = next)
        }
    }

    fun savePosition(uriString: String, positionMs: Long) {
        update { db ->
            val next = db.savedPositionsMs.toMutableMap()
            if (positionMs > 0L) next[uriString] = positionMs else next.remove(uriString)
            db.copy(savedPositionsMs = next)
        }
    }

    fun setLyrics(uriString: String, rawLrc: String) {
        update { db ->
            val next = db.lyricsByUri.toMutableMap()
            if (rawLrc.isBlank()) next.remove(uriString) else next[uriString] = rawLrc
            db.copy(lyricsByUri = next)
        }
    }

    fun setAutoFetchLyricsOnline(enabled: Boolean) {
        update { it.copy(autoFetchLyricsOnline = enabled) }
    }

    fun setFolderSelection(includedPaths: List<String>, customized: Boolean = true) {
        update { it.copy(includedFolderPaths = includedPaths.distinct().sorted(), folderFilterCustomized = customized) }
    }

    fun toggleIncludedFolder(path: String, allDiscoveredPaths: List<String>) {
        update { db ->
            val current = com.krillion.music.model.MusicFolderFilter
                .effectiveIncludedFolders(allDiscoveredPaths, db)
                .toMutableSet()
            if (path in current) current.remove(path) else current.add(path)
            db.copy(
                includedFolderPaths = current.toList().sorted(),
                folderFilterCustomized = true,
            )
        }
    }

    fun resetFolderFilterToDefault() {
        update { it.copy(includedFolderPaths = emptyList(), folderFilterCustomized = false) }
    }

    fun createQueue(name: String) {
        val q = MusicQueue(id = UUID.randomUUID().toString(), name = name.trim().ifBlank { "Queue" })
        update { db -> db.copy(queues = db.queues + q, activeQueueId = q.id) }
    }

    fun selectQueue(id: String) {
        update { db -> db.copy(activeQueueId = id) }
    }

    fun deleteQueue(id: String) {
        update { db ->
            if (db.queues.size <= 1) return@update db
            val remaining = db.queues.filterNot { it.id == id }
            val nextActive = if (db.activeQueueId == id) remaining.first().id else db.activeQueueId
            db.copy(queues = remaining, activeQueueId = nextActive)
        }
    }

    fun addTrackToActiveQueue(uriString: String) {
        update { db ->
            db.copy(
                queues = db.queues.map { q ->
                    if (q.id == db.activeQueueId && uriString !in q.trackUris) {
                        q.copy(trackUris = q.trackUris + uriString)
                    } else {
                        q
                    }
                },
            )
        }
    }

    fun removeTrackFromQueue(queueId: String, uriString: String) {
        update { db ->
            db.copy(
                queues = db.queues.map { q ->
                    if (q.id == queueId) q.copy(trackUris = q.trackUris - uriString) else q
                },
            )
        }
    }

    fun replaceActiveQueueTracks(trackUris: List<String>) {
        update { db ->
            db.copy(
                queues = db.queues.map { q ->
                    if (q.id == db.activeQueueId) q.copy(trackUris = trackUris.distinct()) else q
                },
            )
        }
    }

    fun insertTrackNextInActiveQueue(currentUri: String?, uriString: String) {
        update { db ->
            db.copy(
                queues = db.queues.map { q ->
                    if (q.id != db.activeQueueId) return@map q
                    val list = q.trackUris.toMutableList()
                    list.remove(uriString)
                    val curIdx = if (currentUri != null) list.indexOf(currentUri) else -1
                    val insertIdx = if (curIdx >= 0) curIdx + 1 else 0
                    list.add(insertIdx.coerceIn(0, list.size), uriString)
                    q.copy(trackUris = list)
                },
            )
        }
    }

    fun moveTrackInQueue(queueId: String, uriString: String, delta: Int) {
        update { db ->
            db.copy(
                queues = db.queues.map { q ->
                    if (q.id != queueId) return@map q
                    q.copy(trackUris = swapListItem(q.trackUris, uriString, delta))
                },
            )
        }
    }

    fun toggleShuffle() {
        update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        update { db ->
            val next = when (db.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            db.copy(repeatMode = next)
        }
    }

    fun createPlaylist(name: String, initialUris: List<String> = emptyList()): String {
        val id = UUID.randomUUID().toString()
        val pl = MusicPlaylist(id = id, name = name.trim().ifBlank { "Playlist" }, trackUris = initialUris.distinct())
        update { db -> db.copy(playlists = db.playlists + pl) }
        return id
    }

    fun renamePlaylist(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(playlists = db.playlists.map { if (it.id == id) it.copy(name = clean) else it })
        }
    }

    fun deletePlaylist(id: String) {
        update { db -> db.copy(playlists = db.playlists.filterNot { it.id == id }) }
    }

    fun addTrackToPlaylist(playlistId: String, uriString: String) {
        update { db ->
            db.copy(
                playlists = db.playlists.map { pl ->
                    if (pl.id == playlistId && uriString !in pl.trackUris) {
                        pl.copy(trackUris = pl.trackUris + uriString)
                    } else {
                        pl
                    }
                },
            )
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, uriString: String) {
        update { db ->
            db.copy(
                playlists = db.playlists.map { pl ->
                    if (pl.id == playlistId) pl.copy(trackUris = pl.trackUris - uriString) else pl
                },
            )
        }
    }

    fun moveTrackInPlaylist(playlistId: String, uriString: String, delta: Int) {
        update { db ->
            db.copy(
                playlists = db.playlists.map { pl ->
                    if (pl.id != playlistId) return@map pl
                    pl.copy(trackUris = swapListItem(pl.trackUris, uriString, delta))
                },
            )
        }
    }

    fun setTagOverride(uriString: String, override: TrackTagOverride) {
        update { db ->
            val next = db.tagOverrides.toMutableMap()
            next[uriString] = override
            db.copy(tagOverrides = next)
        }
    }

    fun clearTagOverride(uriString: String) {
        update { db ->
            val next = db.tagOverrides.toMutableMap()
            next.remove(uriString)
            db.copy(tagOverrides = next)
        }
    }

    private fun swapListItem(list: List<String>, target: String, delta: Int): List<String> {
        val idx = list.indexOf(target)
        if (idx < 0) return list
        val dst = (idx + delta).coerceIn(0, list.lastIndex)
        if (dst == idx) return list
        return list.toMutableList().apply {
            val item = removeAt(idx)
            add(dst, item)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        update { it.copy(eqEnabled = enabled) }
    }

    fun setEqPreset(preset: EqPresetId) {
        update { db ->
            val bands5 = if (preset == EqPresetId.CUSTOM) db.customEqBandsMb else AbRepeatEngine.presetBandsMb(preset)
            val bands10 = if (preset == EqPresetId.CUSTOM) db.customEq10BandsDb else AbRepeatEngine.preset10BandsDb(preset)
            db.copy(
                eqPreset = preset,
                customEqBandsMb = bands5,
                customEq10BandsDb = bands10,
                eqEnabled = true,
            )
        }
    }

    fun setEqBand(index: Int, valueMb: Int) {
        update { db ->
            val bands = db.customEqBandsMb.toMutableList()
            if (index in bands.indices) bands[index] = valueMb
            db.copy(eqPreset = EqPresetId.CUSTOM, customEqBandsMb = bands, eqEnabled = true)
        }
    }

    fun setEq10Band(index: Int, gainDb: Float) {
        update { db ->
            val bands10 = db.customEq10BandsDb.toMutableList()
            if (index in bands10.indices) bands10[index] = gainDb.coerceIn(-12f, 12f)
            // Mantém o EQ nativo de 5 bandas sincronizado para fallback do MediaPlayer.
            val bands5 = listOf(
                ((bands10.getOrElse(0) { 0f } + bands10.getOrElse(1) { 0f }) * 50f).toInt(),
                ((bands10.getOrElse(2) { 0f } + bands10.getOrElse(3) { 0f }) * 50f).toInt(),
                ((bands10.getOrElse(4) { 0f } + bands10.getOrElse(5) { 0f }) * 50f).toInt(),
                ((bands10.getOrElse(6) { 0f } + bands10.getOrElse(7) { 0f }) * 50f).toInt(),
                ((bands10.getOrElse(8) { 0f } + bands10.getOrElse(9) { 0f }) * 50f).toInt(),
            ).map { it.coerceIn(-1500, 1500) }
            db.copy(
                eqPreset = EqPresetId.CUSTOM,
                customEq10BandsDb = bands10,
                customEqBandsMb = bands5,
                eqEnabled = true,
            )
        }
    }

    fun setHiResEngineEnabled(enabled: Boolean) {
        update { it.copy(hiResEngineEnabled = enabled) }
    }

    fun setBitPerfectUsbDac(enabled: Boolean) {
        update { it.copy(bitPerfectUsbDac = enabled) }
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        update { it.copy(replayGainEnabled = enabled) }
    }

    fun setReplayGainMode(mode: com.krillion.music.model.ReplayGainMode) {
        update { it.copy(replayGainMode = mode) }
    }

    fun setUniversalReplayGainDb(gainDb: Float) {
        update { it.copy(universalReplayGainDb = gainDb.coerceIn(-18f, 18f)) }
    }

    fun setLimiterEnabled(enabled: Boolean) {
        update { it.copy(limiterEnabled = enabled) }
    }

    fun setCrossfeedEnabled(enabled: Boolean) {
        update { it.copy(crossfeedEnabled = enabled) }
    }

    fun setDitherEnabled(enabled: Boolean) {
        update { it.copy(ditherEnabled = enabled) }
    }

    fun setIrEnabled(enabled: Boolean) {
        update { it.copy(irEnabled = enabled) }
    }

    fun setIrProfile(name: String, taps: List<Float>) {
        update { it.copy(irName = name, irTaps = taps, irEnabled = taps.isNotEmpty()) }
    }

    fun clearIrProfile() {
        update { it.copy(irName = "", irTaps = emptyList(), irEnabled = false) }
    }

    fun setScannedReplayGain(uriString: String, gainDb: Float) {
        update { db ->
            db.copy(scannedReplayGainDb = db.scannedReplayGainDb + (uriString to gainDb))
        }
    }

    fun setSubsonicConfig(url: String, user: String, pass: String) {
        update { it.copy(subsonicUrl = url.trim(), subsonicUser = user.trim(), subsonicPass = pass) }
    }

    fun setDopOutputEnabled(enabled: Boolean) {
        update { it.copy(dopOutputEnabled = enabled) }
    }

    fun setPreampDb(preampDb: Float) {
        update { it.copy(preampDb = preampDb.coerceIn(-12f, 12f)) }
    }

    fun setBalance(balance: Float) {
        update { it.copy(balance = balance.coerceIn(-1f, 1f)) }
    }

    fun applyAutoEqProfile(profile: AutoEqProfile) {
        update { db ->
            db.copy(
                autoEqName = profile.name,
                parametricBands = profile.bands,
                preampDb = profile.preampDb.coerceIn(-12f, 12f),
                eqEnabled = true,
                eqPreset = EqPresetId.CUSTOM,
            )
        }
    }

    fun clearAutoEqProfile() {
        update { db ->
            db.copy(autoEqName = "", parametricBands = emptyList())
        }
    }

    fun setCustomCoverPath(uriString: String, path: String?) {
        update { db ->
            val next = db.customCoverPaths.toMutableMap()
            if (path.isNullOrBlank()) next.remove(uriString) else next[uriString] = path
            db.copy(customCoverPaths = next)
        }
    }

    fun setBassBoost(strength: Int) {
        update { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun exportJson(): String = MusicJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = MusicJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, MusicJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (MusicDatabase) -> MusicDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, MusicJsonCodec.encode(next))
    }

    private fun loadInitial(): MusicDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        val loaded = MusicJsonCodec.decode(raw) ?: return MusicDatabase()
        // Migração única: ativa opções de máxima qualidade de áudio sem sobrescrever escolhas futuras do usuário
        if (loaded.audioDefaultsVersion < 1) {
            val upgraded = loaded.copy(
                hiResEngineEnabled = true,
                bitPerfectUsbDac = true,
                replayGainEnabled = true,
                limiterEnabled = true,
                ditherEnabled = true,
                dopOutputEnabled = true,
                audioDefaultsVersion = 1,
            )
            AtomicFileStore.writeTextAtomic(file, MusicJsonCodec.encode(upgraded))
            return upgraded
        }
        return loaded
    }
}
