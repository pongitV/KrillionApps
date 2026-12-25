package com.krillion.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel do Krillion Launcher preservando catálogo de apps e repositório entre recriações.
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    val repository = LauncherRepository(application)
    val database: StateFlow<LauncherDatabase> = repository.database

    private val _installedApps = MutableStateFlow<List<LauncherAppItem>>(emptyList())
    val installedApps: StateFlow<List<LauncherAppItem>> = _installedApps.asStateFlow()

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val loaded = InstalledLauncherAppsLoader.loadLaunchableApps(getApplication())
            _installedApps.value = loaded
            repository.seedInitialHomeIfEmpty(loaded.map { it.packageName })
        }
    }
}
