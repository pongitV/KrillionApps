package com.krillion.weather.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson
import kotlin.math.roundToInt

/**
 * Codec JSON em Kotlin puro para persistência local e parsing das respostas do Open-Meteo.
 */
object WeatherJsonCodec {
    fun encodeDatabase(db: WeatherDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"selectedLocationId\": ")
        KrillionJson.appendQuoted(sb, db.selectedLocationId)
        sb.append(",\n  \"units\": {")
        sb.append("\"useFahrenheit\": ").append(db.units.useFahrenheit)
        sb.append(", \"windUnit\": "); KrillionJson.appendQuoted(sb, db.units.windUnit.name)
        sb.append(", \"pressureUnit\": "); KrillionJson.appendQuoted(sb, db.units.pressureUnit.name)
        sb.append("},\n  \"filters\": ")
        KrillionFilterJson.appendFilterList(sb, db.filters)
        sb.append(",\n  \"blocks\": [")
        db.blocks.forEachIndexed { idx, block ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\": "); KrillionJson.appendQuoted(sb, block.id.name)
            sb.append(", \"enabled\": ").append(block.enabled).append('}')
        }
        sb.append("],\n  \"locations\": [\n")
        db.locations.forEachIndexed { idx, loc ->
            if (idx > 0) sb.append(",\n")
            sb.append("    {")
            sb.append("\"id\": "); KrillionJson.appendQuoted(sb, loc.id)
            sb.append(", \"name\": "); KrillionJson.appendQuoted(sb, loc.name)
            sb.append(", \"country\": "); KrillionJson.appendQuoted(sb, loc.country)
            sb.append(", \"latitude\": ").append(loc.latitude)
            sb.append(", \"longitude\": ").append(loc.longitude)
            sb.append(", \"tags\": "); KrillionJson.appendStringList(sb, loc.tags)
            loc.cachedForecast?.let { snap ->
                sb.append(", \"cachedForecast\": ")
                appendForecastSnapshot(sb, snap)
            }
            sb.append('}')
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    private fun appendForecastSnapshot(sb: StringBuilder, s: WeatherForecastSnapshot) {
        sb.append('{')
        sb.append("\"fetchedAtMillis\": ").append(s.fetchedAtMillis)
        sb.append(", \"currentTempC\": ").append(s.currentTempC)
        sb.append(", \"apparentTempC\": ").append(s.apparentTempC)
        sb.append(", \"humidityPct\": ").append(s.humidityPct)
        sb.append(", \"dewPointC\": ").append(s.dewPointC)
        sb.append(", \"pressureHpa\": ").append(s.pressureHpa)
        sb.append(", \"windSpeedKmh\": ").append(s.windSpeedKmh)
        sb.append(", \"windDirDeg\": ").append(s.windDirDeg)
        sb.append(", \"windGustsKmh\": ").append(s.windGustsKmh)
        sb.append(", \"cloudCoverPct\": ").append(s.cloudCoverPct)
        sb.append(", \"weatherCode\": ").append(s.weatherCode)
        sb.append(", \"uvIndex\": ").append(s.uvIndex)
        sb.append(", \"isDay\": ").append(s.isDay)
        sb.append(", \"hourly\": [")
        s.hourly.forEachIndexed { i, h ->
            if (i > 0) sb.append(',')
            sb.append("{\"timeIso\": "); KrillionJson.appendQuoted(sb, h.timeIso)
            sb.append(", \"tempC\": ").append(h.tempC)
            sb.append(", \"precipProbPct\": ").append(h.precipProbPct)
            sb.append(", \"weatherCode\": ").append(h.weatherCode)
            sb.append(", \"uvIndex\": ").append(h.uvIndex)
            sb.append(", \"windKmh\": ").append(h.windKmh)
            sb.append(", \"dewPointC\": ").append(h.dewPointC).append('}')
        }
        sb.append("], \"daily\": [")
        s.daily.forEachIndexed { i, d ->
            if (i > 0) sb.append(',')
            sb.append("{\"dateIso\": "); KrillionJson.appendQuoted(sb, d.dateIso)
            sb.append(", \"tempMinC\": ").append(d.tempMinC)
            sb.append(", \"tempMaxC\": ").append(d.tempMaxC)
            sb.append(", \"precipProbMaxPct\": ").append(d.precipProbMaxPct)
            sb.append(", \"weatherCode\": ").append(d.weatherCode)
            sb.append(", \"sunriseIso\": "); KrillionJson.appendQuoted(sb, d.sunriseIso)
            sb.append(", \"sunsetIso\": "); KrillionJson.appendQuoted(sb, d.sunsetIso)
            sb.append(", \"uvMax\": ").append(d.uvMax).append('}')
        }
        sb.append(']')
        s.airQuality?.let { aq ->
            sb.append(", \"airQuality\": {")
            sb.append("\"europeanAqi\": ").append(aq.europeanAqi)
            sb.append(", \"usAqi\": ").append(aq.usAqi)
            sb.append(", \"pm25\": ").append(aq.pm25)
            sb.append(", \"pm10\": ").append(aq.pm10)
            sb.append(", \"ozone\": ").append(aq.ozone)
            sb.append(", \"no2\": ").append(aq.no2)
            sb.append(", \"grassPollen\": ").append(aq.grassPollen)
            sb.append(", \"birchPollen\": ").append(aq.birchPollen)
            sb.append(", \"ragweedPollen\": ").append(aq.ragweedPollen)
            sb.append('}')
        }
        sb.append('}')
    }

    fun decodeDatabase(raw: String): WeatherDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val unitsMap = root["units"] as? Map<*, *>
            val units = WeatherUnits(
                useFahrenheit = (unitsMap?.get("useFahrenheit") as? Boolean) ?: false,
                windUnit = runCatching {
                    WindUnit.valueOf((unitsMap?.get("windUnit") as? String).orEmpty())
                }.getOrDefault(WindUnit.KMH),
                pressureUnit = runCatching {
                    PressureUnit.valueOf((unitsMap?.get("pressureUnit") as? String).orEmpty())
                }.getOrDefault(PressureUnit.HPA),
            )
            val filters = KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty {
                defaultWeatherFilters()
            }
            val parsedBlocks = (root["blocks"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = runCatching { WeatherBlockId.valueOf((obj["id"] as? String).orEmpty()) }.getOrNull()
                    ?: return@mapNotNull null
                WeatherBlockConfig(id = id, enabled = (obj["enabled"] as? Boolean) ?: true)
            }.orEmpty()
            val blocks = if (parsedBlocks.isEmpty()) defaultWeatherBlocks() else {
                val missing = WeatherBlockId.entries.filter { id -> parsedBlocks.none { it.id == id } }
                    .map { WeatherBlockConfig(id = it, enabled = true) }
                parsedBlocks + missing
            }
            val locations = (root["locations"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = (obj["name"] as? String).orEmpty()
                val country = (obj["country"] as? String).orEmpty()
                val lat = (obj["latitude"] as? Number)?.toDouble() ?: 0.0
                val lon = (obj["longitude"] as? Number)?.toDouble() ?: 0.0
                val tags = (obj["tags"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                val snap = (obj["cachedForecast"] as? Map<*, *>)?.let(::decodeSnapshot)
                WeatherLocation(id, name, country, lat, lon, tags, snap)
            }.orEmpty().ifEmpty { defaultWeatherLocations() }
            val selectedId = (root["selectedLocationId"] as? String)
                ?.takeIf { id -> locations.any { it.id == id } }
                ?: locations.first().id
            WeatherDatabase(locations, selectedId, filters, blocks, units)
        }.getOrNull()
    }

    private fun decodeSnapshot(map: Map<*, *>): WeatherForecastSnapshot {
        val hourly = (map["hourly"] as? List<*>)?.mapNotNull { item ->
            val o = item as? Map<*, *> ?: return@mapNotNull null
            HourlyForecastPoint(
                timeIso = (o["timeIso"] as? String).orEmpty(),
                tempC = asFloat(o["tempC"]),
                precipProbPct = asInt(o["precipProbPct"]),
                weatherCode = asInt(o["weatherCode"]),
                uvIndex = asFloat(o["uvIndex"]),
                windKmh = asFloat(o["windKmh"]),
                dewPointC = asFloat(o["dewPointC"]),
            )
        }.orEmpty()
        val daily = (map["daily"] as? List<*>)?.mapNotNull { item ->
            val o = item as? Map<*, *> ?: return@mapNotNull null
            DailyForecastPoint(
                dateIso = (o["dateIso"] as? String).orEmpty(),
                tempMinC = asFloat(o["tempMinC"]),
                tempMaxC = asFloat(o["tempMaxC"]),
                precipProbMaxPct = asInt(o["precipProbMaxPct"]),
                weatherCode = asInt(o["weatherCode"]),
                sunriseIso = (o["sunriseIso"] as? String).orEmpty(),
                sunsetIso = (o["sunsetIso"] as? String).orEmpty(),
                uvMax = asFloat(o["uvMax"]),
            )
        }.orEmpty()
        val aqMap = map["airQuality"] as? Map<*, *>
        val aq = aqMap?.let {
            AirQualitySnapshot(
                europeanAqi = asInt(it["europeanAqi"]),
                usAqi = asInt(it["usAqi"]),
                pm25 = asFloat(it["pm25"]),
                pm10 = asFloat(it["pm10"]),
                ozone = asFloat(it["ozone"]),
                no2 = asFloat(it["no2"]),
                grassPollen = asFloat(it["grassPollen"]),
                birchPollen = asFloat(it["birchPollen"]),
                ragweedPollen = asFloat(it["ragweedPollen"]),
            )
        }
        return WeatherForecastSnapshot(
            fetchedAtMillis = (map["fetchedAtMillis"] as? Number)?.toLong() ?: 0L,
            currentTempC = asFloat(map["currentTempC"]),
            apparentTempC = asFloat(map["apparentTempC"]),
            humidityPct = asInt(map["humidityPct"]),
            dewPointC = asFloat(map["dewPointC"]),
            pressureHpa = asFloat(map["pressureHpa"]),
            windSpeedKmh = asFloat(map["windSpeedKmh"]),
            windDirDeg = asInt(map["windDirDeg"]),
            windGustsKmh = asFloat(map["windGustsKmh"]),
            cloudCoverPct = asInt(map["cloudCoverPct"]),
            weatherCode = asInt(map["weatherCode"]),
            uvIndex = asFloat(map["uvIndex"]),
            isDay = (map["isDay"] as? Boolean) ?: true,
            hourly = hourly,
            daily = daily,
            airQuality = aq,
        )
    }

    /**
     * Faz parsing da resposta JSON do endpoint `/v1/forecast` do Open-Meteo.
     */
    fun parseOpenMeteoForecast(
        rawJson: String,
        fetchedAtMillis: Long = System.currentTimeMillis(),
        airQuality: AirQualitySnapshot? = null,
    ): WeatherForecastSnapshot? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val current = root["current"] as? Map<*, *> ?: return null

        val hourlyMap = root["hourly"] as? Map<*, *>
        val hTimes = hourlyMap?.get("time") as? List<*> ?: emptyList<Any?>()
        val hTemps = hourlyMap?.get("temperature_2m") as? List<*> ?: emptyList<Any?>()
        val hPrecip = hourlyMap?.get("precipitation_probability") as? List<*> ?: emptyList<Any?>()
        val hCodes = hourlyMap?.get("weather_code") as? List<*> ?: emptyList<Any?>()
        val hUv = hourlyMap?.get("uv_index") as? List<*> ?: emptyList<Any?>()
        val hWind = hourlyMap?.get("wind_speed_10m") as? List<*> ?: emptyList<Any?>()
        val hDew = hourlyMap?.get("dew_point_2m") as? List<*> ?: emptyList<Any?>()

        val currentTimeIso = (current["time"] as? String).orEmpty()
        val startIndex = if (currentTimeIso.isNotBlank()) {
            hTimes.indexOfFirst { (it as? String).orEmpty() >= currentTimeIso.take(13) }.coerceAtLeast(0)
        } else {
            0
        }
        val hourly = mutableListOf<HourlyForecastPoint>()
        for (i in startIndex until minOf(startIndex + 24, hTimes.size)) {
            hourly += HourlyForecastPoint(
                timeIso = (hTimes.getOrNull(i) as? String).orEmpty(),
                tempC = asFloat(hTemps.getOrNull(i)),
                precipProbPct = asInt(hPrecip.getOrNull(i)),
                weatherCode = asInt(hCodes.getOrNull(i)),
                uvIndex = asFloat(hUv.getOrNull(i)),
                windKmh = asFloat(hWind.getOrNull(i)),
                dewPointC = asFloat(hDew.getOrNull(i)),
            )
        }

        val dailyMap = root["daily"] as? Map<*, *>
        val dDates = dailyMap?.get("time") as? List<*> ?: emptyList<Any?>()
        val dCodes = dailyMap?.get("weather_code") as? List<*> ?: emptyList<Any?>()
        val dMax = dailyMap?.get("temperature_2m_max") as? List<*> ?: emptyList<Any?>()
        val dMin = dailyMap?.get("temperature_2m_min") as? List<*> ?: emptyList<Any?>()
        val dSunrise = dailyMap?.get("sunrise") as? List<*> ?: emptyList<Any?>()
        val dSunset = dailyMap?.get("sunset") as? List<*> ?: emptyList<Any?>()
        val dUvMax = dailyMap?.get("uv_index_max") as? List<*> ?: emptyList<Any?>()
        val dPrecipMax = dailyMap?.get("precipitation_probability_max") as? List<*> ?: emptyList<Any?>()

        val daily = dDates.indices.map { i ->
            DailyForecastPoint(
                dateIso = (dDates.getOrNull(i) as? String).orEmpty(),
                tempMinC = asFloat(dMin.getOrNull(i)),
                tempMaxC = asFloat(dMax.getOrNull(i)),
                precipProbMaxPct = asInt(dPrecipMax.getOrNull(i)),
                weatherCode = asInt(dCodes.getOrNull(i)),
                sunriseIso = (dSunrise.getOrNull(i) as? String).orEmpty(),
                sunsetIso = (dSunset.getOrNull(i) as? String).orEmpty(),
                uvMax = asFloat(dUvMax.getOrNull(i)),
            )
        }

        val tempC = asFloat(current["temperature_2m"])
        val hum = asInt(current["relative_humidity_2m"])
        val dewC = hourly.firstOrNull()?.dewPointC?.takeIf { it != 0f }
            ?: WeatherAstronomyEngine.computeDewPointC(tempC, hum)
        val uvNow = hourly.firstOrNull()?.uvIndex ?: daily.firstOrNull()?.uvMax ?: 0f

        return WeatherForecastSnapshot(
            fetchedAtMillis = fetchedAtMillis,
            currentTempC = tempC,
            apparentTempC = asFloat(current["apparent_temperature"], tempC),
            humidityPct = hum,
            dewPointC = dewC,
            pressureHpa = asFloat(current["surface_pressure"], 1013f),
            windSpeedKmh = asFloat(current["wind_speed_10m"]),
            windDirDeg = asInt(current["wind_direction_10m"]),
            windGustsKmh = asFloat(current["wind_gusts_10m"]),
            cloudCoverPct = asInt(current["cloud_cover"]),
            weatherCode = asInt(current["weather_code"]),
            uvIndex = uvNow,
            isDay = asInt(current["is_day"], 1) == 1,
            hourly = hourly,
            daily = daily,
            airQuality = airQuality,
        )
    }

    fun parseOpenMeteoAirQuality(rawJson: String): AirQualitySnapshot? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val current = root["current"] as? Map<*, *> ?: return null
        return AirQualitySnapshot(
            europeanAqi = asInt(current["european_aqi"]),
            usAqi = asInt(current["us_aqi"]),
            pm25 = asFloat(current["pm2_5"]),
            pm10 = asFloat(current["pm10"]),
            ozone = asFloat(current["ozone"]),
            no2 = asFloat(current["nitrogen_dioxide"]),
            grassPollen = asFloat(current["grass_pollen"]),
            birchPollen = asFloat(current["birch_pollen"]),
            ragweedPollen = asFloat(current["ragweed_pollen"]),
        )
    }

    fun parseOpenMeteoGeocoding(rawJson: String): List<GeocodingCandidate> {
        val root = KrillionJson.parseObject(rawJson) ?: return emptyList()
        val results = root["results"] as? List<*> ?: return emptyList()
        return results.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val name = (obj["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            GeocodingCandidate(
                name = name,
                admin1 = (obj["admin1"] as? String).orEmpty(),
                country = (obj["country"] as? String).orEmpty(),
                latitude = (obj["latitude"] as? Number)?.toDouble() ?: return@mapNotNull null,
                longitude = (obj["longitude"] as? Number)?.toDouble() ?: return@mapNotNull null,
            )
        }
    }

    private fun asFloat(raw: Any?, fallback: Float = 0f): Float =
        (raw as? Number)?.toFloat() ?: fallback

    private fun asInt(raw: Any?, fallback: Int = 0): Int =
        (raw as? Number)?.toDouble()?.roundToInt() ?: fallback
}
