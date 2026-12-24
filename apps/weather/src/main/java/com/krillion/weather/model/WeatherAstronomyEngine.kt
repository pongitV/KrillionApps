package com.krillion.weather.model

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Cena oceânica do camarão mascote exibida no topo do Krillion Weather.
 */
enum class ShrimpWeatherScene {
    SUNNY_FLOAT,
    CLOUDY_DRIFT,
    RAIN_STORM,
    SNOW_OCEAN,
    NIGHT_SLEEP,
}

/**
 * Estado calculado da fase lunar para um instante em milissegundos epoch.
 */
data class MoonPhaseInfo(
    val illuminationPercent: Int,
    val ageDays: Float,
    val phaseKey: String,
    val phaseRatio: Float = (ageDays / 29.53058867f).coerceIn(0f, 1f),
    val isWaxing: Boolean = ageDays < 14.765294f,
    val daysUntilFullMoon: Float = 0f,
    val daysUntilNewMoon: Float = 0f,
)

/**
 * Janelas solares calculadas a partir do nascer e pôr do sol do dia atual.
 */
data class SolarWindow(
    val sunriseText: String,
    val sunsetText: String,
    val goldenMorning: String,
    val goldenEvening: String,
    val blueMorning: String,
    val blueEvening: String,
)

/**
 * Motor astronômico, psicométrico e de conversão de unidades totalmente offline.
 */
object WeatherAstronomyEngine {
    // Lua nova de referência: 2000-01-06T18:14:00Z em milissegundos epoch
    private const val REFERENCE_NEW_MOON_MS = 947182440000L
    private const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val MS_PER_DAY = 86_400_000.0

    /**
     * Calcula a idade da lua, fração iluminada e chave de fase sem API externa.
     */
    fun computeMoonPhase(epochMillis: Long): MoonPhaseInfo {
        val diffDays = (epochMillis - REFERENCE_NEW_MOON_MS) / MS_PER_DAY
        val wrapped = ((diffDays % SYNODIC_MONTH_DAYS) + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS
        val phaseRatio = wrapped / SYNODIC_MONTH_DAYS
        val halfMonth = SYNODIC_MONTH_DAYS / 2.0
        val illum = ((1.0 - cos(2.0 * PI * phaseRatio)) * 50.0).roundToInt().coerceIn(0, 100)
        val daysUntilFull = if (wrapped <= halfMonth) {
            halfMonth - wrapped
        } else {
            SYNODIC_MONTH_DAYS - wrapped + halfMonth
        }
        val daysUntilNew = SYNODIC_MONTH_DAYS - wrapped
        val phaseKey = when {
            wrapped < 1.845 -> "new_moon"
            wrapped < 5.537 -> "waxing_crescent"
            wrapped < 9.228 -> "first_quarter"
            wrapped < 12.920 -> "waxing_gibbous"
            wrapped < 16.611 -> "full_moon"
            wrapped < 20.302 -> "waning_gibbous"
            wrapped < 23.994 -> "last_quarter"
            wrapped < 27.685 -> "waning_crescent"
            else -> "new_moon"
        }
        return MoonPhaseInfo(
            illuminationPercent = illum,
            ageDays = wrapped.toFloat(),
            phaseKey = phaseKey,
            phaseRatio = phaseRatio.toFloat().coerceIn(0f, 1f),
            isWaxing = wrapped < halfMonth,
            daysUntilFullMoon = daysUntilFull.toFloat(),
            daysUntilNewMoon = daysUntilNew.toFloat(),
        )
    }

    /**
     * Resolve a cena animada do camarão no mar de acordo com o código WMO e período dia/noite.
     */
    fun resolveShrimpScene(weatherCode: Int, isDay: Boolean): ShrimpWeatherScene = when {
        weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99 -> ShrimpWeatherScene.RAIN_STORM
        weatherCode in 71..77 || weatherCode in 85..86 -> ShrimpWeatherScene.SNOW_OCEAN
        !isDay -> ShrimpWeatherScene.NIGHT_SLEEP
        weatherCode in 0..2 -> ShrimpWeatherScene.SUNNY_FLOAT
        else -> ShrimpWeatherScene.CLOUDY_DRIFT
    }

    /**
     * Calcula ponto de orvalho (°C) pela fórmula de Magnus caso não seja fornecido diretamente.
     */
    fun computeDewPointC(tempC: Float, humidityPct: Int): Float {
        val rh = humidityPct.coerceIn(1, 100) / 100.0
        val a = 17.625
        val b = 243.04
        val alpha = ln(rh) + (a * tempC) / (b + tempC)
        return ((b * alpha) / (a - alpha)).toFloat()
    }

    fun comfortLevelKey(dewPointC: Float): String = when {
        dewPointC < 10f -> "dry"
        dewPointC < 16f -> "comfortable"
        dewPointC < 21f -> "humid"
        else -> "oppressive"
    }

    fun computeSolarWindow(sunriseIso: String, sunsetIso: String): SolarWindow {
        val riseMin = parseMinutesOfDay(sunriseIso) ?: 360
        val setMin = parseMinutesOfDay(sunsetIso) ?: 1080
        return SolarWindow(
            sunriseText = formatMinutes(riseMin),
            sunsetText = formatMinutes(setMin),
            blueMorning = "${formatMinutes(riseMin - 30)} - ${formatMinutes(riseMin)}",
            goldenMorning = "${formatMinutes(riseMin)} - ${formatMinutes(riseMin + 50)}",
            goldenEvening = "${formatMinutes(setMin - 50)} - ${formatMinutes(setMin)}",
            blueEvening = "${formatMinutes(setMin)} - ${formatMinutes(setMin + 30)}",
        )
    }

    private fun parseMinutesOfDay(iso: String): Int? {
        val timePart = iso.substringAfter('T', "")
        val parts = timePart.split(':')
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].take(2).toIntOrNull() ?: return null
        return (h * 60 + m).coerceIn(0, 1439)
    }

    private fun formatMinutes(totalMin: Int): String {
        val wrapped = ((totalMin % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", wrapped / 60, wrapped % 60)
    }

    fun formatTemp(tempC: Float, units: WeatherUnits, includeUnit: Boolean = true): String {
        val value = if (units.useFahrenheit) (tempC * 9f / 5f) + 32f else tempC
        val suffix = if (includeUnit) if (units.useFahrenheit) "°F" else "°C" else "°"
        return "${value.roundToInt()}$suffix"
    }

    fun formatWind(kmh: Float, units: WeatherUnits): String = when (units.windUnit) {
        WindUnit.KMH -> String.format(Locale.US, "%.0f km/h", kmh)
        WindUnit.MPH -> String.format(Locale.US, "%.0f mph", kmh * 0.621371f)
        WindUnit.MS -> String.format(Locale.US, "%.1f m/s", kmh / 3.6f)
    }

    fun formatPressure(hpa: Float, units: WeatherUnits): String = when (units.pressureUnit) {
        PressureUnit.HPA -> String.format(Locale.US, "%.0f hPa", hpa)
        PressureUnit.INHG -> String.format(Locale.US, "%.2f inHg", hpa * 0.02953f)
    }

    fun windDirectionCompass(deg: Int): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val normalized = ((deg % 360) + 360) % 360
        return dirs[((normalized + 22) / 45) % 8]
    }

    fun aqiLevelKey(euAqi: Int): String = when {
        euAqi <= 20 -> "good"
        euAqi <= 40 -> "fair"
        euAqi <= 60 -> "moderate"
        euAqi <= 80 -> "poor"
        else -> "very_poor"
    }

    fun wmoIsRainy(code: Int): Boolean = code in 51..67 || code in 80..86 || code in 95..99

    fun wmoCategoryKey(code: Int): String = when (code) {
        0 -> "clear"
        1, 2 -> "partly_cloudy"
        3 -> "overcast"
        45, 48 -> "fog"
        in 51..57 -> "drizzle"
        in 61..67 -> "rain"
        in 71..77 -> "snow"
        in 80..82 -> "showers"
        in 85..86 -> "snow_showers"
        in 95..99 -> "thunderstorm"
        else -> "cloudy"
    }
}
