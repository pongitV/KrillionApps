package com.krillion.gallery

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.gallery.data.GalleryMediaLoader
import com.krillion.gallery.model.CropAspect
import com.krillion.gallery.model.EditParams
import com.krillion.gallery.model.ExifMetadataSnapshot
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryFilterEngine
import com.krillion.gallery.model.GalleryMediaItem
import com.krillion.gallery.model.ImageEditorEngine
import com.krillion.gallery.model.MediaDuplicateEngine
import com.krillion.gallery.model.MediaAnnotation
import com.krillion.gallery.model.VaultMediaEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class GalleryTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TIMELINE(R.string.tab_timeline, Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    ALBUMS(R.string.tab_albums, Icons.Rounded.Collections, Icons.Outlined.Collections),
    VAULT(R.string.tab_vault, Icons.Rounded.Lock, Icons.Outlined.Lock),
}

/**
 * Interface principal do Krillion Gallery com filtros editáveis, remoção de EXIF/GPS e cofre privado por PIN.
 */
@Composable
fun GalleryApp(
    appState: KrillionAppState,
    database: GalleryDatabase,
    mediaItems: List<GalleryMediaItem>,
    hasMediaPermission: Boolean,
    onPermissionResult: (Boolean) -> Unit,
    onAddSafMediaItem: (GalleryMediaItem) -> Unit,
    selectedTab: GalleryTab,
    onSelectTab: (GalleryTab) -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedAlbum: String?,
    onSelectAlbum: (String?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    viewingUri: String?,
    onViewUri: (String?) -> Unit,
    vaultUnlocked: Boolean,
    onVaultUnlockedChange: (Boolean) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onSetRating: (String, Int) -> Unit,
    onSetTags: (String, List<String>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetVaultPin: (String) -> Unit,
    onVerifyVaultPin: (String) -> Boolean,
    onAddVaultEntry: (VaultMediaEntry) -> Unit,
    onRemoveVaultEntry: (String) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { map ->
        onPermissionResult(map.values.any { it })
    }

    val safPickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        var name = "Image"
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) name = c.getString(idx).orEmpty().ifBlank { "Image" }
        }
        val mime = context.contentResolver.getType(uri).orEmpty()
        onAddSafMediaItem(
            GalleryMediaItem(
                uriString = uri.toString(),
                displayName = name,
                bucketName = "SAF",
                mimeType = mime,
                sizeBytes = 0L,
                width = 0,
                height = 0,
                durationMs = 0L,
                dateModifiedSec = System.currentTimeMillis() / 1000L,
                isVideo = mime.startsWith("video/"),
            ),
        )
    }

    val vaultImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val entry = GalleryMediaLoader.importIntoVault(context, uri)
            if (entry != null) {
                onAddVaultEntry(entry)
                showMessage(appResources.getString(R.string.msg_vault_imported))
            } else {
                showMessage(appResources.getString(R.string.msg_action_failed))
            }
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = appString(selectedTab.labelRes),
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    IconButton(onClick = { safPickLauncher.launch(arrayOf("image/*", "video/*")) }) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = appString(R.string.btn_open_saf))
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.cd_refresh))
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    GalleryTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val label = appString(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        if (showSettingsScreen) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
                extraSections = {
                    KrillionSectionHeader(title = appString(R.string.tab_vault))
                    OutlinedButton(
                        onClick = { vaultImportLauncher.launch(arrayOf("image/*", "video/*")) },
                        enabled = database.vaultPinHash.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(appString(R.string.btn_import_vault))
                    }
                },
            )
        } else {
            val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
            when (selectedTab) {
                GalleryTab.TIMELINE -> TimelineScreen(
                    database = database,
                    mediaItems = mediaItems,
                    hasPermission = hasMediaPermission,
                    onRequestPermission = {
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        permLauncher.launch(perms)
                    },
                    selectedFilterId = selectedFilterId,
                    onSelectFilter = onSelectFilter,
                    selectedAlbum = selectedAlbum,
                    onClearAlbum = { onSelectAlbum(null) },
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onCreateFilter = onCreateFilter,
                    onUpdateFilter = onUpdateFilter,
                    onDeleteFilter = onDeleteFilter,
                    onMoveFilter = onMoveFilter,
                    onResetFilters = onResetFilters,
                    onViewItem = { onViewUri(it.uriString) },
                    modifier = contentModifier,
                )

                GalleryTab.ALBUMS -> AlbumsScreen(
                    mediaItems = mediaItems,
                    onSelectAlbum = onSelectAlbum,
                    modifier = contentModifier,
                )

                GalleryTab.VAULT -> VaultScreen(
                    database = database,
                    unlocked = vaultUnlocked,
                    onUnlockChanged = onVaultUnlockedChange,
                    onSetPin = onSetVaultPin,
                    onVerifyPin = onVerifyVaultPin,
                    onViewVaultEntry = { entry ->
                        val f = GalleryMediaLoader.resolveVaultFile(context, entry)
                        onViewUri(Uri.fromFile(f).toString())
                    },
                    onDeleteVaultEntry = { entry ->
                        GalleryMediaLoader.resolveVaultFile(context, entry).delete()
                        onRemoveVaultEntry(entry.id)
                    },
                    modifier = contentModifier,
                )
            }
        }
    }

    viewingUri?.let { uriStr ->
        val item = mediaItems.firstOrNull { it.uriString == uriStr }
            ?: GalleryMediaItem(uriStr, Uri.parse(uriStr).lastPathSegment ?: "Media", "Vault", "image/jpeg", 0L, 0, 0, 0L, 0L, false)
        FullscreenMediaDialog(
            item = item,
            annotation = database.annotations[uriStr] ?: MediaAnnotation(),
            onDismiss = { onViewUri(null) },
            onToggleFavorite = { onToggleFavorite(uriStr) },
            onUpdateAnnotation = { rating, tags ->
                onSetRating(uriStr, rating)
                onSetTags(uriStr, tags)
            },
            onShareClean = {
                scope.launch {
                    val file = GalleryMediaLoader.prepareCleanShareFile(context, Uri.parse(uriStr), item.displayName)
                    if (file == null) {
                        showMessage(appResources.getString(R.string.msg_action_failed))
                    } else {
                        val contentUri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "image/jpeg"
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, appResources.getString(DesignR.string.krillion_cd_share)))
                    }
                }
            },
        )
    }
}

@Composable
private fun TimelineScreen(
    database: GalleryDatabase,
    mediaItems: List<GalleryMediaItem>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    selectedFilterId: String?,
    onSelectFilter: (String?) -> Unit,
    selectedAlbum: String?,
    onClearAlbum: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetFilters: () -> Unit,
    onViewItem: (GalleryMediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val activeFilter = remember(database.filters, selectedFilterId) { database.filters.firstOrNull { it.id == selectedFilterId } }
    val filtered = remember(mediaItems, activeFilter, selectedAlbum, searchQuery, database.annotations) {
        val q = searchQuery.trim().lowercase()
        mediaItems.filter { item ->
            val ann = database.annotations[item.uriString]
            val okAlbum = selectedAlbum == null || item.bucketName == selectedAlbum
            val okFilter = activeFilter == null || GalleryFilterEngine.matches(item, ann, activeFilter)
            val okQuery = q.isEmpty() || item.displayName.lowercase().contains(q) || item.bucketName.lowercase().contains(q)
            okAlbum && okFilter && okQuery
        }
    }

    var showSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!hasPermission) {
                KrillionPermissionCard(
                    title = appString(R.string.perm_title),
                    subtitle = appString(R.string.perm_sub),
                    buttonLabel = appString(R.string.btn_grant_perm),
                    onRequestPermission = onRequestPermission,
                )
            }

        KrillionActiveSearchChip(
            query = searchQuery,
            onOpenSearch = { showSearchDialog = true },
            onClear = { onSearchQueryChange("") },
        )

        KrillionEditableFilterBar(
            filters = database.filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilter,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetFilters,
            showRuleField = true,
            ruleHint = appString(R.string.gallery_filter_rule_hint),
        )

        if (selectedAlbum != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(selectedAlbum, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = onClearAlbum) { Text(appString(DesignR.string.krillion_btn_close)) }
            }
        }
        val dupGroups = remember(filtered) { MediaDuplicateEngine.findPotentialDuplicates(filtered) }
        if (dupGroups.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = appString(R.string.duplicates_found_fmt, dupGroups.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (filtered.isEmpty()) {
            KrillionEmptyState(
                icon = Icons.Outlined.PhotoLibrary,
                title = appString(R.string.empty_media_title),
                subtitle = appString(R.string.empty_media_sub),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items = filtered, key = { it.uriString }) { item ->
                    MediaThumbnailTile(
                        item = item,
                        annotation = database.annotations[item.uriString],
                        onClick = { onViewItem(item) },
                    )
                }
            }
        }
        }
        KrillionFloatingSearchFab(
            hasActiveQuery = searchQuery.isNotBlank(),
            onClick = { showSearchDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (showSearchDialog) {
        KrillionSearchDialog(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = appResources.getString(R.string.hint_search_media, mediaItems.size),
            onDismiss = { showSearchDialog = false },
        )
    }
}

@Composable
private fun MediaThumbnailTile(
    item: GalleryMediaItem,
    annotation: MediaAnnotation?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var thumb by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item.uriString) {
        thumb = GalleryMediaLoader.loadThumbnail(context, item, 320)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        thumb?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (item.isVideo) {
            Icon(
                Icons.Outlined.PlayCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(30.dp),
            )
        }
        if (annotation != null && (annotation.rating > 0 || annotation.tags.contains("fav"))) {
            Icon(
                Icons.Outlined.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp),
            )
        }
    }
}

@Composable
private fun AlbumsScreen(
    mediaItems: List<GalleryMediaItem>,
    onSelectAlbum: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val grouped = remember(mediaItems) {
        mediaItems.groupBy { it.bucketName }.entries.sortedByDescending { it.value.size }
    }
    var gpsClusters by remember { mutableStateOf<List<com.krillion.gallery.model.GpsCluster>>(emptyList()) }
    LaunchedEffect(mediaItems) {
        gpsClusters = withContext(Dispatchers.IO) {
            val pts = mediaItems.filter { !it.isVideo }.take(80).mapNotNull { item ->
                val ex = runCatching { GalleryMediaLoader.readExif(context, Uri.parse(item.uriString)) }.getOrNull()
                if (ex != null && ex.hasGps && ex.gpsCoords.contains(",")) {
                    val parts = ex.gpsCoords.split(",")
                    val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull()
                    val lon = parts.getOrNull(1)?.trim()?.toDoubleOrNull()
                    if (lat != null && lon != null) Triple(item.uriString, lat, lon) else null
                } else null
            }
            ImageEditorEngine.clusterByGps(pts, precisionDecimals = 1)
        }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (gpsClusters.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.section_gps_map)) }
            items(items = gpsClusters, key = { "gps_${it.label}" }) { cluster ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(cluster.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = appResources.getString(R.string.album_count, cluster.count),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        items(items = grouped, key = { it.key }) { (bucket, list) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectAlbum(bucket) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Collections, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bucket, fontWeight = FontWeight.SemiBold)
                        Text(appResources.getString(R.string.album_count, list.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultScreen(
    database: GalleryDatabase,
    unlocked: Boolean,
    onUnlockChanged: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onViewVaultEntry: (VaultMediaEntry) -> Unit,
    onDeleteVaultEntry: (VaultMediaEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pinInput by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }

    if (database.vaultPinHash.isBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                Text(appString(R.string.vault_setup_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter(Char::isDigit).take(12) },
                    label = { Text(appString(R.string.vault_pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
                Button(enabled = pinInput.length >= 4, onClick = { onSetPin(pinInput); onUnlockChanged(true); pinInput = "" }) {
                    Text(appString(R.string.btn_set_pin))
                }
            }
        }
        return
    }

    if (!unlocked) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                Text(appString(R.string.vault_unlock_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter(Char::isDigit).take(12); wrongPin = false },
                    label = { Text(appString(R.string.vault_pin_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = wrongPin,
                    singleLine = true,
                )
                if (wrongPin) Text(appString(R.string.vault_wrong_pin), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        if (onVerifyPin(pinInput)) {
                            onUnlockChanged(true)
                            pinInput = ""
                        } else {
                            wrongPin = true
                        }
                    },
                ) { Text(appString(R.string.btn_unlock)) }
            }
        }
        return
    }

    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onUnlockChanged(false) }) { Text(appString(R.string.btn_lock_vault)) }
        }
        if (database.vaultItems.isEmpty()) {
            Text(appString(R.string.vault_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items = database.vaultItems, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { onViewVaultEntry(entry) },
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.originalName, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(String.format(Locale.US, "%.1f KB", entry.sizeBytes / 1024f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteVaultEntry(entry) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullscreenMediaDialog(
    item: GalleryMediaItem,
    annotation: MediaAnnotation,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onUpdateAnnotation: (Int, List<String>) -> Unit,
    onShareClean: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
    var exif by remember(item.uriString) { mutableStateOf<ExifMetadataSnapshot?>(null) }
    var showExif by remember { mutableStateOf(false) }
    var showTagEditor by remember { mutableStateOf(false) }
    var showPhotoEditor by remember { mutableStateOf(false) }
    var scale by remember(item.uriString) { mutableFloatStateOf(1f) }
    var offsetX by remember(item.uriString) { mutableFloatStateOf(0f) }
    var offsetY by remember(item.uriString) { mutableFloatStateOf(0f) }
    var rotation by remember(item.uriString) { mutableFloatStateOf(0f) }

    LaunchedEffect(item.uriString) {
        val uri = Uri.parse(item.uriString)
        bitmap = if (item.isVideo) GalleryMediaLoader.loadThumbnail(context, item, 1080) else GalleryMediaLoader.loadFullBitmap(context, uri)
        exif = GalleryMediaLoader.readExif(context, uri)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            bitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                            rotationZ = rotation
                        },
                )
            }

            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.65f)) {
                    Text(item.displayName, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(shape = RoundedCornerShape(20.dp), color = Color.Black.copy(alpha = 0.65f)) {
                    TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close), color = Color.White) }
                }
            }

            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            ) {
                FlowRow(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(if (annotation.tags.contains("fav")) Icons.Outlined.Star else Icons.Outlined.StarBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                        Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = appString(R.string.btn_rotate))
                    }
                    IconButton(onClick = { showTagEditor = true }) {
                        Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = appString(R.string.btn_edit_tags))
                    }
                    IconButton(onClick = { showExif = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = appString(R.string.btn_exif))
                    }
                    if (!item.isVideo) {
                        IconButton(onClick = { showPhotoEditor = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = appString(R.string.btn_edit_photo))
                        }
                        TextButton(onClick = onShareClean) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.btn_share_clean))
                        }
                    }
                }
            }
        }
    }

    if (showPhotoEditor && bitmap != null) {
        var params by remember { mutableStateOf(EditParams()) }
        var saving by remember { mutableStateOf(false) }
        val previewBmp = remember(bitmap, params) {
            runCatching { ImageEditorEngine.applyEdits(bitmap!!, params) }.getOrDefault(bitmap!!)
        }
        AlertDialog(
            onDismissRequest = { if (!saving) showPhotoEditor = false },
            title = { Text(appString(R.string.editor_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(180.dp).background(Color.Black, RoundedCornerShape(10.dp)),
                    )
                    KrillionDropdownSelector(
                        items = CropAspect.entries,
                        selectedItem = params.cropAspect,
                        itemLabel = { it.label },
                        onSelect = { aspect -> params = params.copy(cropAspect = aspect) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionValueStepper(
                        label = appString(R.string.btn_rotate),
                        valueText = "${params.rotationDegrees}°",
                        isHighlighted = params.rotationDegrees != 0,
                        onDecrement = { params = params.copy(rotationDegrees = (params.rotationDegrees - 90 + 360) % 360) },
                        onIncrement = { params = params.copy(rotationDegrees = (params.rotationDegrees + 90) % 360) },
                        onReset = { params = params.copy(rotationDegrees = 0) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionValueStepper(
                        label = appString(R.string.editor_brightness),
                        valueText = "${params.brightness.toInt()}",
                        isHighlighted = params.brightness != 0f,
                        onDecrement = { params = params.copy(brightness = (params.brightness - 10f).coerceIn(-80f, 80f)) },
                        onIncrement = { params = params.copy(brightness = (params.brightness + 10f).coerceIn(-80f, 80f)) },
                        onReset = { params = params.copy(brightness = 0f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionValueStepper(
                        label = appString(R.string.editor_contrast),
                        valueText = String.format(Locale.US, "%.1f", params.contrast),
                        isHighlighted = params.contrast != 1f,
                        onDecrement = { params = params.copy(contrast = (params.contrast - 0.1f).coerceIn(0.4f, 2f)) },
                        onIncrement = { params = params.copy(contrast = (params.contrast + 0.1f).coerceIn(0.4f, 2f)) },
                        onReset = { params = params.copy(contrast = 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionValueStepper(
                        label = appString(R.string.editor_saturation),
                        valueText = String.format(Locale.US, "%.1f", params.saturation),
                        isHighlighted = params.saturation != 1f,
                        onDecrement = { params = params.copy(saturation = (params.saturation - 0.1f).coerceIn(0f, 2f)) },
                        onIncrement = { params = params.copy(saturation = (params.saturation + 0.1f).coerceIn(0f, 2f)) },
                        onReset = { params = params.copy(saturation = 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    val values = ContentValues().apply {
                                        put(MediaStore.Images.Media.DISPLAY_NAME, "${item.displayName.substringBeforeLast('.')}_edited_${System.currentTimeMillis()}.jpg")
                                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KrillionGallery")
                                        }
                                    }
                                    val dest = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                                        ?: return@runCatching false
                                    context.contentResolver.openOutputStream(dest)?.use { out ->
                                        previewBmp.compress(Bitmap.CompressFormat.JPEG, 94, out)
                                    } ?: return@runCatching false
                                    true
                                }.getOrDefault(false)
                            }
                            saving = false
                            showPhotoEditor = false
                            android.widget.Toast.makeText(
                                context,
                                appResources.getString(if (ok) R.string.msg_edited_saved else R.string.msg_action_failed),
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) { Text(appString(R.string.btn_save_copy)) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showPhotoEditor = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    if (showExif && exif != null) {
        val e = exif!!
        AlertDialog(
            onDismissRequest = { showExif = false },
            title = { Text(appString(R.string.dialog_exif_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${appString(R.string.exif_camera)}: ${listOf(e.cameraMake, e.cameraModel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "-" }}")
                    Text("${appString(R.string.exif_date)}: ${e.dateTime.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_exposure)}: ${e.exposureTime.ifBlank { "-" }} / f/${e.fNumber.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_iso_focal)}: ISO ${e.iso.ifBlank { "-" }} / ${e.focalLength.ifBlank { "-" }}")
                    Text("${appString(R.string.exif_dims)}: ${e.width} x ${e.height}")
                    Text("${appString(R.string.exif_gps)}: ${if (e.hasGps) e.gpsCoords else appString(R.string.exif_gps_none)}")
                }
            },
            confirmButton = { TextButton(onClick = { showExif = false }) { Text(appString(DesignR.string.krillion_btn_close)) } },
        )
    }

    if (showTagEditor) {
        var tagsText by remember(annotation) { mutableStateOf(annotation.tags.joinToString(", ")) }
        var rating by remember(annotation) { mutableStateOf(annotation.rating) }
        AlertDialog(
            onDismissRequest = { showTagEditor = false },
            title = { Text(appString(R.string.dialog_tags_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = if (rating == star) 0 else star }) {
                                Icon(if (star <= rating) Icons.Outlined.Star else Icons.Outlined.StarBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text(appString(R.string.hint_tags_csv)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tags = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        onUpdateAnnotation(rating, tags)
                        showTagEditor = false
                    },
                ) { Text(appString(DesignR.string.krillion_btn_save)) }
            },
            dismissButton = { TextButton(onClick = { showTagEditor = false }) { Text(appString(DesignR.string.krillion_btn_cancel)) } },
        )
    }
}
