package com.krillion.weather.model

import com.krillion.core.common.KrillionFilterItem

enum class WindUnit { KMH, MPH, MS }

enum class PressureUnit { HPA, INHG }

data class WeatherUnits(
    val useFahrenheit: Boolean = false,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA,
)

enum class WeatherBlockId {
    HOURLY_CHART,
    DAILY_OUTLOOK,
    AIR_QUALITY,
    UV_SOLAR,
    WIND_PRESSURE,
    COMFORT_DEW,
    MOON_PHASE,
}

data class WeatherBlockConfig(
    val id: WeatherBlockId,
    val enabled: Boolean = true,
)

data class HourlyForecastPoint(
    val timeIso: String,
    val tempC: Float,
    val precipProbPct: Int,
    val weatherCode: Int,
    val uvIndex: Float,
    val windKmh: Float,
    val dewPointC: Float = 0f,
)

data class DailyForecastPoint(
    val dateIso: String,
    val tempMinC: Float,
    val tempMaxC: Float,
    val precipProbMaxPct: Int,
    val weatherCode: Int,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvMax: Float,
)

data class AirQualitySnapshot(
    val europeanAqi: Int = 0,
    val usAqi: Int = 0,
    val pm25: Float = 0f,
    val pm10: Float = 0f,
    val ozone: Float = 0f,
    val no2: Float = 0f,
    val grassPollen: Float = 0f,
    val birchPollen: Float = 0f,
    val ragweedPollen: Float = 0f,
)

data class WeatherForecastSnapshot(
    val fetchedAtMillis: Long,
    val currentTempC: Float,
    val apparentTempC: Float,
    val humidityPct: Int,
    val dewPointC: Float,
    val pressureHpa: Float,
    val windSpeedKmh: Float,
    val windDirDeg: Int,
    val windGustsKmh: Float,
    val cloudCoverPct: Int,
    val weatherCode: Int,
    val uvIndex: Float,
    val isDay: Boolean,
    val hourly: List<HourlyForecastPoint> = emptyList(),
    val daily: List<DailyForecastPoint> = emptyList(),
    val airQuality: AirQualitySnapshot? = null,
)

data class WeatherLocation(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val tags: List<String> = emptyList(),
    val cachedForecast: WeatherForecastSnapshot? = null,
)

data class GeocodingCandidate(
    val name: String,
    val admin1: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

data class WeatherDatabase(
    val locations: List<WeatherLocation> = defaultWeatherLocations(),
    val selectedLocationId: String = "saopaulo",
    val filters: List<KrillionFilterItem> = defaultWeatherFilters(),
    val blocks: List<WeatherBlockConfig> = defaultWeatherBlocks(),
    val units: WeatherUnits = WeatherUnits(),
)

/**
 * Blocos modulares padrão da tela inicial inspirados no Breezy Weather.
 */
fun defaultWeatherBlocks(): List<WeatherBlockConfig> = WeatherBlockId.entries.map { id ->
    WeatherBlockConfig(id = id, enabled = true)
}

/**
 * Filtros editáveis padrão para gerenciamento das cidades salvas.
 */
fun defaultWeatherFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "favorites", label = "Favorites", rule = "tag:fav"),
    KrillionFilterItem(id = "rain", label = "Rain Risk", rule = "rain:true"),
    KrillionFilterItem(id = "high_uv", label = "High UV", rule = "uv:>6"),
    KrillionFilterItem(id = "poor_air", label = "Poor Air", rule = "aqi:>80"),
)

/**
 * Cidades iniciais padrão offline (usuário pode buscar ou inserir coordenadas livremente).
 */
fun defaultWeatherLocations(): List<WeatherLocation> = listOf(
    WeatherLocation(
        id = "saopaulo",
        name = "São Paulo",
        country = "Brazil",
        latitude = -23.5505,
        longitude = -46.6333,
        tags = listOf("fav", "home"),
    ),
    WeatherLocation(
        id = "london",
        name = "London",
        country = "United Kingdom",
        latitude = 51.5074,
        longitude = -0.1278,
        tags = listOf("travel"),
    ),
)
