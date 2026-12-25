package com.krillion.music

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.music.data.MusicLibraryLoader
import com.krillion.music.data.MusicRepository
import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.TrueShuffleDeck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel do Krillion Music preservando biblioteca, repositório e deck shuffle entre recriações.
 */
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    val repository = MusicRepository(application)
    val viewPrefsRepo = KrillionViewPrefsRepository(application, "music")
    val shuffleDeck = TrueShuffleDeck()
    val database: StateFlow<MusicDatabase> = repository.database

    private val _rawTracks = MutableStateFlow<List<AudioTrackItem>>(emptyList())
    val rawTracks: StateFlow<List<AudioTrackItem>> = _rawTracks.asStateFlow()

    fun refreshLibrary(hasPermission: Boolean) {
        if (!hasPermission) return
        viewModelScope.launch {
            _rawTracks.value = MusicLibraryLoader.queryTracks(getApplication())
        }
    }

    fun addSafTrack(item: AudioTrackItem) {
        val current = _rawTracks.value
        if (current.none { it.uriString == item.uriString }) {
            _rawTracks.value = listOf(item) + current
        }
    }

    fun mergeLanTracks(items: List<AudioTrackItem>) {
        val current = _rawTracks.value
        val existing = current.mapTo(HashSet()) { it.uriString }
        val newOnes = items.filter { it.uriString !in existing }
        if (newOnes.isNotEmpty()) {
            _rawTracks.value = current + newOnes
        }
    }
}
