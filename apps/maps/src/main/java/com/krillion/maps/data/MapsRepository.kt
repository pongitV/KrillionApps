package com.krillion.maps.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.maps.model.MapsDatabase
import com.krillion.maps.model.MapsJsonCodec
import com.krillion.maps.model.MapsSettings
import com.krillion.maps.model.SavedPlace
import com.krillion.maps.model.SearchPlaceResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class MapsRepository private constructor(context: Context) {
    private val dbFile = File(context.applicationContext.filesDir, "maps_db.json")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<MapsDatabase> = _database.asStateFlow()

    private fun loadDatabase(): MapsDatabase {
        if (!dbFile.exists()) return MapsDatabase()
        return runCatching {
            MapsJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: MapsDatabase()
        }.getOrDefault(MapsDatabase())
    }

    private fun save(next: MapsDatabase) {
        _database.value = next
        ioScope.launch {
            runCatching {
                AtomicFileStore.writeTextAtomic(dbFile, MapsJsonCodec.encode(next))
            }
        }
    }

    fun updateSettings(transform: (MapsSettings) -> MapsSettings) {
        val cur = _database.value
        save(cur.copy(settings = transform(cur.settings)))
    }

    fun updateLastCamera(lat: Double, lon: Double, zoom: Double) {
        val cur = _database.value
        save(cur.copy(lastLat = lat, lastLon = lon, lastZoom = zoom))
    }

    fun savePlace(place: SavedPlace) {
        val cur = _database.value
        val dedup = cur.savedPlaces.filterNot {
            kotlin.math.abs(it.lat - place.lat) < 0.0001 && kotlin.math.abs(it.lon - place.lon) < 0.0001
        }
        save(cur.copy(savedPlaces = listOf(place) + dedup))
    }

    fun removePlace(id: String) {
        val cur = _database.value
        save(cur.copy(savedPlaces = cur.savedPlaces.filterNot { it.id == id }))
    }

    fun addRecentSearch(item: SearchPlaceResult) {
        val cur = _database.value
        val dedup = cur.recentSearches.filterNot {
            it.name.equals(item.name, ignoreCase = true) &&
                kotlin.math.abs(it.lat - item.lat) < 0.001
        }
        save(cur.copy(recentSearches = (listOf(item) + dedup).take(20)))
    }

    fun clearRecentSearches() {
        val cur = _database.value
        save(cur.copy(recentSearches = emptyList()))
    }

    fun exportJson(): String = MapsJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val decoded = MapsJsonCodec.decode(raw) ?: return false
        save(decoded)
        return true
    }

    companion object {
        @Volatile
        private var instance: MapsRepository? = null

        fun getInstance(context: Context): MapsRepository =
            instance ?: synchronized(this) {
                instance ?: MapsRepository(context).also { instance = it }
            }
    }
}
