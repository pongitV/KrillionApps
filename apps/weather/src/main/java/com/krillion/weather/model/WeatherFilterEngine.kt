package com.krillion.weather.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Avaliador de filtros customizados para locais salvos no Krillion Weather.
 */
object WeatherFilterEngine {
    fun matches(location: WeatherLocation, filter: KrillionFilterItem): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val forecast = location.cachedForecast
        return tokens.any { token ->
            when {
                token.startsWith("tag:") -> {
                    val tagQuery = token.removePrefix("tag:").trim()
                    tagQuery.isEmpty() || location.tags.any { it.lowercase().contains(tagQuery) }
                }
                token == "rain:true" -> {
                    if (forecast == null) false
                    else WeatherAstronomyEngine.wmoIsRainy(forecast.weatherCode) ||
                        forecast.hourly.take(12).any { it.precipProbPct >= 40 }
                }
                token.startsWith("uv:>") -> {
                    val minUv = token.removePrefix("uv:>").toFloatOrNull() ?: 0f
                    forecast != null && forecast.uvIndex >= minUv
                }
                token.startsWith("aqi:>") -> {
                    val minAqi = token.removePrefix("aqi:>").toIntOrNull() ?: 0
                    val aqi = forecast?.airQuality?.europeanAqi ?: 0
                    aqi >= minAqi
                }
                token.startsWith("temp:>") -> {
                    val minT = token.removePrefix("temp:>").toFloatOrNull() ?: 0f
                    forecast != null && forecast.currentTempC >= minT
                }
                token.startsWith("temp:<") -> {
                    val maxT = token.removePrefix("temp:<").toFloatOrNull() ?: 0f
                    forecast != null && forecast.currentTempC <= maxT
                }
                else -> {
                    location.name.lowercase().contains(token) ||
                        location.country.lowercase().contains(token) ||
                        location.tags.any { it.lowercase().contains(token) }
                }
            }
        }
    }
}
