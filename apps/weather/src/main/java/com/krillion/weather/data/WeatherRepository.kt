package com.krillion.weather.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.weather.model.PressureUnit
import com.krillion.weather.model.WeatherBlockConfig
import com.krillion.weather.model.WeatherBlockId
import com.krillion.weather.model.WeatherDatabase
import com.krillion.weather.model.WeatherForecastSnapshot
import com.krillion.weather.model.WeatherJsonCodec
import com.krillion.weather.model.WeatherLocation
import com.krillion.weather.model.WindUnit
import com.krillion.weather.model.defaultWeatherBlocks
import com.krillion.weather.model.defaultWeatherFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Repositório offline para cidades, previsões em cache, blocos modulares e filtros editáveis.
 */
class WeatherRepository(private val appContext: Context) {
    private val file = appContext.filesDir.resolve("krillion_weather_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<WeatherDatabase> = _database.asStateFlow()

    fun selectLocation(id: String) {
        update { it.copy(selectedLocationId = id) }
        runCatching { com.krillion.weather.widget.WeatherWidgetUpdater.requestUpdateAll(appContext) }
    }

    fun addLocation(name: String, country: String, lat: Double, lon: Double, tags: List<String> = emptyList()) {
        val loc = WeatherLocation(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            country = country.trim(),
            latitude = lat,
            longitude = lon,
            tags = tags,
        )
        update { db ->
            db.copy(
                locations = db.locations + loc,
                selectedLocationId = loc.id,
            )
        }
    }

    fun updateLocationTags(id: String, tags: List<String>) {
        update { db ->
            db.copy(
                locations = db.locations.map { loc ->
                    if (loc.id == id) loc.copy(tags = tags.distinct()) else loc
                },
            )
        }
    }

    fun deleteLocation(id: String) {
        update { db ->
            if (db.locations.size <= 1) return@update db
            val remaining = db.locations.filterNot { it.id == id }
            val nextSelected = if (db.selectedLocationId == id) remaining.first().id else db.selectedLocationId
            db.copy(locations = remaining, selectedLocationId = nextSelected)
        }
    }

    fun saveForecast(locationId: String, snapshot: WeatherForecastSnapshot) {
        update { db ->
            db.copy(
                locations = db.locations.map { loc ->
                    if (loc.id == locationId) loc.copy(cachedForecast = snapshot) else loc
                },
            )
        }
        runCatching { com.krillion.weather.widget.WeatherWidgetProvider.requestUpdate(appContext) }
    }

    fun addFilter(label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    fun deleteFilter(id: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    fun moveFilter(id: String, delta: Int) {
        update { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    fun resetFilters() {
        update { db -> db.copy(filters = defaultWeatherFilters()) }
    }

    fun toggleBlock(id: WeatherBlockId) {
        update { db ->
            db.copy(
                blocks = db.blocks.map { block ->
                    if (block.id == id) block.copy(enabled = !block.enabled) else block
                },
            )
        }
    }

    fun moveBlock(id: WeatherBlockId, delta: Int) {
        update { db ->
            val list = db.blocks.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return@update db
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@update db
            val item = list.removeAt(idx)
            list.add(target, item)
            db.copy(blocks = list)
        }
    }

    fun resetBlocks() {
        update { db -> db.copy(blocks = defaultWeatherBlocks()) }
    }

    fun setFahrenheit(useFahrenheit: Boolean) {
        update { db -> db.copy(units = db.units.copy(useFahrenheit = useFahrenheit)) }
        runCatching { com.krillion.weather.widget.WeatherWidgetUpdater.requestUpdateAll(appContext) }
    }

    fun setWindUnit(unit: WindUnit) {
        update { db -> db.copy(units = db.units.copy(windUnit = unit)) }
        runCatching { com.krillion.weather.widget.WeatherWidgetUpdater.requestUpdateAll(appContext) }
    }

    fun setPressureUnit(unit: PressureUnit) {
        update { db -> db.copy(units = db.units.copy(pressureUnit = unit)) }
        runCatching { com.krillion.weather.widget.WeatherWidgetUpdater.requestUpdateAll(appContext) }
    }

    fun reloadFromDisk() {
        _database.value = loadInitial()
    }

    fun exportJson(): String = WeatherJsonCodec.encodeDatabase(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = WeatherJsonCodec.decodeDatabase(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, WeatherJsonCodec.encodeDatabase(parsed))
        return true
    }

    private fun update(transform: (WeatherDatabase) -> WeatherDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, WeatherJsonCodec.encodeDatabase(next))
    }

    private fun loadInitial(): WeatherDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return WeatherJsonCodec.decodeDatabase(raw) ?: WeatherDatabase()
    }
}
