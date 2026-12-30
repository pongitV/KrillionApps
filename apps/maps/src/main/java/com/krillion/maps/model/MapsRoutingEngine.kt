package com.krillion.maps.model

import com.krillion.core.common.KrillionJson
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Motor puro Kotlin de roteamento (OSRM), geocodificacao (Photon/Nominatim),
 * calculo de distancia/desvio de rota e formatacao de instrucoes turn-by-turn.
 */
object MapsRoutingEngine {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun haversineMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = (b.lat - a.lat) * PI / 180.0
        val dLon = (b.lon - a.lon) * PI / 180.0
        val lat1 = a.lat * PI / 180.0
        val lat2 = b.lat * PI / 180.0
        val h = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        return 2.0 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
    }

    fun distanceToPolylineMeters(pos: GeoPoint, line: List<GeoPoint>): Double {
        if (line.isEmpty()) return Double.MAX_VALUE
        if (line.size == 1) return haversineMeters(pos, line[0])
        val cosLat = cos(pos.lat * PI / 180.0).coerceAtLeast(0.05)
        fun toLocalXY(p: GeoPoint): Pair<Double, Double> {
            val x = (p.lon - pos.lon) * (PI / 180.0) * EARTH_RADIUS_M * cosLat
            val y = (p.lat - pos.lat) * (PI / 180.0) * EARTH_RADIUS_M
            return x to y
        }
        var minDist = Double.MAX_VALUE
        for (i in 0 until line.lastIndex) {
            val (ax, ay) = toLocalXY(line[i])
            val (bx, by) = toLocalXY(line[i + 1])
            val dx = bx - ax
            val dy = by - ay
            val lenSq = dx * dx + dy * dy
            val t = if (lenSq <= 1e-6) 0.0 else (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
            val px = ax + t * dx
            val py = ay + t * dy
            val d = sqrt(px * px + py * py)
            if (d < minDist) minDist = d
        }
        return minDist
    }

    fun formatDistance(meters: Double, useMiles: Boolean): String {
        if (!meters.isFinite() || meters < 0.0) return "--"
        return if (useMiles) {
            val miles = meters / 1609.344
            if (miles < 0.2) {
                val feet = (meters * 3.28084).roundToInt()
                "$feet ft"
            } else {
                String.format(Locale.US, "%.1f mi", miles)
            }
        } else {
            if (meters < 1000.0) {
                "${((meters / 10.0).roundToInt() * 10).coerceAtLeast(0)} m"
            } else {
                String.format(Locale.US, "%.1f km", meters / 1000.0)
            }
        }
    }

    fun formatDuration(seconds: Double): String {
        if (!seconds.isFinite() || seconds < 0.0) return "--"
        val totalMin = (seconds / 60.0).roundToInt().coerceAtLeast(1)
        val hours = totalMin / 60
        val mins = totalMin % 60
        return when {
            hours == 0 -> "$mins min"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }

    fun formatManeuverInstruction(
        type: String,
        modifier: String,
        roadName: String,
        ptBr: Boolean,
    ): String {
        val roadSuffix = if (roadName.isNotBlank()) {
            if (ptBr) " em $roadName" else " onto $roadName"
        } else {
            ""
        }
        val t = type.lowercase(Locale.US)
        val m = modifier.lowercase(Locale.US)
        return if (ptBr) {
            when (t) {
                "depart" -> "Siga$roadSuffix"
                "arrive" -> "Você chegou ao destino"
                "roundabout", "rotary" -> "Entre na rotatória$roadSuffix"
                "merge" -> "Acesse a via$roadSuffix"
                "fork" -> when {
                    m.contains("left") -> "Mantenha-se à esquerda$roadSuffix"
                    m.contains("right") -> "Mantenha-se à direita$roadSuffix"
                    else -> "Siga pela bifurcação$roadSuffix"
                }
                "turn", "end of road", "on ramp", "off ramp" -> when {
                    m.contains("uturn") -> "Faça o retorno$roadSuffix"
                    m.contains("sharp left") -> "Vire acentuadamente à esquerda$roadSuffix"
                    m.contains("slight left") -> "Mantenha-se levemente à esquerda$roadSuffix"
                    m.contains("left") -> "Vire à esquerda$roadSuffix"
                    m.contains("sharp right") -> "Vire acentuadamente à direita$roadSuffix"
                    m.contains("slight right") -> "Mantenha-se levemente à direita$roadSuffix"
                    m.contains("right") -> "Vire à direita$roadSuffix"
                    else -> "Siga em frente$roadSuffix"
                }
                else -> if (m.contains("left")) "Vire à esquerda$roadSuffix"
                else if (m.contains("right")) "Vire à direita$roadSuffix"
                else "Siga em frente$roadSuffix"
            }
        } else {
            when (t) {
                "depart" -> "Head out$roadSuffix"
                "arrive" -> "You have arrived"
                "roundabout", "rotary" -> "Enter the roundabout$roadSuffix"
                "merge" -> "Merge$roadSuffix"
                "fork" -> when {
                    m.contains("left") -> "Keep left$roadSuffix"
                    m.contains("right") -> "Keep right$roadSuffix"
                    else -> "Continue at fork$roadSuffix"
                }
                "turn", "end of road", "on ramp", "off ramp" -> when {
                    m.contains("uturn") -> "Make a U-turn$roadSuffix"
                    m.contains("sharp left") -> "Sharp left$roadSuffix"
                    m.contains("slight left") -> "Slight left$roadSuffix"
                    m.contains("left") -> "Turn left$roadSuffix"
                    m.contains("sharp right") -> "Sharp right$roadSuffix"
                    m.contains("slight right") -> "Slight right$roadSuffix"
                    m.contains("right") -> "Turn right$roadSuffix"
                    else -> "Continue straight$roadSuffix"
                }
                else -> if (m.contains("left")) "Turn left$roadSuffix"
                else if (m.contains("right")) "Turn right$roadSuffix"
                else "Continue straight$roadSuffix"
            }
        }
    }

    fun resolveEndpoint(endpoint: RouteEndpoint?, liveLocation: LiveLocationState): GeoPoint? {
        if (endpoint == null) return null
        return if (endpoint.isCurrentLocation) {
            if (liveLocation.hasFix) GeoPoint(liveLocation.lat, liveLocation.lon) else null
        } else {
            endpoint.point
        }
    }

    fun parseOsrmRouteJson(
        rawJson: String,
        mode: TravelMode,
        destName: String,
        dest: GeoPoint,
        ptBr: Boolean,
        originName: String = "",
        origin: GeoPoint? = null,
    ): ActiveRoute? = runCatching {
        val root = KrillionJson.parseObject(rawJson) ?: return@runCatching null
        val routes = root["routes"] as? List<*> ?: return@runCatching null
        val routeObj = routes.firstOrNull() as? Map<*, *> ?: return@runCatching null
        val totalDist = (routeObj["distance"] as? Number)?.toDouble() ?: 0.0
        val totalDur = (routeObj["duration"] as? Number)?.toDouble() ?: 0.0

        val geomObj = routeObj["geometry"] as? Map<*, *>
        val rawCoords = geomObj?.get("coordinates") as? List<*> ?: emptyList<Any>()
        val coords = rawCoords.mapNotNull { entry ->
            val pair = entry as? List<*> ?: return@mapNotNull null
            val lon = (pair.getOrNull(0) as? Number)?.toDouble() ?: return@mapNotNull null
            val lat = (pair.getOrNull(1) as? Number)?.toDouble() ?: return@mapNotNull null
            GeoPoint(lat = lat, lon = lon)
        }
        if (coords.size < 2) return@runCatching null

        val legs = routeObj["legs"] as? List<*> ?: emptyList<Any>()
        val steps = mutableListOf<RouteStep>()
        legs.forEach { legAny ->
            val leg = legAny as? Map<*, *> ?: return@forEach
            val legSteps = leg["steps"] as? List<*> ?: return@forEach
            legSteps.forEach { sAny ->
                val s = sAny as? Map<*, *> ?: return@forEach
                val roadName = (s["name"] as? String).orEmpty()
                val dist = (s["distance"] as? Number)?.toDouble() ?: 0.0
                val dur = (s["duration"] as? Number)?.toDouble() ?: 0.0
                val man = s["maneuver"] as? Map<*, *>
                val type = (man?.get("type") as? String).orEmpty()
                val mod = (man?.get("modifier") as? String).orEmpty()
                val locList = man?.get("location") as? List<*>
                val locLon = (locList?.getOrNull(0) as? Number)?.toDouble() ?: dest.lon
                val locLat = (locList?.getOrNull(1) as? Number)?.toDouble() ?: dest.lat
                steps += RouteStep(
                    instruction = formatManeuverInstruction(type, mod, roadName, ptBr),
                    roadName = roadName,
                    maneuverType = type,
                    maneuverModifier = mod,
                    distanceMeters = dist,
                    durationSeconds = dur,
                    location = GeoPoint(lat = locLat, lon = locLon),
                )
            }
        }

        ActiveRoute(
            mode = mode,
            originName = originName,
            origin = origin ?: coords.first(),
            destinationName = destName,
            destination = dest,
            totalDistanceMeters = totalDist,
            totalDurationSeconds = totalDur,
            coordinates = coords,
            steps = steps,
        )
    }.getOrNull()

    fun parsePhotonSearchJson(rawJson: String): List<SearchPlaceResult> = runCatching {
        val root = KrillionJson.parseObject(rawJson) ?: return@runCatching emptyList()
        val features = root["features"] as? List<*> ?: return@runCatching emptyList()
        features.mapNotNull { fAny ->
            val f = fAny as? Map<*, *> ?: return@mapNotNull null
            val geom = f["geometry"] as? Map<*, *> ?: return@mapNotNull null
            val coords = geom["coordinates"] as? List<*> ?: return@mapNotNull null
            val lon = (coords.getOrNull(0) as? Number)?.toDouble() ?: return@mapNotNull null
            val lat = (coords.getOrNull(1) as? Number)?.toDouble() ?: return@mapNotNull null
            val props = f["properties"] as? Map<*, *> ?: emptyMap<String, Any>()
            val name = (props["name"] as? String)
                ?: (props["street"] as? String)
                ?: (props["city"] as? String)
                ?: return@mapNotNull null
            val subtitle = listOfNotNull(
                (props["street"] as? String)?.takeIf { it != name },
                props["district"] as? String,
                props["city"] as? String,
                props["state"] as? String,
                props["country"] as? String,
            ).filter { it.isNotBlank() }.distinct().joinToString(", ")
            SearchPlaceResult(name = name, subtitle = subtitle, lat = lat, lon = lon)
        }
    }.getOrDefault(emptyList())

    data class CameraTargetSpec(
        val zoom: Double,
        val tilt: Double,
        val bearing: Double,
    )

    fun resolveFollowCameraTarget(
        isNavigating: Boolean,
        navPovMode: NavigationPovMode,
        followMode: CameraFollowMode,
        is3dCamera: Boolean,
        locationBearingDeg: Float,
        currentZoom: Double,
        currentTilt: Double,
        currentBearing: Double,
    ): CameraTargetSpec {
        val normalizedBearing = ((locationBearingDeg.toDouble() % 360.0) + 360.0) % 360.0
        if (isNavigating) {
            return when (navPovMode) {
                NavigationPovMode.FOLLOW_HEADING -> CameraTargetSpec(
                    zoom = 17.2,
                    tilt = 54.0,
                    bearing = normalizedBearing,
                )
                NavigationPovMode.NEUTRAL_NORTH -> CameraTargetSpec(
                    zoom = 16.4,
                    tilt = if (is3dCamera) 45.0 else 0.0,
                    bearing = 0.0,
                )
            }
        }
        val targetTilt = if (is3dCamera) 54.0 else currentTilt
        val targetZoom = maxOf(currentZoom, 15.0)
        val targetBearing = if (followMode == CameraFollowMode.HEADING) normalizedBearing else currentBearing
        return CameraTargetSpec(zoom = targetZoom, tilt = targetTilt, bearing = targetBearing)
    }

    fun parseNominatimSearchJson(rawJson: String): List<SearchPlaceResult> = runCatching {
        val wrapper = KrillionJson.parseObject("{\"items\":$rawJson}") ?: return@runCatching emptyList()
        val items = wrapper["items"] as? List<*> ?: return@runCatching emptyList()
        items.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val lat = (m["lat"] as? String)?.toDoubleOrNull() ?: (m["lat"] as? Number)?.toDouble() ?: return@mapNotNull null
            val lon = (m["lon"] as? String)?.toDoubleOrNull() ?: (m["lon"] as? Number)?.toDouble() ?: return@mapNotNull null
            val display = (m["display_name"] as? String).orEmpty()
            val name = (m["name"] as? String)?.takeIf { it.isNotBlank() }
                ?: display.substringBefore(',').trim().ifBlank { return@mapNotNull null }
            val subtitle = display.substringAfter(',', "").trim()
            SearchPlaceResult(name = name, subtitle = subtitle, lat = lat, lon = lon)
        }
    }.getOrDefault(emptyList())
}
