package com.krillion.weather.widget

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionJson
import com.krillion.weather.R
import com.krillion.weather.model.PressureUnit
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherLocation
import com.krillion.weather.model.WeatherUnits
import com.krillion.weather.model.WindUnit
import java.io.File
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

enum class WeatherWidgetKind {
    SIMPLE,
    DETAILED,
    DAY_HOURLY,
    WEEK_DAILY,
}

enum class WeatherWidgetBgMode {
    SOLID_COLOR,
    SHRIMP_ANIMATED,
}

data class WeatherWidgetConfig(
    val appWidgetId: Int,
    val kind: WeatherWidgetKind = WeatherWidgetKind.SIMPLE,
    val locationId: String = "",
    val bgMode: WeatherWidgetBgMode = WeatherWidgetBgMode.SOLID_COLOR,
    val bgColorHex: String = "#121418",
    val bgOpacityPct: Int = 84,
    val accentColorHex: String = "#FF6D1A",
)

enum class WeatherIconType {
    SUN,
    MOON,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    STORM,
    NONE,
}

data class WidgetHourlySlot(
    val hourLabel: String,
    val icon: WeatherIconType,
    val tempLabel: String,
    val rainPctLabel: String,
)

data class WidgetDailySlot(
    val dayLabel: String,
    val icon: WeatherIconType,
    val maxLabel: String,
    val minLabel: String,
    val rainPctLabel: String,
)

data class WeatherWidgetViewData(
    val hasForecast: Boolean,
    val cityName: String,
    val icon: WeatherIconType,
    val conditionCode: Int,
    val isDay: Boolean,
    val currentTemp: String,
    val feelsLike: String,
    val highLow: String,
    val humidity: String,
    val wind: String,
    val uv: String,
    val aqiOrPressure: String,
    val aqiOrPressureLabel: String,
    val hourlySlots: List<WidgetHourlySlot>,
    val dailySlots: List<WidgetDailySlot>,
)

data class WidgetResponsiveLayout(
    val widthDp: Int,
    val heightDp: Int,
    val paddingDp: Int,
    val citySp: Float,
    val tempSp: Float,
    val emojiSp: Float,
    val metaSp: Float,
    val slotLabelSp: Float,
    val slotEmojiSp: Float,
    val slotTempSp: Float,
    val slotRainSp: Float,
    val showSimpleEmoji: Boolean,
    val showSimpleMeta: Boolean,
    val showDetailedFeels: Boolean,
    val showDetailedMetricsRow: Boolean,
    val showDetailedExtraMetrics: Boolean,
    val visibleSlots: Int,
    val showForecastRow: Boolean,
    val showForecastRain: Boolean,
    val showWeekHeaderHl: Boolean,
)

/**
 * Armazenamento local e helpers puros para configuração e formatação dos 4 widgets de Clima.
 */
object WeatherWidgetConfigStore {
    const val EXTRA_HOST_SURFACE_IS_LIGHT = "krillion_host_is_light"
    private const val FILE_NAME = "krillion_weather_widgets.json"
    private val hexRegex = Regex("^[0-9A-Fa-f]{6}$")

    fun shouldUseDarkText(
        config: WeatherWidgetConfig,
        hostSurfaceIsLight: Boolean?,
        appIsDarkTheme: Boolean,
        isDay: Boolean = true,
    ): Boolean = when (config.bgMode) {
        WeatherWidgetBgMode.SOLID_COLOR -> {
            if (config.bgOpacityPct >= 45) {
                isLightColorHex(config.bgColorHex)
            } else {
                hostSurfaceIsLight ?: !appIsDarkTheme
            }
        }
        WeatherWidgetBgMode.SHRIMP_ANIMATED -> {
            config.bgOpacityPct < 25 && !appIsDarkTheme && isDay
        }
    }

    fun loadAll(context: Context): Map<Int, WeatherWidgetConfig> {
        val raw = AtomicFileStore.readTextOrNull(File(context.filesDir, FILE_NAME)).orEmpty()
        return decodeConfigs(raw)
    }

    fun get(context: Context, appWidgetId: Int, defaultKind: WeatherWidgetKind): WeatherWidgetConfig {
        return loadAll(context)[appWidgetId] ?: WeatherWidgetConfig(
            appWidgetId = appWidgetId,
            kind = defaultKind,
        )
    }

    fun save(context: Context, config: WeatherWidgetConfig) {
        val current = loadAll(context).toMutableMap()
        current[config.appWidgetId] = config.copy(
            bgColorHex = normalizeHex(config.bgColorHex) ?: "#121418",
            bgOpacityPct = config.bgOpacityPct.coerceIn(0, 100),
            accentColorHex = normalizeHex(config.accentColorHex) ?: "#FF6D1A",
        )
        AtomicFileStore.writeTextAtomic(File(context.filesDir, FILE_NAME), encodeConfigs(current.values.toList()))
    }

    fun delete(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val current = loadAll(context).toMutableMap()
        var changed = false
        appWidgetIds.forEach { id ->
            if (current.remove(id) != null) changed = true
        }
        if (changed) {
            AtomicFileStore.writeTextAtomic(File(context.filesDir, FILE_NAME), encodeConfigs(current.values.toList()))
        }
    }

    fun encodeConfigs(configs: List<WeatherWidgetConfig>): String = buildString {
        append("{\"widgets\":[")
        configs.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append("{\"appWidgetId\":").append(c.appWidgetId)
            append(",\"kind\":"); KrillionJson.appendQuoted(this, c.kind.name)
            append(",\"locationId\":"); KrillionJson.appendQuoted(this, c.locationId)
            append(",\"bgMode\":"); KrillionJson.appendQuoted(this, c.bgMode.name)
            append(",\"bgColorHex\":"); KrillionJson.appendQuoted(this, normalizeHex(c.bgColorHex) ?: "#121418")
            append(",\"bgOpacityPct\":").append(c.bgOpacityPct.coerceIn(0, 100))
            append(",\"accentColorHex\":"); KrillionJson.appendQuoted(this, normalizeHex(c.accentColorHex) ?: "#FF6D1A")
            append('}')
        }
        append("]}")
    }

    fun decodeConfigs(raw: String): Map<Int, WeatherWidgetConfig> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return emptyMap()
            val list = root["widgets"] as? List<*> ?: return emptyMap()
            buildMap {
                list.forEach { entry ->
                    val o = entry as? Map<*, *> ?: return@forEach
                    val id = (o["appWidgetId"] as? Number)?.toInt() ?: return@forEach
                    val kind = enumOrDefault(o["kind"], WeatherWidgetKind.SIMPLE)
                    val bgMode = enumOrDefault(o["bgMode"], WeatherWidgetBgMode.SOLID_COLOR)
                    put(
                        id,
                        WeatherWidgetConfig(
                            appWidgetId = id,
                            kind = kind,
                            locationId = (o["locationId"] as? String).orEmpty(),
                            bgMode = bgMode,
                            bgColorHex = normalizeHex((o["bgColorHex"] as? String).orEmpty()) ?: "#121418",
                            bgOpacityPct = ((o["bgOpacityPct"] as? Number)?.toInt() ?: 84).coerceIn(0, 100),
                            accentColorHex = normalizeHex((o["accentColorHex"] as? String).orEmpty()) ?: "#FF6D1A",
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun normalizeHex(raw: String): String? {
        val clean = raw.trim().removePrefix("#")
        return if (hexRegex.matches(clean)) "#${clean.uppercase(Locale.US)}" else null
    }

    fun parseRgb(hex: String): Triple<Int, Int, Int> {
        val norm = normalizeHex(hex) ?: "#121418"
        return Triple(
            norm.substring(1, 3).toInt(16),
            norm.substring(3, 5).toInt(16),
            norm.substring(5, 7).toInt(16),
        )
    }

    fun isLightColorHex(hex: String): Boolean {
        val (r, g, b) = parseRgb(hex)
        val luma = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luma >= 155.0
    }

    fun weatherIconForCode(code: Int, isDay: Boolean = true): WeatherIconType = when (code) {
        0 -> if (isDay) WeatherIconType.SUN else WeatherIconType.MOON
        1, 2 -> if (isDay) WeatherIconType.PARTLY_CLOUDY else WeatherIconType.CLOUDY
        3 -> WeatherIconType.CLOUDY
        45, 48 -> WeatherIconType.FOG
        51, 53, 55, 56, 57 -> WeatherIconType.DRIZZLE
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherIconType.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherIconType.SNOW
        95, 96, 99 -> WeatherIconType.STORM
        else -> if (isDay) WeatherIconType.PARTLY_CLOUDY else WeatherIconType.CLOUDY
    }

    fun drawableResFor(icon: WeatherIconType): Int? = when (icon) {
        WeatherIconType.SUN -> R.drawable.ic_weather_sun
        WeatherIconType.MOON -> R.drawable.ic_weather_moon
        WeatherIconType.PARTLY_CLOUDY -> R.drawable.ic_weather_partly_cloudy
        WeatherIconType.CLOUDY -> R.drawable.ic_weather_cloudy
        WeatherIconType.FOG -> R.drawable.ic_weather_fog
        WeatherIconType.DRIZZLE -> R.drawable.ic_weather_drizzle
        WeatherIconType.RAIN -> R.drawable.ic_weather_rain
        WeatherIconType.SNOW -> R.drawable.ic_weather_snow
        WeatherIconType.STORM -> R.drawable.ic_weather_storm
        WeatherIconType.NONE -> null
    }

    fun formatTemp(tempC: Float, units: WeatherUnits, includeUnit: Boolean = true): String {
        val value = if (units.useFahrenheit) tempC * 9f / 5f + 32f else tempC
        val suffix = if (!includeUnit) "°" else if (units.useFahrenheit) "°F" else "°C"
        return String.format(Locale.US, "%.0f%s", value, suffix)
    }

    fun formatWind(kmh: Float, units: WeatherUnits): String = when (units.windUnit) {
        WindUnit.KMH -> String.format(Locale.US, "%.0f km/h", kmh)
        WindUnit.MPH -> String.format(Locale.US, "%.0f mph", kmh * 0.621371f)
        WindUnit.MS -> String.format(Locale.US, "%.1f m/s", kmh / 3.6f)
    }

    fun formatPressure(hpa: Float, units: WeatherUnits): String = when (units.pressureUnit) {
        PressureUnit.HPA -> String.format(Locale.US, "%.0f hPa", hpa)
        PressureUnit.INHG -> String.format(Locale.US, "%.1f inHg", hpa * 0.02953f)
    }

    fun resolveLocation(db: WeatherDatabase, locationId: String): WeatherLocation? {
        if (locationId.isNotBlank()) {
            db.locations.firstOrNull { it.id == locationId }?.let { return it }
        }
        return db.locations.firstOrNull { it.id == db.selectedLocationId } ?: db.locations.firstOrNull()
    }

    fun buildWidgetViewData(
        database: WeatherDatabase,
        locationId: String,
        fallbackTitle: String,
        locale: Locale = Locale.getDefault(),
    ): WeatherWidgetViewData {
        val loc = resolveLocation(database, locationId)
        val forecast = loc?.cachedForecast
        val units = database.units
        val city = loc?.name ?: fallbackTitle

        if (forecast == null) {
            return WeatherWidgetViewData(
                hasForecast = false,
                cityName = city,
                icon = WeatherIconType.SUN,
                conditionCode = 0,
                isDay = true,
                currentTemp = "--",
                feelsLike = "--",
                highLow = "-- / --",
                humidity = "--%",
                wind = "--",
                uv = "--",
                aqiOrPressure = "--",
                aqiOrPressureLabel = "AQI",
                hourlySlots = List(5) { WidgetHourlySlot("--", WeatherIconType.NONE, "--", "--%") },
                dailySlots = List(5) { WidgetDailySlot("--", WeatherIconType.NONE, "--", "--", "--%") },
            )
        }

        val today = forecast.daily.firstOrNull()
        val hl = if (today != null) {
            "${formatTemp(today.tempMaxC, units, false)} / ${formatTemp(today.tempMinC, units, false)}"
        } else {
            "-- / --"
        }

        val aq = forecast.airQuality
        val aqiLabel = if (aq != null && aq.europeanAqi > 0) "AQI" else "hPa"
        val aqiValue = if (aq != null && aq.europeanAqi > 0) {
            aq.europeanAqi.toString()
        } else {
            formatPressure(forecast.pressureHpa, units)
        }

        val hourlySlots = forecast.hourly.take(5).map { pt ->
            val hour = pt.timeIso.substringAfter('T', pt.timeIso).take(5).ifBlank { "--" }
            WidgetHourlySlot(
                hourLabel = hour,
                icon = weatherIconForCode(pt.weatherCode, true),
                tempLabel = formatTemp(pt.tempC, units, false),
                rainPctLabel = "${pt.precipProbPct}%",
            )
        }.let { list ->
            if (list.size >= 5) list else list + List(5 - list.size) { WidgetHourlySlot("--", WeatherIconType.NONE, "--", "--%") }
        }

        val dailySlots = forecast.daily.take(5).map { pt ->
            val dayLabel = runCatching {
                LocalDate.parse(pt.dateIso.take(10))
                    .dayOfWeek
                    .getDisplayName(TextStyle.SHORT, locale)
                    .replace(".", "")
                    .take(3)
                    .replaceFirstChar { it.uppercase(locale) }
            }.getOrDefault(pt.dateIso.takeLast(2))
            WidgetDailySlot(
                dayLabel = dayLabel,
                icon = weatherIconForCode(pt.weatherCode, true),
                maxLabel = formatTemp(pt.tempMaxC, units, false),
                minLabel = formatTemp(pt.tempMinC, units, false),
                rainPctLabel = "${pt.precipProbMaxPct}%",
            )
        }.let { list ->
            if (list.size >= 5) list else list + List(5 - list.size) { WidgetDailySlot("--", WeatherIconType.NONE, "--", "--", "--%") }
        }

        return WeatherWidgetViewData(
            hasForecast = true,
            cityName = city,
            icon = weatherIconForCode(forecast.weatherCode, forecast.isDay),
            conditionCode = forecast.weatherCode,
            isDay = forecast.isDay,
            currentTemp = formatTemp(forecast.currentTempC, units, true),
            feelsLike = formatTemp(forecast.apparentTempC, units, true),
            highLow = hl,
            humidity = "${forecast.humidityPct}%",
            wind = formatWind(forecast.windSpeedKmh, units),
            uv = String.format(Locale.US, "%.0f", forecast.uvIndex),
            aqiOrPressure = aqiValue,
            aqiOrPressureLabel = aqiLabel,
            hourlySlots = hourlySlots,
            dailySlots = dailySlots,
        )
    }

    fun computeResponsiveLayout(
        kind: WeatherWidgetKind,
        rawWidthDp: Int,
        rawHeightDp: Int,
    ): WidgetResponsiveLayout {
        val (defW, defH) = when (kind) {
            WeatherWidgetKind.SIMPLE -> 180 to 110
            WeatherWidgetKind.DETAILED -> 300 to 150
            WeatherWidgetKind.DAY_HOURLY,
            WeatherWidgetKind.WEEK_DAILY,
            -> 320 to 145
        }
        val widthDp = if (rawWidthDp > 0) rawWidthDp else defW
        val heightDp = if (rawHeightDp > 0) rawHeightDp else defH
        val minDim = minOf(widthDp, heightDp).toFloat()
        val widthScale = (widthDp / defW.toFloat()).coerceIn(0.68f, 1.45f)
        val heightScale = (heightDp / defH.toFloat()).coerceIn(0.68f, 1.45f)
        val scale = (widthScale * 0.55f + heightScale * 0.45f).coerceIn(0.70f, 1.42f)

        val paddingDp = (minDim * 0.085f).toInt().coerceIn(8, 18)
        val visibleSlots = when {
            widthDp < 190 -> 3
            widthDp < 250 -> 4
            else -> 5
        }

        return WidgetResponsiveLayout(
            widthDp = widthDp,
            heightDp = heightDp,
            paddingDp = paddingDp,
            citySp = (13.5f * scale).coerceIn(10f, 20f),
            tempSp = when (kind) {
                WeatherWidgetKind.SIMPLE -> (28f * scale).coerceIn(18f, 44f)
                WeatherWidgetKind.DETAILED -> (32f * scale).coerceIn(20f, 48f)
                WeatherWidgetKind.DAY_HOURLY,
                WeatherWidgetKind.WEEK_DAILY,
                -> (20f * scale).coerceIn(15f, 32f)
            },
            emojiSp = when (kind) {
                WeatherWidgetKind.SIMPLE -> (20f * scale).coerceIn(14f, 32f)
                WeatherWidgetKind.DETAILED -> (26f * scale).coerceIn(16f, 38f)
                WeatherWidgetKind.DAY_HOURLY,
                WeatherWidgetKind.WEEK_DAILY,
                -> (16f * scale).coerceIn(13f, 26f)
            },
            metaSp = (11f * scale).coerceIn(9f, 16f),
            slotLabelSp = (10f * scale).coerceIn(8.5f, 14f),
            slotEmojiSp = (15f * scale).coerceIn(12f, 22f),
            slotTempSp = (11.5f * scale).coerceIn(9.5f, 16f),
            slotRainSp = (9f * scale).coerceIn(8f, 12.5f),
            showSimpleEmoji = widthDp >= 120,
            showSimpleMeta = heightDp >= 72,
            showDetailedFeels = heightDp >= 88,
            showDetailedMetricsRow = heightDp >= 105,
            showDetailedExtraMetrics = widthDp >= 210,
            visibleSlots = visibleSlots,
            showForecastRow = heightDp >= 72,
            showForecastRain = heightDp >= 96,
            showWeekHeaderHl = widthDp >= 210,
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: Any?, fallback: T): T =
        runCatching { enumValueOf<T>((raw as? String).orEmpty()) }.getOrDefault(fallback)
}
