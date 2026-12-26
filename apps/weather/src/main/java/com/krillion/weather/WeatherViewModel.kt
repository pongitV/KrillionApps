package com.krillion.weather

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.weather.data.OpenMeteoClient
import com.krillion.weather.data.WeatherRepository
import com.krillion.weather.model.WeatherDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for Krillion Weather owning repository access and forecast refresh lifecycle.
 */
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    val repository = WeatherRepository(application)
    val database: StateFlow<WeatherDatabase> = repository.database

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun refreshIfMissing(locationId: String, latitude: Double, longitude: Double) {
        repository.reloadFromDisk()
        val loc = database.value.locations.firstOrNull { it.id == locationId } ?: return
        val cached = loc.cachedForecast
        val isStale = cached == null || (System.currentTimeMillis() - cached.fetchedAtMillis > 15 * 60_000L)
        if (!isStale || _isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                OpenMeteoClient.fetchForecast(latitude, longitude)
                    .onSuccess { snap -> repository.saveForecast(locationId, snap) }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshForecast(
        locationId: String,
        latitude: Double,
        longitude: Double,
        onFeedback: (Boolean, String?) -> Unit,
    ) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val res = OpenMeteoClient.fetchForecast(latitude, longitude)
                res.onSuccess { snap ->
                    repository.saveForecast(locationId, snap)
                    onFeedback(true, null)
                }.onFailure { err ->
                    onFeedback(false, err.localizedMessage)
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
