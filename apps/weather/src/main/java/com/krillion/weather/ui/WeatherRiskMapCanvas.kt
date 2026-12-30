package com.krillion.weather.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.weather.R
import com.krillion.weather.data.OfficialWeatherAlert
import com.krillion.weather.data.RainRadarFrame
import com.krillion.weather.data.WeatherMapStyle
import com.krillion.weather.data.WeatherMapTileLoader
import com.krillion.weather.model.WeatherLocation
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Mapa geográfico interativo (Web Mercator) com zoom/pan precisos, tiles FOSS (CARTO/OSM)
 * cacheados em memória e disco, camada vetorial offline dos 27 estados brasileiros,
 * anéis de raio de verificação, escala em km e polígonos oficiais do INMET.
 */
@Composable
fun WeatherRiskMapCanvas(
    location: WeatherLocation,
    alerts: List<OfficialWeatherAlert>,
    radiusKm: Int,
    loading: Boolean,
    zoom: Float,
    centerLat: Double,
    centerLon: Double,
    onCameraChange: (newZoom: Float, newLat: Double, newLon: Double) -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier,
    mapStyle: WeatherMapStyle? = null,
    showRainRadar: Boolean = false,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = LocalKrillionIsDark.current
    val resolvedStyle = mapStyle ?: if (isDark) WeatherMapStyle.DARK else WeatherMapStyle.STANDARD_OSM

    val currentZoom by rememberUpdatedState(zoom)
    val currentLat by rememberUpdatedState(centerLat)
    val currentLon by rememberUpdatedState(centerLon)
    val currentOnCameraChange by rememberUpdatedState(onCameraChange)

    val animatedZoom by animateFloatAsState(
        targetValue = WeatherMapMath.clampZoom(zoom),
        animationSpec = tween(durationMillis = 150),
        label = "weather_map_zoom",
    )

    val pulse by rememberInfiniteTransition(label = "risk_map_pulse").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    var tileRevision by remember { mutableIntStateOf(0) }
    var radarFrame by remember { mutableStateOf<RainRadarFrame?>(null) }

    LaunchedEffect(showRainRadar) {
        if (showRainRadar && radarFrame == null) {
            radarFrame = WeatherMapTileLoader.fetchLatestRainRadarFrame()
            if (radarFrame != null) tileRevision++
        }
    }

    val oceanColor = if (isDark) Color(0xFF0E1B2A) else Color(0xFFCDE5F5)
    val stateFillColor = if (isDark) Color(0xFF1D2735) else Color(0xFFF3F6F9)
    val stateBorderColor = if (isDark) Color(0xFF475C78) else Color(0xFF6B85A3)
    val stateLabelColorInt = if (isDark) android.graphics.Color.argb(190, 188, 208, 232) else android.graphics.Color.argb(190, 51, 65, 85)
    val pinColor = if (isDark) Color(0xFFFF6D1A) else Color(0xFFEA4335)

    val stateLabelPaint = remember(stateLabelColorInt, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stateLabelColorInt
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 11.sp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val snap = location.cachedForecast
    val localRiskLevel = when {
        snap == null -> 0
        snap.weatherCode in 95..99 || snap.windSpeedKmh >= 55f -> 3
        snap.weatherCode in setOf(65, 67, 75, 82, 86) || snap.windSpeedKmh >= 38f -> 2
        snap.weatherCode in 51..64 || snap.weatherCode in 80..81 || snap.uvIndex >= 8f -> 1
        else -> 0
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = oceanColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .height(400.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val widthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
            val heightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
            val targetTileZ = floor(zoom).toInt().coerceIn(3, 13)
            val visibleTiles = remember(centerLat, centerLon, targetTileZ, widthPx, heightPx) {
                WeatherMapMath.visibleTileCoords(
                    centerLat = centerLat,
                    centerLon = centerLon,
                    zoom = targetTileZ.toFloat(),
                    viewportWidthPx = widthPx,
                    viewportHeightPx = heightPx,
                )
            }

            // Carrega tiles FOSS assincronamente em cache de memória/disco
            LaunchedEffect(visibleTiles, resolvedStyle) {
                visibleTiles.forEach { coord ->
                    if (WeatherMapTileLoader.getCachedSync(coord, resolvedStyle) == null) {
                        launch {
                            val loaded = WeatherMapTileLoader.loadTile(context.applicationContext, coord, resolvedStyle)
                            if (loaded != null) {
                                tileRevision++
                            }
                        }
                    }
                }
            }

            // Carrega tiles de radar de chuva (RainViewer, max zoom 10 para economia/velocidade)
            val activeRadarFrame = radarFrame
            LaunchedEffect(visibleTiles, showRainRadar, activeRadarFrame) {
                if (!showRainRadar || activeRadarFrame == null) return@LaunchedEffect
                visibleTiles.forEach { rawCoord ->
                    val radarCoord = if (rawCoord.z > 10) {
                        val shift = rawCoord.z - 10
                        MapTileCoord(10, rawCoord.x shr shift, rawCoord.y shr shift)
                    } else {
                        rawCoord
                    }
                    if (WeatherMapTileLoader.getCachedRadarSync(radarCoord, activeRadarFrame) == null) {
                        launch {
                            val loaded = WeatherMapTileLoader.loadRadarTile(
                                context.applicationContext,
                                radarCoord,
                                activeRadarFrame,
                            )
                            if (loaded != null) {
                                tileRevision++
                            }
                        }
                    }
                }
            }

            val scaleMaxWidthPx = with(density) { 88.dp.toPx() }
            val (scaleLabel, scaleBarWidthPx) = WeatherMapMath.computeScaleBar(
                lat = centerLat,
                zoom = animatedZoom,
                maxWidthPx = scaleMaxWidthPx,
            )
            val scaleBarWidthDp = with(density) { scaleBarWidthPx.toDp() }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .krillionCanvasSemantics("Weather risk map")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, panChange, gestureZoom, _ ->
                            val zoomDelta = if (gestureZoom != 1f && gestureZoom > 0f) {
                                (ln(gestureZoom.toDouble()) / ln(2.0)).toFloat()
                            } else {
                                0f
                            }
                            val nextZoom = WeatherMapMath.clampZoom(currentZoom + zoomDelta)
                            val (nextLat, nextLon) = WeatherMapMath.shiftCenterByScreenDelta(
                                centerLat = currentLat,
                                centerLon = currentLon,
                                zoom = nextZoom,
                                dxPx = panChange.x,
                                dyPx = panChange.y,
                            )
                            currentOnCameraChange(nextZoom, nextLat, nextLon)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                val nextZoom = WeatherMapMath.clampZoom(currentZoom + 1.0f)
                                currentOnCameraChange(nextZoom, currentLat, currentLon)
                            },
                        )
                    },
            ) {
                // Força recomposição de draw quando um tile termina de baixar
                @Suppress("UNUSED_EXPRESSION")
                tileRevision

                val w = size.width
                val h = size.height
                drawRect(color = oceanColor)

                val (centerWx, centerWy) = WeatherMapMath.latLonToWorldPx(currentLat, currentLon, animatedZoom)

                fun project(lat: Double, lon: Double): Offset {
                    val (wx, wy) = WeatherMapMath.latLonToWorldPx(lat, lon, animatedZoom)
                    return Offset(
                        x = (w * 0.5f + (wx - centerWx)).toFloat(),
                        y = (h * 0.5f + (wy - centerWy)).toFloat(),
                    )
                }

                // 1. Camada vetorial offline dos 27 estados brasileiros (exibição imediata sem internet)
                val vectorPath = Path()
                WeatherBrazilGeoVectors.brazilStates.forEach { state ->
                    if (state.outline.size < 3) return@forEach
                    vectorPath.reset()
                    state.outline.forEachIndexed { idx, (lat, lon) ->
                        val pt = project(lat, lon)
                        if (idx == 0) vectorPath.moveTo(pt.x, pt.y) else vectorPath.lineTo(pt.x, pt.y)
                    }
                    vectorPath.close()
                    drawPath(path = vectorPath, color = stateFillColor)
                    drawPath(
                        path = vectorPath,
                        color = stateBorderColor,
                        style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round),
                    )
                }

                // 2. Camada de tiles cartográficos FOSS (CARTO Voyager / Dark / OSM)
                val drawTileZ = floor(animatedZoom).toInt().coerceIn(3, 13)
                val drawTiles = WeatherMapMath.visibleTileCoords(
                    centerLat = currentLat,
                    centerLon = currentLon,
                    zoom = drawTileZ.toFloat(),
                    viewportWidthPx = w,
                    viewportHeightPx = h,
                )
                val tileScale = 2.0.pow((animatedZoom - drawTileZ).toDouble())
                val drawTilePx = TILE_SIZE_PX * tileScale
                val (tileCenterWx, tileCenterWy) = WeatherMapMath.latLonToWorldPx(currentLat, currentLon, drawTileZ.toFloat())
                val worldTiles = 1 shl drawTileZ
                var anyTileDrawn = false

                drawTiles.forEach { coord ->
                    val exact = WeatherMapTileLoader.getCachedSync(coord, resolvedStyle)
                    // Resolve posição contínuo em X mesmo cruzando antimeridiano
                    val rawTileLeft = coord.x * TILE_SIZE_PX
                    var dxWorld = rawTileLeft - tileCenterWx
                    val worldWidth = worldTiles * TILE_SIZE_PX
                    if (dxWorld > worldWidth * 0.5) dxWorld -= worldWidth
                    if (dxWorld < -worldWidth * 0.5) dxWorld += worldWidth

                    val screenX = (w * 0.5 + dxWorld * tileScale).roundToInt()
                    val screenY = (h * 0.5 + (coord.y * TILE_SIZE_PX - tileCenterWy) * tileScale).roundToInt()
                    val tileSizeInt = ceil(drawTilePx).toInt() + 1

                    if (exact != null) {
                        anyTileDrawn = true
                        drawImage(
                            image = exact,
                            dstOffset = IntOffset(screenX, screenY),
                            dstSize = IntSize(tileSizeInt, tileSizeInt),
                        )
                    } else {
                        val fallback = WeatherMapTileLoader.findFallbackParentTile(coord, resolvedStyle)
                        if (fallback != null) {
                            anyTileDrawn = true
                            drawImage(
                                image = fallback.bitmap,
                                srcOffset = IntOffset(fallback.srcOffsetX, fallback.srcOffsetY),
                                srcSize = IntSize(fallback.srcSize, fallback.srcSize),
                                dstOffset = IntOffset(screenX, screenY),
                                dstSize = IntSize(tileSizeInt, tileSizeInt),
                            )
                        }
                    }

                    // Overlay de radar de chuva RainViewer (alpha 0.65)
                    if (showRainRadar && activeRadarFrame != null) {
                        if (coord.z <= 10) {
                            val rExact = WeatherMapTileLoader.getCachedRadarSync(coord, activeRadarFrame)
                            if (rExact != null) {
                                drawImage(
                                    image = rExact,
                                    dstOffset = IntOffset(screenX, screenY),
                                    dstSize = IntSize(tileSizeInt, tileSizeInt),
                                    alpha = 0.65f,
                                )
                            } else {
                                val rFallback = WeatherMapTileLoader.findFallbackRadarParentTile(coord, activeRadarFrame)
                                if (rFallback != null) {
                                    drawImage(
                                        image = rFallback.bitmap,
                                        srcOffset = IntOffset(rFallback.srcOffsetX, rFallback.srcOffsetY),
                                        srcSize = IntSize(rFallback.srcSize, rFallback.srcSize),
                                        dstOffset = IntOffset(screenX, screenY),
                                        dstSize = IntSize(tileSizeInt, tileSizeInt),
                                        alpha = 0.65f,
                                    )
                                }
                            }
                        } else {
                            val rFallback = WeatherMapTileLoader.findFallbackRadarParentTile(coord, activeRadarFrame)
                            if (rFallback != null) {
                                drawImage(
                                    image = rFallback.bitmap,
                                    srcOffset = IntOffset(rFallback.srcOffsetX, rFallback.srcOffsetY),
                                    srcSize = IntSize(rFallback.srcSize, rFallback.srcSize),
                                    dstOffset = IntOffset(screenX, screenY),
                                    dstSize = IntSize(tileSizeInt, tileSizeInt),
                                    alpha = 0.65f,
                                )
                            }
                        }
                    }
                }

                // Se nenhum tile baixou ainda (offline), desenha as siglas UF sobre os vetores estaduais
                if (!anyTileDrawn) {
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    WeatherBrazilGeoVectors.brazilStates.forEach { state ->
                        val labelPt = project(state.labelLat, state.labelLon)
                        if (labelPt.x in 16f..(w - 16f) && labelPt.y in 16f..(h - 16f)) {
                            nativeCanvas.drawText(state.uf, labelPt.x, labelPt.y + 4f, stateLabelPaint)
                        }
                    }
                }

                val center = project(location.latitude, location.longitude)
                val radiusPx = WeatherMapMath.radiusKmToPixels(radiusKm, location.latitude, animatedZoom).coerceAtLeast(14f)

                // 3. Halo de risco climático local dentro do raio
                val localRiskColor = when (localRiskLevel) {
                    3 -> Color(0xFFDC2626)
                    2 -> Color(0xFFF97316)
                    1 -> Color(0xFFEAB308)
                    else -> Color(0xFF22C55E)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            localRiskColor.copy(alpha = 0.24f),
                            localRiskColor.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radiusPx,
                    ),
                    radius = radiusPx,
                    center = center,
                )

                // 4. Polígonos oficiais INMET
                alerts.forEach { alert ->
                    val color = when {
                        alert.severity.contains("Grande", true) -> Color(0xFFDC2626)
                        alert.severity.contains("Perigo", true) && !alert.severity.contains("Potencial", true) -> Color(0xFFF97316)
                        else -> Color(0xFFEAB308)
                    }
                    if (alert.polygon.size >= 3) {
                        val polyPath = Path().apply {
                            alert.polygon.forEachIndexed { idx, (lat, lon) ->
                                val pt = project(lat, lon)
                                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(polyPath, color = color.copy(alpha = 0.30f))
                        drawPath(polyPath, color = color.copy(alpha = 0.90f), style = Stroke(width = 2.4.dp.toPx()))
                    }
                }

                // 5. Anéis tracejados do raio de verificação
                drawCircle(
                    color = pinColor.copy(alpha = 0.32f),
                    radius = radiusPx * 0.5f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)),
                )
                drawCircle(
                    color = pinColor.copy(alpha = 0.88f),
                    radius = radiusPx,
                    center = center,
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)),
                )

                // 6. Marcador pulsante da localização
                drawCircle(color = pinColor.copy(alpha = 0.18f + pulse * 0.20f), radius = 17.dp.toPx(), center = center)
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = center)
                drawCircle(color = pinColor, radius = 5.5.dp.toPx(), center = center)
            }

            // Pílula de cidade + raio + zoom
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            ) {
                Text(
                    text = "${location.name} • $radiusKm km • Z ${String.format(Locale.US, "%.1f", zoom)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            // Indicador discreto de carregamento (não cobre o mapa!)
            if (loading) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Controles de Zoom In / Zoom Out / Recentralizar
            val canZoomIn = zoom < MAX_MAP_ZOOM - 0.05f
            val canZoomOut = zoom > MIN_MAP_ZOOM + 0.05f
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            ) {
                Surface(
                    onClick = {
                        onCameraChange(WeatherMapMath.clampZoom(zoom + 1.0f), centerLat, centerLon)
                    },
                    enabled = canZoomIn,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (canZoomIn) 0.94f else 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Add, contentDescription = "Zoom in", modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    onClick = {
                        onCameraChange(WeatherMapMath.clampZoom(zoom - 1.0f), centerLat, centerLon)
                    },
                    enabled = canZoomOut,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (canZoomOut) 0.94f else 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Zoom out", modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    onClick = onResetView,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = "Recenter", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Legenda + Barra de escala + Atribuição OSM
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(scaleBarWidthDp)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.onSurface, RoundedCornerShape(2.dp)),
                        )
                        Text(
                            text = scaleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = WeatherMapTileLoader.attributionFor(resolvedStyle, showRainRadar && activeRadarFrame != null),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDot(Color(0xFF22C55E), appString(R.string.risk_low))
                        LegendDot(Color(0xFFEAB308), appString(R.string.risk_moderate))
                        LegendDot(Color(0xFFF97316), appString(R.string.risk_high))
                        LegendDot(Color(0xFFDC2626), appString(R.string.risk_extreme))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.width(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
