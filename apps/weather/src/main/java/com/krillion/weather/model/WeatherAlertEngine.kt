package com.krillion.weather.model

enum class WeatherAlertSeverity {
    INFO,
    WARNING,
    SEVERE,
}

data class WeatherAlert(
    val code: String,
    val severity: WeatherAlertSeverity,
    val valueText: String,
)

// Avalia alertas meteorológicos locais a partir do snapshot atual da previsão Open-Meteo
object WeatherAlertEngine {
    fun evaluateAlerts(forecast: WeatherForecastSnapshot): List<WeatherAlert> = buildList {
        if (forecast.uvIndex >= 8f) {
            add(
                WeatherAlert(
                    code = "uv_extreme",
                    severity = if (forecast.uvIndex >= 11f) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.WARNING,
                    valueText = "UV %.1f".format(forecast.uvIndex),
                ),
            )
        }
        if (forecast.windSpeedKmh >= 50f || forecast.windGustsKmh >= 65f) {
            add(
                WeatherAlert(
                    code = "wind_high",
                    severity = if (forecast.windGustsKmh >= 85f) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.WARNING,
                    valueText = "%.0f km/h".format(maxOf(forecast.windSpeedKmh, forecast.windGustsKmh)),
                ),
            )
        }
        val rainProb = forecast.daily.firstOrNull()?.precipProbMaxPct ?: 0
        if (rainProb >= 80) {
            add(
                WeatherAlert(
                    code = "rain_heavy",
                    severity = WeatherAlertSeverity.INFO,
                    valueText = "$rainProb%",
                ),
            )
        }
        if (forecast.currentTempC <= 0f) {
            add(
                WeatherAlert(
                    code = "freeze",
                    severity = WeatherAlertSeverity.WARNING,
                    valueText = "%.1f C".format(forecast.currentTempC),
                ),
            )
        }
        if (forecast.currentTempC >= 36f) {
            add(
                WeatherAlert(
                    code = "heat",
                    severity = if (forecast.currentTempC >= 40f) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.WARNING,
                    valueText = "%.1f C".format(forecast.currentTempC),
                ),
            )
        }
        val aqi = forecast.airQuality?.usAqi ?: 0
        if (aqi >= 150) {
            add(
                WeatherAlert(
                    code = "aqi_poor",
                    severity = if (aqi >= 200) WeatherAlertSeverity.SEVERE else WeatherAlertSeverity.WARNING,
                    valueText = "AQI $aqi",
                ),
            )
        }
    }
}
