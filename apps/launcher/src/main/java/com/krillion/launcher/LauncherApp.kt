package com.krillion.launcher

import com.krillion.launcher.ui.*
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.krillion.core.designsystem.components.krillionMagneticPress
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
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
import com.krillion.launcher.data.LauncherCustomAppIcon
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.LAUNCHER_HIDDEN_FILTER_ID
import com.krillion.launcher.model.DrawerAlphabetSections
import com.krillion.launcher.model.DrawerListEntry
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
    openSearchTrigger: Int = 0,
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
    var showUniversalSearch by remember { mutableStateOf(false) }
    var universalSearchIncludesApps by remember { mutableStateOf(false) }
    var actionTargetApp by remember { mutableStateOf<LauncherAppItem?>(null) }
    LaunchedEffect(openSearchTrigger) {
        if (openSearchTrigger > 0) {
            onShowDrawer(false)
            onShowSettingsScreen(false)
            universalSearchIncludesApps = true
            showUniversalSearch = true
        }
    }
    var openFolder by remember { mutableStateOf<LauncherFolder?>(null) }
    var showHomeOverview by remember { mutableStateOf(false) }
    var showDockEditorDialog by remember { mutableStateOf(false) }
    var editingPlacementId by remember { mutableStateOf<String?>(null) }
    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var dismissDefaultBanner by remember { mutableStateOf(false) }
    var currentHomePage by remember { mutableStateOf(0) }
    var widgetFeedSettingsPage by remember { mutableStateOf<Int?>(null) }
    var drawerReorderMode by remember { mutableStateOf(false) }
    var selectedReorderPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showDrawer) {
        if (!showDrawer) {
            drawerReorderMode = false
            selectedReorderPkg = null
        } else {
            resizingWidgetId = null
            showHomeOverview = false
        }
    }
    LaunchedEffect(showSettingsScreen, database.lockDesktop) {
        if (showSettingsScreen || database.lockDesktop) {
            resizingWidgetId = null
        }
        if (showSettingsScreen) {
            showHomeOverview = false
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
        showUniversalSearch = false
        onShowDrawer(false)
        repository.recordLaunch(app.packageName)
        InstalledLauncherAppsLoader.launchApp(context, app.packageName)
    }

    fun triggerGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> onShowDrawer(true)
            GestureAction.OPEN_SEARCH -> {
                universalSearchIncludesApps = true
                showUniversalSearch = true
            }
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
    val dockBaseBg = resolveHexColor(appearance.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainer)
    val dockBgColor = dockBaseBg.copy(alpha = appearance.dockBgOpacityPct.coerceIn(0, 100) / 100f)
    val folderBaseBg = resolveHexColor(appearance.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val folderBgColor = folderBaseBg.copy(alpha = appearance.folderBgOpacityPct.coerceIn(0, 100) / 100f)
    val folderLabelColor = resolveHexColor(appearance.folderLabelColorHex, Color.White)
    val alphabetColor = resolveHexColor(appearance.alphabetColorHex, effectiveAccent)
    val pageIndicatorColor = resolveHexColor(appearance.pageIndicatorColorHex, Color.White)

    BackHandler(enabled = showUniversalSearch || showSettingsScreen || showDrawer || showHomeOverview || resizingWidgetId != null) {
        when {
            showUniversalSearch -> showUniversalSearch = false
            showSettingsScreen -> onShowSettingsScreen(false)
            drawerReorderMode -> {
                drawerReorderMode = false
                selectedReorderPkg = null
            }
            showDrawer -> onShowDrawer(false)
            showHomeOverview -> showHomeOverview = false
            resizingWidgetId != null -> resizingWidgetId = null
        }
    }

    val homeScale by animateFloatAsState(
        targetValue = when {
            showDrawer -> 0.96f
            showHomeOverview -> 0.92f
            else -> 1f
        },
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "home_scale",
    )
    val homeAlpha by animateFloatAsState(
        targetValue = if (showHomeOverview) 0f else 1f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "home_alpha",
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
            query = "",
            customOrder = database.drawerCustomOrder,
        )
        if (!gridSort.sortAscending && database.drawerSort != DrawerSortMode.CUSTOM) list.reversed() else list
    }

    val drawerAlphabet = remember { ('A'..'Z').toList() + '#' }
    val drawerListState = rememberLazyListState()
    val drawerGridState = rememberLazyGridState()
    var pendingAlphabetJump by remember { mutableStateOf<Char?>(null) }

    val showAlphaHeaders = database.drawerSort == DrawerSortMode.ALPHA_ASC && !drawerReorderMode

    val drawerAlphaSections = remember(drawerApps, database.customLabels, showAlphaHeaders) {
        if (!showAlphaHeaders) {
            DrawerAlphabetSections(emptyList(), emptyMap())
        } else {
            LauncherCategoryEngine.buildDrawerAlphabetSections(drawerApps, database.customLabels)
        }
    }

    val populatedAlphabetLetters = remember(drawerApps, database.customLabels) {
        LauncherCategoryEngine.buildDrawerAlphabetIndex(drawerApps, database.customLabels).keys
    }

    LaunchedEffect(pendingAlphabetJump, drawerApps, database.drawerSort, gridSort.isGrid, gridSort.sortAscending, drawerAlphaSections) {
        val letter = pendingAlphabetJump ?: return@LaunchedEffect
        if (database.drawerSort != DrawerSortMode.ALPHA_ASC || !gridSort.sortAscending) return@LaunchedEffect
        val targetIndex = LauncherCategoryEngine.nearestAlphabetTargetIndex(
            letter,
            drawerAlphaSections.headerIndexByLetter,
            drawerAlphabet,
        )
        if (targetIndex != null) {
            if (gridSort.isGrid) {
                drawerGridState.scrollToItem(targetIndex)
            } else {
                drawerListState.scrollToItem(targetIndex)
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
                isDefaultHome = isDefaultHome,
                onRequestDefaultHome = {
                    InstalledLauncherAppsLoader.requestDefaultHomeLauncher(context) { roleIntent ->
                        runCatching { roleLauncher.launch(roleIntent) }
                    }
                },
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
                    onOpenDockEditor = { showDockEditorDialog = true },
                    onOpenHomeMenu = { page ->
                        currentHomePage = page
                        resizingWidgetId = null
                        showHomeOverview = true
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
                            editingPlacementId = placement.id
                        }
                    },
                    onTogglePlacementFreePosition = { id, free ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            repository.setPlacementFreePosition(id, free)
                        }
                    },
                    onSetPlacementZLayer = { id, z ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            repository.setPlacementZLayer(id, z)
                        }
                    },
                    onToggleSnapWidgetsToCenter = { snap ->
                        repository.setSnapWidgetsToCenter(snap)
                    },
                    onCenterPlacementHorizontally = { id ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            repository.centerPlacementHorizontally(id)
                        }
                    },
                    onAddWidgetForPage = { page ->
                        if (database.lockDesktop) {
                            showMessage(appResources.getString(R.string.msg_layout_locked))
                        } else {
                            currentHomePage = page
                            onPickWidget(page)
                        }
                    },
                    onOpenWidgetFeedSettings = { page ->
                        widgetFeedSettingsPage = page
                    },
                    onTriggerGesture = ::triggerGesture,
                    selectedHomePage = currentHomePage,
                    onPageChanged = { currentHomePage = it },
                    contentPadding = innerPadding,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = homeScale
                            scaleY = homeScale
                            alpha = homeAlpha
                        },
                )

                AnimatedVisibility(
                    visible = showHomeOverview,
                    enter = fadeIn(tween(180)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 1.06f),
                    exit = fadeOut(tween(150)) + scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 1.04f),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LauncherHomeOverview(
                        database = database,
                        appMap = appMap,
                        hiddenSet = hiddenSet,
                        iconShape = iconShape,
                        appWidgetManager = appWidgetManager,
                        initialPage = currentHomePage,
                        onSelectPage = { page ->
                            currentHomePage = page.coerceIn(0, (database.pageCount - 1).coerceAtLeast(0))
                            showHomeOverview = false
                        },
                        onSwapPages = { pageA, pageB ->
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                                false
                            } else {
                                val ok = repository.swapHomePages(pageA, pageB)
                                if (ok) {
                                    currentHomePage = pageB
                                    showMessage(appResources.getString(R.string.overview_msg_swapped, pageA + 1, pageB + 1))
                                }
                                ok
                            }
                        },
                        onAddPage = {
                            when {
                                database.lockDesktop -> {
                                    showMessage(appResources.getString(R.string.msg_layout_locked))
                                    null
                                }
                                database.pageCount >= 8 -> {
                                    showMessage(appResources.getString(R.string.overview_max_pages))
                                    null
                                }
                                else -> {
                                    val newIdx = repository.addHomePage()
                                    if (newIdx != null) {
                                        currentHomePage = newIdx
                                        showMessage(appResources.getString(R.string.overview_msg_added, newIdx + 1))
                                    }
                                    newIdx
                                }
                            }
                        },
                        onRemovePage = { pageIndex ->
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                                false
                            } else {
                                val ok = repository.removeHomePage(pageIndex)
                                if (ok) {
                                    currentHomePage = (pageIndex - 1).coerceAtLeast(0)
                                    showMessage(appResources.getString(R.string.overview_msg_removed))
                                }
                                ok
                            }
                        },
                        onResizeGrid = { newCols, newRows ->
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                            } else {
                                repository.resizeHomeGridWithAutoReflow(newCols, newRows)
                            }
                        },
                        onToggleLock = {
                            repository.setLockDesktop(!database.lockDesktop)
                        },
                        onOpenLayoutSettings = {
                            showHomeOverview = false
                            onShowSettingsScreen(true)
                        },
                        onOpenWidgets = { page ->
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                            } else {
                                currentHomePage = page
                                showHomeOverview = false
                                onPickWidget(page)
                            }
                        },
                        onOpenDockEditor = {
                            showDockEditorDialog = true
                        },
                        onToggleWidgetFeed = { page ->
                            if (database.lockDesktop) {
                                showMessage(appResources.getString(R.string.msg_layout_locked))
                            } else {
                                val wasEnabled = database.widgetFeedPages[page]?.enabled == true
                                repository.toggleWidgetFeedPage(page)
                                showMessage(
                                    appResources.getString(
                                        if (wasEnabled) R.string.msg_widget_feed_disabled else R.string.msg_widget_feed_enabled,
                                    ),
                                )
                            }
                        },
                        onOpenWidgetFeedSettings = { page ->
                            widgetFeedSettingsPage = page
                        },
                        onDismiss = { showHomeOverview = false },
                        contentPadding = innerPadding,
                    )
                }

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
                        end = if (showAlphabetStrip) 60.dp else 12.dp,
                        bottom = 24.dp + innerPadding.calculateBottomPadding(),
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
                                modifier = Modifier.fillMaxSize().imePadding(),
                            ) {
                                // Região superior (TopAppBar + reordenação + filtros) fecha a gaveta ao deslizar para baixo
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

                                val hiddenFilterLabel = appString(R.string.filter_hidden_apps)
                                val drawerFilters = remember(database.categories, hiddenFilterLabel) {
                                    database.categories + com.krillion.core.common.KrillionFilterItem(
                                        id = LAUNCHER_HIDDEN_FILTER_ID,
                                        label = hiddenFilterLabel,
                                        rule = "hidden",
                                    )
                                }
                                KrillionEditableFilterBar(
                                    filters = drawerFilters,
                                    selectedFilterId = selectedCategoryId,
                                    onSelectFilter = { selectedCategoryId = it },
                                    onCreateFilter = repository::addCategory,
                                    onUpdateFilter = { id, label, rule ->
                                        if (id != LAUNCHER_HIDDEN_FILTER_ID) repository.updateCategory(id, label, rule)
                                    },
                                    onDeleteFilter = { id ->
                                        if (id != LAUNCHER_HIDDEN_FILTER_ID) {
                                            if (selectedCategoryId == id) selectedCategoryId = null
                                            repository.deleteCategory(id)
                                        }
                                    },
                                    onMoveFilter = { id, delta ->
                                        if (id != LAUNCHER_HIDDEN_FILTER_ID) repository.moveCategory(id, delta)
                                    },
                                    onResetDefaults = {
                                        selectedCategoryId = null
                                        repository.resetCategories()
                                    },
                                    fillWidth = true,
                                    accentColor = effectiveAccent,
                                )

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
                                                if (showAlphaHeaders) {
                                                    items(
                                                        items = drawerAlphaSections.entries,
                                                        key = { it.key },
                                                        span = { entry ->
                                                            when (entry) {
                                                                is DrawerListEntry.Header -> GridItemSpan(maxLineSpan)
                                                                is DrawerListEntry.App -> GridItemSpan(1)
                                                            }
                                                        },
                                                        contentType = { entry ->
                                                            if (entry is DrawerListEntry.Header) "drawer_header" else "drawer_app"
                                                        },
                                                    ) { entry ->
                                                        when (entry) {
                                                            is DrawerListEntry.Header -> {
                                                                Text(
                                                                    text = entry.letter.toString(),
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = effectiveAccent,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .animateItem()
                                                                        .semantics { heading() }
                                                                        .padding(start = 6.dp, top = 6.dp, bottom = 0.dp),
                                                                )
                                                            }
                                                            is DrawerListEntry.App -> {
                                                                val app = entry.item
                                                                val label = database.customLabels[app.packageName] ?: app.label
                                                                Column(
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .animateItem()
                                                                        .clip(RoundedCornerShape(14.dp)),
                                                                ) {
                                                                    LauncherIconTile(
                                                                        packageName = app.packageName,
                                                                        customIconSpec = database.customIcons[app.packageName],
                                                                        label = label,
                                                                        iconSizeDp = appearance.drawerIconSizeDp,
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
                                                } else {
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
                                                                customIconSpec = database.customIcons[app.packageName],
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
                                                                            contentDescription = appString(DesignR.string.krillion_cd_move_left),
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
                                                                            contentDescription = appString(DesignR.string.krillion_cd_move_right),
                                                                            tint = MaterialTheme.colorScheme.onBackground,
                                                                            modifier = Modifier.size(14.dp),
                                                                        )
                                                                    }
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
                                                if (showAlphaHeaders) {
                                                    items(
                                                        items = drawerAlphaSections.entries,
                                                        key = { it.key },
                                                        contentType = { entry ->
                                                            if (entry is DrawerListEntry.Header) "drawer_header" else "drawer_app"
                                                        },
                                                    ) { entry ->
                                                        when (entry) {
                                                            is DrawerListEntry.Header -> {
                                                                Text(
                                                                    text = entry.letter.toString(),
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = effectiveAccent,
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .semantics { heading() }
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
                                                                    LauncherCustomAppIcon(
                                                                        packageName = app.packageName,
                                                                        customIconSpec = database.customIcons[app.packageName],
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
                                                            LauncherCustomAppIcon(
                                                                packageName = app.packageName,
                                                                customIconSpec = database.customIcons[app.packageName],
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
                                                                        contentDescription = appString(DesignR.string.krillion_cd_move_left),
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
                                                                        contentDescription = appString(DesignR.string.krillion_cd_move_right),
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
                                                    } else {
                                                        LauncherCategoryEngine.nearestAlphabetTargetIndex(
                                                            letter,
                                                            drawerAlphaSections.headerIndexByLetter,
                                                            drawerAlphabet,
                                                        )?.let { idx ->
                                                            scope.launch {
                                                                if (gridSort.isGrid) {
                                                                    drawerGridState.scrollToItem(idx)
                                                                } else {
                                                                    drawerListState.scrollToItem(idx)
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .padding(
                                                        top = 8.dp,
                                                        end = 17.dp,
                                                        bottom = 16.dp + innerPadding.calculateBottomPadding(),
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showUniversalSearch,
                    enter = fadeIn(tween(160)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 10 },
                    exit = fadeOut(tween(130)) + slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 12 },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LauncherUniversalSearchScreen(
                        folders = database.folders,
                        accentColor = effectiveAccent,
                        includeApps = universalSearchIncludesApps,
                        installedApps = remember(apps, hiddenSet) { apps.filterNot { it.packageName in hiddenSet } },
                        customLabels = database.customLabels,
                        customIcons = database.customIcons,
                        iconShape = iconShape,
                        onLaunchApp = ::launchWithTracking,
                        onLongPressApp = { actionTargetApp = it },
                        searchConfig = database.searchConfig,
                        onUpdateSearchConfig = repository::updateSearchConfig,
                        onOpenFolder = { folder ->
                            showUniversalSearch = false
                            onShowDrawer(false)
                            openFolder = folder
                        },
                        onDismiss = {
                            showUniversalSearch = false
                            onShowDrawer(false)
                        },
                    )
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

    editingPlacementId?.let { editId ->
        val item = database.freeformPlacements.firstOrNull { it.id == editId }
        if (item == null) {
            editingPlacementId = null
        } else {
            PlacementEditDialog(
                placement = item,
                defaultSnapToGrid = database.homeLayout == HomeLayoutMode.GRID || database.snapToGrid,
                defaultIconSizeDp = database.appearance.homeIconSizeDp,
                pageCount = database.pageCount,
                snapWidgetsToCenter = database.snapWidgetsToCenter,
                isWidgetFeedPage = database.widgetFeedPages[item.page]?.enabled == true,
                onDismiss = { editingPlacementId = null },
                onToggleFreePosition = { free -> repository.setPlacementFreePosition(item.id, free) },
                onToggleSnapWidgetsToCenter = { snap -> repository.setSnapWidgetsToCenter(snap) },
                onCenterHorizontally = if (item.kind == HomeItemKind.WIDGET) {
                    { repository.centerPlacementHorizontally(item.id) }
                } else {
                    null
                },
                onSetZLayer = { z -> repository.setPlacementZLayer(item.id, z) },
                onSetCustomIconSize = { dp -> repository.setPlacementCustomIconSize(item.id, dp) },
                onResize = { w, h -> repository.resizePlacement(item.id, w, h) },
                onResetDefaultSize = { repository.resetPlacementDefaultSize(item.id) },
                onStartOnScreenResize = if (item.kind == HomeItemKind.WIDGET) {
                    {
                        resizingWidgetId = item.id
                        editingPlacementId = null
                    }
                } else {
                    null
                },
                onConfigureWidget = if (item.kind == HomeItemKind.WIDGET && item.appWidgetId >= 0) {
                    {
                        onConfigureWidget(item.appWidgetId)
                        editingPlacementId = null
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
                    editingPlacementId = null
                },
                onOpenAppInfo = if (item.kind == HomeItemKind.APP && item.packageName.isNotBlank()) {
                    {
                        InstalledLauncherAppsLoader.openAppInfo(context, item.packageName)
                        editingPlacementId = null
                    }
                } else {
                    null
                },
            )
        }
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


    actionTargetApp?.let { target ->
        AppActionsDialog(
            app = target,
            database = database,
            repository = repository,
            onDismiss = { actionTargetApp = null },
            onOpenDockEditor = {
                actionTargetApp = null
                showDockEditorDialog = true
            },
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

    widgetFeedSettingsPage?.let { targetPage ->
        val currentCfg = database.widgetFeedPages[targetPage]
            ?: com.krillion.launcher.model.LauncherWidgetFeedPageConfig(enabled = true)
        WidgetFeedSettingsDialog(
            pageIndex = targetPage,
            config = currentCfg,
            onSave = { updated ->
                repository.setWidgetFeedPageConfig(targetPage, updated)
                widgetFeedSettingsPage = null
            },
            onDismiss = { widgetFeedSettingsPage = null },
        )
    }
}

