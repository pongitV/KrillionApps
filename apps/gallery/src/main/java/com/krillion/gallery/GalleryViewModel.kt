package com.krillion.gallery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.gallery.data.GalleryMediaLoader
import com.krillion.gallery.data.GalleryRepository
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryMediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel do Krillion Gallery gerenciando repositório, filtros, cofre, mídia externa e lista de mídia.
 */
class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    val repository = GalleryRepository(application)
    val database: StateFlow<GalleryDatabase> = repository.database

    private val _safItems = MutableStateFlow<List<GalleryMediaItem>>(emptyList())
    private val _externalViewItem = MutableStateFlow<GalleryMediaItem?>(null)
    val externalViewItem: StateFlow<GalleryMediaItem?> = _externalViewItem.asStateFlow()

    private val _mediaItems = MutableStateFlow<List<GalleryMediaItem>>(emptyList())
    val mediaItems: StateFlow<List<GalleryMediaItem>> = _mediaItems.asStateFlow()

    fun refreshMedia(hasPermission: Boolean) {
        if (!hasPermission) return
        viewModelScope.launch {
            val queried = GalleryMediaLoader.queryDeviceMedia(getApplication())
            val saf = _safItems.value
            _mediaItems.value = (saf + queried).distinctBy { it.uriString }
        }
    }

    fun addSafMediaItem(item: GalleryMediaItem) {
        val currentSaf = _safItems.value
        if (currentSaf.none { it.uriString == item.uriString }) {
            _safItems.value = listOf(item) + currentSaf
        }
        val current = _mediaItems.value
        if (current.none { it.uriString == item.uriString }) {
            _mediaItems.value = listOf(item) + current
        }
    }

    fun setExternalViewItem(item: GalleryMediaItem?) {
        _externalViewItem.value = item
    }
}
