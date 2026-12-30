package com.krillion.maps.data

import com.krillion.core.common.KrillionJson
import com.krillion.maps.model.ActiveRoute
import com.krillion.maps.model.GeoPoint
import com.krillion.maps.model.MapsRoutingEngine
import com.krillion.maps.model.SearchPlaceResult
import com.krillion.maps.model.TravelMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Cliente HTTP FOSS (sem API keys, zero Play Services):
 * - Busca: Photon (Komoot/OSM) com fallback para Nominatim
 * - Geocodificacao reversa: Nominatim
 * - Rotas turn-by-turn: OSRM publico + fallback routing.openstreetmap.de
 */
object MapsApiClient {
    private const val USER_AGENT = "KrillionMaps/0.3.2 (https://github.com/pongitV/KrillionApps)"

    suspend fun searchPlaces(
        query: String,
        biasLat: Double? = null,
        biasLon: Double? = null,
    ): List<SearchPlaceResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")

        // 1) Photon (rapido e otimizado para autocomplete)
        val biasQuery = if (biasLat != null && biasLon != null) "&lat=$biasLat&lon=$biasLon" else ""
        val photonRaw = httpGet("https://photon.komoot.io/api/?q=$encoded&limit=8$biasQuery")
        if (!photonRaw.isNullOrBlank()) {
            val photonResults = MapsRoutingEngine.parsePhotonSearchJson(photonRaw)
            if (photonResults.isNotEmpty()) return@withContext photonResults
        }

        // 2) Fallback: Nominatim
        val nomRaw = httpGet("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=8")
        if (!nomRaw.isNullOrBlank()) {
            return@withContext MapsRoutingEngine.parseNominatimSearchJson(nomRaw)
        }
        emptyList()
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): SearchPlaceResult? = withContext(Dispatchers.IO) {
        val raw = httpGet("https://nominatim.openstreetmap.org/reverse?lat=$lat&lon=$lon&format=json")
            ?: return@withContext null
        runCatching {
            val root = KrillionJson.parseObject(raw) ?: return@runCatching null
            val display = (root["display_name"] as? String).orEmpty()
            val name = (root["name"] as? String)?.takeIf { it.isNotBlank() }
                ?: display.substringBefore(',').trim().ifBlank { return@runCatching null }
            val sub = display.substringAfter(',', "").trim()
            SearchPlaceResult(name = name, subtitle = sub, lat = lat, lon = lon)
        }.getOrNull()
    }

    suspend fun fetchRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        destinationName: String,
        mode: TravelMode,
        ptBr: Boolean,
        originName: String = "",
    ): Result<ActiveRoute> = withContext(Dispatchers.IO) {
        runCatching {
            val coordsPart = "${origin.lon},${origin.lat};${destination.lon},${destination.lat}"
            val urls = when (mode) {
                TravelMode.DRIVING -> listOf(
                    "https://router.project-osrm.org/route/v1/driving/$coordsPart?overview=full&geometries=geojson&steps=true",
                    "https://routing.openstreetmap.de/routed-car/route/v1/driving/$coordsPart?overview=full&geometries=geojson&steps=true",
                )
                TravelMode.WALKING -> listOf(
                    "https://routing.openstreetmap.de/routed-foot/route/v1/foot/$coordsPart?overview=full&geometries=geojson&steps=true",
                    "https://router.project-osrm.org/route/v1/foot/$coordsPart?overview=full&geometries=geojson&steps=true",
                )
                TravelMode.CYCLING -> listOf(
                    "https://routing.openstreetmap.de/routed-bike/route/v1/bike/$coordsPart?overview=full&geometries=geojson&steps=true",
                    "https://router.project-osrm.org/route/v1/bike/$coordsPart?overview=full&geometries=geojson&steps=true",
                )
            }
            for (url in urls) {
                val raw = httpGet(url, timeoutMs = 12_000) ?: continue
                val parsed = MapsRoutingEngine.parseOsrmRouteJson(
                    rawJson = raw,
                    mode = mode,
                    destName = destinationName,
                    dest = destination,
                    ptBr = ptBr,
                    originName = originName,
                    origin = origin,
                )
                if (parsed != null) return@runCatching parsed
            }
            error("No route available")
        }
    }

    private fun httpGet(urlStr: String, timeoutMs: Int = 9_000): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
