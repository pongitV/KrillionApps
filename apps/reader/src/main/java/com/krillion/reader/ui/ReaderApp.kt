package com.krillion.reader.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackToHomeHandler
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.BuildConfig
import com.krillion.reader.R
import com.krillion.reader.data.ReaderRepository
import com.krillion.reader.model.ReaderBook
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderFontFamily
import com.krillion.reader.model.ReaderThemeMode
import com.krillion.reader.widget.ReaderWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ReaderTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LIBRARY(R.string.tab_library, Icons.Rounded.Book, Icons.Outlined.Book),
    FAVORITES(R.string.tab_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
}

@Composable
fun ReaderApp(
    appState: KrillionAppState,
    repository: ReaderRepository,
    database: ReaderDatabase,
    selectedTab: ReaderTab,
    onSelectTab: (ReaderTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    incomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var openBookId by remember { mutableStateOf<String?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun importDocument(uri: Uri) {
        scope.launch {
            val book = withContext(Dispatchers.IO) { repository.importFromUri(uri) }
            if (book != null) {
                ReaderWidgetProvider.requestUpdate(context)
                openBookId = book.id
                showMessage(appResources.getString(R.string.msg_imported))
            } else {
                showMessage(appResources.getString(R.string.msg_import_error))
            }
        }
    }

    LaunchedEffect(incomingUri) {
        incomingUri?.let { uri ->
            onConsumeIncomingUri()
            importDocument(uri)
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) importDocument(uri)
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportLibraryJson() },
        onImportJson = { repository.importLibraryJson(it) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_ok else R.string.msg_backup_error))
        },
    )

    val activeBook = openBookId?.let { id -> database.books.firstOrNull { it.id == id } }
    if (activeBook != null) {
        DocumentViewerScreen(
            book = activeBook,
            repository = repository,
            settings = database.settings,
            onUpdateSettings = repository::updateSettings,
            onProgressChanged = { unit, total ->
                repository.updateProgress(activeBook.id, unit, total)
                ReaderWidgetProvider.requestUpdate(context)
            },
            onAddBookmark = { unit, label ->
                repository.addBookmark(activeBook.id, unit, label)
                showMessage(appResources.getString(R.string.msg_bookmark_added))
            },
            onBack = { openBookId = null },
        )
        return
    }

    androidx.activity.compose.BackHandler(enabled = showSettingsScreen) {
        onShowSettingsScreen(false)
    }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    val displayedBooks = remember(database.books, selectedTab) {
        val list = if (selectedTab == ReaderTab.FAVORITES) {
            database.books.filter { it.isFavorite }
        } else {
            database.books
        }
        list.sortedByDescending { it.lastOpenedMillis }
    }

    val navItems = listOf(
        KrillionNavItem(appString(R.string.tab_library), Icons.Outlined.Book, Icons.Rounded.Book, badgeCount = database.books.size),
        KrillionNavItem(
            appString(R.string.tab_favorites),
            Icons.Outlined.FavoriteBorder,
            Icons.Rounded.Favorite,
            badgeCount = database.books.count { it.isFavorite },
        ),
    )

    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = {
            onShowSettingsScreen(false)
            onSelectTab(ReaderTab.entries[it])
        },
        showNavigation = !showSettingsScreen,
    ) { isExpanded ->
        val dockReserve = if (!showSettingsScreen && !isExpanded) 86.dp else 0.dp
        CompositionLocalProvider(LocalKrillionDockBottomPadding provides dockReserve) {
            Scaffold(
                topBar = {
                    KrillionTopAppBar(
                        title = appString(R.string.app_name),
                        showSettingsScreen = showSettingsScreen,
                        themeTransitionState = appState.themeTransitionState,
                        onOpenSettings = { onShowSettingsScreen(true) },
                        onBackFromSettings = { onShowSettingsScreen(false) },
                    )
                },
                floatingActionButton = {
                    if (!showSettingsScreen) {
                        KrillionPrimaryFab(
                            icon = Icons.Outlined.Add,
                            contentDescription = appString(R.string.btn_open_file),
                            onClick = {
                                openDocLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/epub+zip",
                                        "text/plain",
                                        "text/markdown",
                                        "application/vnd.comicbook+zip",
                                        "application/octet-stream",
                                    ),
                                )
                            },
                            modifier = Modifier.padding(bottom = dockReserve),
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = dockReserve),
                    )
                },
                bottomBar = {
                    if (!showSettingsScreen && !isExpanded) {
                        KrillionGlideNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab.ordinal,
                            onSelect = { onSelectTab(ReaderTab.entries[it]) },
                        )
                    }
                },
            ) { innerPadding ->
                if (showSettingsScreen) {
                    KrillionSettingsScreen(
                        themePreferences = appState.themePreferences,
                        versionName = BuildConfig.VERSION_NAME,
                        privacySummary = appString(R.string.privacy_summary),
                        onDynamicColorChange = appState.onDynamicColorChange,
                        onLanguageChange = appState.onLanguageChange,
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        extraSections = {
                            KrillionSettingsGroup(title = appString(R.string.label_settings_reading)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReaderThemeMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.themeMode == mode,
                                            onClick = { repository.updateSettings { it.copy(themeMode = mode) } },
                                            label = {
                                                Text(
                                                    appString(
                                                        when (mode) {
                                                            ReaderThemeMode.AMOLED -> R.string.theme_amoled
                                                            ReaderThemeMode.DARK -> R.string.theme_dark
                                                            ReaderThemeMode.SEPIA -> R.string.theme_sepia
                                                            ReaderThemeMode.PAPER -> R.string.theme_paper
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                Text(appString(R.string.label_font_family), style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReaderFontFamily.entries.forEach { fam ->
                                        FilterChip(
                                            selected = database.settings.fontFamily == fam,
                                            onClick = { repository.updateSettings { it.copy(fontFamily = fam) } },
                                            label = {
                                                Text(
                                                    appString(
                                                        when (fam) {
                                                            ReaderFontFamily.SERIF -> R.string.font_serif
                                                            ReaderFontFamily.SANS -> R.string.font_sans
                                                            ReaderFontFamily.MONO -> R.string.font_mono
                                                        },
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                Text(appString(R.string.label_font_size, database.settings.fontSizeSp))
                                Slider(
                                    value = database.settings.fontSizeSp.toFloat(),
                                    onValueChange = { v -> repository.updateSettings { it.copy(fontSizeSp = v.toInt()) } },
                                    valueRange = 12f..32f,
                                )
                                Text(appString(R.string.label_margins, database.settings.marginDp))
                                Slider(
                                    value = database.settings.marginDp.toFloat(),
                                    onValueChange = { v -> repository.updateSettings { it.copy(marginDp = v.toInt()) } },
                                    valueRange = 8f..48f,
                                )
                            }
                            KrillionBackupSection(
                                onExportClick = { backupLaunchers.launchExport("krillion-reader-backup.json") },
                                onImportClick = { backupLaunchers.launchImport() },
                            )
                        },
                    )
                } else if (displayedBooks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom())) {
                        KrillionEmptyState(
                            icon = if (selectedTab == ReaderTab.FAVORITES) Icons.Outlined.FavoriteBorder else Icons.Outlined.Book,
                            title = appString(
                                if (selectedTab == ReaderTab.FAVORITES) R.string.empty_favorites_title else R.string.empty_library_title,
                            ),
                            subtitle = appString(
                                if (selectedTab == ReaderTab.FAVORITES) R.string.empty_favorites_sub else R.string.empty_library_sub,
                            ),
                            actionLabel = if (selectedTab == ReaderTab.LIBRARY) appString(R.string.btn_open_file) else null,
                            onAction = if (selectedTab == ReaderTab.LIBRARY) {
                                {
                                    openDocLauncher.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/epub+zip",
                                            "text/plain",
                                            "text/markdown",
                                            "application/vnd.comicbook+zip",
                                            "application/octet-stream",
                                        ),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(innerPadding.withoutBottom()),
                        contentPadding = krillionListPaddingWithDock(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(displayedBooks, key = { it.id }) { book ->
                            BookRowCard(
                                book = book,
                                onOpen = { openBookId = book.id },
                                onToggleFavorite = {
                                    repository.toggleFavorite(book.id)
                                    ReaderWidgetProvider.requestUpdate(context)
                                },
                                onRemove = {
                                    repository.removeBook(book.id)
                                    ReaderWidgetProvider.requestUpdate(context)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookRowCard(
    book: ReaderBook,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
) {
    val progress = ((book.currentUnit + 1).toFloat() / book.totalUnits.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val pct = (progress * 100).toInt()
    KrillionBundledCard(
        modifier = Modifier.clickable(onClick = onOpen),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionBadge(text = book.format.label, highlighted = true)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildString {
                        if (book.author.isNotBlank()) append("${book.author}  ")
                        append(KrillionFormatters.formatBytes(book.sizeBytes))
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (book.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = appString(R.string.btn_favorite),
                        tint = if (book.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                }
            }
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = appString(R.string.label_progress_pct, pct),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (book.bookmarks.isNotEmpty()) {
                    Text(
                        text = appString(R.string.label_bookmarks, book.bookmarks.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
