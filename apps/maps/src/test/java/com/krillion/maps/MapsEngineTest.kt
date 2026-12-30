package com.krillion.maps

import com.krillion.maps.model.CameraFollowMode
import com.krillion.maps.model.GeoPoint
import com.krillion.maps.model.LiveLocationState
import com.krillion.maps.model.MapStyleSpec
import com.krillion.maps.model.MapViewStyle
import com.krillion.maps.model.MapsDatabase
import com.krillion.maps.model.MapsJsonCodec
import com.krillion.maps.model.MapsRoutingEngine
import com.krillion.maps.model.MapsSettings
import com.krillion.maps.model.MapsStyleEngine
import com.krillion.maps.model.NavigationPovMode
import com.krillion.maps.model.RouteEndpoint
import com.krillion.maps.model.SavedPlace
import com.krillion.maps.model.SearchPlaceResult
import com.krillion.maps.model.TravelMode
import com.krillion.maps.model.UserMarkerStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsEngineTest {
    @Test
    fun jsonCodecRoundTripsFullDatabase() {
        val db = MapsDatabase(
            savedPlaces = listOf(
                SavedPlace(id = "p1", name = "Paulista", subtitle = "São Paulo", lat = -23.5614, lon = -46.6559),
            ),
            recentSearches = listOf(
                SearchPlaceResult("Ibirapuera", "São Paulo, BR", -23.5874, -46.6576),
            ),
            settings = MapsSettings(
                mapStyle = MapViewStyle.TERRAIN_3D,
                is3dCamera = true,
                userMarker = UserMarkerStyle.SHRIMP_3D,
                markerAccentHex = "#0EA5E9",
                travelMode = TravelMode.CYCLING,
                navPovMode = NavigationPovMode.NEUTRAL_NORTH,
                voiceGuidance = false,
                useMiles = true,
                keepScreenOnNav = false,
            ),
            lastLat = -23.55,
            lastLon = -46.63,
            lastZoom = 14.5,
        )
        val decoded = MapsJsonCodec.decode(MapsJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(1, decoded!!.savedPlaces.size)
        assertEquals("Paulista", decoded.savedPlaces.first().name)
        assertEquals(1, decoded.recentSearches.size)
        assertEquals(MapViewStyle.TERRAIN_3D, decoded.settings.mapStyle)
        assertEquals(UserMarkerStyle.SHRIMP_3D, decoded.settings.userMarker)
        assertEquals(TravelMode.CYCLING, decoded.settings.travelMode)
        assertEquals(NavigationPovMode.NEUTRAL_NORTH, decoded.settings.navPovMode)
        assertTrue(decoded.settings.is3dCamera)
        assertTrue(decoded.settings.useMiles)
        assertEquals("#0EA5E9", decoded.settings.markerAccentHex)
    }

    @Test
    fun geoUriAndStylesWorkCorrectly() {
        val g1 = MapsStyleEngine.parseGeoUri("geo:-23.5505,-46.6333?q=-23.5505,-46.6333(Pra%C3%A7a+da+S%C3%A9)")
        assertNotNull(g1)
        assertEquals(-23.5505, g1!!.first.lat, 0.0001)
        assertEquals(-46.6333, g1.first.lon, 0.0001)
        assertEquals("Praça da Sé", g1.second)

        val g2 = MapsStyleEngine.parseGeoUri("geo:0,0?q=-22.9519,-43.2105(Cristo+Redentor)")
        assertNotNull(g2)
        assertEquals(-22.9519, g2!!.first.lat, 0.0001)
        assertEquals("Cristo Redentor", g2.second)

        assertTrue(MapsStyleEngine.specFor(MapViewStyle.VECTOR_LIGHT) is MapStyleSpec.RemoteUri)
        assertTrue(MapsStyleEngine.specFor(MapViewStyle.VECTOR_DARK) is MapStyleSpec.RemoteUri)
        assertTrue(MapsStyleEngine.specFor(MapViewStyle.SATELLITE) is MapStyleSpec.InlineJson)
        assertTrue(MapsStyleEngine.specFor(MapViewStyle.TERRAIN_3D) is MapStyleSpec.InlineJson)
        assertTrue(MapsStyleEngine.specFor(MapViewStyle.OSM_CLASSIC) is MapStyleSpec.InlineJson)
        assertTrue(MapsStyleEngine.buildRouteGeoJson(listOf(GeoPoint(0.0, 0.0), GeoPoint(1.0, 1.0))).contains("LineString"))
    }

    @Test
    fun routingDistanceDurationAndOsrmParsingWork() {
        val d = MapsRoutingEngine.haversineMeters(GeoPoint(-23.5505, -46.6333), GeoPoint(-23.5614, -46.6559))
        assertTrue(d in 2300.0..2800.0)
        assertEquals("2.5 km", MapsRoutingEngine.formatDistance(2500.0, useMiles = false))
        assertEquals("450 m", MapsRoutingEngine.formatDistance(452.0, useMiles = false))
        assertEquals("1.0 mi", MapsRoutingEngine.formatDistance(1609.344, useMiles = true))
        assertEquals("15 min", MapsRoutingEngine.formatDuration(900.0))
        assertEquals("1h 30m", MapsRoutingEngine.formatDuration(5400.0))

        val offRoute = MapsRoutingEngine.distanceToPolylineMeters(
            GeoPoint(0.001, 0.005),
            listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01)),
        )
        assertTrue(offRoute in 95.0..125.0)

        assertEquals(
            "Vire à esquerda em Av. Paulista",
            MapsRoutingEngine.formatManeuverInstruction("turn", "left", "Av. Paulista", ptBr = true),
        )
        assertEquals(
            "Turn right onto Main St",
            MapsRoutingEngine.formatManeuverInstruction("turn", "right", "Main St", ptBr = false),
        )

        val osrmSample = """
            {
              "routes": [{
                "distance": 1200.5,
                "duration": 240.0,
                "geometry": { "type": "LineString", "coordinates": [[-46.63,-23.55],[-46.64,-23.56]] },
                "legs": [{
                  "steps": [{
                    "name": "Av. Paulista",
                    "distance": 600.0,
                    "duration": 120.0,
                    "maneuver": { "type": "turn", "modifier": "left", "location": [-46.635,-23.555] }
                  }]
                }]
              }]
            }
        """.trimIndent()
        val parsed = MapsRoutingEngine.parseOsrmRouteJson(
            osrmSample,
            TravelMode.DRIVING,
            "Destino",
            GeoPoint(-23.56, -46.64),
            ptBr = true,
            originName = "Origem A",
            origin = GeoPoint(-23.55, -46.63),
        )
        assertNotNull(parsed)
        assertEquals("Origem A", parsed!!.originName)
        assertEquals(-23.55, parsed.origin.lat, 0.0001)
        assertEquals(-46.63, parsed.origin.lon, 0.0001)
        assertEquals(2, parsed.coordinates.size)
        assertEquals(1, parsed.steps.size)
        assertTrue(parsed.steps.first().instruction.contains("esquerda"))
    }

    @Test
    fun resolveEndpointHandlesManualAndLiveGps() {
        val noFix = LiveLocationState(hasFix = false)
        val withFix = LiveLocationState(lat = -23.55, lon = -46.63, hasFix = true)
        val manual = RouteEndpoint(label = "Custom", point = GeoPoint(-22.90, -43.17))
        val gps = RouteEndpoint(label = "My location", isCurrentLocation = true)

        assertEquals(GeoPoint(-22.90, -43.17), MapsRoutingEngine.resolveEndpoint(manual, noFix))
        assertEquals(GeoPoint(-22.90, -43.17), MapsRoutingEngine.resolveEndpoint(manual, withFix))
        assertNull(MapsRoutingEngine.resolveEndpoint(gps, noFix))
        assertEquals(GeoPoint(-23.55, -46.63), MapsRoutingEngine.resolveEndpoint(gps, withFix))
        assertNull(MapsRoutingEngine.resolveEndpoint(null, withFix))
    }

    @Test
    fun photonAndNominatimSearchParsersWork() {
        val photonJson = """
            {
              "features": [{
                "geometry": { "coordinates": [-46.6559, -23.5614] },
                "properties": { "name": "MASP", "street": "Av. Paulista", "city": "São Paulo", "country": "Brasil" }
              }]
            }
        """.trimIndent()
        val pRes = MapsRoutingEngine.parsePhotonSearchJson(photonJson)
        assertEquals(1, pRes.size)
        assertEquals("MASP", pRes.first().name)
        assertTrue(pRes.first().subtitle.contains("São Paulo"))

        val nomJson = """
            [{"lat":"-23.5874","lon":"-46.6576","name":"Ibirapuera","display_name":"Ibirapuera, São Paulo, SP, Brasil"}]
        """.trimIndent()
        val nRes = MapsRoutingEngine.parseNominatimSearchJson(nomJson)
        assertEquals(1, nRes.size)
        assertEquals("Ibirapuera", nRes.first().name)
    }

    @Test
    fun resolvesNavigationPovCameraTargets() {
        val followNav = MapsRoutingEngine.resolveFollowCameraTarget(
            isNavigating = true,
            navPovMode = NavigationPovMode.FOLLOW_HEADING,
            followMode = CameraFollowMode.HEADING,
            is3dCamera = false,
            locationBearingDeg = -30f,
            currentZoom = 14.0,
            currentTilt = 0.0,
            currentBearing = 12.0,
        )
        assertEquals(17.2, followNav.zoom, 0.001)
        assertEquals(54.0, followNav.tilt, 0.001)
        assertEquals(330.0, followNav.bearing, 0.001)

        val neutral2d = MapsRoutingEngine.resolveFollowCameraTarget(
            isNavigating = true,
            navPovMode = NavigationPovMode.NEUTRAL_NORTH,
            followMode = CameraFollowMode.CENTER,
            is3dCamera = false,
            locationBearingDeg = 145f,
            currentZoom = 17.2,
            currentTilt = 54.0,
            currentBearing = 145.0,
        )
        assertEquals(16.4, neutral2d.zoom, 0.001)
        assertEquals(0.0, neutral2d.tilt, 0.001)
        assertEquals(0.0, neutral2d.bearing, 0.001)

        val neutral3d = MapsRoutingEngine.resolveFollowCameraTarget(
            isNavigating = true,
            navPovMode = NavigationPovMode.NEUTRAL_NORTH,
            followMode = CameraFollowMode.CENTER,
            is3dCamera = true,
            locationBearingDeg = 90f,
            currentZoom = 15.0,
            currentTilt = 0.0,
            currentBearing = 90.0,
        )
        assertEquals(16.4, neutral3d.zoom, 0.001)
        assertEquals(45.0, neutral3d.tilt, 0.001)
        assertEquals(0.0, neutral3d.bearing, 0.001)

        val browseCenter = MapsRoutingEngine.resolveFollowCameraTarget(
            isNavigating = false,
            navPovMode = NavigationPovMode.FOLLOW_HEADING,
            followMode = CameraFollowMode.CENTER,
            is3dCamera = false,
            locationBearingDeg = 200f,
            currentZoom = 13.0,
            currentTilt = 10.0,
            currentBearing = 42.0,
        )
        assertEquals(15.0, browseCenter.zoom, 0.001)
        assertEquals(10.0, browseCenter.tilt, 0.001)
        assertEquals(42.0, browseCenter.bearing, 0.001)

        val browseHeading = MapsRoutingEngine.resolveFollowCameraTarget(
            isNavigating = false,
            navPovMode = NavigationPovMode.NEUTRAL_NORTH,
            followMode = CameraFollowMode.HEADING,
            is3dCamera = false,
            locationBearingDeg = 200f,
            currentZoom = 16.0,
            currentTilt = 0.0,
            currentBearing = 0.0,
        )
        assertEquals(16.0, browseHeading.zoom, 0.001)
        assertEquals(0.0, browseHeading.tilt, 0.001)
        assertEquals(200.0, browseHeading.bearing, 0.001)
    }
}
