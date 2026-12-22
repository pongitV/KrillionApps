package com.krillion.weather.data

import com.krillion.weather.model.GeocodingCandidate
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Cliente HTTP sob demanda para os endpoints FOSS do Open-Meteo (sem chave de API ou rastreamento).
 */
object OpenMeteoClient {
    private const val TIMEOUT_MS = 10_000

    suspend fun searchCities(query: String): Result<List<GeocodingCandidate>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=12&language=en&format=json"
            val raw = fetchGet(url)
            WeatherJsonCodec.parseOpenMeteoGeocoding(raw)
        }
    }

    suspend fun fetchForecast(latitude: Double, longitude: Double): Result<WeatherForecastSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val latStr = String.format(Locale.US, "%.4f", latitude)
                val lonStr = String.format(Locale.US, "%.4f", longitude)
                val forecastUrl =
                    "https://api.open-meteo.com/v1/forecast?latitude=$latStr&longitude=$lonStr" +
                        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
                        "&hourly=temperature_2m,precipitation_probability,weather_code,uv_index,wind_speed_10m,dew_point_2m" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max" +
                        "&forecast_days=7&timezone=auto"
                val airUrl =
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$latStr&longitude=$lonStr" +
                        "&current=european_aqi,us_aqi,pm10,pm2_5,nitrogen_dioxide,ozone,grass_pollen,birch_pollen,ragweed_pollen" +
                        "&timezone=auto"

                val forecastRaw = fetchGet(forecastUrl)
                val airQuality = runCatching {
                    WeatherJsonCodec.parseOpenMeteoAirQuality(fetchGet(airUrl))
                }.getOrNull()

                WeatherJsonCodec.parseOpenMeteoForecast(
                    rawJson = forecastRaw,
                    fetchedAtMillis = System.currentTimeMillis(),
                    airQuality = airQuality,
                ) ?: error("Could not parse Open-Meteo response")
            }.recoverCatching {
                MetNorwayClient.fetchForecast(latitude, longitude).getOrThrow()
            }
        }

    private fun fetchGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "KrillionWeather/0.1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code")
            }
            body
        } finally {
            conn.disconnect()
        }
    }
}
