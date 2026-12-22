package com.krillion.weather

import com.krillion.weather.data.MetNorwayClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetNorwayClientTest {
    @Test
    fun parsesCompactForecastAndMapsSymbols() {
        val json = """
            {
              "properties": {
                "timeseries": [
                  {
                    "time": "2026-12-21T12:00:00Z",
                    "data": {
                      "instant": {
                        "details": {
                          "air_temperature": 24.5,
                          "relative_humidity": 60,
                          "air_pressure_at_sea_level": 1015.0,
                          "wind_speed": 3.0,
                          "wind_from_direction": 180,
                          "cloud_area_fraction": 25
                        }
                      },
                      "next_1_hours": {
                        "summary": { "symbol_code": "partlycloudy_day" },
                        "details": { "precipitation_amount": 0.0 }
                      }
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val snap = MetNorwayClient.parseCompactForecast(json, 1234L)
        assertNotNull(snap)
        assertEquals(24.5f, snap!!.currentTempC, 0.01f)
        assertEquals(60, snap.humidityPct)
        assertEquals(2, snap.weatherCode)
        assertTrue(snap.isDay)
        assertEquals(1, snap.hourly.size)
        assertEquals(95, MetNorwayClient.mapSymbolToWmo("heavyrainshowersandthunder_day"))
    }
}
