package com.krillion.gallery

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
    private var incomingViewUri by mutableStateOf<Uri?>(null)
    private var incomingViewMime by mutableStateOf<String?>(null)
    private var incomingViewNonce by mutableIntStateOf(0)
    private var isPickRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        handleIncomingGalleryIntent(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingGalleryIntent(intent)
    }

    private fun handleIncomingGalleryIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                uri?.let {
                    incomingViewUri = it
                    incomingViewMime = intent.type ?: contentResolver.getType(it)
                    incomingViewNonce++
                }
            }
            Intent.ACTION_PICK, Intent.ACTION_GET_CONTENT -> {
                isPickRequest = true
            }
        }
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var displayName: String? = null
        var sizeBytes = 0L
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }
        val safeName = displayName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Media"
        return safeName to sizeBytes
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val viewModel: GalleryViewModel = viewModel()
        val repository = viewModel.repository
        val db by viewModel.database.collectAsStateWithLifecycle()
        val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
        val externalViewItem by viewModel.externalViewItem.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(GalleryTab.TIMELINE) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedAlbum by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var viewingUri by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var hasPermission by remember { mutableStateOf(checkMediaPermission()) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        LaunchedEffect(hasPermission, refreshNonce) {
            viewModel.refreshMedia(hasPermission)
        }

        LaunchedEffect(incomingViewNonce) {
            val uri = incomingViewUri ?: return@LaunchedEffect
            val mime = incomingViewMime.orEmpty()
            incomingViewUri = null
            incomingViewMime = null
            val (displayName, sizeBytes) = queryDisplayNameAndSize(uri)
            val isVideo = mime.startsWith("video/", ignoreCase = true) ||
                displayName.substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")
            val item = GalleryMediaItem(
                uriString = uri.toString(),
                displayName = displayName,
                bucketName = "External",
                mimeType = mime.ifBlank { if (isVideo) "video/*" else "image/*" },
                sizeBytes = sizeBytes,
                width = 0,
                height = 0,
                durationMs = 0L,
                dateModifiedSec = System.currentTimeMillis() / 1000L,
                isVideo = isVideo,
            )
            viewModel.setExternalViewItem(item)
            viewingUri = item.uriString
        }

        hostContent {
            GalleryApp(
                appState = appState,
                database = db,
                mediaItems = mediaItems,
                externalViewItem = externalViewItem,
                onClearExternalViewItem = { viewModel.setExternalViewItem(null) },
                hasMediaPermission = hasPermission,
                onPermissionResult = { granted ->
                    hasPermission = granted
                    if (granted) refreshNonce++
                },
                onAddSafMediaItem = { item ->
                    viewModel.addSafMediaItem(item)
                    viewingUri = item.uriString
                },
                isPickMode = isPickRequest,
                onPickResult = { uriString ->
                    val data = Intent().setData(Uri.parse(uriString))
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    setResult(Activity.RESULT_OK, data)
                    finish()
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
