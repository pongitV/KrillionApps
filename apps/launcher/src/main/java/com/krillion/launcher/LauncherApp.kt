package com.krillion.launcher

import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionToggleRow
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.ui.LauncherColorPickerRow
import com.krillion.launcher.ui.NiagaraAlphabetScroller
import com.krillion.launcher.ui.resolveAutoContentColor
import com.krillion.launcher.ui.resolveHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interface principal do Krillion Launcher inspirada no Nova Launcher e Samsung Home Up:
 * wallpaper real transparente, posicionamento livre milimétrico, widgets reais Android, dock customizável
 * e gaveta de apps com grade e ordenação persistentes.
 */
@Composable
fun LauncherApp(
    appState: KrillionAppState,
    database: LauncherDatabase,
    apps: List<LauncherAppItem>,
    repository: LauncherRepository,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    isDefaultHome: Boolean,
    onPickWidget: (Int) -> Unit,
    onConfigureWidget: (Int) -> Unit,
    onDeleteWidgetId: (Int) -> Unit,
    showDrawer: Boolean,
    onShowDrawer: (Boolean) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewPrefsRepo = remember { KrillionViewPrefsRepository(context, "launcher") }
    val initialPrefs = remember { viewPrefsRepo.load() }
    var gridSort by remember {
        mutableStateOf(
            KrillionGridSortConfig(
                isGrid = initialPrefs.isGrid,
                columns = database.gridColumns.coerceIn(3, 7),
                sortFieldId = database.drawerSort.name,
                sortAscending = initialPrefs.sortAscending,
            ),
        )
    }
    var showGridSortDialog by remember { mutableStateOf(false) }

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }
    var actionTargetApp by remember { mutableStateOf<LauncherAppItem?>(null) }
    var openFolder by remember { mutableStateOf<LauncherFolder?>(null) }
    var showHomeEditDialog by remember { mutableStateOf(false) }
    var showDockEditorDialog by remember { mutableStateOf(false) }
    var editingPlacement by remember { mutableStateOf<LauncherHomePlacement?>(null) }
    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var dismissDefaultBanner by remember { mutableStateOf(false) }
    var currentHomePage by remember { mutableStateOf(0) }
    var drawerReorderMode by remember { mutableStateOf(false) }
    var selectedReorderPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showDrawer) {
        if (!showDrawer) {
            drawerReorderMode = false
            selectedReorderPkg = null
        } else {
            resizingWidgetId = null
        }
    }
    LaunchedEffect(showSettingsScreen, database.lockDesktop) {
        if (showSettingsScreen || database.lockDesktop) {
            resizingWidgetId = null
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun launchWithTracking(app: LauncherAppItem) {
        repository.recordLaunch(app.packageName)
        InstalledLauncherAppsLoader.launchApp(context, app.packageName)
    }

    fun triggerGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> onShowDrawer(true)
            GestureAction.OPEN_SEARCH -> showSearchDialog = true
            GestureAction.OPEN_SETTINGS -> onShowSettingsScreen(true)
            GestureAction.EXPAND_NOTIFICATIONS -> InstalledLauncherAppsLoader.expandNotifications(context)
        }
    }

    val exportBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(repository.exportJson().toByteArray(Charsets.UTF_8))
                    } ?: error("Stream")
                }.isSuccess
            }
            showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
        }
    }

    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val ok = raw != null && repository.importJson(raw)
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        }
    }

    val appMap = remember(apps) { apps.associateBy { it.packageName } }
    val hiddenSet = remember(database.hiddenPackages) { database.hiddenPackages.toSet() }
    val iconShape = remember(database.iconShape) { resolveIconShape(database.iconShape) }
    val appearance = database.appearance
    val effectiveAccent = resolveHexColor(appearance.accentColorHex, MaterialTheme.colorScheme.primary)
    val homeLabelColor = resolveHexColor(appearance.homeLabelColorHex, Color.White)
    val drawerBaseBg = resolveHexColor(appearance.drawerBgColorHex, MaterialTheme.colorScheme.background)
    val drawerBgColor = drawerBaseBg.copy(alpha = appearance.drawerBgOpacityPct.coerceIn(0, 100) / 100f)
    val drawerTextColor = resolveHexColor(appearance.drawerLabelColorHex, resolveAutoContentColor(drawerBaseBg))
    val dockBaseBg = resolveHexColor(appearance.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainerLow)
    val dockBgColor = dockBaseBg.copy(alpha = appearance.dockBgOpacityPct.coerceIn(0, 100) / 100f)
    val folderBaseBg = resolveHexColor(appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val folderBgColor = folderBaseBg.copy(alpha = appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f)
    val folderLabelColor = resolveHexColor(appearance.folderLabelColorHex, Color.White)
    val alphabetColor = resolveHexColor(appearance.alphabetColorHex, effectiveAccent)
    val pageIndicatorColor = resolveHexColor(appearance.pageIndicatorColorHex, Color.White)

    BackHandler(enabled = showSettingsScreen || showDrawer || resizingWidgetId != null) {
        when {
            showSettingsScreen -> onShowSettingsScreen(false)
            drawerReorderMode -> {
                drawerReorderMode = false
                selectedReorderPkg = null
            }
            showDrawer -> onShowDrawer(false)
            resizingWidgetId != null -> resizingWidgetId = null
        }
    }

    val homeScale by animateFloatAsState(
        targetValue = if (showDrawer) 0.96f else 1f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "home_scale",
    )
    val drawerScrimAlpha by animateFloatAsState(
        targetValue = if (showDrawer) 0.55f else 0f,
        animationSpec = tween(220),
        label = "drawer_scrim",
    )

    val drawerApps = remember(
        apps,
        selectedCategoryId,
        database.drawerSort,
        hiddenSet,
        database.customLabels,
        database.categoryOverrides,
        database.usageCounts,
        database.drawerCustomOrder,
        searchQuery,
        gridSort.sortAscending,
    ) {
        val list = LauncherCategoryEngine.filterAndSortDrawer(
            apps = apps,
            categoryId = selectedCategoryId,
            sortMode = database.drawerSort,
            hiddenPackages = hiddenSet,
            customLabels = database.customLabels,
            categoryOverrides = database.categoryOverrides,
            usageCounts = database.usageCounts,
            query = searchQuery,
            customOrder = database.drawerCustomOrder,
        )
        if (!gridSort.sortAscending && database.drawerSort != DrawerSortMode.CUSTOM) list.reversed() else list
    }

    val suggestedApps = remember(apps, hiddenSet, database.usageCounts, database.gridColumns) {
        apps.asSequence()
            .filterNot { it.packageName in hiddenSet }
            .filter { (database.usageCounts[it.packageName] ?: 0) > 0 }
            .sortedByDescending { database.usageCounts[it.packageName] ?: 0 }
            .take(database.gridColumns.coerceIn(3, 6))
            .toList()
    }
    val drawerAlphabet = remember { ('A'..'Z').toList() + '#' }
    val drawerListState = rememberLazyListState()
    val drawerGridState = rememberLazyGridState()
    var pendingAlphabetJump by remember { mutableStateOf<Char?>(null) }

    val showAlphaHeadersInList = !gridSort.isGrid &&
        database.drawerSort == DrawerSortMode.ALPHA_ASC &&
        gridSort.sortAscending &&
        !drawerReorderMode

    val (drawerListEntries, listHeaderIndexByLetter) = remember(drawerApps, database.customLabels, showAlphaHeadersInList) {
        if (!showAlphaHeadersInList) {
            emptyList<DrawerListEntry>() to emptyMap<Char, Int>()
        } else {
            val entries = mutableListOf<DrawerListEntry>()
            val headerMap = mutableMapOf<Char, Int>()
            var lastBucket: Char? = null
            drawerApps.forEach { app ->
                val label = database.customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
                val bucket = LauncherCategoryEngine.normalizeInitialBucket(label)
                if (bucket != lastBucket) {
                    headerMap[bucket] = entries.size
                    entries.add(DrawerListEntry.Header(bucket))
                    lastBucket = bucket
                }
                entries.add(DrawerListEntry.App(app))
            }
            entries to headerMap
        }
    }

    val gridIndexByLetter = remember(drawerApps, database.customLabels) {
        LauncherCategoryEngine.buildDrawerAlphabetIndex(drawerApps, database.customLabels)
    }
    val populatedAlphabetLetters = remember(gridIndexByLetter) { gridIndexByLetter.keys }

    LaunchedEffect(pendingAlphabetJump, drawerApps, database.drawerSort, gridSort.isGrid, gridSort.sortAscending, listHeaderIndexByLetter, gridIndexByLetter) {
        val letter = pendingAlphabetJump ?: return@LaunchedEffect
        if (database.drawerSort != DrawerSortMode.ALPHA_ASC || !gridSort.sortAscending) return@LaunchedEffect
        if (gridSort.isGrid) {
            LauncherCategoryEngine.nearestAlphabetTargetIndex(letter, gridIndexByLetter, drawerAlphabet)?.let {
                drawerGridState.scrollToItem(it)
            }
        } else {
            LauncherCategoryEngine.nearestAlphabetTargetIndex(letter, listHeaderIndexByLetter, drawerAlphabet)?.let {
                drawerListState.scrollToItem(it)
            }
        }
        pendingAlphabetJump = null
    }

    if (showSettingsScreen) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                KrillionTopAppBar(
                    title = appString(DesignR.string.krillion_settings_title),
                    showSettingsScreen = true,
                    themeTransitionState = appState.themeTransitionState,
                    onOpenSettings = { onShowSettingsScreen(true) },
                    onBackFromSettings = { onShowSettingsScreen(false) },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            LauncherSettingsContent(
                appState = appState,
                database = database,
                appMap = appMap,
                repository = repository,
                onExportJson = { exportBackup.launch("krillion-launcher-layout.json") },
                onImportJson = { importBackup.launch(arrayOf("application/json", "*/*")) },
                onOpenDockEditor = { showDockEditorDialog = true },
                modifier = Modifier.padding(innerPadding),
            )
        }
    } else {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                HomeSurface(
                    database = database,
                    appMap = appMap,
                    hiddenSet = hiddenSet,
                    iconShape = iconShape,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    resizingWidgetId = resizingWidgetId,
                    onExitResizeWidget = { resizingWidgetId = null },
                    showDefaultPrompt = !isDefaultHome && !dismissDefaultBanner,
                    onRequestDefaultHome = {
                        InstalledLauncherAppsLoader.requestDefaultHomeLauncher(context) { roleIntent ->
                            runCatching { roleLauncher.launch(roleIntent) }
                        }
                    },
                    onDismissDefaultPrompt = { dismissDefaultBanner = true },
                    onLaunchApp = ::launchWithTracking,
                    onLongPressApp = { actionTargetApp = it },
                    onOpenFolder = { openFolder = it },
                    onOpenDrawer = { onShowDrawer(true) },
                    onOpenHomeMenu = { page ->
                        currentHomePage = page
                        showHomeEditDialog = true
                    },
                    onMovePlacement = { id, x, y, snap ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            repository.movePlacementWithGrid(id, x, y, snap)
                        }
                    },
                    onUpdatePlacementBounds = { id, x, y, w, h ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            repository.updatePlacementBounds(id, x, y, w, h)
                        }
                    },
                    onMovePlacementToPage = { id, targetPage ->
                        if (!database.lockDesktop) {
                            repository.movePlacementToPage(id, targetPage)
                        }
                    },
                    onLongPressPlacement = { placement ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            editingPlacement = placement
                        }
                    },
                    onTriggerGesture = ::triggerGesture,
                    onPageChanged = { currentHomePage = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .graphicsLayer {
                            scaleX = homeScale
                            scaleY = homeScale
                        },
                )

                if (drawerScrimAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = drawerScrimAlpha))
                            .clickable(enabled = showDrawer) { onShowDrawer(false) },
                    )
                }

                AnimatedVisibility(
                    visible = showDrawer,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                    ) { it } + fadeOut(tween(160)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val density = LocalDensity.current
                    val dismissThresholdPx = with(density) { 96.dp.toPx() }
                    var drawerDragOffsetY by remember { mutableFloatStateOf(0f) }
                    var drawerDragging by remember { mutableStateOf(false) }
                    val animatedDrawerOffsetY by animateFloatAsState(
                        targetValue = drawerDragOffsetY,
                        animationSpec = if (drawerDragging) tween(0) else spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "drawer_drag_y",
                    )
                    LaunchedEffect(showDrawer) {
                        if (showDrawer) {
                            drawerDragOffsetY = 0f
                            drawerDragging = false
                        }
                    }

                    val drawerNestedScroll = remember(gridSort.isGrid, dismissThresholdPx) {
                        object : NestedScrollConnection {
                            private fun isAtTop(): Boolean = if (gridSort.isGrid) {
                                drawerGridState.firstVisibleItemIndex == 0 && drawerGridState.firstVisibleItemScrollOffset == 0
                            } else {
                                drawerListState.firstVisibleItemIndex == 0 && drawerListState.firstVisibleItemScrollOffset == 0
                            }

                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                if (source != NestedScrollSource.UserInput) return Offset.Zero
                                if (drawerDragOffsetY > 0f && available.y < 0f) {
                                    drawerDragging = true
                                    val consumedY = maxOf(available.y, -drawerDragOffsetY)
                                    drawerDragOffsetY = (drawerDragOffsetY + consumedY).coerceAtLeast(0f)
                                    return Offset(0f, consumedY)
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (source != NestedScrollSource.UserInput) return Offset.Zero
                                if (available.y > 0f && isAtTop()) {
                                    drawerDragging = true
                                    drawerDragOffsetY = (drawerDragOffsetY + available.y).coerceAtLeast(0f)
                                    return Offset(0f, available.y)
                                }
                                return Offset.Zero
                            }

                            override suspend fun onPreFling(available: Velocity): Velocity {
                                if (drawerDragOffsetY > 0f) {
                                    drawerDragging = false
                                    if (drawerDragOffsetY > dismissThresholdPx || available.y > 500f) {
                                        onShowDrawer(false)
                                    }
                                    drawerDragOffsetY = 0f
                                    return available
                                }
                                return Velocity.Zero
                            }

                            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                drawerDragging = false
                                if (drawerDragOffsetY > dismissThresholdPx) {
                                    onShowDrawer(false)
                                }
                                drawerDragOffsetY = 0f
                                return Velocity.Zero
                            }
                        }
                    }

                    val visiblePkgs = remember(drawerApps) { drawerApps.map { it.packageName } }
                    val showAlphabetStrip = !drawerReorderMode && drawerApps.isNotEmpty()
                    val drawerContentPadding = PaddingValues(
                        start = 12.dp,
                        top = 8.dp,
                        end = if (showAlphabetStrip) 40.dp else 12.dp,
                        bottom = 88.dp + innerPadding.calculateBottomPadding(),
                    )
                    Surface(
                        shape = RectangleShape,
                        color = drawerBgColor,
                        contentColor = drawerTextColor,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationY = animatedDrawerOffsetY },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                // Região superior inteira (TopAppBar + pílula + filtros + sugeridos) fecha a gaveta ao deslizar para baixo
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(dismissThresholdPx) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    drawerDragging = true
                                                    drawerDragOffsetY = 0f
                                                },
                                                onVerticalDrag = { _, dragAmount ->
                                                    drawerDragOffsetY = (drawerDragOffsetY + dragAmount).coerceAtLeast(0f)
                                                },
                                                onDragEnd = {
                                                    drawerDragging = false
                                                    if (drawerDragOffsetY > dismissThresholdPx) {
                                                        onShowDrawer(false)
                                                    }
                                                    drawerDragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    drawerDragging = false
                                                    drawerDragOffsetY = 0f
                                                },
                                            )
                                        },
                                ) {
                                    KrillionTopAppBar(
                                        title = appString(R.string.tab_drawer),
                                        showSettingsScreen = false,
                                        themeTransitionState = appState.themeTransitionState,
                                        onOpenSettings = { onShowSettingsScreen(true) },
                                        onBackFromSettings = {},
                                        onOpenGridSort = { showGridSortDialog = true },
                                        actions = {
                                            IconButton(
                                                onClick = {
                                                    drawerReorderMode = !drawerReorderMode
                                                    selectedReorderPkg = null
                                                    if (drawerReorderMode) {
                                                        repository.setDrawerSort(DrawerSortMode.CUSTOM)
                                                        gridSort = gridSort.copy(sortFieldId = DrawerSortMode.CUSTOM.name)
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.SwapVert,
                                                    contentDescription = appString(R.string.btn_reorder_apps),
                                                    tint = if (drawerReorderMode) effectiveAccent else drawerTextColor,
                                                )
                                            }
                                        },
                                    )

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(42.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(drawerTextColor.copy(alpha = 0.38f)),
                                        )
                                    }

                                    if (drawerReorderMode) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = appString(R.string.hint_reorder_drawer),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(
                                                onClick = {
                                                    drawerReorderMode = false
                                                    selectedReorderPkg = null
                                                },
                                            ) {
                                                Text(appString(R.string.btn_done_reorder))
                                            }
                                        }
                                    }
                                }

                                KrillionEditableFilterBar(
                                    filters = database.categories,
                                    selectedFilterId = selectedCategoryId,
                                    onSelectFilter = { selectedCategoryId = it },
                                    onCreateFilter = repository::addCategory,
                                    onUpdateFilter = repository::updateCategory,
                                    onDeleteFilter = { id ->
                                        if (selectedCategoryId == id) selectedCategoryId = null
                                        repository.deleteCategory(id)
                                    },
                                    onMoveFilter = repository::moveCategory,
                                    onResetDefaults = {
                                        selectedCategoryId = null
                                        repository.resetCategories()
                                    },
                                )

                                if (database.showDrawerSuggestions &&
                                    !drawerReorderMode &&
                                    searchQuery.isBlank() &&
                                    selectedCategoryId == null &&
                                    suggestedApps.isNotEmpty()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Text(
                                                text = appString(R.string.label_suggested_apps),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                            ) {
                                                suggestedApps.forEach { app ->
                                                    Box(
                                                        modifier = Modifier.weight(1f),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        LauncherIconTile(
                                                            packageName = app.packageName,
                                                            label = database.customLabels[app.packageName] ?: app.label,
                                                            iconSizeDp = (appearance.drawerIconSizeDp - 4).coerceAtLeast(28),
                                                            shape = iconShape,
                                                            showLabel = database.showDrawerLabels,
                                                            textColor = drawerTextColor,
                                                            labelSizeSp = appearance.drawerLabelSizeSp,
                                                            iconPaddingDp = appearance.iconPaddingDp,
                                                            onClick = { launchWithTracking(app) },
                                                            onLongClick = { actionTargetApp = app },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                }

                                if (drawerApps.isEmpty()) {
                                    KrillionEmptyState(
                                        icon = Icons.Outlined.Apps,
                                        title = appString(R.string.empty_apps),
                                        subtitle = "",
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .nestedScroll(drawerNestedScroll),
                                    ) {
                                        if (gridSort.isGrid) {
                                            LazyVerticalGrid(
                                                state = drawerGridState,
                                                columns = GridCells.Fixed(database.gridColumns.coerceIn(3, 7)),
                                                contentPadding = drawerContentPadding,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .krillionScrollVelocityTilt(maxDegrees = 2.6f),
                                            ) {
                                                items(items = drawerApps, key = { it.packageName }) { app ->
                                                    val label = database.customLabels[app.packageName] ?: app.label
                                                    val isSelectedForMove = selectedReorderPkg == app.packageName
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier
                                                            .animateItem()
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .then(
                                                                if (isSelectedForMove) {
                                                                    Modifier.border(
                                                                        1.5.dp,
                                                                        MaterialTheme.colorScheme.primary,
                                                                        RoundedCornerShape(14.dp),
                                                                    )
                                                                } else {
                                                                    Modifier
                                                                },
                                                            ),
                                                    ) {
                                                        LauncherIconTile(
                                                            packageName = app.packageName,
                                                            label = label,
                                                            iconSizeDp = appearance.drawerIconSizeDp,
                                                            shape = iconShape,
                                                            showLabel = database.showDrawerLabels,
                                                            textColor = drawerTextColor,
                                                            labelSizeSp = appearance.drawerLabelSizeSp,
                                                            iconPaddingDp = appearance.iconPaddingDp,
                                                            onClick = {
                                                                if (drawerReorderMode) {
                                                                    val src = selectedReorderPkg
                                                                    if (src == null) {
                                                                        selectedReorderPkg = app.packageName
                                                                    } else if (src == app.packageName) {
                                                                        selectedReorderPkg = null
                                                                    } else {
                                                                        repository.moveDrawerAppToTarget(src, app.packageName, visiblePkgs)
                                                                        selectedReorderPkg = null
                                                                    }
                                                                } else {
                                                                    launchWithTracking(app)
                                                                }
                                                            },
                                                            onLongClick = { actionTargetApp = app },
                                                        )
                                                        if (drawerReorderMode) {
                                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                IconButton(
                                                                    onClick = { repository.shiftDrawerApp(app.packageName, -1, visiblePkgs) },
                                                                    modifier = Modifier.size(26.dp),
                                                                ) {
                                                                    Icon(
                                                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                                                        null,
                                                                        tint = MaterialTheme.colorScheme.onBackground,
                                                                        modifier = Modifier.size(14.dp),
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = { repository.shiftDrawerApp(app.packageName, 1, visiblePkgs) },
                                                                    modifier = Modifier.size(26.dp),
                                                                ) {
                                                                    Icon(
                                                                        Icons.AutoMirrored.Outlined.ArrowForward,
                                                                        null,
                                                                        tint = MaterialTheme.colorScheme.onBackground,
                                                                        modifier = Modifier.size(14.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            LazyColumn(
                                                state = drawerListState,
                                                contentPadding = drawerContentPadding,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .krillionScrollVelocityTilt(maxDegrees = 2.6f),
                                            ) {
                                                if (showAlphaHeadersInList) {
                                                    items(items = drawerListEntries, key = { it.key }) { entry ->
                                                        when (entry) {
                                                            is DrawerListEntry.Header -> {
                                                                Text(
                                                                    text = entry.letter.toString(),
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = effectiveAccent,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(start = 14.dp, top = 12.dp, bottom = 2.dp),
                                                                )
                                                            }
                                                            is DrawerListEntry.App -> {
                                                                val app = entry.item
                                                                val label = database.customLabels[app.packageName] ?: app.label
                                                                Row(
                                                                    modifier = Modifier
                                                                        .animateItem()
                                                                        .fillMaxWidth()
                                                                        .clip(RoundedCornerShape(12.dp))
                                                                        .combinedClickable(
                                                                            onClick = { launchWithTracking(app) },
                                                                            onLongClick = { actionTargetApp = app },
                                                                        )
                                                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    KrillionAppIcon(
                                                                        packageName = app.packageName,
                                                                        contentDescription = label,
                                                                        modifier = Modifier.size(appearance.drawerIconSizeDp.coerceAtMost(56).dp).clip(iconShape),
                                                                    )
                                                                    Spacer(modifier = Modifier.width(12.dp))
                                                                    Text(
                                                                        text = label,
                                                                        style = MaterialTheme.typography.titleSmall,
                                                                        fontSize = appearance.drawerLabelSizeSp.coerceIn(10, 20).sp,
                                                                        color = drawerTextColor,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    items(items = drawerApps, key = { it.packageName }) { app ->
                                                        val label = database.customLabels[app.packageName] ?: app.label
                                                        val isSelectedForMove = selectedReorderPkg == app.packageName
                                                        Row(
                                                            modifier = Modifier
                                                                .animateItem()
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .then(
                                                                    if (isSelectedForMove) {
                                                                        Modifier.border(
                                                                            1.5.dp,
                                                                            MaterialTheme.colorScheme.primary,
                                                                            RoundedCornerShape(12.dp),
                                                                        )
                                                                    } else {
                                                                        Modifier
                                                                    },
                                                                )
                                                                .combinedClickable(
                                                                    onClick = {
                                                                        if (drawerReorderMode) {
                                                                            val src = selectedReorderPkg
                                                                            if (src == null) {
                                                                                selectedReorderPkg = app.packageName
                                                                            } else if (src == app.packageName) {
                                                                                selectedReorderPkg = null
                                                                            } else {
                                                                                repository.moveDrawerAppToTarget(src, app.packageName, visiblePkgs)
                                                                                selectedReorderPkg = null
                                                                            }
                                                                        } else {
                                                                            launchWithTracking(app)
                                                                        }
                                                                    },
                                                                    onLongClick = { actionTargetApp = app },
                                                                )
                                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            KrillionAppIcon(
                                                                packageName = app.packageName,
                                                                contentDescription = label,
                                                                modifier = Modifier.size(40.dp).clip(iconShape),
                                                            )
                                                            Spacer(modifier = Modifier.width(12.dp))
                                                            Text(
                                                                text = label,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = MaterialTheme.colorScheme.onBackground,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            if (drawerReorderMode) {
                                                                IconButton(
                                                                    onClick = { repository.shiftDrawerApp(app.packageName, -1, visiblePkgs) },
                                                                    modifier = Modifier.size(32.dp),
                                                                ) {
                                                                    Icon(
                                                                        Icons.AutoMirrored.Outlined.ArrowBack,
                                                                        null,
                                                                        tint = MaterialTheme.colorScheme.onBackground,
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = { repository.shiftDrawerApp(app.packageName, 1, visiblePkgs) },
                                                                    modifier = Modifier.size(32.dp),
                                                                ) {
                                                                    Icon(
                                                                        Icons.AutoMirrored.Outlined.ArrowForward,
                                                                        null,
                                                                        tint = MaterialTheme.colorScheme.onBackground,
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (showAlphabetStrip) {
                                            NiagaraAlphabetScroller(
                                                alphabet = drawerAlphabet,
                                                populatedLetters = populatedAlphabetLetters,
                                                accentColor = alphabetColor,
                                                textColor = drawerTextColor,
                                                onSelectLetter = { letter ->
                                                    if (database.drawerSort != DrawerSortMode.ALPHA_ASC || !gridSort.sortAscending) {
                                                        repository.setDrawerSort(DrawerSortMode.ALPHA_ASC)
                                                        gridSort = gridSort.copy(
                                                            sortFieldId = DrawerSortMode.ALPHA_ASC.name,
                                                            sortAscending = true,
                                                        )
                                                        viewPrefsRepo.saveGridSort(
                                                            gridSort.isGrid,
                                                            database.gridColumns.coerceIn(3, 7),
                                                            DrawerSortMode.ALPHA_ASC.name,
                                                            true,
                                                        )
                                                        pendingAlphabetJump = letter
                                                    } else if (gridSort.isGrid) {
                                                        LauncherCategoryEngine.nearestAlphabetTargetIndex(
                                                            letter,
                                                            gridIndexByLetter,
                                                            drawerAlphabet,
                                                        )?.let { idx ->
                                                            scope.launch { drawerGridState.scrollToItem(idx) }
                                                        }
                                                    } else {
                                                        LauncherCategoryEngine.nearestAlphabetTargetIndex(
                                                            letter,
                                                            listHeaderIndexByLetter,
                                                            drawerAlphabet,
                                                        )?.let { idx ->
                                                            scope.launch { drawerListState.scrollToItem(idx) }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .padding(
                                                        bottom = 8.dp + innerPadding.calculateBottomPadding(),
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }

                            KrillionFloatingSearchFab(
                                hasActiveQuery = searchQuery.isNotBlank(),
                                onClick = { showSearchDialog = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = if (showAlphabetStrip) 44.dp else 16.dp,
                                        bottom = 16.dp + innerPadding.calculateBottomPadding(),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGridSortDialog) {
        KrillionGridSortDialog(
            config = gridSort,
            sortOptions = DrawerSortMode.entries.map { mode ->
                val labelRes = when (mode) {
                    DrawerSortMode.CUSTOM -> R.string.sort_custom
                    DrawerSortMode.ALPHA_ASC -> R.string.sort_alpha
                    DrawerSortMode.MOST_USED -> R.string.sort_most_used
                    DrawerSortMode.RECENTLY_INSTALLED -> R.string.sort_recent
                }
                KrillionSortOption(mode.name, appString(labelRes))
            },
            onApply = { next ->
                gridSort = next
                val mapped = runCatching { DrawerSortMode.valueOf(next.sortFieldId) }.getOrDefault(database.drawerSort)
                repository.setDrawerSort(mapped)
                repository.setGridColumns(next.columns.coerceIn(3, 7))
                viewPrefsRepo.saveGridSort(next.isGrid, next.columns.coerceIn(3, 7), mapped.name, next.sortAscending)
                showGridSortDialog = false
            },
            onDismiss = { showGridSortDialog = false },
        )
    }

    if (showHomeEditDialog) {
        var homeColsInput by remember(database.homeGridColumns) { mutableStateOf(database.homeGridColumns.toString()) }
        var homeRowsInput by remember(database.homeGridRows) { mutableStateOf(database.homeGridRows.toString()) }
        AlertDialog(
            onDismissRequest = { showHomeEditDialog = false },
            title = { Text(appString(R.string.home_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = appString(R.string.hint_drag_home),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        KrillionDirectNumberInput(
                            value = homeColsInput,
                            onValueChange = { raw ->
                                homeColsInput = raw.filter(Char::isDigit).take(2)
                                homeColsInput.toIntOrNull()?.let { repository.setHomeGridColumns(it) }
                            },
                            label = appString(R.string.label_home_grid_cols),
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                        KrillionDirectNumberInput(
                            value = homeRowsInput,
                            onValueChange = { raw ->
                                homeRowsInput = raw.filter(Char::isDigit).take(2)
                                homeRowsInput.toIntOrNull()?.let { repository.setHomeGridRows(it) }
                            },
                            label = appString(R.string.label_home_grid_rows),
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    KrillionToggleRow(appString(R.string.toggle_snap_grid), database.snapToGrid, repository::setSnapToGrid)
                    OutlinedButton(
                        onClick = {
                            showHomeEditDialog = false
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                            } else {
                                onPickWidget(currentHomePage)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Widgets, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.btn_add_widget))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { repository.setPageCount(database.pageCount + 1) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(appString(R.string.btn_add_page), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { repository.setPageCount(database.pageCount - 1) },
                            enabled = database.pageCount > 1,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(appString(R.string.btn_remove_page), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            repository.setLockDesktop(!database.lockDesktop)
                            showHomeEditDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(if (database.lockDesktop) Icons.Outlined.LockOpen else Icons.Outlined.Lock, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(if (database.lockDesktop) R.string.btn_unlock_layout else R.string.btn_lock_layout))
                    }
                    OutlinedButton(
                        onClick = {
                            showHomeEditDialog = false
                            showDockEditorDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(appString(R.string.btn_customize_dock))
                    }
                    Button(
                        onClick = {
                            showHomeEditDialog = false
                            onShowSettingsScreen(true)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(DesignR.string.krillion_settings_title))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHomeEditDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    editingPlacement?.let { item ->
        PlacementEditDialog(
            placement = item,
            pageCount = database.pageCount,
            onDismiss = { editingPlacement = null },
            onResize = { w, h -> repository.resizePlacement(item.id, w, h) },
            onStartOnScreenResize = if (item.kind == HomeItemKind.WIDGET) {
                {
                    resizingWidgetId = item.id
                    editingPlacement = null
                }
            } else {
                null
            },
            onConfigureWidget = if (item.kind == HomeItemKind.WIDGET && item.appWidgetId >= 0) {
                {
                    onConfigureWidget(item.appWidgetId)
                    editingPlacement = null
                }
            } else {
                null
            },
            onMovePage = { page -> repository.movePlacementToPage(item.id, page) },
            onRemove = {
                if (item.kind == HomeItemKind.WIDGET && item.appWidgetId >= 0) {
                    onDeleteWidgetId(item.appWidgetId)
                }
                if (resizingWidgetId == item.id) resizingWidgetId = null
                repository.removePlacement(item.id)
                editingPlacement = null
            },
            onOpenAppInfo = if (item.kind == HomeItemKind.APP && item.packageName.isNotBlank()) {
                {
                    InstalledLauncherAppsLoader.openAppInfo(context, item.packageName)
                    editingPlacement = null
                }
            } else {
                null
            },
        )
    }

    if (showDockEditorDialog) {
        DockEditorDialog(
            database = database,
            apps = apps,
            repository = repository,
            iconShape = iconShape,
            onDismiss = { showDockEditorDialog = false },
        )
    }

    if (showSearchDialog) {
        UniversalSearchDialog(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            apps = apps,
            database = database,
            hiddenSet = hiddenSet,
            iconShape = iconShape,
            onLaunchApp = { app ->
                showSearchDialog = false
                searchQuery = ""
                launchWithTracking(app)
            },
            onDismiss = { showSearchDialog = false },
        )
    }

    actionTargetApp?.let { target ->
        AppActionsDialog(
            app = target,
            database = database,
            repository = repository,
            onDismiss = { actionTargetApp = null },
            onAppInfo = {
                InstalledLauncherAppsLoader.openAppInfo(context, target.packageName)
                actionTargetApp = null
            },
            onUninstall = {
                InstalledLauncherAppsLoader.requestUninstall(context, target.packageName)
                actionTargetApp = null
                onRefresh()
            },
        )
    }

    openFolder?.let { folder ->
        val currentFolder = database.folders.firstOrNull { it.id == folder.id }
        if (currentFolder == null) {
            openFolder = null
        } else {
            AlertDialog(
                onDismissRequest = { openFolder = null },
                containerColor = folderBaseBg,
                titleContentColor = folderLabelColor,
                textContentColor = folderLabelColor,
                title = { Text(currentFolder.name, color = folderLabelColor) },
                text = {
                    val itemsInFolder = currentFolder.packageNames.mapNotNull { appMap[it] }
                    if (itemsInFolder.isEmpty()) {
                        Text(appString(R.string.empty_apps), color = folderLabelColor.copy(alpha = 0.75f))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(items = itemsInFolder, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        openFolder = null
                                        launchWithTracking(app)
                                    },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    KrillionAppIcon(
                                        packageName = app.packageName,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(appearance.homeIconSizeDp.coerceIn(32, 56).dp).clip(iconShape),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = database.customLabels[app.packageName] ?: app.label,
                                        color = folderLabelColor,
                                        fontSize = appearance.homeLabelSizeSp.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { repository.removePackageFromFolder(currentFolder.id, app.packageName) }) {
                                        Text(appString(R.string.action_unpin_home), color = effectiveAccent)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { openFolder = null }) {
                        Text(appString(DesignR.string.krillion_btn_close))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        repository.deleteFolder(currentFolder.id)
                        openFolder = null
                    }) {
                        Text(appString(R.string.btn_delete_folder))
                    }
                },
            )
        }
    }
}

@Composable
private fun HomeSurface(
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    resizingWidgetId: String?,
    onExitResizeWidget: () -> Unit,
    showDefaultPrompt: Boolean,
    onRequestDefaultHome: () -> Unit,
    onDismissDefaultPrompt: () -> Unit,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenHomeMenu: (Int) -> Unit,
    onMovePlacement: (String, Float, Float, Boolean) -> Unit,
    onUpdatePlacementBounds: (String, Float, Float, Float, Float) -> Unit,
    onMovePlacementToPage: (String, Int) -> Unit,
    onLongPressPlacement: (LauncherHomePlacement) -> Unit,
    onTriggerGesture: (GestureAction) -> Unit,
    onPageChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageCount = database.pageCount.coerceIn(1, 8)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    val pagerScope = rememberCoroutineScope()
    var activeDragId by remember { mutableStateOf<String?>(null) }
    val appearance = database.appearance
    val effectiveAccent = resolveHexColor(appearance.accentColorHex, MaterialTheme.colorScheme.primary)
    val homeLabelColor = resolveHexColor(appearance.homeLabelColorHex, Color.White)
    val dockBaseBg = resolveHexColor(appearance.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainerLow)
    val dockBgColor = dockBaseBg.copy(alpha = appearance.dockBgOpacityPct.coerceIn(0, 100) / 100f)
    val dockContentColor = resolveAutoContentColor(dockBaseBg)
    val pageIndicatorColor = resolveHexColor(appearance.pageIndicatorColorHex, Color.White)
    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    val homeApps = remember(database.homePackages, appMap, hiddenSet) {
        database.homePackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }
    }
    val dockCols = database.dockSlots.coerceAtLeast(1)
    val maxDockApps = dockCols * database.dockRows.coerceIn(1, 2)
    val dockApps = remember(database.dockPackages, maxDockApps, appMap, hiddenSet) {
        database.dockPackages.mapNotNull { appMap[it] }.filterNot { it.packageName in hiddenSet }.take(maxDockApps)
    }

    Column(
        modifier = modifier
            .pointerInput(database.gestures, pagerState.currentPage, resizingWidgetId) {
                detectTapGestures(
                    onTap = { if (resizingWidgetId != null) onExitResizeWidget() },
                    onDoubleTap = { onTriggerGesture(database.gestures.doubleTap) },
                    onLongPress = { onOpenHomeMenu(pagerState.currentPage) },
                )
            }
            .pointerInput(database.gestures, resizingWidgetId) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (resizingWidgetId == null) dragAccum += dragAmount
                    },
                    onDragEnd = {
                        if (resizingWidgetId == null) {
                            when {
                                dragAccum < -90f -> onTriggerGesture(database.gestures.swipeUp)
                                dragAccum > 90f -> onTriggerGesture(database.gestures.swipeDown)
                            }
                        }
                        dragAccum = 0f
                    },
                )
            },
    ) {
        if (showDefaultPrompt) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = appString(R.string.prompt_default_launcher),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRequestDefaultHome) {
                        Text(appString(R.string.btn_set_default_short))
                    }
                    IconButton(onClick = onDismissDefaultPrompt, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = appString(DesignR.string.krillion_btn_close), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            userScrollEnabled = activeDragId == null && resizingWidgetId == null,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            if (database.homeLayout == HomeLayoutMode.FREEFORM_MILLIMETRIC || database.homeLayout == HomeLayoutMode.GRID) {
                FreeformHomePage(
                    page = page,
                    pageCount = pageCount,
                    database = database,
                    appMap = appMap,
                    hiddenSet = hiddenSet,
                    iconShape = iconShape,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager,
                    activeDragId = activeDragId,
                    resizingWidgetId = resizingWidgetId,
                    onActiveDragChange = { activeDragId = it },
                    onExitResizeWidget = onExitResizeWidget,
                    onLaunchApp = onLaunchApp,
                    onOpenFolder = onOpenFolder,
                    onMovePlacement = onMovePlacement,
                    onUpdatePlacementBounds = onUpdatePlacementBounds,
                    onFlipPageWhileDragging = { placementId, targetPage ->
                        if (targetPage in 0 until pageCount) {
                            onMovePlacementToPage(placementId, targetPage)
                            pagerScope.launch { pagerState.animateScrollToPage(targetPage) }
                        }
                    },
                    onLongPressPlacement = onLongPressPlacement,
                    onOpenHomeMenu = { onOpenHomeMenu(page) },
                )
            } else {
                StructuredHomePage(
                    page = page,
                    database = database,
                    homeApps = homeApps,
                    iconShape = iconShape,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onOpenFolder = onOpenFolder,
                )
            }
        }

        // Indicador de páginas
        if (pageCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pageCount) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (active) 7.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) pageIndicatorColor else pageIndicatorColor.copy(alpha = 0.42f),
                            ),
                    )
                }
            }
        }

        // Dock personalizável sobre o wallpaper
        if (database.showDock && database.dockSlots > 0) {
            val dockContainer = if (database.showDockBackground) dockBgColor else Color.Transparent
            val dockShape = RoundedCornerShape(appearance.dockCornerRadiusDp.coerceIn(0, 36).dp)
            Surface(
                shape = dockShape,
                color = dockContainer,
                contentColor = dockContentColor,
                border = if (database.showDockBackground) BorderStroke(1.dp, dockContentColor.copy(alpha = 0.16f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                val rowsOfDock = remember(dockApps, dockCols) {
                    if (dockApps.isEmpty()) listOf(emptyList()) else dockApps.chunked(dockCols)
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowsOfDock.forEachIndexed { rowIdx, rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rowApps.forEach { app ->
                                LauncherIconTile(
                                    packageName = app.packageName,
                                    label = database.customLabels[app.packageName] ?: app.label,
                                    iconSizeDp = appearance.dockIconSizeDp,
                                    shape = iconShape,
                                    showLabel = appearance.showDockLabels,
                                    textColor = homeLabelColor,
                                    labelSizeSp = appearance.homeLabelSizeSp,
                                    iconPaddingDp = appearance.iconPaddingDp,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                            }
                            if (rowIdx == 0) {
                                Surface(
                                    shape = iconShape,
                                    color = dockBaseBg.copy(alpha = 0.85f),
                                    contentColor = dockContentColor,
                                    modifier = Modifier
                                        .size(appearance.dockIconSizeDp.dp)
                                        .clip(iconShape)
                                        .clickable { onOpenDrawer() },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Apps,
                                            contentDescription = appString(R.string.tab_drawer),
                                            tint = effectiveAccent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeformHomePage(
    page: Int,
    pageCount: Int,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    hiddenSet: Set<String>,
    iconShape: Shape,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    activeDragId: String?,
    resizingWidgetId: String?,
    onActiveDragChange: (String?) -> Unit,
    onExitResizeWidget: () -> Unit,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
    onMovePlacement: (String, Float, Float, Boolean) -> Unit,
    onUpdatePlacementBounds: (String, Float, Float, Float, Float) -> Unit,
    onFlipPageWhileDragging: (String, Int) -> Unit,
    onLongPressPlacement: (LauncherHomePlacement) -> Unit,
    onOpenHomeMenu: () -> Unit,
) {
    val density = LocalDensity.current
    val effectiveSnapToGrid = database.homeLayout == HomeLayoutMode.GRID || database.snapToGrid
    val cols = database.homeGridColumns.coerceIn(2, 10)
    val rows = database.homeGridRows.coerceIn(3, 12)
    val items = remember(database.freeformPlacements, page, hiddenSet) {
        database.freeformPlacements.filter { p ->
            p.page == page &&
                p.kind != HomeItemKind.CLOCK &&
                (p.kind != HomeItemKind.APP || p.packageName !in hiddenSet)
        }
    }
    var hoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var edgeFlipDirection by remember { mutableStateOf<Int?>(null) }
    var liveWidgetBounds by remember { mutableStateOf<Map<String, WidgetBounds>>(emptyMap()) }
    var activeResizingGesture by remember { mutableStateOf(false) }
    LaunchedEffect(activeDragId, edgeFlipDirection, page) {
        val dir = edgeFlipDirection ?: return@LaunchedEffect
        val dragId = activeDragId ?: return@LaunchedEffect
        delay(550L)
        val targetPage = page + dir
        if (targetPage in 0 until pageCount) {
            onFlipPageWhileDragging(dragId, targetPage)
        }
        edgeFlipDirection = null
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(page, resizingWidgetId) {
                detectTapGestures(
                    onTap = { if (resizingWidgetId != null) onExitResizeWidget() },
                    onLongPress = { onOpenHomeMenu() },
                )
            },
    ) {
        val parentMaxWidth = maxWidth
        val parentMaxHeight = maxHeight
        val parentWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val parentHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val cellWidthDp = maxWidth / cols
        val cellHeightDp = maxHeight / rows

        // Grade guia sutil enquanto um ícone/widget está sendo arrastado
        if (activeDragId != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        for (c in 0 until cols) {
                            val isTarget = hoverCell == (c to r)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.05f),
                                    )
                                    .border(
                                        width = if (isTarget) 1.5.dp else 1.dp,
                                        color = if (isTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                    ),
                            )
                        }
                    }
                }
            }
        }

        if (items.isEmpty() && page == 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = appString(R.string.empty_home_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        items.forEach { placement ->
            if (placement.kind == HomeItemKind.WIDGET) {
                val isResizing = resizingWidgetId == placement.id
                val baseBounds = WidgetBounds(
                    x = placement.xFraction,
                    y = placement.yFraction,
                    w = placement.widthFraction.coerceIn(0.14f, 1f),
                    h = placement.heightFraction.coerceIn(0.08f, 0.95f),
                )
                val live = liveWidgetBounds[placement.id] ?: baseBounds
                val isDraggingThis = activeDragId == placement.id
                val widgetScale by animateFloatAsState(
                    targetValue = if (isDraggingThis) 1.04f else 1f,
                    animationSpec = tween(120),
                    label = "widget_drag_scale",
                )

                val widgetW = maxWidth * live.w
                val widgetH = maxHeight * live.h
                val xPx = (live.x * parentWidthPx).roundToInt()
                val yPx = (live.y * parentHeightPx).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .width(widgetW)
                        .height(widgetH)
                        .scale(widgetScale),
                ) {
                    AndroidAppWidgetTileVisual(
                        appWidgetId = placement.appWidgetId,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        widthDp = widgetW.value.roundToInt().coerceAtLeast(48),
                        heightDp = widgetH.value.roundToInt().coerceAtLeast(48),
                        isActivelyResizing = isResizing && activeResizingGesture,
                        onDragLift = {
                            if (database.lockDesktop) {
                                onLongPressPlacement(placement)
                                return@AndroidAppWidgetTileVisual false
                            }
                            if (resizingWidgetId != null) onExitResizeWidget()
                            liveWidgetBounds = liveWidgetBounds + (placement.id to baseBounds)
                            onActiveDragChange(placement.id)
                            true
                        },
                        onDragMove = { dxPx, dyPx ->
                            val cur = liveWidgetBounds[placement.id] ?: baseBounds
                            val nextX = (cur.x + dxPx / parentWidthPx).coerceIn(0f, (1f - cur.w).coerceAtLeast(0f))
                            val nextY = (cur.y + dyPx / parentHeightPx).coerceIn(0f, (1f - cur.h).coerceAtLeast(0f))
                            liveWidgetBounds = liveWidgetBounds + (placement.id to cur.copy(x = nextX, y = nextY))
                            edgeFlipDirection = when {
                                nextX < 0.02f && page > 0 -> -1
                                nextX + cur.w > 0.98f && page < pageCount - 1 -> 1
                                else -> null
                            }
                        },
                        onDragDrop = {
                            edgeFlipDirection = null
                            val final = liveWidgetBounds[placement.id] ?: baseBounds
                            liveWidgetBounds = liveWidgetBounds - placement.id
                            onActiveDragChange(null)
                            onUpdatePlacementBounds(placement.id, final.x, final.y, final.w, final.h)
                        },
                        onDragCancel = {
                            edgeFlipDirection = null
                            liveWidgetBounds = liveWidgetBounds - placement.id
                            onActiveDragChange(null)
                        },
                        onLongPressMenu = { onLongPressPlacement(placement) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                var dragX by remember(placement.id, placement.xFraction) { mutableFloatStateOf(placement.xFraction) }
                var dragY by remember(placement.id, placement.yFraction) { mutableFloatStateOf(placement.yFraction) }
                var totalDragPx by remember(placement.id) { mutableFloatStateOf(0f) }
                val isDragging = activeDragId == placement.id
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.12f else 1f,
                    animationSpec = tween(140),
                    label = "drag_scale",
                )
                val xPx = (dragX * parentWidthPx).roundToInt()
                val yPx = (dragY * parentHeightPx).roundToInt()
                val dragSlopPx = with(density) { 12.dp.toPx() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .width(cellWidthDp)
                        .height(cellHeightDp)
                        .scale(scale)
                        .pointerInput(placement.id, placement.kind, placement.packageName, placement.folderId) {
                            detectTapGestures(
                                onTap = {
                                    when (placement.kind) {
                                        HomeItemKind.APP -> appMap[placement.packageName]?.let(onLaunchApp)
                                        HomeItemKind.FOLDER -> database.folders.firstOrNull { it.id == placement.folderId }?.let(onOpenFolder)
                                        else -> Unit
                                    }
                                },
                            )
                        }
                        .pointerInput(placement.id, database.lockDesktop, cols, rows, effectiveSnapToGrid, page, pageCount) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    totalDragPx = 0f
                                    if (database.lockDesktop) {
                                        onLongPressPlacement(placement)
                                    } else {
                                        onActiveDragChange(placement.id)
                                        if (effectiveSnapToGrid) {
                                            val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(dragX, dragY, cols, rows)
                                            hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (database.lockDesktop) return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    totalDragPx += dragAmount.getDistance()
                                    dragX = (dragX + dragAmount.x / parentWidthPx).coerceIn(0f, 0.94f)
                                    dragY = (dragY + dragAmount.y / parentHeightPx).coerceIn(0f, 0.94f)
                                    if (effectiveSnapToGrid) {
                                        val (sx, sy) = LauncherCategoryEngine.snapToHomeGrid(dragX, dragY, cols, rows)
                                        hoverCell = (sx * cols).roundToInt() to (sy * rows).roundToInt()
                                    }
                                    edgeFlipDirection = when {
                                        dragX < 0.03f && page > 0 -> -1
                                        dragX > 0.87f && page < pageCount - 1 -> 1
                                        else -> null
                                    }
                                },
                                onDragEnd = {
                                    edgeFlipDirection = null
                                    hoverCell = null
                                    onActiveDragChange(null)
                                    if (!database.lockDesktop) {
                                        if (totalDragPx < dragSlopPx) {
                                            dragX = placement.xFraction
                                            dragY = placement.yFraction
                                            onLongPressPlacement(placement)
                                        } else {
                                            onMovePlacement(placement.id, dragX, dragY, effectiveSnapToGrid)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    edgeFlipDirection = null
                                    hoverCell = null
                                    dragX = placement.xFraction
                                    dragY = placement.yFraction
                                    onActiveDragChange(null)
                                },
                            )
                        },
                ) {
                    when (placement.kind) {
                        HomeItemKind.APP -> {
                            val app = appMap[placement.packageName]
                            if (app != null) {
                                LauncherIconTileVisual(
                                    packageName = app.packageName,
                                    label = database.customLabels[app.packageName] ?: app.label,
                                    iconSizeDp = database.appearance.homeIconSizeDp,
                                    shape = iconShape,
                                    showLabel = database.showHomeLabels,
                                    textColor = resolveHexColor(database.appearance.homeLabelColorHex, Color.White),
                                    labelSizeSp = database.appearance.homeLabelSizeSp,
                                    iconPaddingDp = database.appearance.iconPaddingDp,
                                )
                            }
                        }
                        HomeItemKind.FOLDER -> {
                            val folder = database.folders.firstOrNull { it.id == placement.folderId }
                            if (folder != null) {
                                val fBase = resolveHexColor(database.appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
                                FolderTileVisual(
                                    folder = folder,
                                    iconSizeDp = database.appearance.homeIconSizeDp,
                                    iconShape = iconShape,
                                    showLabel = database.showHomeLabels,
                                    bgColor = fBase.copy(alpha = database.appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f),
                                    labelColor = resolveHexColor(database.appearance.folderLabelColorHex, Color.White),
                                    labelSizeSp = database.appearance.homeLabelSizeSp,
                                    iconPaddingDp = database.appearance.iconPaddingDp,
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        val resizingPlacement = resizingWidgetId?.let { id ->
            items.firstOrNull { it.id == id && it.kind == HomeItemKind.WIDGET }
        }
        if (resizingPlacement != null) {
            val baseBounds = WidgetBounds(
                x = resizingPlacement.xFraction,
                y = resizingPlacement.yFraction,
                w = resizingPlacement.widthFraction.coerceIn(0.14f, 1f),
                h = resizingPlacement.heightFraction.coerceIn(0.08f, 0.95f),
            )
            val live = liveWidgetBounds[resizingPlacement.id] ?: baseBounds
            val hitMarginPx = with(density) { 28.dp.toPx() }
            val minW = 0.14f
            val minH = 0.08f
            val maxH = 0.95f

            // Sobreposição estacionária para redimensionar/mover widget de forma 100% fluida sem oscilação
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(resizingPlacement.id, parentWidthPx, parentHeightPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startBounds = liveWidgetBounds[resizingPlacement.id] ?: WidgetBounds(
                                x = resizingPlacement.xFraction,
                                y = resizingPlacement.yFraction,
                                w = resizingPlacement.widthFraction.coerceIn(minW, 1f),
                                h = resizingPlacement.heightFraction.coerceIn(minH, maxH),
                            )
                            val leftPx = startBounds.x * parentWidthPx
                            val rightPx = (startBounds.x + startBounds.w) * parentWidthPx
                            val topPx = startBounds.y * parentHeightPx
                            val bottomPx = (startBounds.y + startBounds.h) * parentHeightPx
                            val px = down.position.x
                            val py = down.position.y

                            val withinX = px >= leftPx - hitMarginPx && px <= rightPx + hitMarginPx
                            val withinY = py >= topPx - hitMarginPx && py <= bottomPx + hitMarginPx
                            val nearLeft = withinY && abs(px - leftPx) <= hitMarginPx
                            val nearRight = withinY && abs(px - rightPx) <= hitMarginPx
                            val nearTop = withinX && abs(py - topPx) <= hitMarginPx
                            val nearBottom = withinX && abs(py - bottomPx) <= hitMarginPx
                            val inside = px in leftPx..rightPx && py in topPx..bottomPx

                            val mode = when {
                                nearLeft && nearTop -> WidgetResizeMode.TOP_LEFT
                                nearRight && nearTop -> WidgetResizeMode.TOP_RIGHT
                                nearLeft && nearBottom -> WidgetResizeMode.BOTTOM_LEFT
                                nearRight && nearBottom -> WidgetResizeMode.BOTTOM_RIGHT
                                nearLeft -> WidgetResizeMode.LEFT
                                nearRight -> WidgetResizeMode.RIGHT
                                nearTop -> WidgetResizeMode.TOP
                                nearBottom -> WidgetResizeMode.BOTTOM
                                inside -> WidgetResizeMode.MOVE
                                else -> WidgetResizeMode.NONE
                            }

                            if (mode == WidgetResizeMode.NONE) {
                                // Toque fora sai do modo de redimensionamento
                                var moved = false
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        if (!moved) onExitResizeWidget()
                                        break
                                    }
                                    if ((ch.position - down.position).getDistance() > 16f) moved = true
                                }
                                return@awaitEachGesture
                            }

                            down.consume()
                            activeResizingGesture = true
                            liveWidgetBounds = liveWidgetBounds + (resizingPlacement.id to startBounds)
                            var currentBounds = startBounds

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                val dxFrac = (change.position.x - down.position.x) / parentWidthPx
                                val dyFrac = (change.position.y - down.position.y) / parentHeightPx

                                currentBounds = when (mode) {
                                    WidgetResizeMode.RIGHT -> {
                                        val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                        startBounds.copy(w = nextW)
                                    }
                                    WidgetResizeMode.LEFT -> {
                                        val rightEdge = startBounds.x + startBounds.w
                                        val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                        startBounds.copy(x = nextX, w = (rightEdge - nextX).coerceIn(minW, 1f))
                                    }
                                    WidgetResizeMode.BOTTOM -> {
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
                                        startBounds.copy(h = nextH)
                                    }
                                    WidgetResizeMode.TOP -> {
                                        val bottomEdge = startBounds.y + startBounds.h
                                        val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                        startBounds.copy(y = nextY, h = (bottomEdge - nextY).coerceIn(minH, maxH))
                                    }
                                    WidgetResizeMode.TOP_LEFT -> {
                                        val rightEdge = startBounds.x + startBounds.w
                                        val bottomEdge = startBounds.y + startBounds.h
                                        val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                        val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                        WidgetBounds(nextX, nextY, (rightEdge - nextX).coerceIn(minW, 1f), (bottomEdge - nextY).coerceIn(minH, maxH))
                                    }
                                    WidgetResizeMode.TOP_RIGHT -> {
                                        val bottomEdge = startBounds.y + startBounds.h
                                        val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                        val nextY = (startBounds.y + dyFrac).coerceIn(0f, (bottomEdge - minH).coerceAtLeast(0f))
                                        WidgetBounds(startBounds.x, nextY, nextW, (bottomEdge - nextY).coerceIn(minH, maxH))
                                    }
                                    WidgetResizeMode.BOTTOM_LEFT -> {
                                        val rightEdge = startBounds.x + startBounds.w
                                        val nextX = (startBounds.x + dxFrac).coerceIn(0f, (rightEdge - minW).coerceAtLeast(0f))
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
                                        WidgetBounds(nextX, startBounds.y, (rightEdge - nextX).coerceIn(minW, 1f), nextH)
                                    }
                                    WidgetResizeMode.BOTTOM_RIGHT -> {
                                        val nextW = (startBounds.w + dxFrac).coerceIn(minW, (1f - startBounds.x).coerceAtLeast(minW))
                                        val nextH = (startBounds.h + dyFrac).coerceIn(minH, (1f - startBounds.y).coerceAtMost(maxH).coerceAtLeast(minH))
                                        startBounds.copy(w = nextW, h = nextH)
                                    }
                                    WidgetResizeMode.MOVE -> {
                                        val nextX = (startBounds.x + dxFrac).coerceIn(0f, (1f - startBounds.w).coerceAtLeast(0f))
                                        val nextY = (startBounds.y + dyFrac).coerceIn(0f, (1f - startBounds.h).coerceAtLeast(0f))
                                        startBounds.copy(x = nextX, y = nextY)
                                    }
                                    WidgetResizeMode.NONE -> startBounds
                                }
                                liveWidgetBounds = liveWidgetBounds + (resizingPlacement.id to currentBounds)
                            }
                            activeResizingGesture = false
                            liveWidgetBounds = liveWidgetBounds - resizingPlacement.id
                            onUpdatePlacementBounds(
                                resizingPlacement.id,
                                currentBounds.x,
                                currentBounds.y,
                                currentBounds.w,
                                currentBounds.h,
                            )
                        }
                    },
            ) {
                val resizeAccent = resolveHexColor(database.appearance.accentColorHex, MaterialTheme.colorScheme.primary)
                val knobSize = 14.dp
                val knobModifier = Modifier
                    .size(knobSize)
                    .clip(CircleShape)
                    .background(resizeAccent)
                    .border(2.dp, Color.White, CircleShape)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (live.x * parentWidthPx).roundToInt(),
                                (live.y * parentHeightPx).roundToInt(),
                            )
                        }
                        .width(parentMaxWidth * live.w)
                        .height(parentMaxHeight * live.h)
                        .border(2.dp, resizeAccent, RoundedCornerShape(14.dp)),
                ) {
                    Box(knobModifier.align(Alignment.CenterStart).offset(x = -knobSize / 2))
                    Box(knobModifier.align(Alignment.CenterEnd).offset(x = knobSize / 2))
                    Box(knobModifier.align(Alignment.TopCenter).offset(y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomCenter).offset(y = knobSize / 2))
                    Box(knobModifier.align(Alignment.TopStart).offset(x = -knobSize / 2, y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.TopEnd).offset(x = knobSize / 2, y = -knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomStart).offset(x = -knobSize / 2, y = knobSize / 2))
                    Box(knobModifier.align(Alignment.BottomEnd).offset(x = knobSize / 2, y = knobSize / 2))
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = appString(R.string.hint_resize_widget),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    TextButton(onClick = onExitResizeWidget) {
                        Text(appString(R.string.btn_done_reorder))
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredHomePage(
    page: Int,
    database: LauncherDatabase,
    homeApps: List<LauncherAppItem>,
    iconShape: Shape,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onLongPressApp: (LauncherAppItem) -> Unit,
    onOpenFolder: (LauncherFolder) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) {
            Spacer(modifier = Modifier.weight(1f))
        }
        if (page != 0 || (homeApps.isEmpty() && database.folders.isEmpty())) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = appString(R.string.empty_home_sub),
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        } else if (database.homeLayout == HomeLayoutMode.MINIMAL_LIST) {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items = homeApps, key = { it.packageName }) { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable { onLaunchApp(app) },
                    ) {
                        Text(
                            text = database.customLabels[app.packageName] ?: app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        } else {
            val homeLblColor = resolveHexColor(database.appearance.homeLabelColorHex, Color.White)
            val fBase = resolveHexColor(database.appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
            val fBg = fBase.copy(alpha = database.appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f)
            val fLblColor = resolveHexColor(database.appearance.folderLabelColorHex, Color.White)
            LazyVerticalGrid(
                columns = GridCells.Fixed(database.gridColumns.coerceIn(3, 7)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (database.homeLayout == HomeLayoutMode.SMART_ERGONOMIC) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth(),
            ) {
                items(items = database.folders, key = { "folder_${it.id}" }) { folder ->
                    FolderTile(
                        folder = folder,
                        iconSizeDp = database.appearance.homeIconSizeDp,
                        iconShape = iconShape,
                        showLabel = database.showHomeLabels,
                        bgColor = fBg,
                        labelColor = fLblColor,
                        labelSizeSp = database.appearance.homeLabelSizeSp,
                        iconPaddingDp = database.appearance.iconPaddingDp,
                        onClick = { onOpenFolder(folder) },
                        onLongClick = {},
                    )
                }
                items(items = homeApps, key = { "home_${it.packageName}" }) { app ->
                    LauncherIconTile(
                        packageName = app.packageName,
                        label = database.customLabels[app.packageName] ?: app.label,
                        iconSizeDp = database.appearance.homeIconSizeDp,
                        shape = iconShape,
                        showLabel = database.showHomeLabels,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                        textColor = homeLblColor,
                        labelSizeSp = database.appearance.homeLabelSizeSp,
                        iconPaddingDp = database.appearance.iconPaddingDp,
                    )
                }
            }
        }
    }
}

private data class WidgetBounds(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

private enum class WidgetResizeMode {
    NONE,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE,
}

private sealed interface DrawerListEntry {
    val key: String

    data class Header(val letter: Char) : DrawerListEntry {
        override val key: String = "hdr_$letter"
    }

    data class App(val item: LauncherAppItem) : DrawerListEntry {
        override val key: String = item.packageName
    }
}

/**
 * Contêiner nativo para widgets Android que usa coordenadas globais (`rawX`/`rawY`) para
 * arrastar widgets de forma fluida sem oscilação, preservando cliques e abrindo menu no toque longo.
 */
private class InteractiveWidgetContainer(
    context: Context,
    var onDragLift: () -> Boolean,
    var onDragMove: (Float, Float) -> Unit,
    var onDragDrop: () -> Unit,
    var onDragCancel: () -> Unit,
    var onLongPressMenu: () -> Unit,
) : FrameLayout(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val dragSlop = touchSlop * 1.4f
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()
    private val handler = Handler(Looper.getMainLooper())
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var downTime = 0L
    private var isLifted = false
    private var hasDragged = false
    var widgetHostView: AppWidgetHostView? = null

    private val longPressRunnable = Runnable {
        val lifted = onDragLift()
        if (!lifted) return@Runnable
        isLifted = true
        hasDragged = false
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        parent?.requestDisallowInterceptTouchEvent(true)
        val cancelEvent = MotionEvent.obtain(
            downTime,
            System.currentTimeMillis(),
            MotionEvent.ACTION_CANCEL,
            0f,
            0f,
            0,
        )
        super.dispatchTouchEvent(cancelEvent)
        cancelEvent.recycle()
    }

    private fun finishGesture(cancelled: Boolean) {
        handler.removeCallbacks(longPressRunnable)
        val wasLifted = isLifted
        val didDrag = hasDragged
        isLifted = false
        hasDragged = false
        if (wasLifted) {
            parent?.requestDisallowInterceptTouchEvent(false)
            when {
                cancelled -> onDragCancel()
                didDrag -> onDragDrop()
                else -> {
                    onDragCancel()
                    onLongPressMenu()
                }
            }
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                downTime = ev.downTime
                isLifted = false
                hasDragged = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, longPressTimeout)
            }
            MotionEvent.ACTION_MOVE -> {
                if (isLifted) return true
                if (hypot((ev.rawX - downRawX).toDouble(), (ev.rawY - downRawY).toDouble()) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isLifted) {
                    finishGesture(cancelled = false)
                    return true
                }
                handler.removeCallbacks(longPressRunnable)
            }
            MotionEvent.ACTION_CANCEL -> {
                if (isLifted) {
                    finishGesture(cancelled = true)
                    return true
                }
                handler.removeCallbacks(longPressRunnable)
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isLifted) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastRawX
                val dy = event.rawY - lastRawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                if (!hasDragged && hypot((event.rawX - downRawX).toDouble(), (event.rawY - downRawY).toDouble()) > dragSlop) {
                    hasDragged = true
                }
                if (hasDragged) {
                    onDragMove(dx, dy)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                finishGesture(cancelled = false)
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                finishGesture(cancelled = true)
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

@Composable
private fun AndroidAppWidgetTileVisual(
    appWidgetId: Int,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    widthDp: Int,
    heightDp: Int,
    isActivelyResizing: Boolean,
    onDragLift: () -> Boolean,
    onDragMove: (Float, Float) -> Unit,
    onDragDrop: () -> Unit,
    onDragCancel: () -> Unit,
    onLongPressMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val info = remember(appWidgetId) { runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull() }
    Box(modifier = modifier) {
        if (info != null) {
            AndroidView(
                factory = { ctx ->
                    InteractiveWidgetContainer(
                        context = ctx,
                        onDragLift = onDragLift,
                        onDragMove = onDragMove,
                        onDragDrop = onDragDrop,
                        onDragCancel = onDragCancel,
                        onLongPressMenu = onLongPressMenu,
                    ).apply {
                        val hostView = runCatching {
                            appWidgetHost.createView(context, appWidgetId, info).apply {
                                setAppWidget(appWidgetId, info)
                            }
                        }.getOrNull()
                        if (hostView != null) {
                            widgetHostView = hostView
                            addView(
                                hostView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        } else {
                            addView(
                                android.widget.TextView(ctx).apply {
                                    text = "Widget"
                                    setTextColor(android.graphics.Color.WHITE)
                                },
                            )
                        }
                    }
                },
                update = { container ->
                    container.onDragLift = onDragLift
                    container.onDragMove = onDragMove
                    container.onDragDrop = onDragDrop
                    container.onDragCancel = onDragCancel
                    container.onLongPressMenu = onLongPressMenu
                    val hostView = container.widgetHostView ?: return@AndroidView
                    val lastSize = hostView.tag as? Pair<*, *>
                    val lastW = (lastSize?.first as? Int) ?: -1
                    val lastH = (lastSize?.second as? Int) ?: -1
                    val deltaW = abs(widthDp - lastW)
                    val deltaH = abs(heightDp - lastH)
                    val shouldUpdate = when {
                        lastW < 0 || lastH < 0 -> true
                        isActivelyResizing -> deltaW >= 24 || deltaH >= 24
                        else -> deltaW >= 1 || deltaH >= 1
                    }
                    if (shouldUpdate) {
                        hostView.tag = widthDp to heightDp
                        runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                hostView.updateAppWidgetSize(
                                    Bundle.EMPTY,
                                    listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())),
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                hostView.updateAppWidgetSize(Bundle.EMPTY, widthDp, heightDp, widthDp, heightDp)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(appWidgetId) {
                        detectTapGestures(onLongPress = { onLongPressMenu() })
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Widget unavailable", color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun FolderTileVisual(
    folder: LauncherFolder,
    iconSizeDp: Int,
    iconShape: Shape,
    showLabel: Boolean,
    bgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
    labelColor: Color = Color.White,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = iconPaddingDp.coerceIn(0, 16).dp),
    ) {
        Surface(
            shape = iconShape,
            color = bgColor,
            contentColor = resolveAutoContentColor(bgColor),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier.size(iconSizeDp.dp),
        ) {
            val previewPkgs = folder.packageNames.take(4)
            if (previewPkgs.isEmpty()) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                ) {
                    for (r in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        ) {
                            for (c in 0..1) {
                                val pkg = previewPkgs.getOrNull(r * 2 + c)
                                if (pkg != null) {
                                    KrillionAppIcon(
                                        packageName = pkg,
                                        contentDescription = null,
                                        modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall,
                fontSize = labelSizeSp.coerceIn(8, 20).sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
    folder: LauncherFolder,
    iconSizeDp: Int,
    iconShape: Shape,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    bgColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
    labelColor: Color = Color.White,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        FolderTileVisual(folder, iconSizeDp, iconShape, showLabel, bgColor, labelColor, labelSizeSp, iconPaddingDp)
    }
}

@Composable
private fun LauncherIconTileVisual(
    packageName: String,
    label: String,
    iconSizeDp: Int,
    shape: Shape,
    showLabel: Boolean,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = iconPaddingDp.coerceIn(0, 16).dp, horizontal = 2.dp),
    ) {
        KrillionAppIcon(
            packageName = packageName,
            contentDescription = label,
            modifier = Modifier.size(iconSizeDp.dp).clip(shape),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = labelSizeSp.coerceIn(8, 20).sp,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherIconTile(
    packageName: String,
    label: String,
    iconSizeDp: Int,
    shape: Shape,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    labelSizeSp: Int = 12,
    iconPaddingDp: Int = 4,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        LauncherIconTileVisual(packageName, label, iconSizeDp, shape, showLabel, textColor, labelSizeSp, iconPaddingDp)
    }
}

@Composable
private fun PlacementEditDialog(
    placement: LauncherHomePlacement,
    pageCount: Int,
    onDismiss: () -> Unit,
    onResize: (Float, Float) -> Unit,
    onStartOnScreenResize: (() -> Unit)?,
    onConfigureWidget: (() -> Unit)?,
    onMovePage: (Int) -> Unit,
    onRemove: () -> Unit,
    onOpenAppInfo: (() -> Unit)?,
) {
    var widthPct by remember(placement.id) { mutableStateOf((placement.widthFraction * 100).roundToInt().toString()) }
    var heightPct by remember(placement.id) { mutableStateOf((placement.heightFraction * 100).roundToInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.edit_item_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onConfigureWidget != null) {
                    Button(onClick = onConfigureWidget, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.btn_configure_widget))
                    }
                }
                if (onStartOnScreenResize != null) {
                    OutlinedButton(onClick = onStartOnScreenResize, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.AspectRatio, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.btn_resize_widget))
                    }
                }
                if (placement.kind == HomeItemKind.WIDGET) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KrillionDirectNumberInput(
                            value = widthPct,
                            onValueChange = { raw ->
                                widthPct = raw.filter(Char::isDigit).take(3)
                                val w = (widthPct.toIntOrNull() ?: 60).coerceIn(15, 100) / 100f
                                val h = (heightPct.toIntOrNull() ?: 16).coerceIn(8, 85) / 100f
                                onResize(w, h)
                            },
                            label = appString(R.string.label_width_pct),
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                        KrillionDirectNumberInput(
                            value = heightPct,
                            onValueChange = { raw ->
                                heightPct = raw.filter(Char::isDigit).take(2)
                                val w = (widthPct.toIntOrNull() ?: 60).coerceIn(15, 100) / 100f
                                val h = (heightPct.toIntOrNull() ?: 16).coerceIn(8, 85) / 100f
                                onResize(w, h)
                            },
                            label = appString(R.string.label_height_pct),
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (pageCount > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onMovePage(placement.page - 1) },
                            enabled = placement.page > 0,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("<- Page ${placement.page}")
                        }
                        OutlinedButton(
                            onClick = { onMovePage(placement.page + 1) },
                            enabled = placement.page < pageCount - 1,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Page ${placement.page + 2} ->")
                        }
                    }
                }
                if (onOpenAppInfo != null) {
                    OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
                        Text(appString(R.string.action_app_info))
                    }
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appString(if (placement.kind == HomeItemKind.WIDGET) R.string.btn_remove_widget else R.string.action_unpin_home))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
private fun DockEditorDialog(
    database: LauncherDatabase,
    apps: List<LauncherAppItem>,
    repository: LauncherRepository,
    iconShape: Shape,
    onDismiss: () -> Unit,
) {
    val appMap = remember(apps) { apps.associateBy { it.packageName } }
    var dockSlotsText by remember(database.dockSlots) { mutableStateOf(database.dockSlots.toString()) }
    var dockRowsText by remember(database.dockRows) { mutableStateOf(database.dockRows.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.btn_customize_dock)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                KrillionToggleRow(appString(R.string.toggle_dock_bg), database.showDockBackground, repository::setShowDockBackground)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KrillionDirectNumberInput(
                        value = dockSlotsText,
                        onValueChange = { raw ->
                            dockSlotsText = raw.filter(Char::isDigit).take(1)
                            dockSlotsText.toIntOrNull()?.let { repository.setDockSlots(it) }
                        },
                        label = appString(R.string.label_dock_slots),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockRowsText,
                        onValueChange = { raw ->
                            dockRowsText = raw.filter(Char::isDigit).take(1)
                            dockRowsText.toIntOrNull()?.let { repository.setDockRows(it) }
                        },
                        label = appString(R.string.label_dock_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                }
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items = database.dockPackages, key = { it }) { pkg ->
                        val label = database.customLabels[pkg] ?: appMap[pkg]?.label ?: pkg
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            KrillionAppIcon(packageName = pkg, contentDescription = label, modifier = Modifier.size(32.dp).clip(iconShape))
                            Spacer(Modifier.width(8.dp))
                            Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { repository.reorderDockPackage(pkg, -1) }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { repository.reorderDockPackage(pkg, 1) }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { repository.toggleDockPackage(pkg) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
private fun UniversalSearchDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<LauncherAppItem>,
    database: LauncherDatabase,
    hiddenSet: Set<String>,
    iconShape: Shape,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val mathResult = remember(query) { LauncherCategoryEngine.evaluateQuickMath(query) }
    val results = remember(query, apps, database.customLabels, hiddenSet) {
        LauncherCategoryEngine.filterAndSortDrawer(
            apps = apps,
            categoryId = null,
            sortMode = DrawerSortMode.MOST_USED,
            hiddenPackages = hiddenSet,
            customLabels = database.customLabels,
            categoryOverrides = database.categoryOverrides,
            usageCounts = database.usageCounts,
            query = query,
        ).take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.gesture_search)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = appString(R.string.search_apps_hint),
                    actionContentDescription = appString(R.string.gesture_search),
                    onSubmit = { results.firstOrNull()?.let(onLaunchApp) },
                )
                if (mathResult != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = appString(R.string.quick_math_result, mathResult),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items = results, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLaunchApp(app) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KrillionAppIcon(
                                packageName = app.packageName,
                                contentDescription = app.label,
                                modifier = Modifier.size(34.dp).clip(iconShape),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(database.customLabels[app.packageName] ?: app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

@Composable
private fun AppActionsDialog(
    app: LauncherAppItem,
    database: LauncherDatabase,
    repository: LauncherRepository,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    var customLabel by remember(app.packageName) { mutableStateOf(database.customLabels[app.packageName].orEmpty()) }
    var newFolderName by remember { mutableStateOf("") }
    val inHome = app.packageName in database.homePackages
    val inDock = app.packageName in database.dockPackages
    val currentCat = LauncherCategoryEngine.classifyApp(app, database.categoryOverrides)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(database.customLabels[app.packageName] ?: app.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = appString(R.string.field_custom_label),
                    actionContentDescription = appString(DesignR.string.krillion_btn_save),
                    onSubmit = { repository.setCustomLabel(app.packageName, customLabel) },
                )
                KrillionDropdownSelector(
                    items = database.categories,
                    selectedItem = database.categories.firstOrNull { it.id == currentCat } ?: database.categories.first(),
                    itemLabel = { it.label },
                    onSelect = { cat -> repository.setCategoryOverride(app.packageName, cat.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { repository.toggleHomePackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inHome) R.string.action_unpin_home else R.string.action_pin_home), maxLines = 1)
                    }
                    OutlinedButton(onClick = { repository.toggleDockPackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inDock) R.string.action_unpin_dock else R.string.action_pin_dock), maxLines = 1)
                    }
                }
                KrillionActionInputBar(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = appString(R.string.field_folder_name),
                    actionContentDescription = appString(R.string.section_folders),
                    onSubmit = {
                        repository.addFolder(newFolderName, app.packageName)
                        newFolderName = ""
                        onDismiss()
                    },
                )
                database.folders.take(3).forEach { folder ->
                    TextButton(onClick = { repository.addPackageToFolder(folder.id, app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_add_to_folder, folder.name))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { repository.toggleHidden(app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_hide_app))
                    }
                    TextButton(onClick = onAppInfo) { Text(appString(R.string.action_app_info)) }
                    if (!app.isSystem) {
                        TextButton(onClick = onUninstall) { Text(appString(R.string.action_uninstall)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
private fun LauncherSettingsContent(
    appState: KrillionAppState,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    repository: LauncherRepository,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenDockEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ap = database.appearance
    var colsText by remember(database.gridColumns) { mutableStateOf(database.gridColumns.toString()) }
    var homeColsText by remember(database.homeGridColumns) { mutableStateOf(database.homeGridColumns.toString()) }
    var homeRowsText by remember(database.homeGridRows) { mutableStateOf(database.homeGridRows.toString()) }
    var iconPadText by remember(ap.iconPaddingDp) { mutableStateOf(ap.iconPaddingDp.toString()) }
    var homeIconText by remember(ap.homeIconSizeDp) { mutableStateOf(ap.homeIconSizeDp.toString()) }
    var homeLabelText by remember(ap.homeLabelSizeSp) { mutableStateOf(ap.homeLabelSizeSp.toString()) }
    var drawerIconText by remember(ap.drawerIconSizeDp) { mutableStateOf(ap.drawerIconSizeDp.toString()) }
    var drawerLabelText by remember(ap.drawerLabelSizeSp) { mutableStateOf(ap.drawerLabelSizeSp.toString()) }
    var drawerOpacityText by remember(ap.drawerBgOpacityPct) { mutableStateOf(ap.drawerBgOpacityPct.toString()) }
    var dockIconText by remember(ap.dockIconSizeDp) { mutableStateOf(ap.dockIconSizeDp.toString()) }
    var dockRadiusText by remember(ap.dockCornerRadiusDp) { mutableStateOf(ap.dockCornerRadiusDp.toString()) }
    var dockOpacityText by remember(ap.dockBgOpacityPct) { mutableStateOf(ap.dockBgOpacityPct.toString()) }
    var folderOpacityText by remember(ap.folderBgOpacityPct) { mutableStateOf(ap.folderBgOpacityPct.toString()) }
    var dockSlotsText by remember(database.dockSlots) { mutableStateOf(database.dockSlots.toString()) }
    var dockRowsText by remember(database.dockRows) { mutableStateOf(database.dockRows.toString()) }
    var pageCountText by remember(database.pageCount) { mutableStateOf(database.pageCount.toString()) }

    val previewAccent = resolveHexColor(ap.accentColorHex, MaterialTheme.colorScheme.primary)
    val previewHomeLabel = resolveHexColor(ap.homeLabelColorHex, Color.White)
    val previewDrawerBg = resolveHexColor(ap.drawerBgColorHex, MaterialTheme.colorScheme.background)
    val previewDrawerLabel = resolveHexColor(ap.drawerLabelColorHex, resolveAutoContentColor(previewDrawerBg))
    val previewDockBg = resolveHexColor(ap.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainerLow)
    val previewFolderBg = resolveHexColor(ap.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val previewFolderLabel = resolveHexColor(ap.folderLabelColorHex, Color.White)
    val previewAlphabet = resolveHexColor(ap.alphabetColorHex, previewAccent)
    val previewIndicator = resolveHexColor(ap.pageIndicatorColorHex, Color.White)

    KrillionSettingsScreen(
        themePreferences = appState.themePreferences,
        versionName = BuildConfig.VERSION_NAME,
        privacySummary = appString(R.string.pref_privacy_sub),
        onDynamicColorChange = appState.onDynamicColorChange,
        onLanguageChange = appState.onLanguageChange,
        defaultAppConfig = KrillionDefaultAppConfig(
            title = appString(R.string.btn_set_default_launcher),
            subtitle = appString(R.string.prompt_default_launcher),
            roleName = RoleManager.ROLE_HOME,
            fallbackSettingsAction = Settings.ACTION_HOME_SETTINGS,
        ),
        modifier = modifier,
        extraSections = {
            // Look & Feel (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_look_feel))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDropdownSelector(
                    items = IconShapeMode.entries,
                    selectedItem = database.iconShape,
                    itemLabel = { shape ->
                        when (shape) {
                            IconShapeMode.CIRCLE -> appString(R.string.shape_circle)
                            IconShapeMode.SQUIRCLE -> appString(R.string.shape_squircle)
                            IconShapeMode.ROUNDED_SQUARE -> appString(R.string.shape_rounded)
                            IconShapeMode.TEARDROP -> appString(R.string.shape_teardrop)
                        }
                    },
                    onSelect = repository::setIconShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionDirectNumberInput(
                    value = iconPadText,
                    onValueChange = { raw ->
                        iconPadText = raw.filter(Char::isDigit).take(2)
                        iconPadText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(iconPaddingDp = v) } }
                    },
                    label = appString(R.string.label_icon_padding),
                    suffix = "dp",
                    modifier = Modifier.fillMaxWidth(),
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_accent_color),
                    hexValue = ap.accentColorHex,
                    previewColor = previewAccent,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(accentColorHex = hex) } },
                )
                KrillionHoldToConfirmButton(
                    label = appString(R.string.btn_reset_appearance),
                    onConfirmed = repository::resetAppearance,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Home Screen (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_home_layout))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDropdownSelector(
                    items = HomeLayoutMode.entries,
                    selectedItem = database.homeLayout,
                    itemLabel = { mode ->
                        when (mode) {
                            HomeLayoutMode.FREEFORM_MILLIMETRIC -> appString(R.string.layout_freeform)
                            HomeLayoutMode.GRID -> appString(R.string.layout_grid)
                            HomeLayoutMode.SMART_ERGONOMIC -> appString(R.string.layout_smart)
                            HomeLayoutMode.MINIMAL_LIST -> appString(R.string.layout_minimal)
                        }
                    },
                    onSelect = repository::setHomeLayout,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = homeColsText,
                        onValueChange = { raw ->
                            homeColsText = raw.filter(Char::isDigit).take(2)
                            homeColsText.toIntOrNull()?.let { repository.setHomeGridColumns(it) }
                        },
                        label = appString(R.string.label_home_grid_cols),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = homeRowsText,
                        onValueChange = { raw ->
                            homeRowsText = raw.filter(Char::isDigit).take(2)
                            homeRowsText.toIntOrNull()?.let { repository.setHomeGridRows(it) }
                        },
                        label = appString(R.string.label_home_grid_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = pageCountText,
                        onValueChange = { raw ->
                            pageCountText = raw.filter(Char::isDigit).take(1)
                            pageCountText.toIntOrNull()?.let { repository.setPageCount(it) }
                        },
                        label = appString(R.string.label_page_count),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = homeIconText,
                        onValueChange = { raw ->
                            homeIconText = raw.filter(Char::isDigit).take(2)
                            homeIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(homeIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_home_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = homeLabelText,
                        onValueChange = { raw ->
                            homeLabelText = raw.filter(Char::isDigit).take(2)
                            homeLabelText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(homeLabelSizeSp = v) } }
                        },
                        label = appString(R.string.label_home_label_size),
                        suffix = "sp",
                        modifier = Modifier.weight(1f),
                    )
                }
                KrillionToggleRow(appString(R.string.toggle_snap_grid), database.snapToGrid, repository::setSnapToGrid)
                KrillionToggleRow(appString(R.string.toggle_home_labels), database.showHomeLabels, repository::setShowHomeLabels)
                KrillionToggleRow(appString(R.string.toggle_lock_desktop), database.lockDesktop, repository::setLockDesktop)
                LauncherColorPickerRow(
                    label = appString(R.string.label_home_label_color),
                    hexValue = ap.homeLabelColorHex,
                    previewColor = previewHomeLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(homeLabelColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_page_indicator_color),
                    hexValue = ap.pageIndicatorColorHex,
                    previewColor = previewIndicator,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(pageIndicatorColorHex = hex) } },
                )
            }

            // App Drawer (Nova Launcher + Niagara)
            KrillionSectionHeader(title = appString(R.string.section_drawer_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = colsText,
                        onValueChange = { raw ->
                            colsText = raw.filter(Char::isDigit).take(1)
                            colsText.toIntOrNull()?.let { repository.setGridColumns(it) }
                        },
                        label = appString(R.string.label_grid_columns),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = drawerIconText,
                        onValueChange = { raw ->
                            drawerIconText = raw.filter(Char::isDigit).take(2)
                            drawerIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_drawer_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = drawerLabelText,
                        onValueChange = { raw ->
                            drawerLabelText = raw.filter(Char::isDigit).take(2)
                            drawerLabelText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerLabelSizeSp = v) } }
                        },
                        label = appString(R.string.label_drawer_label_size),
                        suffix = "sp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = drawerOpacityText,
                        onValueChange = { raw ->
                            drawerOpacityText = raw.filter(Char::isDigit).take(3)
                            drawerOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerBgOpacityPct = v) } }
                        },
                        label = appString(R.string.label_drawer_bg_opacity),
                        suffix = "%",
                        modifier = Modifier.weight(1f),
                    )
                }
                KrillionToggleRow(appString(R.string.toggle_drawer_labels), database.showDrawerLabels, repository::setShowDrawerLabels)
                KrillionToggleRow(appString(R.string.toggle_drawer_suggestions), database.showDrawerSuggestions, repository::setShowDrawerSuggestions)
                LauncherColorPickerRow(
                    label = appString(R.string.label_drawer_bg_color),
                    hexValue = ap.drawerBgColorHex,
                    previewColor = previewDrawerBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(drawerBgColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_drawer_label_color),
                    hexValue = ap.drawerLabelColorHex,
                    previewColor = previewDrawerLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(drawerLabelColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_alphabet_color),
                    hexValue = ap.alphabetColorHex,
                    previewColor = previewAlphabet,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(alphabetColorHex = hex) } },
                )
            }

            // Dock (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_dock_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                KrillionToggleRow(appString(R.string.toggle_dock_bg), database.showDockBackground, repository::setShowDockBackground)
                KrillionToggleRow(
                    label = appString(R.string.toggle_dock_labels),
                    checked = ap.showDockLabels,
                    onCheckedChange = { show ->
                        repository.updateAppearance { it.copy(showDockLabels = show) }
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = dockSlotsText,
                        onValueChange = { raw ->
                            dockSlotsText = raw.filter(Char::isDigit).take(1)
                            dockSlotsText.toIntOrNull()?.let { repository.setDockSlots(it) }
                        },
                        label = appString(R.string.label_dock_slots),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockRowsText,
                        onValueChange = { raw ->
                            dockRowsText = raw.filter(Char::isDigit).take(1)
                            dockRowsText.toIntOrNull()?.let { repository.setDockRows(it) }
                        },
                        label = appString(R.string.label_dock_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockIconText,
                        onValueChange = { raw ->
                            dockIconText = raw.filter(Char::isDigit).take(2)
                            dockIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_dock_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = dockRadiusText,
                        onValueChange = { raw ->
                            dockRadiusText = raw.filter(Char::isDigit).take(2)
                            dockRadiusText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockCornerRadiusDp = v) } }
                        },
                        label = appString(R.string.label_dock_radius),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockOpacityText,
                        onValueChange = { raw ->
                            dockOpacityText = raw.filter(Char::isDigit).take(3)
                            dockOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockBgOpacityPct = v) } }
                        },
                        label = appString(R.string.label_dock_bg_opacity),
                        suffix = "%",
                        modifier = Modifier.weight(1f),
                    )
                }
                LauncherColorPickerRow(
                    label = appString(R.string.label_dock_bg_color),
                    hexValue = ap.dockBgColorHex,
                    previewColor = previewDockBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(dockBgColorHex = hex) } },
                )
                OutlinedButton(onClick = onOpenDockEditor, modifier = Modifier.fillMaxWidth()) {
                    Text(appString(R.string.btn_customize_dock))
                }
            }

            // Folders (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_folder_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDirectNumberInput(
                    value = folderOpacityText,
                    onValueChange = { raw ->
                        folderOpacityText = raw.filter(Char::isDigit).take(3)
                        folderOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(folderBgOpacityPct = v) } }
                    },
                    label = appString(R.string.label_folder_bg_opacity),
                    suffix = "%",
                    modifier = Modifier.fillMaxWidth(),
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_folder_bg_color),
                    hexValue = ap.folderBgColorHex,
                    previewColor = previewFolderBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(folderBgColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_folder_label_color),
                    hexValue = ap.folderLabelColorHex,
                    previewColor = previewFolderLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(folderLabelColorHex = hex) } },
                )
            }

            KrillionSectionHeader(title = appString(R.string.section_gestures))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GesturePickerRow(appString(R.string.label_swipe_up), database.gestures.swipeUp, repository::setSwipeUp)
                GesturePickerRow(appString(R.string.label_swipe_down), database.gestures.swipeDown, repository::setSwipeDown)
                GesturePickerRow(appString(R.string.label_double_tap), database.gestures.doubleTap, repository::setDoubleTap)
            }
            if (database.hiddenPackages.isNotEmpty()) {
                KrillionSectionHeader(title = appString(R.string.section_hidden_apps, database.hiddenPackages.size))
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    database.hiddenPackages.forEach { pkg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appMap[pkg]?.label ?: pkg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { repository.toggleHidden(pkg) }) {
                                Icon(Icons.Outlined.Visibility, contentDescription = appString(R.string.action_unhide_app))
                            }
                        }
                    }
                }
            }
            KrillionBackupSection(
                onExportClick = onExportJson,
                onImportClick = onImportJson,
            )
        },
    )
}

@Composable
private fun GesturePickerRow(label: String, selected: GestureAction, onSelect: (GestureAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        KrillionDropdownSelector(
            items = GestureAction.entries,
            selectedItem = selected,
            itemLabel = { act ->
                when (act) {
                    GestureAction.NONE -> appString(R.string.gesture_none)
                    GestureAction.OPEN_DRAWER -> appString(R.string.gesture_drawer)
                    GestureAction.OPEN_SEARCH -> appString(R.string.gesture_search)
                    GestureAction.OPEN_SETTINGS -> appString(R.string.gesture_settings)
                    GestureAction.EXPAND_NOTIFICATIONS -> appString(R.string.gesture_notifications)
                }
            },
            onSelect = onSelect,
        )
    }
}

private fun resolveIconShape(mode: IconShapeMode): Shape = when (mode) {
    IconShapeMode.CIRCLE -> CircleShape
    IconShapeMode.SQUIRCLE -> RoundedCornerShape(32)
    IconShapeMode.ROUNDED_SQUARE -> RoundedCornerShape(20)
    IconShapeMode.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12,
    )
}
