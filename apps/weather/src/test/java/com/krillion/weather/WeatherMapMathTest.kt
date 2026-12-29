package com.krillion.weather

import com.krillion.weather.ui.MAX_MAP_ZOOM
import com.krillion.weather.ui.MIN_MAP_ZOOM
import com.krillion.weather.ui.WeatherBrazilGeoVectors
import com.krillion.weather.ui.WeatherMapMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherMapMathTest {
    @Test
    fun webMercatorRoundTripsMajorCities() {
        val points = listOf(
            -23.5505 to -46.6333, // São Paulo
            -22.9068 to -43.1729, // Rio de Janeiro
            -3.1190 to -60.0217,  // Manaus
            35.6762 to 139.6503,  // Tokyo
        )
        for (zoom in listOf(4f, 7.8f, 11.5f)) {
            points.forEach { (lat, lon) ->
                val (wx, wy) = WeatherMapMath.latLonToWorldPx(lat, lon, zoom)
                val (rLat, rLon) = WeatherMapMath.worldPxToLatLon(wx, wy, zoom)
                assertEquals(lat, rLat, 0.0005)
                assertEquals(lon, rLon, 0.0005)
            }
        }
    }

    @Test
    fun shiftCenterByScreenDeltaMovesOppositeToDrag() {
        val (lat1, lon1) = WeatherMapMath.shiftCenterByScreenDelta(-23.55, -46.63, 8f, dxPx = 120f, dyPx = 0f)
        assertTrue(lon1 < -46.63)
        assertEquals(-23.55, lat1, 0.001)

        val (lat2, lon2) = WeatherMapMath.shiftCenterByScreenDelta(-23.55, -46.63, 8f, dxPx = 0f, dyPx = 120f)
        assertTrue(lat2 > -23.55)
        assertEquals(-46.63, lon2, 0.001)
    }

    @Test
    fun defaultZoomAndClampRespectRanges() {
        assertTrue(WeatherMapMath.defaultZoomForRadius(15) > WeatherMapMath.defaultZoomForRadius(150))
        assertTrue(WeatherMapMath.defaultZoomForRadius(150) > WeatherMapMath.defaultZoomForRadius(500))
        assertEquals(MIN_MAP_ZOOM, WeatherMapMath.clampZoom(1.0f), 0.001f)
        assertEquals(MAX_MAP_ZOOM, WeatherMapMath.clampZoom(20.0f), 0.001f)
    }

    @Test
    fun visibleTilesAndScaleBarWorkAcrossZoomLevels() {
        val tiles = WeatherMapMath.visibleTileCoords(-23.55, -46.63, 7f, 1000f, 900f)
        assertTrue(tiles.isNotEmpty() && tiles.all { it.z == 7 })

        val (label, widthPx) = WeatherMapMath.computeScaleBar(-23.55, 7.8f, 220f)
        assertTrue(label.endsWith("km"))
        assertTrue(widthPx in 20f..220f)
    }

    @Test
    fun offlineBrazilVectorsIncludeAll27States() {
        assertEquals(27, WeatherBrazilGeoVectors.brazilStates.size)
        val ufs = WeatherBrazilGeoVectors.brazilStates.map { it.uf }.toSet()
        assertEquals(27, ufs.size)
        assertTrue("SP" in ufs && "RJ" in ufs && "MG" in ufs && "DF" in ufs && "AM" in ufs && "RS" in ufs)
    }
}
