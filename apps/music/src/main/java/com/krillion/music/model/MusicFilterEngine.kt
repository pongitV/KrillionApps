package com.krillion.music.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Avaliador puro de filtros editáveis para biblioteca musical offline.
 */
object MusicFilterEngine {
    fun matches(
        track: AudioTrackItem,
        tags: List<String>,
        isFavorite: Boolean,
        savedPosMs: Long,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val tagsLower = tags.map { it.lowercase() }
        val mimeAndTitle = "${track.mimeType} ${track.title}".lowercase()
        return tokens.any { token ->
            when {
                token == "tag:fav" -> isFavorite || "fav" in tagsLower
                token.startsWith("tag:") -> {
                    val t = token.removePrefix("tag:").trim()
                    t.isEmpty() || tagsLower.any { it.contains(t) }
                }
                token.startsWith("dur_min:>") -> {
                    val min = token.removePrefix("dur_min:>").toLongOrNull() ?: 0L
                    track.durationMs >= min * 60_000L
                }
                token.startsWith("dur_min:<") -> {
                    val max = token.removePrefix("dur_min:<").toLongOrNull() ?: Long.MAX_VALUE
                    track.durationMs <= max * 60_000L
                }
                token.startsWith("ext:") -> {
                    val ext = token.removePrefix("ext:").trim()
                    ext.isNotEmpty() && (mimeAndTitle.contains(ext) || (ext == "flac" && mimeAndTitle.contains("x-flac")))
                }
                token.startsWith("folder:") -> {
                    val f = token.removePrefix("folder:").trim()
                    f.isEmpty() || track.folderName.lowercase().contains(f)
                }
                token == "state:resumable" -> savedPosMs > 0L
                else -> {
                    track.title.lowercase().contains(token) ||
                        track.artist.lowercase().contains(token) ||
                        track.album.lowercase().contains(token) ||
                        track.folderName.lowercase().contains(token) ||
                        mimeAndTitle.contains(token)
                }
            }
        }
    }
}

/**
 * Regras puras para repetição A-B e curvas padrão do equalizador de 5 bandas.
 */
object AbRepeatEngine {
    fun shouldLoopBack(positionMs: Long, pointAMs: Long?, pointBMs: Long?): Boolean {
        if (pointAMs == null || pointBMs == null) return false
        if (pointBMs <= pointAMs) return false
        return positionMs >= pointBMs
    }

    fun presetBandsMb(preset: EqPresetId): List<Int> = when (preset) {
        EqPresetId.FLAT -> listOf(0, 0, 0, 0, 0)
        EqPresetId.BASS_BOOST -> listOf(750, 450, 0, 100, 200)
        EqPresetId.VOCAL -> listOf(-250, 100, 600, 450, 100)
        EqPresetId.ROCK -> listOf(550, 250, -150, 400, 650)
        EqPresetId.ACOUSTIC -> listOf(300, 150, 200, 450, 500)
        EqPresetId.HARMAN -> listOf(300, 100, 0, 250, 100)
        EqPresetId.CUSTOM -> listOf(0, 0, 0, 0, 0)
    }

    /**
     * Curvas de referência em dB para o equalizador paramétrico biquad de 10 bandas (31 Hz a 16 kHz).
     */
    fun preset10BandsDb(preset: EqPresetId): List<Float> = when (preset) {
        EqPresetId.FLAT -> List(10) { 0f }
        EqPresetId.BASS_BOOST -> listOf(7.0f, 6.0f, 4.0f, 1.5f, 0f, 0f, 0.5f, 1.0f, 1.5f, 2.0f)
        EqPresetId.VOCAL -> listOf(-2.5f, -1.5f, 0.5f, 1.5f, 4.0f, 5.5f, 4.5f, 3.0f, 1.0f, 0f)
        EqPresetId.ROCK -> listOf(5.5f, 4.0f, 2.5f, 0.5f, -1.5f, -1.0f, 2.0f, 4.0f, 5.5f, 6.0f)
        EqPresetId.ACOUSTIC -> listOf(3.0f, 2.5f, 1.5f, 1.0f, 1.5f, 2.0f, 3.5f, 4.5f, 4.0f, 3.0f)
        EqPresetId.HARMAN -> listOf(3.5f, 3.0f, 1.5f, 0f, -0.5f, 0f, 1.5f, 2.5f, 1.5f, 0.5f)
        EqPresetId.CUSTOM -> List(10) { 0f }
    }
}

/**
 * Baralho de embaralhamento real (Fisher-Yates): toca todas as faixas sem repetição
 * até completar o ciclo inteiro antes de embaralhar novamente.
 */
class TrueShuffleDeck {
    private var order: MutableList<String> = mutableListOf()
    private var cursor: Int = -1

    fun syncQueue(uris: List<String>, currentUri: String?) {
        if (uris.isEmpty()) {
            order.clear()
            cursor = -1
            return
        }
        val uriSet = uris.toSet()
        if (order.size != uris.size || order.any { it !in uriSet }) {
            val shuffled = uris.toMutableList()
            shuffled.shuffle()
            if (currentUri != null && shuffled.remove(currentUri)) {
                shuffled.add(0, currentUri)
                cursor = 0
            } else {
                cursor = -1
            }
            order = shuffled
        } else if (currentUri != null) {
            val idx = order.indexOf(currentUri)
            if (idx >= 0) cursor = idx
        }
    }

    fun nextUri(uris: List<String>, currentUri: String?, repeatAll: Boolean): String? {
        if (uris.isEmpty()) return null
        syncQueue(uris, currentUri)
        val nextPos = cursor + 1
        return if (nextPos < order.size) {
            cursor = nextPos
            order[cursor]
        } else if (repeatAll || order.size > 1) {
            val lastPlayed = order.lastOrNull()
            order.shuffle()
            // Evita repetir imediatamente a última faixa na virada do ciclo
            if (order.size > 1 && order.first() == lastPlayed) {
                val swap = order[1]
                order[1] = order[0]
                order[0] = swap
            }
            cursor = 0
            order.firstOrNull()
        } else {
            null
        }
    }

    fun previousUri(uris: List<String>, currentUri: String?): String? {
        if (uris.isEmpty()) return null
        syncQueue(uris, currentUri)
        val prevPos = (cursor - 1).coerceAtLeast(0)
        cursor = prevPos
        return order.getOrNull(cursor)
    }

    fun reset() {
        order.clear()
        cursor = -1
    }
}

/**
 * Regras puras para ordem de reprodução com Shuffle e Repeat (Off, All, One).
 */
object PlaybackOrderEngine {
    fun resolveNextIndex(
        currentIndex: Int,
        size: Int,
        repeatMode: RepeatMode,
        shuffleEnabled: Boolean,
        randomSeed: Long = System.nanoTime(),
    ): Int? {
        if (size <= 0) return null
        if (repeatMode == RepeatMode.ONE) {
            return currentIndex.coerceIn(0, size - 1)
        }
        if (shuffleEnabled && size > 1) {
            val rng = kotlin.random.Random(randomSeed)
            var pick = rng.nextInt(size - 1)
            if (pick >= currentIndex) pick += 1
            return pick
        }
        val next = currentIndex + 1
        return when {
            next < size -> next
            repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    fun resolvePreviousIndex(
        currentIndex: Int,
        size: Int,
        repeatMode: RepeatMode,
    ): Int? {
        if (size <= 0) return null
        if (repeatMode == RepeatMode.ONE) {
            return currentIndex.coerceIn(0, size - 1)
        }
        val prev = currentIndex - 1
        return when {
            prev >= 0 -> prev
            repeatMode == RepeatMode.ALL -> size - 1
            else -> 0
        }
    }
}

/**
 * Resolução local de overrides de tags e agrupamento de biblioteca por álbum, artista ou pasta.
 */
object TrackMetadataResolver {
    fun applyOverride(track: AudioTrackItem, override: TrackTagOverride?): AudioTrackItem {
        if (override == null) return track
        return track.copy(
            title = override.title?.takeIf { it.isNotBlank() } ?: track.title,
            artist = override.artist?.takeIf { it.isNotBlank() } ?: track.artist,
            album = override.album?.takeIf { it.isNotBlank() } ?: track.album,
            genre = override.genre?.takeIf { it.isNotBlank() } ?: track.genre,
            year = override.year?.takeIf { it > 0 } ?: track.year,
            trackNumber = override.trackNumber?.takeIf { it > 0 } ?: track.trackNumber,
        )
    }

    fun groupByAlbum(tracks: List<AudioTrackItem>): Map<String, List<AudioTrackItem>> =
        tracks.groupBy { it.album.ifBlank { "Unknown Album" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
            .mapValues { (_, list) -> list.sortedWith(compareBy({ if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }, { it.title })) }

    fun groupByArtist(tracks: List<AudioTrackItem>): Map<String, List<AudioTrackItem>> =
        tracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.album }, { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }, { it.title })) }

    fun groupByFolder(tracks: List<AudioTrackItem>): Map<String, List<AudioTrackItem>> =
        tracks.groupBy { it.folderName.ifBlank { "Music" } }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
            .mapValues { (_, list) -> list.sortedBy { it.title } }
}
