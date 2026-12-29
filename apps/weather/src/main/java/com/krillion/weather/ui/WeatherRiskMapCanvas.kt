package com.krillion.weather.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.weather.R
import com.krillion.weather.data.OfficialWeatherAlert
import com.krillion.weather.model.WeatherLocation
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive Google Maps-styled weather risk map showing terrain, water bodies, parks,
 * road arteries, verification radius ring, and color-coded risk regions.
 */
@Composable
fun WeatherRiskMapCanvas(
    location: WeatherLocation,
    alerts: List<OfficialWeatherAlert>,
    radiusKm: Int,
    loading: Boolean,
    zoom: Float,
    pan: Offset,
    onZoomChange: (Float) -> Unit,
    onPanChange: (Offset) -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val pulse by rememberInfiniteTransition(label = "risk_map_pulse").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    // Google Maps light & dark palette
    val landColor = if (isDark) Color(0xFF1D2229) else Color(0xFFF1F3F4)
    val waterColor = if (isDark) Color(0xFF15324E) else Color(0xFFAAD3DF)
    val parkColor = if (isDark) Color(0xFF1F3629) else Color(0xFFCDEAC0)
    val highwayColor = if (isDark) Color(0xFF3E4A5C) else Color(0xFFFFFFFF)
    val highwayCasing = if (isDark) Color(0xFF28303B) else Color(0xFFDCDFE3)
    val majorRoadColor = if (isDark) Color(0xFF313946) else Color(0xFFFBE79A)
    val blockColor = if (isDark) Color(0xFF242A33) else Color(0xFFE7EAED)
    val gridColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    val pinColor = if (isDark) Color(0xFFFF6D1A) else Color(0xFFEA4335)

    // Risk level derived from cached forecast if no government polygon covers the point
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
        color = landColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .height(350.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .krillionCanvasSemantics("Weather risk map")
                    .pointerInput(Unit) {
                        detectTransformGestures { _, panChange, z, _ ->
                            onZoomChange((zoom * z).coerceIn(0.6f, 5.0f))
                            onPanChange(pan + panChange)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                drawRect(color = landColor)

                // Convert km to degrees (~111 km per degree latitude)
                val latDegPerPx = (radiusKm.coerceAtLeast(15) * 2.55) / (111.0 * minOf(w, h) * zoom.coerceAtLeast(0.5f))
                val cosLat = cos(Math.toRadians(location.latitude)).coerceAtLeast(0.2)

                fun project(lat: Double, lon: Double): Offset {
                    val dx = ((lon - location.longitude) * cosLat / latDegPerPx).toFloat()
                    val dy = (-(lat - location.latitude) / latDegPerPx).toFloat()
                    return Offset(w / 2f + dx + pan.x, h / 2f + dy + pan.y)
                }

                // 1. Subtle coordinate grid
                val step = (44f * zoom).coerceAtLeast(24f)
                var gx = (pan.x % step + step) % step
                while (gx < w) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    gx += step
                }
                var gy = (pan.y % step + step) % step
                while (gy < h) {
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    gy += step
                }

                val center = project(location.latitude, location.longitude)
                val radiusPx = ((radiusKm.toDouble() / 111.0) / latDegPerPx).toFloat().coerceAtLeast(18f)

                // 2. Deterministic stylized Google Maps terrain blocks, parks, water, and roads around user location
                val seed = (location.latitude * 100.0 + location.longitude * 17.0).roundToInt()
                for (i in 0 until 10) {
                    val a = ((i * 36 + (seed % 35)) * Math.PI / 180.0)
                    val dist = radiusPx * (0.28f + ((i * 29) % 70) / 100f)
                    val bx = center.x + cos(a).toFloat() * dist
                    val by = center.y + sin(a).toFloat() * dist
                    val bw = (28f + (i % 4) * 14f) * zoom
                    val bh = (20f + (i % 3) * 12f) * zoom
                    drawRoundRect(
                        color = if (i % 3 == 0) parkColor else blockColor,
                        topLeft = Offset(bx - bw / 2f, by - bh / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(10f * zoom, 10f * zoom),
                    )
                }

                // Stylized river / water body
                val river = Path().apply {
                    moveTo(center.x - radiusPx * 1.45f, center.y + radiusPx * 0.55f)
                    cubicTo(
                        center.x - radiusPx * 0.55f, center.y + radiusPx * 0.10f,
                        center.x + radiusPx * 0.35f, center.y + radiusPx * 0.78f,
                        center.x + radiusPx * 1.45f, center.y + radiusPx * 0.22f,
                    )
                }
                drawPath(river, color = waterColor, style = Stroke(width = (13f * zoom).coerceAtLeast(6f), cap = StrokeCap.Round))

                // Highway arteries (casing + inner fill like Google Maps)
                val roads = listOf(
                    Offset(center.x - radiusPx * 1.6f, center.y - radiusPx * 0.22f) to Offset(center.x + radiusPx * 1.6f, center.y + radiusPx * 0.18f),
                    Offset(center.x - radiusPx * 0.28f, center.y - radiusPx * 1.5f) to Offset(center.x + radiusPx * 0.16f, center.y + radiusPx * 1.5f),
                    Offset(center.x - radiusPx * 1.2f, center.y + radiusPx * 0.9f) to Offset(center.x + radiusPx * 1.1f, center.y - radiusPx * 1.0f),
                )
                roads.forEachIndexed { idx, (start, end) ->
                    val roadW = if (idx == 0) (6.5f * zoom).coerceAtLeast(3f) else (4.2f * zoom).coerceAtLeast(2f)
                    drawLine(highwayCasing, start, end, strokeWidth = roadW + 2.4f, cap = StrokeCap.Round)
                    drawLine(if (idx == 0) majorRoadColor else highwayColor, start, end, strokeWidth = roadW, cap = StrokeCap.Round)
                }

                // 3. Local risk heat halo inside verification radius
                val localRiskColor = when (localRiskLevel) {
                    3 -> Color(0xFFDC2626)
                    2 -> Color(0xFFF97316)
                    1 -> Color(0xFFEAB308)
                    else -> Color(0xFF22C55E)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            localRiskColor.copy(alpha = 0.20f),
                            localRiskColor.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radiusPx,
                    ),
                    radius = radiusPx,
                    center = center,
                )

                // 4. Official INMET polygonal risk regions
                alerts.forEach { alert ->
                    val color = when {
                        alert.severity.contains("Grande", true) -> Color(0xFFDC2626)
                        alert.severity.contains("Perigo", true) && !alert.severity.contains("Potencial", true) -> Color(0xFFF97316)
                        else -> Color(0xFFEAB308)
                    }
                    if (alert.polygon.size >= 3) {
                        val path = Path().apply {
                            alert.polygon.forEachIndexed { idx, (lat, lon) ->
                                val pt = project(lat, lon)
                                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(path, color = color.copy(alpha = 0.30f))
                        drawPath(path, color = color.copy(alpha = 0.90f), style = Stroke(width = 2.4.dp.toPx()))
                    }
                }

                // 5. Verification radius boundary rings
                drawCircle(
                    color = pinColor.copy(alpha = 0.28f),
                    radius = radiusPx * 0.5f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)),
                )
                drawCircle(
                    color = pinColor.copy(alpha = 0.85f),
                    radius = radiusPx,
                    center = center,
                    style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)),
                )

                // 6. Pulsing user location marker (Google Maps pin)
                drawCircle(color = pinColor.copy(alpha = 0.18f + pulse * 0.18f), radius = 18.dp.toPx(), center = center)
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = center)
                drawCircle(color = pinColor, radius = 5.5.dp.toPx(), center = center)
            }

            // Location + radius chip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            ) {
                Text(
                    text = "${location.name} • ${radiusKm} km (${String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude)})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            // Zoom & recenter controls (Google Maps style)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            ) {
                Surface(
                    onClick = { onZoomChange((zoom * 1.28f).coerceAtMost(5.0f)) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = { onZoomChange((zoom / 1.28f).coerceAtLeast(0.6f)) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = onResetView,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = "Recenter", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Compact risk color legend
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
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

            if (loading) {
                KrillionSkeletonBox(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(20.dp),
                )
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
