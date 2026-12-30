package com.krillion.maps.ui

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.maps.model.ActiveRoute
import com.krillion.maps.model.CameraFollowMode
import com.krillion.maps.model.GeoPoint
import com.krillion.maps.model.LiveLocationState
import com.krillion.maps.model.MapStyleSpec
import com.krillion.maps.model.MapViewStyle
import com.krillion.maps.model.MapsRoutingEngine
import com.krillion.maps.model.MapsStyleEngine
import com.krillion.maps.model.NavigationPovMode
import com.krillion.maps.model.UserMarkerStyle
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource

private const val SRC_ROUTE = "krillion-route-src"
private const val SRC_ORIGIN = "krillion-origin-src"
private const val SRC_PIN = "krillion-pin-src"
private const val SRC_USER = "krillion-user-src"
private const val LYR_ROUTE_CASING = "krillion-route-casing"
private const val LYR_ROUTE_LINE = "krillion-route-line"
private const val LYR_ORIGIN_OUTER = "krillion-origin-outer"
private const val LYR_ORIGIN_INNER = "krillion-origin-inner"
private const val LYR_PIN_OUTER = "krillion-pin-outer"
private const val LYR_PIN_INNER = "krillion-pin-inner"
private const val LYR_USER_HALO = "krillion-user-halo"
private const val LYR_USER_ICON = "krillion-user-icon"
private const val LYR_3D_BUILDINGS = "krillion-3d-buildings"
private const val IMG_USER_MARKER = "krillion-user-marker"

class MapLibreController {
    internal var map: MapLibreMap? = null

    fun flyTo(lat: Double, lon: Double, zoom: Double? = null, pitch: Double? = null, bearing: Double? = null, durationMs: Int = 650) {
        val m = map ?: return
        val cur = m.cameraPosition
        val next = CameraPosition.Builder(cur)
            .target(LatLng(lat, lon))
            .zoom(zoom ?: cur.zoom)
            .tilt(pitch ?: cur.tilt)
            .bearing(bearing ?: cur.bearing)
            .build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(next), durationMs)
    }

    fun zoomBy(delta: Double) {
        val m = map ?: return
        val nextZoom = (m.cameraPosition.zoom + delta).coerceIn(2.0, 20.0)
        m.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), 240)
    }

    fun resetNorth() {
        val m = map ?: return
        val next = CameraPosition.Builder(m.cameraPosition).bearing(0.0).build()
        m.animateCamera(CameraUpdateFactory.newCameraPosition(next), 320)
    }

    fun fitRouteBounds(coords: List<GeoPoint>, topPadPx: Int = 340, bottomPadPx: Int = 380) {
        val m = map ?: return
        if (coords.size < 2) return
        val builder = LatLngBounds.Builder()
        coords.forEach { builder.include(LatLng(it.lat, it.lon)) }
        runCatching {
            m.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 120, topPadPx, 120, bottomPadPx), 650)
        }
    }

    fun currentCenter(): Triple<Double, Double, Double>? {
        val cam = map?.cameraPosition ?: return null
        val t = cam.target ?: return null
        return Triple(t.latitude, t.longitude, cam.zoom)
    }
}

@Composable
fun MapLibreCanvasView(
    controller: MapLibreController,
    mapStyle: MapViewStyle,
    is3dCamera: Boolean,
    isNavigating: Boolean,
    navPovMode: NavigationPovMode = NavigationPovMode.FOLLOW_HEADING,
    followMode: CameraFollowMode,
    userMarker: UserMarkerStyle,
    markerAccentHex: String,
    location: LiveLocationState,
    originPin: GeoPoint? = null,
    selectedPin: GeoPoint?,
    activeRoute: ActiveRoute?,
    initialLat: Double,
    initialLon: Double,
    initialZoom: Double,
    onMapClick: (GeoPoint) -> Boolean = { false },
    onLongPress: (GeoPoint) -> Unit,
    onUserDragMap: () -> Unit,
    onCameraIdle: (lat: Double, lon: Double, zoom: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentLocation by rememberUpdatedState(location)
    val currentRoute by rememberUpdatedState(activeRoute)
    val currentOriginPin by rememberUpdatedState(originPin)
    val currentPin by rememberUpdatedState(selectedPin)
    val currentMarker by rememberUpdatedState(userMarker)
    val currentAccent by rememberUpdatedState(markerAccentHex)
    val currentIs3d by rememberUpdatedState(is3dCamera)
    val currentNavigating by rememberUpdatedState(isNavigating)
    val currentNavPov by rememberUpdatedState(navPovMode)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnUserDrag by rememberUpdatedState(onUserDragMap)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            controller.map = null
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Reaplica estilo sempre que o usuario trocar a visao do mapa
    LaunchedEffect(mapRef, mapStyle) {
        val m = mapRef ?: return@LaunchedEffect
        val builder = when (val spec = MapsStyleEngine.specFor(mapStyle)) {
            is MapStyleSpec.RemoteUri -> Style.Builder().fromUri(spec.uri)
            is MapStyleSpec.InlineJson -> Style.Builder().fromJson(spec.json)
        }
        loadedStyle = null
        m.setStyle(builder) { style ->
            if (!style.isFullyLoaded) return@setStyle
            installDynamicLayers(
                style = style,
                marker = currentMarker,
                accentHex = currentAccent,
                is3d = currentIs3d || (currentNavigating && currentNavPov == NavigationPovMode.FOLLOW_HEADING),
                location = currentLocation,
                originPin = currentOriginPin,
                selectedPin = currentPin,
                activeRoute = currentRoute,
                isDarkStyle = mapStyle == MapViewStyle.VECTOR_DARK || mapStyle == MapViewStyle.SATELLITE,
            )
            loadedStyle = style
        }
    }

    // Atualiza imagem do avatar 2D/3D em tempo real
    LaunchedEffect(loadedStyle, userMarker, markerAccentHex) {
        val s = loadedStyle ?: return@LaunchedEffect
        if (!s.isFullyLoaded) return@LaunchedEffect
        val bmp = UserMarkerRenderer.renderBitmap(userMarker, markerAccentHex, sizePx = 160)
        runCatching { s.addImage(IMG_USER_MARKER, bmp) }
        val accentInt = runCatching { AndroidColor.parseColor(markerAccentHex) }.getOrDefault(AndroidColor.parseColor("#FF6D1A"))
        s.getLayerAs<CircleLayer>(LYR_USER_HALO)?.setProperties(PropertyFactory.circleColor(accentInt))
        s.getLayerAs<LineLayer>(LYR_ROUTE_LINE)?.setProperties(PropertyFactory.lineColor(accentInt))
        s.getLayerAs<CircleLayer>(LYR_PIN_OUTER)?.setProperties(PropertyFactory.circleColor(accentInt))
    }

    // Atualiza posicao do usuario + camera de seguimento
    LaunchedEffect(loadedStyle, location, followMode, isNavigating, navPovMode, is3dCamera) {
        val s = loadedStyle ?: return@LaunchedEffect
        if (!s.isFullyLoaded) return@LaunchedEffect
        if (location.hasFix) {
            s.getSourceAs<GeoJsonSource>(SRC_USER)?.setGeoJson(
                MapsStyleEngine.buildPointGeoJson(location.lat, location.lon, location.bearingDeg),
            )
            val m = mapRef
            if (m != null && followMode != CameraFollowMode.NONE) {
                val spec = MapsRoutingEngine.resolveFollowCameraTarget(
                    isNavigating = isNavigating,
                    navPovMode = navPovMode,
                    followMode = followMode,
                    is3dCamera = is3dCamera,
                    locationBearingDeg = location.bearingDeg,
                    currentZoom = m.cameraPosition.zoom,
                    currentTilt = m.cameraPosition.tilt,
                    currentBearing = m.cameraPosition.bearing,
                )
                val cam = CameraPosition.Builder(m.cameraPosition)
                    .target(LatLng(location.lat, location.lon))
                    .zoom(spec.zoom)
                    .tilt(spec.tilt)
                    .bearing(spec.bearing)
                    .build()
                m.animateCamera(CameraUpdateFactory.newCameraPosition(cam), 420)
            }
        }
    }

    // Atualiza pitch 2D/3D, norte neutro e visibilidade dos predios 3D
    LaunchedEffect(loadedStyle, is3dCamera, isNavigating, navPovMode) {
        val s = loadedStyle ?: return@LaunchedEffect
        val m = mapRef ?: return@LaunchedEffect
        val want3d = is3dCamera || (isNavigating && navPovMode == NavigationPovMode.FOLLOW_HEADING)
        val nextTilt = if (want3d) {
            if (isNavigating && navPovMode == NavigationPovMode.NEUTRAL_NORTH) 45.0 else 54.0
        } else {
            0.0
        }
        val camBuilder = CameraPosition.Builder(m.cameraPosition).tilt(nextTilt)
        if (isNavigating && navPovMode == NavigationPovMode.NEUTRAL_NORTH) {
            camBuilder.bearing(0.0)
        }
        m.animateCamera(CameraUpdateFactory.newCameraPosition(camBuilder.build()), 420)
        if (s.isFullyLoaded) {
            s.getLayerAs<FillExtrusionLayer>(LYR_3D_BUILDINGS)?.setProperties(
                PropertyFactory.visibility(if (want3d) Property.VISIBLE else Property.NONE),
            )
        }
    }

    // Atualiza pin de partida (A)
    LaunchedEffect(loadedStyle, originPin) {
        val s = loadedStyle ?: return@LaunchedEffect
        if (!s.isFullyLoaded) return@LaunchedEffect
        val src = s.getSourceAs<GeoJsonSource>(SRC_ORIGIN) ?: return@LaunchedEffect
        val json = if (originPin != null) {
            MapsStyleEngine.buildPointGeoJson(originPin.lat, originPin.lon)
        } else {
            MapsStyleEngine.emptyFeatureCollection()
        }
        src.setGeoJson(json)
    }

    // Atualiza pin de destino
    LaunchedEffect(loadedStyle, selectedPin) {
        val s = loadedStyle ?: return@LaunchedEffect
        if (!s.isFullyLoaded) return@LaunchedEffect
        val src = s.getSourceAs<GeoJsonSource>(SRC_PIN) ?: return@LaunchedEffect
        val json = if (selectedPin != null) {
            MapsStyleEngine.buildPointGeoJson(selectedPin.lat, selectedPin.lon)
        } else {
            MapsStyleEngine.emptyFeatureCollection()
        }
        src.setGeoJson(json)
    }

    // Atualiza traco da rota
    LaunchedEffect(loadedStyle, activeRoute) {
        val s = loadedStyle ?: return@LaunchedEffect
        if (!s.isFullyLoaded) return@LaunchedEffect
        val src = s.getSourceAs<GeoJsonSource>(SRC_ROUTE) ?: return@LaunchedEffect
        val json = if (activeRoute != null && activeRoute.coordinates.size >= 2) {
            MapsStyleEngine.buildRouteGeoJson(activeRoute.coordinates)
        } else {
            MapsStyleEngine.emptyFeatureCollection()
        }
        src.setGeoJson(json)
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapRef = map
                    controller.map = map
                    map.uiSettings.isCompassEnabled = false
                    map.uiSettings.isLogoEnabled = false
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isRotateGesturesEnabled = true
                    map.uiSettings.isTiltGesturesEnabled = true
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(initialLat, initialLon))
                        .zoom(initialZoom)
                        .tilt(if (currentIs3d) 54.0 else 0.0)
                        .build()

                    map.addOnMapClickListener { latLng ->
                        currentOnMapClick(GeoPoint(latLng.latitude, latLng.longitude))
                    }
                    map.addOnMapLongClickListener { latLng ->
                        currentOnLongPress(GeoPoint(latLng.latitude, latLng.longitude))
                        true
                    }
                    map.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                            currentOnUserDrag()
                        }
                    }
                    map.addOnCameraIdleListener {
                        val t = map.cameraPosition.target
                        if (t != null) {
                            currentOnCameraIdle(t.latitude, t.longitude, map.cameraPosition.zoom)
                        }
                    }
                }
            }
        },
        modifier = modifier,
    )
}

private fun installDynamicLayers(
    style: Style,
    marker: UserMarkerStyle,
    accentHex: String,
    is3d: Boolean,
    location: LiveLocationState,
    originPin: GeoPoint?,
    selectedPin: GeoPoint?,
    activeRoute: ActiveRoute?,
    isDarkStyle: Boolean,
) {
    val accentInt = runCatching { AndroidColor.parseColor(accentHex) }.getOrDefault(AndroidColor.parseColor("#FF6D1A"))
    val casingColor = if (isDarkStyle) AndroidColor.parseColor("#0B0D10") else AndroidColor.WHITE

    // Predios 3D extrudados nos estilos vetoriais OpenFreeMap (quando fonte 'openmaptiles' existe)
    runCatching {
        val openMapSource = style.getSource("openmaptiles")
        if (openMapSource is VectorSource && style.getLayer(LYR_3D_BUILDINGS) == null) {
            val buildingLayer = FillExtrusionLayer(LYR_3D_BUILDINGS, "openmaptiles").apply {
                setSourceLayer("building")
                minZoom = 14f
                setProperties(
                    PropertyFactory.fillExtrusionColor(
                        if (isDarkStyle) AndroidColor.parseColor("#252B36") else AndroidColor.parseColor("#CBD5E1"),
                    ),
                    PropertyFactory.fillExtrusionHeight(
                        Expression.coalesce(Expression.get("render_height"), Expression.literal(12.0)),
                    ),
                    PropertyFactory.fillExtrusionBase(
                        Expression.coalesce(Expression.get("render_min_height"), Expression.literal(0.0)),
                    ),
                    PropertyFactory.fillExtrusionOpacity(0.78f),
                    PropertyFactory.visibility(if (is3d) Property.VISIBLE else Property.NONE),
                )
            }
            style.addLayer(buildingLayer)
        }
    }

    // Rota (casing + linha brilhante)
    val routeJson = if (activeRoute != null && activeRoute.coordinates.size >= 2) {
        MapsStyleEngine.buildRouteGeoJson(activeRoute.coordinates)
    } else {
        MapsStyleEngine.emptyFeatureCollection()
    }
    if (style.getSource(SRC_ROUTE) == null) {
        style.addSource(GeoJsonSource(SRC_ROUTE, routeJson))
    }
    if (style.getLayer(LYR_ROUTE_CASING) == null) {
        style.addLayer(
            LineLayer(LYR_ROUTE_CASING, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(casingColor),
                PropertyFactory.lineWidth(10f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineOpacity(0.88f),
            ),
        )
    }
    if (style.getLayer(LYR_ROUTE_LINE) == null) {
        style.addLayer(
            LineLayer(LYR_ROUTE_LINE, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(accentInt),
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            ),
        )
    }

    // Pin de partida (A - verde esmeralda)
    val originJson = if (originPin != null) {
        MapsStyleEngine.buildPointGeoJson(originPin.lat, originPin.lon)
    } else {
        MapsStyleEngine.emptyFeatureCollection()
    }
    if (style.getSource(SRC_ORIGIN) == null) {
        style.addSource(GeoJsonSource(SRC_ORIGIN, originJson))
    }
    if (style.getLayer(LYR_ORIGIN_OUTER) == null) {
        style.addLayer(
            CircleLayer(LYR_ORIGIN_OUTER, SRC_ORIGIN).withProperties(
                PropertyFactory.circleRadius(10f),
                PropertyFactory.circleColor(AndroidColor.parseColor("#10B981")),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            ),
        )
    }
    if (style.getLayer(LYR_ORIGIN_INNER) == null) {
        style.addLayer(
            CircleLayer(LYR_ORIGIN_INNER, SRC_ORIGIN).withProperties(
                PropertyFactory.circleRadius(3.5f),
                PropertyFactory.circleColor(AndroidColor.WHITE),
            ),
        )
    }

    // Pin de destino selecionado
    val pinJson = if (selectedPin != null) {
        MapsStyleEngine.buildPointGeoJson(selectedPin.lat, selectedPin.lon)
    } else {
        MapsStyleEngine.emptyFeatureCollection()
    }
    if (style.getSource(SRC_PIN) == null) {
        style.addSource(GeoJsonSource(SRC_PIN, pinJson))
    }
    if (style.getLayer(LYR_PIN_OUTER) == null) {
        style.addLayer(
            CircleLayer(LYR_PIN_OUTER, SRC_PIN).withProperties(
                PropertyFactory.circleRadius(10f),
                PropertyFactory.circleColor(accentInt),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            ),
        )
    }
    if (style.getLayer(LYR_PIN_INNER) == null) {
        style.addLayer(
            CircleLayer(LYR_PIN_INNER, SRC_PIN).withProperties(
                PropertyFactory.circleRadius(3.5f),
                PropertyFactory.circleColor(AndroidColor.WHITE),
            ),
        )
    }

    // Avatar 2D/3D do usuario
    val userBmp = UserMarkerRenderer.renderBitmap(marker, accentHex, sizePx = 160)
    runCatching { style.addImage(IMG_USER_MARKER, userBmp) }
    val userJson = if (location.hasFix) {
        MapsStyleEngine.buildPointGeoJson(location.lat, location.lon, location.bearingDeg)
    } else {
        MapsStyleEngine.emptyFeatureCollection()
    }
    if (style.getSource(SRC_USER) == null) {
        style.addSource(GeoJsonSource(SRC_USER, userJson))
    }
    if (style.getLayer(LYR_USER_HALO) == null) {
        style.addLayer(
            CircleLayer(LYR_USER_HALO, SRC_USER).withProperties(
                PropertyFactory.circleRadius(22f),
                PropertyFactory.circleColor(accentInt),
                PropertyFactory.circleOpacity(0.18f),
            ),
        )
    }
    if (style.getLayer(LYR_USER_ICON) == null) {
        style.addLayer(
            SymbolLayer(LYR_USER_ICON, SRC_USER).withProperties(
                PropertyFactory.iconImage(IMG_USER_MARKER),
                PropertyFactory.iconSize(0.38f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconRotate(Expression.get("bearing")),
            ),
        )
    }
}
