package com.krillion.video

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import com.krillion.video.data.VideoLibraryLoader
import com.krillion.video.data.VideoRepository
import com.krillion.video.model.VideoLibraryItem

/**
 * Activity principal do Krillion Video com gestos, loop A-B, velocidade e legendas `.srt`/`.ass`/`.vtt`.
 */
class MainActivity : KrillionActivity() {
    private var externalVideoUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingVideoIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingVideoIntent(intent)
    }

    private fun handleIncomingVideoIntent(intent: Intent?) {
        val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data?.toString()
        if (!uri.isNullOrBlank()) {
            externalVideoUri = uri
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { VideoRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(VideoTab.VIDEOS) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var playingUri by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var videos by remember { mutableStateOf<List<VideoLibraryItem>>(emptyList()) }
        var hasPermission by remember { mutableStateOf(checkVideoPerm()) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        LaunchedEffect(hasPermission, refreshNonce) {
            if (hasPermission) {
                videos = VideoLibraryLoader.queryVideos(applicationContext)
            }
        }

        LaunchedEffect(externalVideoUri) {
            val incoming = externalVideoUri ?: return@LaunchedEffect
            playingUri = incoming
            externalVideoUri = null
        }

        hostContent {
            VideoApp(
                appState = appState,
                database = db,
                videos = videos,
                hasVideoPermission = hasPermission,
                onPermissionResult = { granted ->
                    hasPermission = granted
                    if (granted) refreshNonce++
                },
                onAddSafVideo = { item ->
                    if (videos.none { it.uriString == item.uriString }) {
                        videos = listOf(item) + videos
                    }
                    playingUri = item.uriString
                },
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                selectedFolder = selectedFolder,
                onSelectFolder = { f ->
                    selectedFolder = f
                    if (f != null) selectedTab = VideoTab.VIDEOS
                },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                playingUri = playingUri,
                onPlayUri = { playingUri = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                onRefresh = {
                    hasPermission = checkVideoPerm()
                    refreshNonce++
                },
                repository = repository,
            )
        }
    }

    private fun checkVideoPerm(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }
}
