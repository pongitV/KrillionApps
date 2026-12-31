package com.krillion.maps.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsNotFixed
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.PersonPinCircle
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TurnLeft
import androidx.compose.material.icons.outlined.TurnRight
import androidx.compose.material.icons.outlined.Straight
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.UTurnLeft
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonPinCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionAdaptiveNavigationLayout
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsGroup
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTabBackStackHandler
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.rememberKrillionJsonBackupLaunchers
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.maps.BuildConfig
import com.krillion.maps.R
import com.krillion.maps.data.MapsApiClient
import com.krillion.maps.data.MapsLocationTracker
import com.krillion.maps.data.MapsRepository
import com.krillion.maps.model.ActiveRoute
import com.krillion.maps.model.CameraFollowMode
import com.krillion.maps.model.GeoPoint
import com.krillion.maps.model.LiveLocationState
import com.krillion.maps.model.MapViewStyle
import com.krillion.maps.model.MapsDatabase
import com.krillion.maps.model.MapsRoutingEngine
import com.krillion.maps.model.MapsStyleEngine
import com.krillion.maps.model.MarkerDimension
import com.krillion.maps.model.NavigationPovMode
import com.krillion.maps.model.RouteEndpoint
import com.krillion.maps.model.SavedPlace
import com.krillion.maps.model.SearchPlaceResult
import com.krillion.maps.model.TravelMode
import com.krillion.maps.model.UserMarkerStyle
import com.krillion.maps.widget.MapsWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

enum class MapsTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    MAP(R.string.tab_map, Icons.Rounded.Map, Icons.Outlined.Map),
    SAVED(R.string.tab_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    MARKERS(R.string.tab_markers, Icons.Rounded.PersonPinCircle, Icons.Outlined.PersonPinCircle),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsApp(
    appState: KrillionAppState,
    repository: MapsRepository,
    database: MapsDatabase,
    selectedTab: MapsTab,
    onSelectTab: (MapsTab) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    incomingGeoUri: String?,
    onConsumeIncomingGeoUri: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val ptBr = remember { Locale.getDefault().language.startsWith("pt") }

    fun isKeyboardOpenNow(): Boolean =
        imeVisible || (ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true)

    fun hideKeyboard() {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        runCatching {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
        }
    }

    val tracker = remember { MapsLocationTracker(context) }
    val location by tracker.state.collectAsStateWithLifecycle()
    val isLocationEnabled by tracker.locationEnabled.collectAsStateWithLifecycle()
    var hasLocationPermission by remember { mutableStateOf(tracker.hasLocationPermission()) }
    var showEnableLocationDialog by remember { mutableStateOf(false) }
    var autoPromptedLocationOff by remember { mutableStateOf(false) }
    var hasAutoCenteredOnGps by remember { mutableStateOf(false) }
    var pendingCenterOnGps by remember { mutableStateOf(false) }
    val mapController = remember { MapLibreController() }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasLocationPermission = result.values.any { it }
        if (hasLocationPermission) {
            tracker.refreshState()
            if (!tracker.isLocationServiceEnabled()) {
                showEnableLocationDialog = true
            }
        }
    }

    DisposableEffect(Unit) {
        tracker.start()
        onDispose { tracker.stop() }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) tracker.refreshState()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasLocationPermission = tracker.hasLocationPermission()
        tracker.refreshState()
    }

    LaunchedEffect(hasLocationPermission, isLocationEnabled) {
        if (hasLocationPermission && !isLocationEnabled && !autoPromptedLocationOff) {
            autoPromptedLocationOff = true
            showEnableLocationDialog = true
        }
    }

    fun openLocationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    // TTS nativo do Android para instrucoes por voz
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = if (ptBr) Locale.forLanguageTag("pt-BR") else Locale.US
            }
        }
        tts = instance
        onDispose { runCatching { instance.shutdown() } }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchPlaceResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<SearchPlaceResult?>(null) }
    var activeRoute by remember { mutableStateOf<ActiveRoute?>(null) }
    var isCalculatingRoute by remember { mutableStateOf(false) }
    var isNavigating by remember { mutableStateOf(false) }
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var lastSpokenStep by remember { mutableIntStateOf(-1) }
    var followMode by remember { mutableStateOf(CameraFollowMode.NONE) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showStepsPreview by remember { mutableStateOf(false) }
    var lastRerouteMs by remember { mutableStateOf(0L) }

    // Planejador manual de Ponto de Partida + Destino
    var showRoutePlanner by remember { mutableStateOf(false) }
    var routeOrigin by remember { mutableStateOf<RouteEndpoint?>(null) }
    var routeDestination by remember { mutableStateOf<RouteEndpoint?>(null) }
    var originQuery by remember { mutableStateOf("") }
    var destQuery by remember { mutableStateOf("") }
    var activePlannerField by remember { mutableStateOf<Int?>(null) } // 0 = partida, 1 = destino
    var plannerSearchResults by remember { mutableStateOf<List<SearchPlaceResult>>(emptyList()) }
    var isPlannerSearching by remember { mutableStateOf(false) }
    var mapPickTarget by remember { mutableStateOf<Int?>(null) } // 0 = escolher partida no mapa, 1 = destino

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun speakIfEnabled(text: String) {
        if (database.settings.voiceGuidance && text.isNotBlank()) {
            runCatching { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "krillion_nav") }
        }
    }

    fun setNavigationPov(mode: NavigationPovMode) {
        repository.updateSettings { it.copy(navPovMode = mode) }
        if (isNavigating) {
            followMode = if (mode == NavigationPovMode.FOLLOW_HEADING) {
                CameraFollowMode.HEADING
            } else {
                CameraFollowMode.CENTER
            }
            if (location.hasFix) {
                val spec = MapsRoutingEngine.resolveFollowCameraTarget(
                    isNavigating = true,
                    navPovMode = mode,
                    followMode = followMode,
                    is3dCamera = database.settings.is3dCamera,
                    locationBearingDeg = location.bearingDeg,
                    currentZoom = 16.4,
                    currentTilt = 0.0,
                    currentBearing = 0.0,
                )
                mapController.flyTo(
                    lat = location.lat,
                    lon = location.lon,
                    zoom = spec.zoom,
                    pitch = spec.tilt,
                    bearing = spec.bearing,
                    durationMs = 420,
                )
            }
        }
    }

    fun requestGpsOrPrompt(): Boolean {
        if (!hasLocationPermission) {
            pendingCenterOnGps = true
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
            return false
        }
        if (!isLocationEnabled) {
            pendingCenterOnGps = true
            showEnableLocationDialog = true
            return false
        }
        return true
    }

    fun calculateCurrentRoute(
        mode: TravelMode = database.settings.travelMode,
        originOverride: RouteEndpoint? = routeOrigin,
        destOverride: RouteEndpoint? = routeDestination,
    ) {
        val originEp = originOverride
        val destEp = destOverride
        val originPt = MapsRoutingEngine.resolveEndpoint(originEp, location)
        val destPt = MapsRoutingEngine.resolveEndpoint(destEp, location)

        if (originEp?.isCurrentLocation == true && !location.hasFix) {
            if (requestGpsOrPrompt()) {
                tracker.requestImmediateFix()
                showMessage(appResources.getString(R.string.label_gps_searching))
            }
            return
        }
        if (destEp?.isCurrentLocation == true && !location.hasFix) {
            if (requestGpsOrPrompt()) {
                tracker.requestImmediateFix()
                showMessage(appResources.getString(R.string.label_gps_searching))
            }
            return
        }
        if (originPt == null || destPt == null) {
            showRoutePlanner = true
            activePlannerField = if (originPt == null) 0 else 1
            showMessage(appResources.getString(R.string.label_choose_origin_first))
            return
        }
        val originLabel = originEp?.label.orEmpty().ifBlank { appResources.getString(R.string.label_my_location) }
        val destLabel = destEp?.label.orEmpty().ifBlank { appResources.getString(R.string.label_dropped_pin) }
        scope.launch {
            isCalculatingRoute = true
            val res = MapsApiClient.fetchRoute(
                origin = originPt,
                destination = destPt,
                destinationName = destLabel,
                originName = originLabel,
                mode = mode,
                ptBr = ptBr,
            )
            res.onSuccess { route ->
                activeRoute = route
                currentStepIndex = 0
                lastSpokenStep = -1
                selectedPlace = null
                activePlannerField = null
                plannerSearchResults = emptyList()
                followMode = CameraFollowMode.NONE
                mapController.fitRouteBounds(
                    route.coordinates,
                    topPadPx = if (showRoutePlanner) 540 else 300,
                    bottomPadPx = 420,
                )
            }.onFailure {
                showMessage(appResources.getString(R.string.label_route_error))
            }
            isCalculatingRoute = false
        }
    }

    fun openRoutePlannerFor(
        origin: RouteEndpoint? = routeOrigin,
        dest: RouteEndpoint? = routeDestination,
        autoCalculate: Boolean = false,
        focusField: Int? = null,
    ) {
        searchQuery = ""
        searchResults = emptyList()
        selectedPlace = null
        showRoutePlanner = true
        mapPickTarget = null
        routeOrigin = origin
        routeDestination = dest
        originQuery = origin?.label.orEmpty()
        destQuery = dest?.label.orEmpty()
        plannerSearchResults = emptyList()
        activePlannerField = focusField ?: when {
            origin == null -> 0
            dest == null -> 1
            else -> null
        }
        if (autoCalculate) {
            val oPt = MapsRoutingEngine.resolveEndpoint(origin, location)
            val dPt = MapsRoutingEngine.resolveEndpoint(dest, location)
            if (oPt != null && dPt != null) {
                calculateCurrentRoute(originOverride = origin, destOverride = dest)
            }
        }
    }

    // Centraliza no GPS na primeira deteccao real ou quando o usuario solicitou
    LaunchedEffect(location.hasFix, location.lat, location.lon, pendingCenterOnGps) {
        if (!location.hasFix) return@LaunchedEffect
        val shouldAutoCenter = !hasAutoCenteredOnGps &&
            selectedPlace == null &&
            activeRoute == null &&
            incomingGeoUri == null &&
            !showRoutePlanner
        if (shouldAutoCenter || pendingCenterOnGps) {
            hasAutoCenteredOnGps = true
            pendingCenterOnGps = false
            mapController.flyTo(location.lat, location.lon, zoom = 15.5)
        }
    }

    // Manter tela ligada durante navegacao GPS
    DisposableEffect(isNavigating, database.settings.keepScreenOnNav) {
        val window = (context as? Activity)?.window
        if (isNavigating && database.settings.keepScreenOnNav) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Suporte a intents geo:
    LaunchedEffect(incomingGeoUri) {
        val raw = incomingGeoUri ?: return@LaunchedEffect
        onConsumeIncomingGeoUri()
        val parsed = MapsStyleEngine.parseGeoUri(raw) ?: return@LaunchedEffect
        val (pt, lbl) = parsed
        val place = SearchPlaceResult(
            name = lbl ?: appResources.getString(R.string.label_dropped_pin),
            subtitle = String.format(Locale.US, "%.5f, %.5f", pt.lat, pt.lon),
            lat = pt.lat,
            lon = pt.lon,
        )
        selectedPlace = place
        onSelectTab(MapsTab.MAP)
        mapController.flyTo(pt.lat, pt.lon, zoom = 15.5)
    }

    // Busca com debounce via Photon/Nominatim (barra principal)
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(350)
        isSearching = true
        searchResults = MapsApiClient.searchPlaces(
            query = q,
            biasLat = if (location.hasFix) location.lat else database.lastLat,
            biasLon = if (location.hasFix) location.lon else database.lastLon,
        )
        isSearching = false
    }

    // Busca com debounce para Ponto de Partida / Destino no planejador
    LaunchedEffect(activePlannerField, originQuery, destQuery) {
        val field = activePlannerField
        if (field == null) {
            plannerSearchResults = emptyList()
            isPlannerSearching = false
            return@LaunchedEffect
        }
        val rawQ = if (field == 0) originQuery else destQuery
        val currentEpLabel = if (field == 0) routeOrigin?.label else routeDestination?.label
        val q = rawQ.trim()
        if (q.length < 2 || q == currentEpLabel) {
            plannerSearchResults = emptyList()
            isPlannerSearching = false
            return@LaunchedEffect
        }
        delay(350)
        isPlannerSearching = true
        plannerSearchResults = MapsApiClient.searchPlaces(
            query = q,
            biasLat = if (location.hasFix) location.lat else database.lastLat,
            biasLon = if (location.hasFix) location.lon else database.lastLon,
        )
        isPlannerSearching = false
    }

    // Progressao turn-by-turn e recalculo automatico se sair da rota
    LaunchedEffect(location, isNavigating, activeRoute) {
        val route = activeRoute ?: return@LaunchedEffect
        if (!isNavigating || !location.hasFix) return@LaunchedEffect
        val pos = GeoPoint(location.lat, location.lon)
        val distToDest = MapsRoutingEngine.haversineMeters(pos, route.destination)
        if (distToDest < 28.0) {
            val arrivedMsg = appResources.getString(R.string.label_arrived, route.destinationName)
            speakIfEnabled(arrivedMsg)
            showMessage(arrivedMsg)
            isNavigating = false
            followMode = CameraFollowMode.NONE
            return@LaunchedEffect
        }

        val step = route.steps.getOrNull(currentStepIndex)
        if (step != null) {
            val distToStep = MapsRoutingEngine.haversineMeters(pos, step.location)
            if (lastSpokenStep != currentStepIndex) {
                lastSpokenStep = currentStepIndex
                speakIfEnabled(step.instruction)
            }
            if (distToStep < 32.0 && currentStepIndex < route.steps.lastIndex) {
                currentStepIndex++
            }
        }

        val offRouteDist = MapsRoutingEngine.distanceToPolylineMeters(pos, route.coordinates)
        val now = System.currentTimeMillis()
        if (offRouteDist > 65.0 && (now - lastRerouteMs) > 12_000L && !isCalculatingRoute) {
            lastRerouteMs = now
            showMessage(appResources.getString(R.string.label_rerouting))
            val res = MapsApiClient.fetchRoute(
                origin = pos,
                destination = route.destination,
                destinationName = route.destinationName,
                mode = route.mode,
                ptBr = ptBr,
                originName = route.originName,
            )
            res.onSuccess { updated ->
                activeRoute = updated
                currentStepIndex = 0
                lastSpokenStep = -1
            }
        }
    }

    val backupLaunchers = rememberKrillionJsonBackupLaunchers(
        onExportJson = { repository.exportJson() },
        onImportJson = { repository.importJson(it) },
        onExportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_saved else R.string.msg_backup_invalid))
        },
        onImportFinished = { ok ->
            showMessage(appResources.getString(if (ok) R.string.msg_backup_restored else R.string.msg_backup_invalid))
        },
    )

    BackHandler(enabled = imeVisible || showSettingsScreen || mapPickTarget != null || isNavigating || showRoutePlanner || activeRoute != null || selectedPlace != null) {
        if (isKeyboardOpenNow()) {
            hideKeyboard()
            return@BackHandler
        }
        when {
            showSettingsScreen -> onShowSettingsScreen(false)
            mapPickTarget != null -> {
                mapPickTarget = null
                showRoutePlanner = true
            }
            isNavigating -> {
                isNavigating = false
                followMode = CameraFollowMode.NONE
            }
            showRoutePlanner -> {
                hideKeyboard()
                showRoutePlanner = false
                activePlannerField = null
                plannerSearchResults = emptyList()
                activeRoute = null
            }
            activeRoute != null -> activeRoute = null
            selectedPlace != null -> selectedPlace = null
        }
    }
    KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !imeVisible && !showSettingsScreen && mapPickTarget == null && !isNavigating && !showRoutePlanner && activeRoute == null && selectedPlace == null,
    )

    val navItems = MapsTab.entries.map { tab ->
        val label = appString(tab.labelRes)
        KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
    }

    val showChromeNav = !showSettingsScreen && !isNavigating
    KrillionAdaptiveNavigationLayout(
        items = navItems,
        selectedIndex = selectedTab.ordinal,
        onSelect = { onSelectTab(MapsTab.entries[it]) },
        showNavigation = showChromeNav,
    ) { isExpanded ->
        val dockReserve = if (showChromeNav && !isExpanded) 86.dp else 0.dp
        CompositionLocalProvider(LocalKrillionDockBottomPadding provides dockReserve) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (selectedTab != MapsTab.MAP || showSettingsScreen) {
                        KrillionTopAppBar(
                            title = appString(selectedTab.labelRes),
                            showSettingsScreen = showSettingsScreen,
                            themeTransitionState = appState.themeTransitionState,
                            onOpenSettings = { onShowSettingsScreen(true) },
                            onBackFromSettings = { onShowSettingsScreen(false) },
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showChromeNav && !isExpanded) dockReserve else 16.dp),
                    )
                },
                bottomBar = {
                    if (showChromeNav && !isExpanded) {
                        KrillionGlideNavigationBar(
                            items = navItems,
                            selectedIndex = selectedTab.ordinal,
                            onSelect = { onSelectTab(MapsTab.entries[it]) },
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
                            KrillionSettingsGroup(title = appString(R.string.section_settings_map)) {
                                MapViewStyle.entries.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { st ->
                                            FilterChip(
                                                selected = database.settings.mapStyle == st,
                                                onClick = { repository.updateSettings { it.copy(mapStyle = st) } },
                                                label = { Text(appString(styleLabelRes(st))) },
                                            )
                                        }
                                    }
                                }
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_3d_camera),
                                    checked = database.settings.is3dCamera,
                                    onCheckedChange = { c -> repository.updateSettings { it.copy(is3dCamera = c) } },
                                )
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_use_miles),
                                    checked = database.settings.useMiles,
                                    onCheckedChange = { c -> repository.updateSettings { it.copy(useMiles = c) } },
                                )
                            }
                            KrillionSettingsGroup(title = appString(R.string.section_settings_nav)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TravelMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = database.settings.travelMode == mode,
                                            onClick = { repository.updateSettings { it.copy(travelMode = mode) } },
                                            label = { Text(appString(travelLabelRes(mode))) },
                                        )
                                    }
                                }
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_voice_guidance),
                                    checked = database.settings.voiceGuidance,
                                    onCheckedChange = { c -> repository.updateSettings { it.copy(voiceGuidance = c) } },
                                )
                                KrillionSwitchRow(
                                    title = appString(R.string.pref_keep_screen_on),
                                    checked = database.settings.keepScreenOnNav,
                                    onCheckedChange = { c -> repository.updateSettings { it.copy(keepScreenOnNav = c) } },
                                )
                                Text(
                                    text = appString(R.string.pref_nav_pov),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = database.settings.navPovMode == NavigationPovMode.NEUTRAL_NORTH,
                                        onClick = { setNavigationPov(NavigationPovMode.NEUTRAL_NORTH) },
                                        leadingIcon = { Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(appString(R.string.pov_neutral)) },
                                    )
                                    FilterChip(
                                        selected = database.settings.navPovMode == NavigationPovMode.FOLLOW_HEADING,
                                        onClick = { setNavigationPov(NavigationPovMode.FOLLOW_HEADING) },
                                        leadingIcon = { Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(appString(R.string.pov_follow_heading)) },
                                    )
                                }
                            }
                            KrillionBackupSection(
                                onExportClick = { backupLaunchers.launchExport("krillion-maps-backup.json") },
                                onImportClick = { backupLaunchers.launchImport() },
                            )
                        },
                    )
                } else {
                    when (selectedTab) {
                        MapsTab.MAP -> Box(modifier = Modifier.fillMaxSize()) {
                            MapLibreCanvasView(
                                controller = mapController,
                                mapStyle = database.settings.mapStyle,
                                is3dCamera = database.settings.is3dCamera,
                                isNavigating = isNavigating,
                                navPovMode = database.settings.navPovMode,
                                followMode = followMode,
                                userMarker = database.settings.userMarker,
                                markerAccentHex = database.settings.markerAccentHex,
                                location = location,
                                originPin = routeOrigin?.let { MapsRoutingEngine.resolveEndpoint(it, location) } ?: activeRoute?.origin,
                                selectedPin = routeDestination?.let { MapsRoutingEngine.resolveEndpoint(it, location) }
                                    ?: activeRoute?.destination
                                    ?: selectedPlace?.let { GeoPoint(it.lat, it.lon) },
                                activeRoute = activeRoute,
                                initialLat = if (location.hasFix) location.lat else database.lastLat,
                                initialLon = if (location.hasFix) location.lon else database.lastLon,
                                initialZoom = database.lastZoom,
                                onMapClick = { pt ->
                                    val target = mapPickTarget ?: return@MapLibreCanvasView false
                                    val fallbackLabel = appResources.getString(R.string.label_dropped_pin)
                                    val fallbackSub = String.format(Locale.US, "%.5f, %.5f", pt.lat, pt.lon)
                                    val ep = RouteEndpoint(label = fallbackLabel, subtitle = fallbackSub, point = pt)
                                    val nextOrigin = if (target == 0) ep else routeOrigin
                                    val nextDest = if (target == 1) ep else routeDestination
                                    mapPickTarget = null
                                    showRoutePlanner = true
                                    routeOrigin = nextOrigin
                                    routeDestination = nextDest
                                    originQuery = nextOrigin?.label.orEmpty()
                                    destQuery = nextDest?.label.orEmpty()
                                    activePlannerField = when {
                                        nextOrigin == null -> 0
                                        nextDest == null -> 1
                                        else -> null
                                    }
                                    scope.launch {
                                        val rev = MapsApiClient.reverseGeocode(pt.lat, pt.lon)
                                        if (rev != null) {
                                            val updated = RouteEndpoint(rev.name, rev.subtitle, GeoPoint(rev.lat, rev.lon))
                                            if (target == 0 && routeOrigin?.point == pt) {
                                                routeOrigin = updated
                                                originQuery = updated.label
                                            } else if (target == 1 && routeDestination?.point == pt) {
                                                routeDestination = updated
                                                destQuery = updated.label
                                            }
                                        }
                                    }
                                    if (MapsRoutingEngine.resolveEndpoint(nextOrigin, location) != null &&
                                        MapsRoutingEngine.resolveEndpoint(nextDest, location) != null
                                    ) {
                                        calculateCurrentRoute(originOverride = nextOrigin, destOverride = nextDest)
                                    }
                                    true
                                },
                                onLongPress = { pt ->
                                    if (mapPickTarget != null) return@MapLibreCanvasView
                                    val fallback = SearchPlaceResult(
                                        name = appResources.getString(R.string.label_dropped_pin),
                                        subtitle = String.format(Locale.US, "%.5f, %.5f", pt.lat, pt.lon),
                                        lat = pt.lat,
                                        lon = pt.lon,
                                    )
                                    selectedPlace = fallback
                                    activeRoute = null
                                    showRoutePlanner = false
                                    scope.launch {
                                        MapsApiClient.reverseGeocode(pt.lat, pt.lon)?.let { rev ->
                                            selectedPlace = rev
                                        }
                                    }
                                },
                                onUserDragMap = {
                                    if (followMode != CameraFollowMode.NONE) {
                                        followMode = CameraFollowMode.NONE
                                    }
                                },
                                onCameraIdle = { lat, lon, zoom ->
                                    repository.updateLastCamera(lat, lon, zoom)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )

                            // Barra superior de busca OU banner de manobra turn-by-turn
                            if (isNavigating && activeRoute != null) {
                                val route = activeRoute!!
                                val step = route.steps.getOrNull(currentStepIndex)
                                val distToStep = if (step != null && location.hasFix) {
                                    MapsRoutingEngine.haversineMeters(GeoPoint(location.lat, location.lon), step.location)
                                } else {
                                    step?.distanceMeters ?: 0.0
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xF00F172A),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(14.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = maneuverIcon(step?.maneuverType.orEmpty(), step?.maneuverModifier.orEmpty()),
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(28.dp),
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = MapsRoutingEngine.formatDistance(distToStep, database.settings.useMiles),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = step?.instruction ?: route.destinationName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            } else if (mapPickTarget != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, if (mapPickTarget == 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(if (mapPickTarget == 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary),
                                        )
                                        Text(
                                            text = appString(if (mapPickTarget == 0) R.string.label_pick_origin_hint else R.string.label_pick_dest_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = {
                                            mapPickTarget = null
                                            showRoutePlanner = true
                                        }) {
                                            Text(appString(R.string.btn_close))
                                        }
                                    }
                                }
                            } else if (showRoutePlanner) {
                                val canCalc = MapsRoutingEngine.resolveEndpoint(routeOrigin, location) != null &&
                                    MapsRoutingEngine.resolveEndpoint(routeDestination, location) != null
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 6.dp,
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        hideKeyboard()
                                                        showRoutePlanner = false
                                                        activePlannerField = null
                                                        plannerSearchResults = emptyList()
                                                    },
                                                    modifier = Modifier.size(36.dp),
                                                ) {
                                                    Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_close))
                                                }
                                                Text(
                                                    text = appString(R.string.btn_directions),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                TravelMode.entries.forEach { mode ->
                                                    val active = (activeRoute?.mode ?: database.settings.travelMode) == mode
                                                    FilterChip(
                                                        selected = active,
                                                        onClick = {
                                                            repository.updateSettings { it.copy(travelMode = mode) }
                                                            if (canCalc) calculateCurrentRoute(mode = mode)
                                                        },
                                                        label = {
                                                            Icon(travelIcon(mode), contentDescription = appString(travelLabelRes(mode)), modifier = Modifier.size(16.dp))
                                                        },
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(start = 6.dp, end = 4.dp)
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(0xFF10B981)),
                                                        )
                                                        OutlinedTextField(
                                                            value = originQuery,
                                                            onValueChange = {
                                                                originQuery = it
                                                                activePlannerField = 0
                                                                if (routeOrigin?.label != it) routeOrigin = null
                                                            },
                                                            placeholder = { Text(appString(R.string.hint_origin), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                            singleLine = true,
                                                            trailingIcon = {
                                                                if (originQuery.isNotEmpty()) {
                                                                    IconButton(onClick = {
                                                                        originQuery = ""
                                                                        routeOrigin = null
                                                                        activePlannerField = 0
                                                                    }) {
                                                                        Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_clear), modifier = Modifier.size(18.dp))
                                                                    }
                                                                }
                                                            },
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedBorderColor = Color(0xFF10B981),
                                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                                            ),
                                                            shape = RoundedCornerShape(14.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .onFocusChanged { if (it.isFocused) activePlannerField = 0 },
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Outlined.Place,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(start = 2.dp, end = 2.dp).size(18.dp),
                                                        )
                                                        OutlinedTextField(
                                                            value = destQuery,
                                                            onValueChange = {
                                                                destQuery = it
                                                                activePlannerField = 1
                                                                if (routeDestination?.label != it) routeDestination = null
                                                            },
                                                            placeholder = { Text(appString(R.string.hint_destination), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                            singleLine = true,
                                                            trailingIcon = {
                                                                if (destQuery.isNotEmpty()) {
                                                                    IconButton(onClick = {
                                                                        destQuery = ""
                                                                        routeDestination = null
                                                                        activePlannerField = 1
                                                                    }) {
                                                                        Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_clear), modifier = Modifier.size(18.dp))
                                                                    }
                                                                }
                                                            },
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                                            ),
                                                            shape = RoundedCornerShape(14.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .onFocusChanged { if (it.isFocused) activePlannerField = 1 },
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val tmpEp = routeOrigin
                                                        routeOrigin = routeDestination
                                                        routeDestination = tmpEp
                                                        originQuery = routeOrigin?.label.orEmpty()
                                                        destQuery = routeDestination?.label.orEmpty()
                                                        if (MapsRoutingEngine.resolveEndpoint(routeOrigin, location) != null &&
                                                            MapsRoutingEngine.resolveEndpoint(routeDestination, location) != null
                                                        ) {
                                                            calculateCurrentRoute()
                                                        }
                                                    },
                                                ) {
                                                    Icon(Icons.Outlined.SwapVert, contentDescription = appString(R.string.btn_swap_points))
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                FilterChip(
                                                    selected = routeOrigin?.isCurrentLocation == true && activePlannerField != 1,
                                                    onClick = {
                                                        val target = activePlannerField ?: if (routeOrigin == null) 0 else 1
                                                        val myLocLabel = appResources.getString(R.string.label_my_location)
                                                        val ep = RouteEndpoint(label = myLocLabel, isCurrentLocation = true)
                                                        if (target == 0) {
                                                            routeOrigin = ep
                                                            originQuery = myLocLabel
                                                        } else {
                                                            routeDestination = ep
                                                            destQuery = myLocLabel
                                                        }
                                                        if (!requestGpsOrPrompt()) return@FilterChip
                                                        hideKeyboard()
                                                        tracker.requestImmediateFix()
                                                        activePlannerField = null
                                                        if (location.hasFix &&
                                                            MapsRoutingEngine.resolveEndpoint(routeOrigin, location) != null &&
                                                            MapsRoutingEngine.resolveEndpoint(routeDestination, location) != null
                                                        ) {
                                                            calculateCurrentRoute()
                                                        } else if (!location.hasFix) {
                                                            showMessage(appResources.getString(R.string.label_gps_searching))
                                                        }
                                                    },
                                                    leadingIcon = { Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text(appString(R.string.label_my_location), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                )
                                                FilterChip(
                                                    selected = false,
                                                    onClick = {
                                                        hideKeyboard()
                                                        mapPickTarget = activePlannerField ?: if (routeOrigin == null) 0 else 1
                                                        activePlannerField = null
                                                        plannerSearchResults = emptyList()
                                                    },
                                                    leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text(appString(R.string.btn_pick_on_map), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                )
                                            }
                                            if (canCalc || isCalculatingRoute) {
                                                Button(
                                                    onClick = {
                                                        hideKeyboard()
                                                        calculateCurrentRoute()
                                                    },
                                                    enabled = !isCalculatingRoute,
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    if (isCalculatingRoute) {
                                                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                                    } else {
                                                        Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(appString(if (isCalculatingRoute) R.string.label_calculating_route else R.string.btn_calculate_route))
                                                }
                                            }
                                        }
                                    }

                                    val showSavedSuggestions = activePlannerField != null &&
                                        plannerSearchResults.isEmpty() &&
                                        !isPlannerSearching &&
                                        database.savedPlaces.isNotEmpty()
                                    if (isPlannerSearching) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(12.dp),
                                            ) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                                Text(appString(R.string.hint_search_place), style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    } else if (plannerSearchResults.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            shadowElevation = 6.dp,
                                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                                        ) {
                                            LazyColumn {
                                                items(plannerSearchResults) { res ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                val ep = RouteEndpoint(res.name, res.subtitle, GeoPoint(res.lat, res.lon))
                                                                val field = activePlannerField ?: 1
                                                                val nextO = if (field == 0) ep else routeOrigin
                                                                val nextD = if (field == 1) ep else routeDestination
                                                                routeOrigin = nextO
                                                                routeDestination = nextD
                                                                originQuery = nextO?.label.orEmpty()
                                                                destQuery = nextD?.label.orEmpty()
                                                                plannerSearchResults = emptyList()
                                                                activePlannerField = when {
                                                                    nextO == null -> 0
                                                                    nextD == null -> 1
                                                                    else -> null
                                                                }
                                                                repository.addRecentSearch(res)
                                                                if (MapsRoutingEngine.resolveEndpoint(nextO, location) != null &&
                                                                    MapsRoutingEngine.resolveEndpoint(nextD, location) != null
                                                                ) {
                                                                    hideKeyboard()
                                                                    calculateCurrentRoute(originOverride = nextO, destOverride = nextD)
                                                                }
                                                            }
                                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Icon(Icons.Outlined.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(res.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            if (res.subtitle.isNotBlank()) {
                                                                Text(res.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else if (showSavedSuggestions) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            shadowElevation = 6.dp,
                                            modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                                        ) {
                                            LazyColumn {
                                                items(database.savedPlaces, key = { it.id }) { sp ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                val ep = RouteEndpoint(sp.name, sp.subtitle, GeoPoint(sp.lat, sp.lon))
                                                                val field = activePlannerField ?: 1
                                                                val nextO = if (field == 0) ep else routeOrigin
                                                                val nextD = if (field == 1) ep else routeDestination
                                                                routeOrigin = nextO
                                                                routeDestination = nextD
                                                                originQuery = nextO?.label.orEmpty()
                                                                destQuery = nextD?.label.orEmpty()
                                                                activePlannerField = when {
                                                                    nextO == null -> 0
                                                                    nextD == null -> 1
                                                                    else -> null
                                                                }
                                                                if (MapsRoutingEngine.resolveEndpoint(nextO, location) != null &&
                                                                    MapsRoutingEngine.resolveEndpoint(nextD, location) != null
                                                                ) {
                                                                    hideKeyboard()
                                                                    calculateCurrentRoute(originOverride = nextO, destOverride = nextD)
                                                                }
                                                            }
                                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                        Text(sp.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 4.dp,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                placeholder = { Text(appString(R.string.hint_search_place), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color.Transparent,
                                                    unfocusedBorderColor = Color.Transparent,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isSearching) {
                                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                            } else if (searchQuery.isNotEmpty()) {
                                                IconButton(onClick = { searchQuery = ""; searchResults = emptyList() }) {
                                                    Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_clear))
                                                }
                                            }
                                            IconButton(onClick = { openRoutePlannerFor(origin = routeOrigin, dest = routeDestination) }) {
                                                Icon(Icons.Outlined.Directions, contentDescription = appString(R.string.btn_directions), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { onShowSettingsScreen(true) }) {
                                                Icon(Icons.Outlined.Settings, contentDescription = null)
                                            }
                                        }
                                    }

                                    if (searchResults.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            shadowElevation = 6.dp,
                                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                                        ) {
                                            LazyColumn {
                                                items(searchResults) { res ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                hideKeyboard()
                                                                searchQuery = ""
                                                                searchResults = emptyList()
                                                                selectedPlace = res
                                                                activeRoute = null
                                                                repository.addRecentSearch(res)
                                                                followMode = CameraFollowMode.NONE
                                                                mapController.flyTo(res.lat, res.lon, zoom = 15.5)
                                                            }
                                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        Icon(Icons.Outlined.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(res.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            if (res.subtitle.isNotBlank()) {
                                                                Text(res.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (!hasLocationPermission) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            onClick = { requestGpsOrPrompt() },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            ) {
                                                Icon(Icons.Outlined.GpsNotFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text(appString(R.string.btn_grant_location), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    } else if (!isLocationEnabled) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            onClick = { showEnableLocationDialog = true },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            ) {
                                                Icon(Icons.Outlined.GpsNotFixed, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(16.dp))
                                                Text(
                                                    "${appString(R.string.label_gps_disabled)} • ${appString(R.string.btn_open_location_settings)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Botoes flutuantes a direita (Camadas, 2D/3D, Norte, Zoom, GPS)
                            val rightControlsBottom = when {
                                isNavigating -> 164.dp
                                activeRoute != null || selectedPlace != null -> dockReserve + 188.dp
                                else -> dockReserve + 20.dp
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = rightControlsBottom),
                            ) {
                                MapHudCircleButton(icon = Icons.Outlined.Layers, cd = appString(R.string.style_sheet_title)) {
                                    showLayersSheet = true
                                }
                                Surface(
                                    onClick = {
                                        repository.updateSettings { it.copy(is3dCamera = !it.is3dCamera) }
                                    },
                                    shape = CircleShape,
                                    color = if (database.settings.is3dCamera) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (database.settings.is3dCamera) "3D" else "2D",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (database.settings.is3dCamera) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                MapHudCircleButton(icon = Icons.Outlined.Explore, cd = "North") {
                                    mapController.resetNorth()
                                }
                                MapHudCircleButton(icon = Icons.Outlined.Add, cd = "Zoom in") {
                                    mapController.zoomBy(1.0)
                                }
                                MapHudCircleButton(icon = Icons.Outlined.Remove, cd = "Zoom out") {
                                    mapController.zoomBy(-1.0)
                                }
                                Surface(
                                    onClick = {
                                        if (!requestGpsOrPrompt()) return@Surface
                                        tracker.requestImmediateFix()
                                        if (isNavigating) {
                                            if (followMode == CameraFollowMode.NONE) {
                                                setNavigationPov(database.settings.navPovMode)
                                            } else {
                                                val nextPov = if (database.settings.navPovMode == NavigationPovMode.FOLLOW_HEADING) {
                                                    NavigationPovMode.NEUTRAL_NORTH
                                                } else {
                                                    NavigationPovMode.FOLLOW_HEADING
                                                }
                                                setNavigationPov(nextPov)
                                            }
                                            return@Surface
                                        }
                                        followMode = when (followMode) {
                                            CameraFollowMode.NONE -> CameraFollowMode.CENTER
                                            CameraFollowMode.CENTER -> CameraFollowMode.HEADING
                                            CameraFollowMode.HEADING -> CameraFollowMode.CENTER
                                        }
                                        if (location.hasFix) {
                                            mapController.flyTo(
                                                location.lat,
                                                location.lon,
                                                zoom = 16.0,
                                                bearing = if (followMode == CameraFollowMode.HEADING) location.bearingDeg.toDouble() else 0.0,
                                            )
                                        } else {
                                            pendingCenterOnGps = true
                                            showMessage(appResources.getString(R.string.label_gps_searching))
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (followMode != CameraFollowMode.NONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (followMode == CameraFollowMode.HEADING) Icons.Outlined.Navigation else Icons.Outlined.MyLocation,
                                            contentDescription = "GPS",
                                            tint = if (followMode != CameraFollowMode.NONE) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }

                            // Velocimetro durante navegacao
                            if (isNavigating) {
                                val speedVal = if (database.settings.useMiles) location.speedKmh * 0.621371f else location.speedKmh
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xEE0F172A),
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 14.dp, bottom = 148.dp)
                                        .size(64.dp),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = "${speedVal.toInt().coerceAtLeast(0)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = appString(if (database.settings.useMiles) R.string.label_mph else R.string.label_kmh),
                                            fontSize = 9.sp,
                                            color = Color(0xFFCBD5E1),
                                        )
                                    }
                                }
                            }

                            // Barra inferior contextual (Navegacao ativa / Previa da rota / Local selecionado)
                            val bottomCardModifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    bottom = if (isNavigating) 18.dp else dockReserve + 12.dp,
                                )

                            when {
                                isNavigating && activeRoute != null -> {
                                    val route = activeRoute!!
                                    val remaining = if (location.hasFix) {
                                        MapsRoutingEngine.haversineMeters(GeoPoint(location.lat, location.lon), route.destination)
                                    } else {
                                        route.totalDistanceMeters
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color(0xF20F172A),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                        modifier = bottomCardModifier,
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${MapsRoutingEngine.formatDuration(route.totalDurationSeconds)} • ${MapsRoutingEngine.formatDistance(remaining, database.settings.useMiles)}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                    )
                                                    Text(
                                                        text = route.destinationName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xFFCBD5E1),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { repository.updateSettings { it.copy(voiceGuidance = !it.voiceGuidance) } },
                                                ) {
                                                    Icon(
                                                        imageVector = if (database.settings.voiceGuidance) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                                                        contentDescription = "Voice",
                                                        tint = Color.White,
                                                    )
                                                }
                                                Button(onClick = {
                                                    isNavigating = false
                                                    followMode = CameraFollowMode.NONE
                                                }) {
                                                    Text(appString(R.string.btn_stop_nav))
                                                }
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                val isNeutral = database.settings.navPovMode == NavigationPovMode.NEUTRAL_NORTH
                                                val isHeading = database.settings.navPovMode == NavigationPovMode.FOLLOW_HEADING
                                                Surface(
                                                    onClick = { setNavigationPov(NavigationPovMode.NEUTRAL_NORTH) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isNeutral) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isNeutral) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
                                                    ),
                                                    modifier = Modifier.weight(1f).heightIn(min = 36.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Explore,
                                                            contentDescription = null,
                                                            tint = if (isNeutral) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = appString(R.string.pov_neutral),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isNeutral) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    onClick = { setNavigationPov(NavigationPovMode.FOLLOW_HEADING) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isHeading) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isHeading) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
                                                    ),
                                                    modifier = Modifier.weight(1f).heightIn(min = 36.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Navigation,
                                                            contentDescription = null,
                                                            tint = if (isHeading) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = appString(R.string.pov_follow_heading),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isHeading) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                if (followMode == CameraFollowMode.NONE) {
                                                    Surface(
                                                        onClick = { setNavigationPov(database.settings.navPovMode) },
                                                        shape = CircleShape,
                                                        color = Color.White.copy(alpha = 0.12f),
                                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                                        modifier = Modifier.size(36.dp),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.MyLocation,
                                                                contentDescription = appString(R.string.btn_recenter),
                                                                tint = Color.White,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                activeRoute != null -> {
                                    val route = activeRoute!!
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 6.dp,
                                        modifier = bottomCardModifier,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${MapsRoutingEngine.formatDuration(route.totalDurationSeconds)} (${MapsRoutingEngine.formatDistance(route.totalDistanceMeters, database.settings.useMiles)})",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    val routeLabel = if (route.originName.isNotBlank()) {
                                                        appString(R.string.label_from_to, route.originName, route.destinationName)
                                                    } else {
                                                        route.destinationName
                                                    }
                                                    Text(routeLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                IconButton(onClick = { activeRoute = null }) {
                                                    Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_close))
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TravelMode.entries.forEach { mode ->
                                                    FilterChip(
                                                        selected = route.mode == mode,
                                                        onClick = {
                                                            repository.updateSettings { it.copy(travelMode = mode) }
                                                            calculateCurrentRoute(mode = mode)
                                                        },
                                                        leadingIcon = {
                                                            Icon(travelIcon(mode), contentDescription = null, modifier = Modifier.size(16.dp))
                                                        },
                                                        label = { Text(appString(travelLabelRes(mode))) },
                                                    )
                                                }
                                            }
                                            if (showStepsPreview && route.steps.isNotEmpty()) {
                                                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp)) {
                                                    items(route.steps.take(10)) { st ->
                                                        Text(
                                                            text = "• ${st.instruction} (${MapsRoutingEngine.formatDistance(st.distanceMeters, database.settings.useMiles)})",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.padding(vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    onClick = { showStepsPreview = !showStepsPreview },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Text(appString(R.string.label_steps_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Button(
                                                    onClick = {
                                                        if (!requestGpsOrPrompt()) return@Button
                                                        isNavigating = true
                                                        followMode = if (database.settings.navPovMode == NavigationPovMode.FOLLOW_HEADING) {
                                                            CameraFollowMode.HEADING
                                                        } else {
                                                            CameraFollowMode.CENTER
                                                        }
                                                        currentStepIndex = 0
                                                        lastSpokenStep = -1
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Outlined.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(appString(R.string.btn_start_nav))
                                                }
                                            }
                                        }
                                    }
                                }

                                selectedPlace != null -> {
                                    val place = selectedPlace!!
                                    val isSaved = database.savedPlaces.any {
                                        abs(it.lat - place.lat) < 0.0001 && abs(it.lon - place.lon) < 0.0001
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        shadowElevation = 6.dp,
                                        modifier = bottomCardModifier,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        text = place.subtitle.ifBlank { String.format(Locale.US, "%.5f, %.5f", place.lat, place.lon) },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                IconButton(onClick = { selectedPlace = null }) {
                                                    Icon(Icons.Outlined.Close, contentDescription = appString(R.string.btn_close))
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                Button(
                                                    onClick = {
                                                        val destEp = RouteEndpoint(place.name, place.subtitle, GeoPoint(place.lat, place.lon))
                                                        val defaultOrigin = routeOrigin ?: if (location.hasFix) {
                                                            RouteEndpoint(appResources.getString(R.string.label_my_location), isCurrentLocation = true)
                                                        } else null
                                                        openRoutePlannerFor(
                                                            origin = defaultOrigin,
                                                            dest = destEp,
                                                            autoCalculate = defaultOrigin != null,
                                                            focusField = if (defaultOrigin == null) 0 else null,
                                                        )
                                                    },
                                                    enabled = !isCalculatingRoute,
                                                    modifier = Modifier.weight(1.2f),
                                                ) {
                                                    if (isCalculatingRoute) {
                                                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                                    } else {
                                                        Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(appString(if (isCalculatingRoute) R.string.label_calculating_route else R.string.btn_directions), maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val originEp = RouteEndpoint(place.name, place.subtitle, GeoPoint(place.lat, place.lon))
                                                        openRoutePlannerFor(
                                                            origin = originEp,
                                                            dest = routeDestination,
                                                            autoCalculate = routeDestination != null,
                                                            focusField = if (routeDestination == null) 1 else null,
                                                        )
                                                    },
                                                    modifier = Modifier.weight(1.1f),
                                                ) {
                                                    Text(appString(R.string.btn_set_as_origin), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        repository.savePlace(
                                                            SavedPlace(
                                                                name = place.name,
                                                                subtitle = place.subtitle,
                                                                lat = place.lat,
                                                                lon = place.lon,
                                                            ),
                                                        )
                                                        MapsWidgetProvider.requestUpdate(context)
                                                        showMessage(appResources.getString(R.string.msg_place_saved))
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                ) {
                                                    Icon(
                                                        if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val uri = "geo:${place.lat},${place.lon}?q=${place.lat},${place.lon}(${place.name})"
                                                        KrillionShareHelper.sharePlainText(
                                                            context = context,
                                                            title = place.name,
                                                            body = "${place.name}\n$uri",
                                                            chooserTitle = place.name,
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                ) {
                                                    Icon(Icons.Outlined.Share, contentDescription = appString(R.string.btn_share_place), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MapsTab.SAVED -> SavedPlacesScreen(
                            database = database,
                            onViewPlace = { place ->
                                selectedPlace = SearchPlaceResult(place.name, place.subtitle, place.lat, place.lon)
                                activeRoute = null
                                followMode = CameraFollowMode.NONE
                                onSelectTab(MapsTab.MAP)
                                mapController.flyTo(place.lat, place.lon, zoom = 15.5)
                            },
                            onRouteToPlace = { place ->
                                val destEp = RouteEndpoint(place.name, place.subtitle, GeoPoint(place.lat, place.lon))
                                val defaultOrigin = routeOrigin ?: if (location.hasFix) {
                                    RouteEndpoint(appResources.getString(R.string.label_my_location), isCurrentLocation = true)
                                } else null
                                onSelectTab(MapsTab.MAP)
                                openRoutePlannerFor(
                                    origin = defaultOrigin,
                                    dest = destEp,
                                    autoCalculate = defaultOrigin != null,
                                    focusField = if (defaultOrigin == null) 0 else null,
                                )
                            },
                            onDeletePlace = { id ->
                                repository.removePlace(id)
                                MapsWidgetProvider.requestUpdate(context)
                            },
                            onClearRecents = repository::clearRecentSearches,
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                        )

                        MapsTab.MARKERS -> MarkerCustomizationScreen(
                            settings = database.settings,
                            location = location,
                            hasPermission = hasLocationPermission,
                            isLocationEnabled = isLocationEnabled,
                            onEnableLocation = { showEnableLocationDialog = true },
                            onSelectMarker = { m -> repository.updateSettings { it.copy(userMarker = m) } },
                            onSelectAccent = { hex -> repository.updateSettings { it.copy(markerAccentHex = hex) } },
                            modifier = Modifier.fillMaxSize().padding(innerPadding),
                        )
                    }
                }
            }
        }
    }

    if (showEnableLocationDialog) {
        AlertDialog(
            onDismissRequest = { showEnableLocationDialog = false },
            icon = { Icon(Icons.Outlined.GpsNotFixed, contentDescription = null) },
            title = { Text(appString(R.string.label_gps_disabled)) },
            text = { Text(appString(R.string.label_gps_disabled_msg)) },
            confirmButton = {
                Button(
                    onClick = {
                        showEnableLocationDialog = false
                        pendingCenterOnGps = true
                        openLocationSettings()
                    },
                ) {
                    Text(appString(R.string.btn_open_location_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEnableLocationDialog = false }) {
                    Text(appString(R.string.btn_close))
                }
            },
        )
    }

    if (showLayersSheet) {
        ModalBottomSheet(onDismissRequest = { showLayersSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(appString(R.string.style_sheet_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                MapViewStyle.entries.forEach { st ->
                    val active = database.settings.mapStyle == st
                    Surface(
                        onClick = {
                            repository.updateSettings {
                                it.copy(
                                    mapStyle = st,
                                    is3dCamera = if (st == MapViewStyle.TERRAIN_3D) true else it.is3dCamera,
                                )
                            }
                            showLayersSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(appString(styleLabelRes(st)), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(appString(styleSubRes(st)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                KrillionSwitchRow(
                    title = appString(R.string.pref_3d_camera),
                    checked = database.settings.is3dCamera,
                    onCheckedChange = { c -> repository.updateSettings { it.copy(is3dCamera = c) } },
                )
                OutlinedButton(
                    onClick = {
                        showLayersSheet = false
                        onSelectTab(MapsTab.MARKERS)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.PersonPinCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(appString(R.string.btn_pick_marker))
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SavedPlacesScreen(
    database: MapsDatabase,
    onViewPlace: (SavedPlace) -> Unit,
    onRouteToPlace: (SavedPlace) -> Unit,
    onDeletePlace: (String) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (database.savedPlaces.isEmpty() && database.recentSearches.isEmpty()) {
        Box(modifier = modifier) {
            KrillionEmptyState(
                icon = Icons.Outlined.LocationOn,
                title = appString(R.string.empty_saved_title),
                subtitle = appString(R.string.empty_saved_sub),
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (database.savedPlaces.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.section_saved_places), trailingBadge = "${database.savedPlaces.size}") }
            items(database.savedPlaces, key = { it.id }) { place ->
                KrillionBundledCard(
                    onClick = { onViewPlace(place) },
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KrillionIconBadge(icon = Icons.Outlined.Flag, size = 38.dp, iconSize = 18.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(place.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = place.subtitle.ifBlank { String.format(Locale.US, "%.4f, %.4f", place.lat, place.lon) },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onRouteToPlace(place) }) {
                            Icon(Icons.Outlined.Directions, contentDescription = appString(R.string.btn_directions), tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeletePlace(place.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_remove))
                        }
                    }
                }
            }
        }
        if (database.recentSearches.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        KrillionSectionHeader(title = appString(R.string.section_recent_searches))
                    }
                    TextButton(onClick = onClearRecents) {
                        Text(appString(R.string.btn_clear))
                    }
                }
            }
            items(database.recentSearches) { sr ->
                KrillionBundledCard(
                    onClick = { onViewPlace(SavedPlace(name = sr.name, subtitle = sr.subtitle, lat = sr.lat, lon = sr.lon)) },
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Place, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sr.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (sr.subtitle.isNotBlank()) {
                                Text(sr.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerCustomizationScreen(
    settings: com.krillion.maps.model.MapsSettings,
    location: LiveLocationState,
    hasPermission: Boolean,
    isLocationEnabled: Boolean,
    onEnableLocation: () -> Unit,
    onSelectMarker: (UserMarkerStyle) -> Unit,
    onSelectAccent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dimFilter by remember { mutableStateOf<MarkerDimension?>(null) }
    val swatches = remember { listOf("#FF6D1A", "#0EA5E9", "#10B981", "#8B5CF6", "#F43F5E", "#F59E0B") }
    val shownMarkers = remember(dimFilter) {
        if (dimFilter == null) UserMarkerStyle.entries
        else UserMarkerStyle.entries.filter { it.dimension == dimFilter }
    }
    val previewBmp = remember(settings.userMarker, settings.markerAccentHex) {
        UserMarkerRenderer.renderBitmap(settings.userMarker, settings.markerAccentHex, sizePx = 220).asImageBitmap()
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = krillionListPaddingWithDock(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KrillionSectionHeader(title = appString(R.string.section_marker_studio))
        }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(18.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Image(bitmap = previewBmp, contentDescription = null, modifier = Modifier.size(96.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = appString(markerLabelRes(settings.userMarker)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (settings.userMarker.dimension == MarkerDimension.MODE_3D) "3D" else "2D",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = dimFilter == null, onClick = { dimFilter = null }, label = { Text(appString(R.string.filter_all)) })
                FilterChip(selected = dimFilter == MarkerDimension.MODE_2D, onClick = { dimFilter = MarkerDimension.MODE_2D }, label = { Text(appString(R.string.filter_2d)) })
                FilterChip(selected = dimFilter == MarkerDimension.MODE_3D, onClick = { dimFilter = MarkerDimension.MODE_3D }, label = { Text(appString(R.string.filter_3d)) })
            }
        }
        item {
            Box(modifier = Modifier.fillMaxWidth().height((((shownMarkers.size + 2) / 3) * 112).dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false,
                ) {
                    items(shownMarkers, key = { it.name }) { marker ->
                        val active = settings.userMarker == marker
                        val bmp = remember(marker, settings.markerAccentHex) {
                            UserMarkerRenderer.renderBitmap(marker, settings.markerAccentHex, sizePx = 140).asImageBitmap()
                        }
                        Surface(
                            onClick = { onSelectMarker(marker) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.height(104.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp),
                            ) {
                                Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(58.dp))
                                Text(
                                    text = appString(markerLabelRes(marker)),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.section_marker_color))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                swatches.forEach { hex ->
                    val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFFFF6D1A))
                    val active = settings.markerAccentHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(parsed)
                            .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable { onSelectAccent(hex) },
                    )
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.section_gps_telemetry))
        }
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TelemetryRow(
                        label = appString(R.string.label_gps_fix),
                        value = when {
                            !hasPermission -> appString(R.string.btn_grant_location)
                            !isLocationEnabled -> appString(R.string.label_gps_disabled)
                            location.hasFix -> String.format(Locale.US, "%.5f, %.5f", location.lat, location.lon)
                            else -> appString(R.string.label_gps_waiting)
                        },
                    )
                    if (hasPermission && !isLocationEnabled) {
                        OutlinedButton(onClick = onEnableLocation, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.GpsNotFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(R.string.btn_open_location_settings))
                        }
                    }
                    TelemetryRow(appString(R.string.label_gps_accuracy), if (location.hasFix) String.format(Locale.US, "%.0f m", location.accuracyMeters) else "--")
                    TelemetryRow(appString(R.string.label_gps_altitude), if (location.hasFix) String.format(Locale.US, "%.0f m", location.altitudeMeters) else "--")
                    TelemetryRow(appString(R.string.label_gps_heading), String.format(Locale.US, "%.0f deg", location.bearingDeg))
                    TelemetryRow(appString(R.string.label_gps_speed), String.format(Locale.US, "%.1f km/h", location.speedKmh))
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MapHudCircleButton(icon: ImageVector, cd: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        modifier = Modifier.size(42.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = cd, modifier = Modifier.size(20.dp))
        }
    }
}

private fun maneuverIcon(type: String, modifier: String): ImageVector {
    val m = modifier.lowercase(Locale.US)
    val t = type.lowercase(Locale.US)
    return when {
        t == "arrive" -> Icons.Outlined.Flag
        m.contains("uturn") -> Icons.Outlined.UTurnLeft
        m.contains("left") -> Icons.Outlined.TurnLeft
        m.contains("right") -> Icons.Outlined.TurnRight
        else -> Icons.Outlined.Straight
    }
}

private fun travelIcon(mode: TravelMode): ImageVector = when (mode) {
    TravelMode.DRIVING -> Icons.Outlined.DirectionsCar
    TravelMode.WALKING -> Icons.AutoMirrored.Outlined.DirectionsWalk
    TravelMode.CYCLING -> Icons.AutoMirrored.Outlined.DirectionsBike
}

@StringRes
private fun travelLabelRes(mode: TravelMode): Int = when (mode) {
    TravelMode.DRIVING -> R.string.mode_driving
    TravelMode.WALKING -> R.string.mode_walking
    TravelMode.CYCLING -> R.string.mode_cycling
}

@StringRes
private fun styleLabelRes(style: MapViewStyle): Int = when (style) {
    MapViewStyle.VECTOR_LIGHT -> R.string.style_vector_light
    MapViewStyle.VECTOR_DARK -> R.string.style_vector_dark
    MapViewStyle.SATELLITE -> R.string.style_satellite
    MapViewStyle.TERRAIN_3D -> R.string.style_terrain_3d
    MapViewStyle.OSM_CLASSIC -> R.string.style_osm_classic
}

@StringRes
private fun styleSubRes(style: MapViewStyle): Int = when (style) {
    MapViewStyle.VECTOR_LIGHT -> R.string.style_vector_light_sub
    MapViewStyle.VECTOR_DARK -> R.string.style_vector_dark_sub
    MapViewStyle.SATELLITE -> R.string.style_satellite_sub
    MapViewStyle.TERRAIN_3D -> R.string.style_terrain_3d_sub
    MapViewStyle.OSM_CLASSIC -> R.string.style_osm_classic_sub
}

@StringRes
private fun markerLabelRes(marker: UserMarkerStyle): Int = when (marker) {
    UserMarkerStyle.NAV_ARROW_2D -> R.string.marker_nav_arrow_2d
    UserMarkerStyle.DOT_PULSE_2D -> R.string.marker_dot_pulse_2d
    UserMarkerStyle.CAR_2D -> R.string.marker_car_2d
    UserMarkerStyle.MOTO_2D -> R.string.marker_moto_2d
    UserMarkerStyle.BIKE_2D -> R.string.marker_bike_2d
    UserMarkerStyle.WALKER_2D -> R.string.marker_walker_2d
    UserMarkerStyle.SHRIMP_2D -> R.string.marker_shrimp_2d
    UserMarkerStyle.ARROW_3D -> R.string.marker_arrow_3d
    UserMarkerStyle.CAR_3D -> R.string.marker_car_3d
    UserMarkerStyle.MOTO_3D -> R.string.marker_moto_3d
    UserMarkerStyle.PLANE_3D -> R.string.marker_plane_3d
    UserMarkerStyle.SHRIMP_3D -> R.string.marker_shrimp_3d
}
