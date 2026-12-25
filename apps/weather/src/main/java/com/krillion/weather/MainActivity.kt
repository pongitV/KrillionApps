package com.krillion.weather

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState

/**
 * Activity principal do Krillion Weather delegando estado e coroutines ao [WeatherViewModel].
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val vm: WeatherViewModel = viewModel()
        val repository = vm.repository
        val db by vm.database.collectAsStateWithLifecycle()
        val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(WeatherTab.FORECAST) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showSearchDialog by rememberSaveable { mutableStateOf(false) }
        var showCoordsDialog by rememberSaveable { mutableStateOf(false) }

        val activeLocation = remember(db.locations, db.selectedLocationId) {
            db.locations.firstOrNull { it.id == db.selectedLocationId } ?: db.locations.first()
        }

        LaunchedEffect(activeLocation.id) {
            vm.refreshIfMissing(activeLocation.id, activeLocation.latitude, activeLocation.longitude)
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
                    vm.refreshForecast(
                        locationId = activeLocation.id,
                        latitude = activeLocation.latitude,
                        longitude = activeLocation.longitude,
                        onFeedback = onFeedback,
                    )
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
