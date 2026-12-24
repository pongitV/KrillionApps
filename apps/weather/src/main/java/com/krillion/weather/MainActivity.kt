package com.krillion.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.weather.data.OpenMeteoClient
import com.krillion.weather.data.WeatherRepository
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion Weather com consulta Open-Meteo sob demanda e cache local.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { WeatherRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()

        var selectedTab by rememberSaveable { mutableStateOf(WeatherTab.FORECAST) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showSearchDialog by rememberSaveable { mutableStateOf(false) }
        var showCoordsDialog by rememberSaveable { mutableStateOf(false) }
        var isRefreshing by remember { mutableStateOf(false) }

        val activeLocation = remember(db.locations, db.selectedLocationId) {
            db.locations.firstOrNull { it.id == db.selectedLocationId } ?: db.locations.first()
        }

        // Busca inicial discreta caso o local selecionado ainda não possua cache
        LaunchedEffect(activeLocation.id) {
            if (activeLocation.cachedForecast == null && !isRefreshing) {
                isRefreshing = true
                OpenMeteoClient.fetchForecast(activeLocation.latitude, activeLocation.longitude)
                    .onSuccess { snap -> repository.saveForecast(activeLocation.id, snap) }
                isRefreshing = false
            }
        }

        hostContent {
            WeatherApp(
                appState = appState,
                database = db,
                activeLocation = activeLocation,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                showSearchDialog = showSearchDialog,
                onShowSearchDialog = { showSearchDialog = it },
                showCoordsDialog = showCoordsDialog,
                onShowCoordsDialog = { showCoordsDialog = it },
                isRefreshing = isRefreshing,
                onRefreshForecast = { onFeedback ->
                    if (isRefreshing) return@WeatherApp
                    isRefreshing = true
                    scope.launch {
                        val res = OpenMeteoClient.fetchForecast(
                            activeLocation.latitude,
                            activeLocation.longitude,
                        )
                        isRefreshing = false
                        res.onSuccess { snap ->
                            repository.saveForecast(activeLocation.id, snap)
                            onFeedback(true, null)
                        }.onFailure { err ->
                            onFeedback(false, err.localizedMessage)
                        }
                    }
                },
                onSelectLocation = { id ->
                    repository.selectLocation(id)
                    selectedTab = WeatherTab.FORECAST
                },
                onAddLocation = repository::addLocation,
                onUpdateLocationTags = repository::updateLocationTags,
                onDeleteLocation = repository::deleteLocation,
                onCreateFilter = repository::addFilter,
                onUpdateFilter = repository::updateFilter,
                onDeleteFilter = { id ->
                    if (selectedFilterId == id) selectedFilterId = null
                    repository.deleteFilter(id)
                },
                onMoveFilter = repository::moveFilter,
                onResetFilters = {
                    selectedFilterId = null
                    repository.resetFilters()
                },
                onToggleBlock = repository::toggleBlock,
                onMoveBlock = repository::moveBlock,
                onResetBlocks = repository::resetBlocks,
                onSetFahrenheit = repository::setFahrenheit,
                onSetWindUnit = repository::setWindUnit,
                onSetPressureUnit = repository::setPressureUnit,
                onExportJson = repository::exportJson,
                onImportJson = repository::importJson,
            )
        }
    }
}
