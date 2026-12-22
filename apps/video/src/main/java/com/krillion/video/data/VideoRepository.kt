package com.krillion.video.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.video.model.VideoDatabase
import com.krillion.video.model.VideoJsonCodec
import com.krillion.video.model.defaultVideoFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório local em JSON para filtros editáveis, retomada de vídeo e preferências de reprodução.
 */
class VideoRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_video_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<VideoDatabase> = _database.asStateFlow()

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
        update { db -> db.copy(filters = defaultVideoFilters()) }
    }

    fun toggleFavorite(uriString: String) {
        update { db ->
            val next = if (uriString in db.favoriteUris) db.favoriteUris - uriString else db.favoriteUris + uriString
            db.copy(favoriteUris = next)
        }
    }

    fun saveResumePosition(uriString: String, positionMs: Long) {
        update { db ->
            val next = db.resumePositionsMs.toMutableMap()
            if (positionMs > 1000L) next[uriString] = positionMs else next.remove(uriString)
            db.copy(resumePositionsMs = next)
        }
    }

    fun setSubtitleScale(scale: Float) {
        update { db -> db.copy(subtitleFontScale = scale.coerceIn(0.75f, 1.75f)) }
    }

    fun setDefaultSpeed(speed: Float) {
        update { db -> db.copy(defaultSpeed = speed.coerceIn(0.25f, 2.5f)) }
    }

    fun exportJson(): String = VideoJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = VideoJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, VideoJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (VideoDatabase) -> VideoDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, VideoJsonCodec.encode(next))
    }

    private fun loadInitial(): VideoDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return VideoJsonCodec.decode(raw) ?: VideoDatabase()
    }
}
