package com.krillion.music.model

import androidx.compose.runtime.Immutable
import com.krillion.core.common.KrillionFilterItem
import com.krillion.music.dsp.ParametricBand

enum class EqPresetId {
    FLAT,
    BASS_BOOST,
    VOCAL,
    ROCK,
    ACOUSTIC,
    HARMAN,
    CUSTOM,
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class ReplayGainMode {
    UNIVERSAL,
    TRACK,
    ALBUM,
}

enum class LibraryBrowseMode {
    TRACKS,
    ALBUMS,
    ARTISTS,
    FOLDERS,
    PLAYLISTS,
}

@Immutable
data class AudioTrackItem(
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val year: Int = 0,
    val trackNumber: Int = 0,
    val albumId: Long = 0L,
    val genre: String = "",
    val relativePath: String = "",
)

@Immutable
data class TrackTagOverride(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val trackNumber: Int? = null,
)

data class MusicPlaylist(
    val id: String,
    val name: String,
    val trackUris: List<String> = emptyList(),
)

data class MusicQueue(
    val id: String,
    val name: String,
    val trackUris: List<String> = emptyList(),
)

data class MusicDatabase(
    val filters: List<KrillionFilterItem> = defaultMusicFilters(),
    val queues: List<MusicQueue> = listOf(MusicQueue(id = "main", name = "Main Queue")),
    val activeQueueId: String = "main",
    val favoriteUris: List<String> = emptyList(),
    val trackTags: Map<String, List<String>> = emptyMap(),
    val savedPositionsMs: Map<String, Long> = emptyMap(),
    val lyricsByUri: Map<String, String> = emptyMap(),
    val eqPreset: EqPresetId = EqPresetId.FLAT,
    val eqEnabled: Boolean = false,
    val customEqBandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val hiResEngineEnabled: Boolean = true,
    val bitPerfectUsbDac: Boolean = true,
    val replayGainEnabled: Boolean = true,
    val replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    val universalReplayGainDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val crossfeedEnabled: Boolean = false,
    val preampDb: Float = 0f,
    val balance: Float = 0f,
    val customEq10BandsDb: List<Float> = List(10) { 0f },
    val playlists: List<MusicPlaylist> = emptyList(),
    val tagOverrides: Map<String, TrackTagOverride> = emptyMap(),
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoEqName: String = "",
    val parametricBands: List<ParametricBand> = emptyList(),
    val customCoverPaths: Map<String, String> = emptyMap(),
    val ditherEnabled: Boolean = true,
    val irEnabled: Boolean = false,
    val irName: String = "",
    val irTaps: List<Float> = emptyList(),
    val scannedReplayGainDb: Map<String, Float> = emptyMap(),
    val subsonicUrl: String = "",
    val subsonicUser: String = "",
    val subsonicPass: String = "",
    val dopOutputEnabled: Boolean = true,
    val autoFetchLyricsOnline: Boolean = true,
    val audioDefaultsVersion: Int = 1,
    val includedFolderPaths: List<String> = emptyList(),
    val folderFilterCustomized: Boolean = false,
)

/**
 * Filtros editáveis padrão para biblioteca de músicas.
 */
fun defaultMusicFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "favorites", label = "Favorites", rule = "tag:fav"),
    KrillionFilterItem(id = "long", label = ">5 min", rule = "dur_min:>5"),
    KrillionFilterItem(id = "lossless", label = "Lossless", rule = "ext:flac,wav,opus"),
    KrillionFilterItem(id = "resumable", label = "Bookmarked", rule = "state:resumable"),
)
