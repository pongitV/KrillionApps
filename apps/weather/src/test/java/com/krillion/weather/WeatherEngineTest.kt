package com.krillion.weather

import com.krillion.core.common.KrillionFilterItem
import com.krillion.weather.model.AirQualitySnapshot
import com.krillion.weather.model.PressureUnit
import com.krillion.weather.model.ShrimpWeatherScene
import com.krillion.weather.model.WeatherAstronomyEngine
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherFilterEngine
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherJsonCodec
import com.krillion.weather.model.WeatherLocation
import com.krillion.weather.model.WeatherUnits
import com.krillion.weather.model.WindUnit
import com.krillion.weather.model.defaultWeatherFilters
import com.krillion.weather.ui.WeatherAnimationMath
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherEngineTest {
    @Test
    fun parsesOpenMeteoForecastAirQualityAndGeocoding() {
        val aqRaw = """
            {
              "current": {
                "european_aqi": 32,
                "us_aqi": 48,
                "pm10": 18.5,
                "pm2_5": 11.2,
                "nitrogen_dioxide": 9.4,
                "ozone": 44.0,
                "grass_pollen": 12.0,
                "birch_pollen": 0.0,
                "ragweed_pollen": 1.5
              }
            }
        """.trimIndent()
        val aq = WeatherJsonCodec.parseOpenMeteoAirQuality(aqRaw)
        assertNotNull(aq)
        assertEquals(32, aq?.europeanAqi)
        assertEquals(11.2f, aq?.pm25 ?: 0f, 0.01f)

        val forecastRaw = """
            {
              "current": {
                "time": "2026-12-17T14:00",
                "temperature_2m": 27.4,
                "relative_humidity_2m": 62,
                "apparent_temperature": 28.8,
                "is_day": 1,
                "weather_code": 61,
                "cloud_cover": 75,
                "surface_pressure": 1012.5,
                "wind_speed_10m": 16.0,
                "wind_direction_10m": 135,
                "wind_gusts_10m": 28.0
              },
              "hourly": {
                "time": ["2026-12-17T14:00", "2026-12-17T15:00"],
                "temperature_2m": [27.4, 26.2],
                "precipitation_probability": [70, 80],
                "weather_code": [61, 80],
                "uv_index": [7.5, 5.2],
                "wind_speed_10m": [16.0, 18.0],
                "dew_point_2m": [19.4, 19.1]
              },
              "daily": {
                "time": ["2026-12-17"],
                "weather_code": [61],
                "temperature_2m_max": [29.0],
                "temperature_2m_min": [20.5],
                "sunrise": ["2026-12-17T05:18"],
                "sunset": ["2026-12-17T18:52"],
                "uv_index_max": [9.2],
                "precipitation_probability_max": [85]
              }
            }
        """.trimIndent()
        val snap = WeatherJsonCodec.parseOpenMeteoForecast(forecastRaw, fetchedAtMillis = 1234L, airQuality = aq)
        assertNotNull(snap)
        assertEquals(27.4f, snap?.currentTempC ?: 0f, 0.01f)
        assertEquals(2, snap?.hourly?.size)
        assertEquals(1, snap?.daily?.size)
        assertEquals(7.5f, snap?.uvIndex ?: 0f, 0.01f)

        val geoRaw = """
            {"results":[{"name":"Curitiba","admin1":"Parana","country":"Brazil","latitude":-25.42,"longitude":-49.27}]}
        """.trimIndent()
        val cities = WeatherJsonCodec.parseOpenMeteoGeocoding(geoRaw)
        assertEquals(1, cities.size)
        assertEquals("Curitiba", cities.first().name)
    }

    @Test
    fun calculatesMoonPhaseSolarWindowsDewPointAndUnits() {
        val newMoonRef = WeatherAstronomyEngine.computeMoonPhase(947182440000L)
        assertTrue(newMoonRef.illuminationPercent <= 2)
        assertTrue(newMoonRef.isWaxing)
        assertTrue(newMoonRef.daysUntilFullMoon in 14.0f..15.5f)
        assertTrue(newMoonRef.daysUntilNewMoon > 29.0f)

        val fullMoonApprox = WeatherAstronomyEngine.computeMoonPhase(947182440000L + (14.765 * 86_400_000.0).toLong())
        assertTrue(fullMoonApprox.illuminationPercent >= 98)
        assertTrue(fullMoonApprox.daysUntilNewMoon in 14.0f..15.5f)

        val waningApprox = WeatherAstronomyEngine.computeMoonPhase(947182440000L + (22.0 * 86_400_000.0).toLong())
        assertFalse(waningApprox.isWaxing)
        assertTrue(waningApprox.daysUntilFullMoon in 21.0f..23.5f)

        assertEquals(ShrimpWeatherScene.SUNNY_FLOAT, WeatherAstronomyEngine.resolveShrimpScene(0, true))
        assertEquals(ShrimpWeatherScene.SUNNY_FLOAT, WeatherAstronomyEngine.resolveShrimpScene(2, true))
        assertEquals(ShrimpWeatherScene.CLOUDY_DRIFT, WeatherAstronomyEngine.resolveShrimpScene(3, true))
        assertEquals(ShrimpWeatherScene.CLOUDY_DRIFT, WeatherAstronomyEngine.resolveShrimpScene(45, true))
        assertEquals(ShrimpWeatherScene.RAIN_STORM, WeatherAstronomyEngine.resolveShrimpScene(61, true))
        assertEquals(ShrimpWeatherScene.RAIN_STORM, WeatherAstronomyEngine.resolveShrimpScene(95, false))
        assertEquals(ShrimpWeatherScene.SNOW_OCEAN, WeatherAstronomyEngine.resolveShrimpScene(73, true))
        assertEquals(ShrimpWeatherScene.NIGHT_SLEEP, WeatherAstronomyEngine.resolveShrimpScene(0, false))
        assertEquals(ShrimpWeatherScene.NIGHT_SLEEP, WeatherAstronomyEngine.resolveShrimpScene(3, false))

        val solar = WeatherAstronomyEngine.computeSolarWindow("2026-12-17T06:00", "2026-12-17T18:00")
        assertEquals("06:00", solar.sunriseText)
        assertEquals("06:00 - 06:50", solar.goldenMorning)

        val dew = WeatherAstronomyEngine.computeDewPointC(30f, 70)
        assertTrue(dew in 23.0f..24.5f)

        val unitsUs = WeatherUnits(useFahrenheit = true, windUnit = WindUnit.MPH, pressureUnit = PressureUnit.INHG)
        assertEquals("77°F", WeatherAstronomyEngine.formatTemp(25f, unitsUs))
        assertTrue(WeatherAstronomyEngine.formatWind(100f, unitsUs).contains("62 mph"))
    }

    @Test
    fun matchesEditableWeatherFiltersAndRoundTripsDatabaseJson() {
        val rainSnap = WeatherForecastSnapshot(
            fetchedAtMillis = 1000L,
            currentTempC = 22f,
            apparentTempC = 23f,
            humidityPct = 85,
            dewPointC = 19f,
            pressureHpa = 1008f,
            windSpeedKmh = 12f,
            windDirDeg = 180,
            windGustsKmh = 22f,
            cloudCoverPct = 90,
            weatherCode = 61,
            uvIndex = 8.5f,
            isDay = true,
            airQuality = AirQualitySnapshot(europeanAqi = 90),
        )
        val loc = WeatherLocation("sp", "São Paulo", "Brazil", -23.5, -46.6, listOf("fav", "home"), rainSnap)
        val filters = defaultWeatherFilters()
        assertTrue(WeatherFilterEngine.matches(loc, filters.first { it.id == "favorites" }))
        assertTrue(WeatherFilterEngine.matches(loc, filters.first { it.id == "rain" }))
        assertTrue(WeatherFilterEngine.matches(loc, filters.first { it.id == "high_uv" }))
        assertTrue(WeatherFilterEngine.matches(loc, filters.first { it.id == "poor_air" }))
        assertFalse(WeatherFilterEngine.matches(loc, KrillionFilterItem("cold", "Cold", "temp:<10")))

        val db = WeatherDatabase(locations = listOf(loc), selectedLocationId = "sp")
        val encoded = WeatherJsonCodec.encodeDatabase(db)
        val decoded = WeatherJsonCodec.decodeDatabase(encoded)
        assertNotNull(decoded)
        assertEquals("sp", decoded?.selectedLocationId)
        assertEquals(1, decoded?.locations?.size)
        assertEquals(90, decoded?.locations?.first()?.cachedForecast?.airQuality?.europeanAqi)
    }

    @Test
    fun seamlessAnimationMathHasZeroBoundaryDiscontinuity() {
        val twoPi = (2.0 * PI).toFloat()

        // particleEnvelope: 0f at boundaries, 1f in plateau
        assertEquals(0f, WeatherAnimationMath.particleEnvelope(0f), 1e-5f)
        assertEquals(0f, WeatherAnimationMath.particleEnvelope(1f), 1e-5f)
        assertEquals(1f, WeatherAnimationMath.particleEnvelope(0.5f), 1e-5f)
        assertTrue(WeatherAnimationMath.particleEnvelope(0.07f) in 0.01f..0.99f)
        assertTrue(WeatherAnimationMath.particleEnvelope(0.91f) in 0.01f..0.99f)

        // smoothDoubleFlash: 0f at boundaries, peaks near 0.74f and 0.86f
        assertEquals(0f, WeatherAnimationMath.smoothDoubleFlash(0f), 1e-5f)
        assertEquals(0f, WeatherAnimationMath.smoothDoubleFlash(1f), 1e-5f)
        assertEquals(1f, WeatherAnimationMath.smoothDoubleFlash(0.74f), 1e-4f)
        assertEquals(0.78f, WeatherAnimationMath.smoothDoubleFlash(0.86f), 1e-4f)
        assertEquals(0f, WeatherAnimationMath.smoothDoubleFlash(0.5f), 1e-5f)

        // harmonicOscillation: exact 2*PI periodicity
        assertEquals(
            WeatherAnimationMath.harmonicOscillation(0f),
            WeatherAnimationMath.harmonicOscillation(twoPi),
            1e-5f,
        )
        assertEquals(1f, WeatherAnimationMath.harmonicOscillation((PI / 2.0).toFloat()), 1e-5f)
        assertEquals(-1f, WeatherAnimationMath.harmonicOscillation((3.0 * PI / 2.0).toFloat()), 1e-5f)

        // harmonicTwinkle: exact 2*PI periodicity and stays within [minAlpha, maxAlpha]
        assertEquals(
            WeatherAnimationMath.harmonicTwinkle(0f, 0.25f, 0.95f),
            WeatherAnimationMath.harmonicTwinkle(twoPi, 0.25f, 0.95f),
            1e-5f,
        )
        assertEquals(0.95f, WeatherAnimationMath.harmonicTwinkle((PI / 2.0).toFloat(), 0.25f, 0.95f), 1e-5f)
        assertEquals(0.25f, WeatherAnimationMath.harmonicTwinkle((3.0 * PI / 2.0).toFloat(), 0.25f, 0.95f), 1e-5f)

        // waveSurfaceOffset: exact 2*PI periodicity for any xFraction and freq
        assertEquals(
            WeatherAnimationMath.waveSurfaceOffset(0.38f, 3.6f, 0f, 9.5f),
            WeatherAnimationMath.waveSurfaceOffset(0.38f, 3.6f, twoPi, 9.5f),
            1e-4f,
        )
    }
}
