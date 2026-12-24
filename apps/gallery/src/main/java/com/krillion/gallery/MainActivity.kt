package com.krillion.gallery

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.gallery.data.GalleryMediaLoader
import com.krillion.gallery.data.GalleryRepository
import com.krillion.gallery.model.GalleryMediaItem

/**
 * Activity principal do Krillion Gallery com visualização offline, inspetor/removedor EXIF e cofre com PIN.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { GalleryRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(GalleryTab.TIMELINE) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedAlbum by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var viewingUri by rememberSaveable { mutableStateOf<String?>(null) }
        var vaultUnlocked by rememberSaveable { mutableStateOf(false) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var mediaItems by remember { mutableStateOf<List<GalleryMediaItem>>(emptyList()) }
        var hasPermission by remember { mutableStateOf(checkMediaPermission()) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        LaunchedEffect(hasPermission, refreshNonce) {
            if (hasPermission) {
                mediaItems = GalleryMediaLoader.queryDeviceMedia(applicationContext)
            }
        }

        hostContent {
            GalleryApp(
                appState = appState,
                database = db,
                mediaItems = mediaItems,
                hasMediaPermission = hasPermission,
                onPermissionResult = { granted ->
                    hasPermission = granted
                    if (granted) refreshNonce++
                },
                onAddSafMediaItem = { item ->
                    if (mediaItems.none { it.uriString == item.uriString }) {
                        mediaItems = listOf(item) + mediaItems
                    }
                    viewingUri = item.uriString
                },
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                selectedAlbum = selectedAlbum,
                onSelectAlbum = { album ->
                    selectedAlbum = album
                    if (album != null) selectedTab = GalleryTab.TIMELINE
                },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                viewingUri = viewingUri,
                onViewUri = { viewingUri = it },
                vaultUnlocked = vaultUnlocked,
                onVaultUnlockedChange = { vaultUnlocked = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                onRefresh = {
                    hasPermission = checkMediaPermission()
                    refreshNonce++
                },
                onCreateFilter = repository::addFilter,
                onUpdateFilter = repository::updateFilter,
                onDeleteFilter = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    repository.deleteFilter(id)
                },
                onMoveFilter = repository::moveFilter,
                onResetFilters = {
                    selectedFilterId = null
                    repository.resetFilters()
                },
                onSetRating = repository::setRating,
                onSetTags = repository::setTags,
                onToggleFavorite = repository::toggleFavorite,
                onSetVaultPin = repository::setVaultPin,
                onVerifyVaultPin = repository::verifyVaultPin,
                onAddVaultEntry = repository::addVaultEntry,
                onRemoveVaultEntry = repository::removeVaultEntry,
            )
        }
    }

    private fun checkMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }
}
