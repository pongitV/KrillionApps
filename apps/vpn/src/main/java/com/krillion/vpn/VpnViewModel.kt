package com.krillion.vpn

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krillion.vpn.data.VpnController
import com.krillion.vpn.data.VpnInstalledApp
import com.krillion.vpn.data.VpnRepository
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnDatabase
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.VpnRuntimeStats
import com.krillion.vpn.model.VpnSecurityConfig
import com.krillion.vpn.model.VpnShieldConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VpnViewModel(application: Application) : AndroidViewModel(application) {
    val repository: VpnRepository = VpnRepository.getInstance(application)
    val controller: VpnController = VpnController.getInstance(application)

    val database: StateFlow<VpnDatabase> = repository.database
    val runtimeStats: StateFlow<VpnRuntimeStats> = controller.runtimeStats

    private val _installedApps = MutableStateFlow<List<VpnInstalledApp>>(emptyList())
    val installedApps: StateFlow<List<VpnInstalledApp>> = _installedApps.asStateFlow()

    init {
        viewModelScope.launch {
            _installedApps.value = repository.loadInstalledApps()
        }
    }

    fun prepareVpnIntent(context: Context): Intent? = controller.prepareVpnIntent(context)
    fun setActiveMode(mode: VpnConnectionMode) = repository.setActiveMode(mode)
    fun selectProfile(id: String) = repository.selectProfile(id)
    fun upsertProfile(profile: VpnProfile) = repository.upsertProfile(profile)
    fun deleteProfile(id: String) = repository.deleteProfile(id)
    fun toggleFavorite(id: String) = repository.toggleFavorite(id)
    fun importWgQuick(raw: String, fallbackName: String): VpnProfile? = repository.importWgQuick(raw, fallbackName)
    fun updateShield(transform: (VpnShieldConfig) -> VpnShieldConfig) = repository.updateShield(transform)
    fun addBlockedDomain(domain: String) = repository.addBlockedDomain(domain)
    fun removeBlockedDomain(domain: String) = repository.removeBlockedDomain(domain)
    fun addAllowedDomain(domain: String) = repository.addAllowedDomain(domain)
    fun removeAllowedDomain(domain: String) = repository.removeAllowedDomain(domain)
    fun updateSecurity(transform: (VpnSecurityConfig) -> VpnSecurityConfig) = repository.updateSecurity(transform)
    fun toggleSplitTunnelApp(pkg: String) = repository.toggleSplitTunnelApp(pkg)
    fun toggleFirewallBlockedApp(pkg: String) = repository.toggleFirewallBlockedApp(pkg)
    fun connect(mode: VpnConnectionMode, profile: VpnProfile? = null) = controller.connect(mode, profile)
    fun disconnect() = controller.disconnect()
    fun clearDnsLog() = controller.clearDnsLog()
}
