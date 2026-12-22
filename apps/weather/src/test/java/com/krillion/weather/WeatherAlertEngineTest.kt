package com.krillion.weather

import com.krillion.weather.model.AirQualitySnapshot
import com.krillion.weather.model.DailyForecastPoint
import com.krillion.weather.model.WeatherAlertEngine
import com.krillion.weather.model.WeatherForecastSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherAlertEngineTest {
    @Test
    fun emitsExpectedAlertsForSevereConditions() {
        val snap = WeatherForecastSnapshot(
            fetchedAtMillis = 0L,
            currentTempC = 38.5f,
            apparentTempC = 41f,
            humidityPct = 40,
            dewPointC = 20f,
            pressureHpa = 1005f,
            windSpeedKmh = 55f,
            windDirDeg = 180,
            windGustsKmh = 72f,
            cloudCoverPct = 20,
            weatherCode = 0,
            uvIndex = 9.5f,
            isDay = true,
            daily = listOf(DailyForecastPoint("2026-12-21", 25f, 39f, 85, 61, "", "", 9.5f)),
            airQuality = AirQualitySnapshot(usAqi = 165),
        )
        val codes = WeatherAlertEngine.evaluateAlerts(snap).map { it.code }.toSet()
        assertEquals(setOf("uv_extreme", "wind_high", "rain_heavy", "heat", "aqi_poor"), codes)

        val mild = snap.copy(currentTempC = 22f, windSpeedKmh = 10f, windGustsKmh = 15f, uvIndex = 3f, daily = emptyList(), airQuality = null)
        assertTrue(WeatherAlertEngine.evaluateAlerts(mild).isEmpty())
    }
}
