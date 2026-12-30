package com.krillion.maps.model

import java.util.UUID

enum class MapViewStyle {
    VECTOR_LIGHT,
    VECTOR_DARK,
    SATELLITE,
    TERRAIN_3D,
    OSM_CLASSIC,
}

enum class TravelMode(val osrmProfile: String) {
    DRIVING("driving"),
    WALKING("foot"),
    CYCLING("bike"),
}

enum class MarkerDimension {
    MODE_2D,
    MODE_3D,
}

enum class UserMarkerStyle(val dimension: MarkerDimension) {
    NAV_ARROW_2D(MarkerDimension.MODE_2D),
    DOT_PULSE_2D(MarkerDimension.MODE_2D),
    CAR_2D(MarkerDimension.MODE_2D),
    MOTO_2D(MarkerDimension.MODE_2D),
    BIKE_2D(MarkerDimension.MODE_2D),
    WALKER_2D(MarkerDimension.MODE_2D),
    SHRIMP_2D(MarkerDimension.MODE_2D),
    ARROW_3D(MarkerDimension.MODE_3D),
    CAR_3D(MarkerDimension.MODE_3D),
    MOTO_3D(MarkerDimension.MODE_3D),
    PLANE_3D(MarkerDimension.MODE_3D),
    SHRIMP_3D(MarkerDimension.MODE_3D),
}

enum class CameraFollowMode {
    NONE,
    CENTER,
    HEADING,
}

enum class NavigationPovMode {
    FOLLOW_HEADING,
    NEUTRAL_NORTH,
}

data class GeoPoint(
    val lat: Double,
    val lon: Double,
)

data class SavedPlace(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val subtitle: String = "",
    val lat: Double,
    val lon: Double,
    val category: String = "fav",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class SearchPlaceResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
)

data class RouteStep(
    val instruction: String,
    val roadName: String,
    val maneuverType: String,
    val maneuverModifier: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val location: GeoPoint,
)

data class RouteEndpoint(
    val label: String,
    val subtitle: String = "",
    val point: GeoPoint? = null,
    val isCurrentLocation: Boolean = false,
)

data class ActiveRoute(
    val mode: TravelMode,
    val originName: String = "",
    val origin: GeoPoint = GeoPoint(0.0, 0.0),
    val destinationName: String,
    val destination: GeoPoint,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val coordinates: List<GeoPoint>,
    val steps: List<RouteStep>,
)

data class LiveLocationState(
    val lat: Double = -23.5505,
    val lon: Double = -46.6333,
    val accuracyMeters: Float = 0f,
    val bearingDeg: Float = 0f,
    val speedKmh: Float = 0f,
    val altitudeMeters: Double = 0.0,
    val hasFix: Boolean = false,
)

data class MapsSettings(
    val mapStyle: MapViewStyle = MapViewStyle.VECTOR_DARK,
    val is3dCamera: Boolean = false,
    val userMarker: UserMarkerStyle = UserMarkerStyle.ARROW_3D,
    val markerAccentHex: String = "#FF6D1A",
    val travelMode: TravelMode = TravelMode.DRIVING,
    val navPovMode: NavigationPovMode = NavigationPovMode.FOLLOW_HEADING,
    val voiceGuidance: Boolean = true,
    val useMiles: Boolean = false,
    val keepScreenOnNav: Boolean = true,
)

data class MapsDatabase(
    val savedPlaces: List<SavedPlace> = emptyList(),
    val recentSearches: List<SearchPlaceResult> = emptyList(),
    val settings: MapsSettings = MapsSettings(),
    val lastLat: Double = -23.5505,
    val lastLon: Double = -46.6333,
    val lastZoom: Double = 13.0,
)
