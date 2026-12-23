package com.krillion.weather.data

import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class OfficialWeatherAlert(
    val id: String,
    val title: String,
    val severity: String, // Perigo Potencial, Perigo, Grande Perigo
    val description: String,
    val states: String,
    val polygon: List<Pair<Double, Double>>, // (lat, lon)
    val source: String = "INMET",
)

/**
 * Cliente de dados oficiais de risco meteorológico do governo (INMET Brasil)
 * com áreas poligonais e severidade para exibição no mapa de risco da cidade.
 */
object WeatherRiskClient {
    private const val INMET_ACTIVE_ALERTS = "https://apiprevmet3.inmet.gov.br/avisos/ativos"

    suspend fun fetchInmetAlerts(nearLat: Double, nearLon: Double): List<OfficialWeatherAlert> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(INMET_ACTIVE_ALERTS).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 12_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "KrillionWeather/0.2.0")
            }
            val raw = try {
                if (conn.responseCode !in 200..299) return@runCatching emptyList()
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
            parseInmetJson(raw, nearLat, nearLon)
        }.getOrDefault(emptyList())
    }

    private fun parseInmetJson(raw: String, nearLat: Double, nearLon: Double): List<OfficialWeatherAlert> {
        val root = KrillionJson.parseObject(raw) ?: return emptyList()
        val combined = mutableListOf<OfficialWeatherAlert>()
        listOf("hoje", "futuro").forEach { key ->
            val arr = root[key] as? List<*> ?: return@forEach
            arr.forEach { item ->
                val o = item as? Map<*, *> ?: return@forEach
                val id = (o["id"] ?: "").toString()
                val title = (o["descricao"] as? String).orEmpty().ifBlank { "Weather Alert" }
                val severity = (o["severidade"] as? String).orEmpty().ifBlank { "Aviso" }
                val states = (o["estados"] as? String).orEmpty()
                val desc = (o["riscos"] as? List<*>)?.joinToString(" • ") { it.toString() }.orEmpty()
                val poly = extractPolygonPoints((o["poligono"] as? String).orEmpty())
                val isRelevant = poly.isEmpty() || poly.any { (lat, lon) ->
                    kotlin.math.abs(lat - nearLat) <= 10.0 && kotlin.math.abs(lon - nearLon) <= 10.0
                }
                if (isRelevant) {
                    combined += OfficialWeatherAlert(
                        id = id.ifBlank { "${key}_${combined.size}" },
                        title = title,
                        severity = severity,
                        description = desc,
                        states = states,
                        polygon = poly,
                    )
                }
            }
        }
        return combined.take(20)
    }

    private fun extractPolygonPoints(polyJson: String): List<Pair<Double, Double>> {
        if (polyJson.isBlank()) return emptyList()
        val matches = Regex("\\[\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]").findAll(polyJson)
        return matches.mapNotNull { m ->
            val a = m.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
            val b = m.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
            // GeoJSON normalmente vem [lon, lat]
            if (kotlin.math.abs(a) > 35.0 && kotlin.math.abs(b) <= 35.0) b to a else a to b
        }.toList()
    }
}
