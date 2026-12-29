package com.krillion.weather.ui

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

const val MIN_MAP_ZOOM = 3.5f
const val MAX_MAP_ZOOM = 13.5f
const val TILE_SIZE_PX = 256.0

data class MapTileCoord(
    val z: Int,
    val x: Int,
    val y: Int,
)

/**
 * Matemática pura de projeção Web Mercator (Slippy Map) para o mapa de risco do Krillion Weather.
 */
object WeatherMapMath {
    private const val MAX_MERCATOR_LAT = 85.05112878
    private val SCALE_STEPS_KM = listOf(1, 2, 5, 10, 20, 50, 100, 200, 500, 1000)

    fun defaultZoomForRadius(radiusKm: Int): Float = when {
        radiusKm <= 20 -> 10.8f
        radiusKm <= 60 -> 9.3f
        radiusKm <= 160 -> 7.8f
        radiusKm <= 320 -> 6.6f
        else -> 5.6f
    }

    fun clampZoom(zoom: Float): Float = zoom.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)

    fun wrapLon(lon: Double): Double {
        var wrapped = lon
        while (wrapped < -180.0) wrapped += 360.0
        while (wrapped > 180.0) wrapped -= 360.0
        return wrapped
    }

    fun clampLat(lat: Double): Double = lat.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)

    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Float): Pair<Double, Double> {
        val safeLat = clampLat(lat)
        val scale = TILE_SIZE_PX * 2.0.pow(zoom.toDouble())
        val x = (wrapLon(lon) + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(safeLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldPxToLatLon(wx: Double, wy: Double, zoom: Float): Pair<Double, Double> {
        val scale = TILE_SIZE_PX * 2.0.pow(zoom.toDouble())
        val lon = wrapLon(wx / scale * 360.0 - 180.0)
        val n = PI - 2.0 * PI * wy / scale
        val lat = clampLat(Math.toDegrees(atan(sinh(n))))
        return lat to lon
    }

    fun shiftCenterByScreenDelta(
        centerLat: Double,
        centerLon: Double,
        zoom: Float,
        dxPx: Float,
        dyPx: Float,
    ): Pair<Double, Double> {
        val (wx, wy) = latLonToWorldPx(centerLat, centerLon, zoom)
        return worldPxToLatLon(wx - dxPx, wy - dyPx, zoom)
    }

    fun metersPerPixel(lat: Double, zoom: Float): Double {
        val cosLat = cos(Math.toRadians(clampLat(lat))).coerceAtLeast(0.05)
        return 156543.03392 * cosLat / 2.0.pow(zoom.toDouble())
    }

    fun radiusKmToPixels(radiusKm: Int, lat: Double, zoom: Float): Float =
        ((radiusKm.coerceAtLeast(1) * 1000.0) / metersPerPixel(lat, zoom)).toFloat()

    fun computeScaleBar(lat: Double, zoom: Float, maxWidthPx: Float): Pair<String, Float> {
        val mpp = metersPerPixel(lat, zoom)
        val safeMax = maxWidthPx.coerceAtLeast(24f)
        var chosenKm = SCALE_STEPS_KM.first()
        for (km in SCALE_STEPS_KM) {
            val px = ((km * 1000.0) / mpp).toFloat()
            if (px <= safeMax) {
                chosenKm = km
            } else {
                break
            }
        }
        val widthPx = ((chosenKm * 1000.0) / mpp).toFloat().coerceIn(20f, safeMax)
        return "$chosenKm km" to widthPx
    }

    fun visibleTileCoords(
        centerLat: Double,
        centerLon: Double,
        zoom: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
    ): List<MapTileCoord> {
        if (viewportWidthPx <= 0f || viewportHeightPx <= 0f) return emptyList()
        val tileZ = floor(zoom).toInt().coerceIn(3, 13)
        val worldTiles = 1 shl tileZ
        val scaleRatio = 2.0.pow((tileZ - zoom).toDouble())
        val (centerWx, centerWy) = latLonToWorldPx(centerLat, centerLon, tileZ.toFloat())
        val halfW = viewportWidthPx * 0.5 * scaleRatio
        val halfH = viewportHeightPx * 0.5 * scaleRatio
        val minTx = floor((centerWx - halfW) / TILE_SIZE_PX).toInt()
        val maxTx = floor((centerWx + halfW) / TILE_SIZE_PX).toInt()
        val minTy = floor((centerWy - halfH) / TILE_SIZE_PX).toInt().coerceIn(0, worldTiles - 1)
        val maxTy = floor((centerWy + halfH) / TILE_SIZE_PX).toInt().coerceIn(0, worldTiles - 1)

        val tiles = mutableListOf<MapTileCoord>()
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val wrappedX = ((tx % worldTiles) + worldTiles) % worldTiles
                tiles += MapTileCoord(z = tileZ, x = wrappedX, y = ty)
            }
        }
        return tiles
    }
}
