package com.krillion.weather.data

import com.krillion.core.common.KrillionJson
import com.krillion.weather.model.HourlyForecastPoint
import com.krillion.weather.model.WeatherForecastSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Provedor secundário FOSS (MET Norway / yr.no) usado como fallback automático caso o Open-Meteo falhe.
 */
object MetNorwayClient {
    private const val TIMEOUT_MS = 10_000

    suspend fun fetchForecast(latitude: Double, longitude: Double): Result<WeatherForecastSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val latStr = String.format(Locale.US, "%.4f", latitude)
                val lonStr = String.format(Locale.US, "%.4f", longitude)
                val url = "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=$latStr&lon=$lonStr"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "KrillionWeather/0.1.0 github.com/pongitV/KrillionApps")
                }
                val raw = try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) error("MET Norway HTTP $code")
                    body
                } finally {
                    conn.disconnect()
                }
                parseCompactForecast(raw, System.currentTimeMillis())
                    ?: error("Could not parse MET Norway response")
            }
        }

    fun parseCompactForecast(rawJson: String, fetchedAtMillis: Long): WeatherForecastSnapshot? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val properties = root["properties"] as? Map<*, *> ?: return null
        val series = properties["timeseries"] as? List<*> ?: return null
        if (series.isEmpty()) return null

        val first = series[0] as? Map<*, *> ?: return null
        val firstData = first["data"] as? Map<*, *> ?: return null
        val instant = (firstData["instant"] as? Map<*, *>)?.get("details") as? Map<*, *> ?: return null
        val next1h = firstData["next_1_hours"] as? Map<*, *>
        val symbolCode = ((next1h?.get("summary") as? Map<*, *>)?.get("symbol_code") as? String).orEmpty()

        val tempC = (instant["air_temperature"] as? Number)?.toFloat() ?: 0f
        val humidity = (instant["relative_humidity"] as? Number)?.toInt() ?: 0
        val pressure = (instant["air_pressure_at_sea_level"] as? Number)?.toFloat() ?: 1013f
        val windMs = (instant["wind_speed"] as? Number)?.toFloat() ?: 0f
        val windKmh = windMs * 3.6f
        val windDir = (instant["wind_from_direction"] as? Number)?.toInt() ?: 0
        val clouds = (instant["cloud_area_fraction"] as? Number)?.toInt() ?: 0

        val hourly = series.take(24).mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val timeIso = obj["time"] as? String ?: return@mapNotNull null
            val data = obj["data"] as? Map<*, *> ?: return@mapNotNull null
            val det = (data["instant"] as? Map<*, *>)?.get("details") as? Map<*, *> ?: return@mapNotNull null
            val n1 = data["next_1_hours"] as? Map<*, *>
            val sym = ((n1?.get("summary") as? Map<*, *>)?.get("symbol_code") as? String).orEmpty()
            val precipMm = ((n1?.get("details") as? Map<*, *>)?.get("precipitation_amount") as? Number)?.toFloat() ?: 0f
            HourlyForecastPoint(
                timeIso = timeIso,
                tempC = (det["air_temperature"] as? Number)?.toFloat() ?: tempC,
                precipProbPct = if (precipMm > 0f) (precipMm * 30f).toInt().coerceIn(20, 100) else 0,
                weatherCode = mapSymbolToWmo(sym),
                uvIndex = 0f,
                windKmh = ((det["wind_speed"] as? Number)?.toFloat() ?: windMs) * 3.6f,
            )
        }

        return WeatherForecastSnapshot(
            fetchedAtMillis = fetchedAtMillis,
            currentTempC = tempC,
            apparentTempC = tempC,
            humidityPct = humidity,
            dewPointC = tempC - ((100 - humidity) / 5f),
            pressureHpa = pressure,
            windSpeedKmh = windKmh,
            windDirDeg = windDir,
            windGustsKmh = windKmh,
            cloudCoverPct = clouds,
            weatherCode = mapSymbolToWmo(symbolCode),
            uvIndex = 0f,
            isDay = !symbolCode.endsWith("_night"),
            hourly = hourly,
            daily = emptyList(),
            airQuality = null,
        )
    }

    fun mapSymbolToWmo(symbol: String): Int {
        val base = symbol.substringBefore('_').lowercase(Locale.US)
        return when {
            base.contains("thunder") -> 95
            base.contains("snow") -> 71
            base.contains("rainshowers") -> 80
            base.contains("rain") || base.contains("sleet") -> 61
            base.contains("fog") -> 45
            base == "cloudy" -> 3
            base == "partlycloudy" || base == "fair" -> 2
            else -> 0
        }
    }
}
