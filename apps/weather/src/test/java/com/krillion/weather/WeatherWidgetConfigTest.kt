package com.krillion.weather

import com.krillion.weather.model.AirQualitySnapshot
import com.krillion.weather.model.DailyForecastPoint
import com.krillion.weather.model.HourlyForecastPoint
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherLocation
import com.krillion.weather.widget.WeatherIconType
import com.krillion.weather.widget.WeatherWidgetArtworkRenderer
import com.krillion.weather.widget.WeatherWidgetBgMode
import com.krillion.weather.widget.WeatherWidgetConfig
import com.krillion.weather.widget.WeatherWidgetConfigStore
import com.krillion.weather.widget.WeatherWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class WeatherWidgetConfigTest {
    @Test
    fun widgetConfigJsonRoundTripsAndClampsValues() {
        val configs = listOf(
            WeatherWidgetConfig(
                appWidgetId = 12,
                kind = WeatherWidgetKind.WEEK_DAILY,
                locationId = "saopaulo",
                bgMode = WeatherWidgetBgMode.SHRIMP_ANIMATED,
                bgColorHex = "#0D1B2A",
                bgOpacityPct = 42,
                accentColorHex = "#FF6D1A",
            ),
            WeatherWidgetConfig(
                appWidgetId = 25,
                kind = WeatherWidgetKind.SIMPLE,
                bgMode = WeatherWidgetBgMode.SOLID_COLOR,
                bgColorHex = "ffffff",
                bgOpacityPct = 150,
            ),
        )
        val decoded = WeatherWidgetConfigStore.decodeConfigs(WeatherWidgetConfigStore.encodeConfigs(configs))
        assertEquals(2, decoded.size)
        val c1 = decoded[12]!!
        assertEquals(WeatherWidgetKind.WEEK_DAILY, c1.kind)
        assertEquals(WeatherWidgetBgMode.SHRIMP_ANIMATED, c1.bgMode)
        assertEquals("saopaulo", c1.locationId)
        assertEquals(42, c1.bgOpacityPct)

        val c2 = decoded[25]!!
        assertEquals("#FFFFFF", c2.bgColorHex)
        assertEquals(100, c2.bgOpacityPct)
    }

    @Test
    fun lightColorDetectionAndViewDataFormattingWork() {
        assertTrue(WeatherWidgetConfigStore.isLightColorHex("#FFFFFF"))
        assertFalse(WeatherWidgetConfigStore.isLightColorHex("#121418"))
        assertEquals(WeatherIconType.SUN, WeatherWidgetConfigStore.weatherIconForCode(0, isDay = true))
        assertEquals(WeatherIconType.MOON, WeatherWidgetConfigStore.weatherIconForCode(0, isDay = false))
        assertEquals(WeatherIconType.STORM, WeatherWidgetConfigStore.weatherIconForCode(95, isDay = true))

        val forecast = WeatherForecastSnapshot(
            fetchedAtMillis = 1000L,
            currentTempC = 24f,
            apparentTempC = 26f,
            humidityPct = 62,
            dewPointC = 16f,
            pressureHpa = 1013f,
            windSpeedKmh = 14f,
            windDirDeg = 120,
            windGustsKmh = 22f,
            cloudCoverPct = 20,
            weatherCode = 1,
            uvIndex = 7f,
            isDay = true,
            hourly = (0 until 6).map { h ->
                HourlyForecastPoint("2026-12-26T${String.format(Locale.US, "%02d:00", 12 + h)}", 22f + h, 10 * h, 1, 5f, 12f)
            },
            daily = (0 until 6).map { d ->
                DailyForecastPoint("2026-12-${String.format(Locale.US, "%02d", 20 + d)}", 17f, 27f + d, 20, 61, "", "", 8f)
            },
            airQuality = AirQualitySnapshot(europeanAqi = 32),
        )
        val db = WeatherDatabase(
            locations = listOf(WeatherLocation("sp", "São Paulo", "BR", -23.5, -46.6, cachedForecast = forecast)),
            selectedLocationId = "sp",
        )
        val data = WeatherWidgetConfigStore.buildWidgetViewData(db, "", "Weather", Locale.US)
        assertTrue(data.hasForecast)
        assertEquals("24°C", data.currentTemp)
        assertEquals("26°C", data.feelsLike)
        assertEquals("AQI", data.aqiOrPressureLabel)
        assertEquals("32", data.aqiOrPressure)
        assertEquals(5, data.hourlySlots.size)
        assertEquals("12:00", data.hourlySlots.first().hourLabel)
        assertEquals(5, data.dailySlots.size)
    }

    @Test
    fun targetBitmapSizeUsesHighResDefaultsAndClampsCustomSizes() {
        assertEquals(680 to 440, WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(WeatherWidgetKind.SIMPLE, 0, 0, 2.75f))
        assertEquals(880 to 440, WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(WeatherWidgetKind.DETAILED, 0, 0, 2.75f))
        assertEquals(520 to 300, WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(WeatherWidgetKind.SIMPLE, 100, 60, 2.0f))
        assertEquals(960 to 540, WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(WeatherWidgetKind.WEEK_DAILY, 600, 400, 3.0f))
        val (evenW, evenH) = WeatherWidgetArtworkRenderer.resolveTargetBitmapSize(WeatherWidgetKind.DAY_HOURLY, 275, 131, 2.625f)
        assertEquals(0, evenW % 2)
        assertEquals(0, evenH % 2)
    }

    @Test
    fun responsiveLayoutAdaptsFontsPaddingAndVisibilityBySize() {
        val compactSimple = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.SIMPLE, 110, 65)
        val largeSimple = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.SIMPLE, 360, 200)
        assertFalse(compactSimple.showSimpleEmoji)
        assertFalse(compactSimple.showSimpleMeta)
        assertTrue(largeSimple.showSimpleEmoji)
        assertTrue(largeSimple.showSimpleMeta)
        assertTrue(largeSimple.tempSp > compactSimple.tempSp)
        assertTrue(largeSimple.paddingDp > compactSimple.paddingDp)

        val compactDetailed = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.DETAILED, 170, 80)
        val medDetailed = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.DETAILED, 220, 120)
        assertFalse(compactDetailed.showDetailedFeels)
        assertFalse(compactDetailed.showDetailedMetricsRow)
        assertFalse(compactDetailed.showDetailedExtraMetrics)
        assertTrue(medDetailed.showDetailedFeels)
        assertTrue(medDetailed.showDetailedMetricsRow)
        assertTrue(medDetailed.showDetailedExtraMetrics)

        val narrowDay = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.DAY_HOURLY, 170, 90)
        val medDay = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.DAY_HOURLY, 220, 110)
        val wideDay = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.DAY_HOURLY, 340, 160)
        assertEquals(3, narrowDay.visibleSlots)
        assertFalse(narrowDay.showForecastRain)
        assertEquals(4, medDay.visibleSlots)
        assertTrue(medDay.showForecastRain)
        assertEquals(5, wideDay.visibleSlots)

        val narrowWeek = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.WEEK_DAILY, 180, 70)
        val wideWeek = WeatherWidgetConfigStore.computeResponsiveLayout(WeatherWidgetKind.WEEK_DAILY, 340, 150)
        assertFalse(narrowWeek.showForecastRow)
        assertFalse(narrowWeek.showWeekHeaderHl)
        assertTrue(wideWeek.showForecastRow)
        assertTrue(wideWeek.showWeekHeaderHl)
    }

    @Test
    fun shouldUseDarkTextAdaptsToBgOpacityAndHostTheme() {
        val opaqueDark = WeatherWidgetConfig(
            appWidgetId = 1,
            bgMode = WeatherWidgetBgMode.SOLID_COLOR,
            bgColorHex = "#121418",
            bgOpacityPct = 84,
        )
        assertFalse(WeatherWidgetConfigStore.shouldUseDarkText(opaqueDark, hostSurfaceIsLight = true, appIsDarkTheme = false))

        val opaqueLight = opaqueDark.copy(bgColorHex = "#FFFFFF", bgOpacityPct = 84)
        assertTrue(WeatherWidgetConfigStore.shouldUseDarkText(opaqueLight, hostSurfaceIsLight = false, appIsDarkTheme = true))

        val transparent = opaqueDark.copy(bgOpacityPct = 0)
        assertTrue(WeatherWidgetConfigStore.shouldUseDarkText(transparent, hostSurfaceIsLight = true, appIsDarkTheme = true))
        assertFalse(WeatherWidgetConfigStore.shouldUseDarkText(transparent, hostSurfaceIsLight = false, appIsDarkTheme = false))
        assertTrue(WeatherWidgetConfigStore.shouldUseDarkText(transparent, hostSurfaceIsLight = null, appIsDarkTheme = false))
        assertFalse(WeatherWidgetConfigStore.shouldUseDarkText(transparent, hostSurfaceIsLight = null, appIsDarkTheme = true))

        val shrimpLightDay = WeatherWidgetConfig(
            appWidgetId = 2,
            bgMode = WeatherWidgetBgMode.SHRIMP_ANIMATED,
            bgOpacityPct = 15,
        )
        assertTrue(WeatherWidgetConfigStore.shouldUseDarkText(shrimpLightDay, hostSurfaceIsLight = true, appIsDarkTheme = false, isDay = true))
        assertFalse(WeatherWidgetConfigStore.shouldUseDarkText(shrimpLightDay.copy(bgOpacityPct = 40), hostSurfaceIsLight = true, appIsDarkTheme = false, isDay = true))
        assertFalse(WeatherWidgetConfigStore.shouldUseDarkText(shrimpLightDay, hostSurfaceIsLight = false, appIsDarkTheme = true, isDay = true))
    }
}
