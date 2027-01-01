package com.krillion.vpn.data

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable
import com.krillion.vpn.model.VpnConnectionMode
import com.krillion.vpn.model.VpnDatabase
import com.krillion.vpn.model.VpnJsonCodec
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.VpnSecurityConfig
import com.krillion.vpn.model.VpnShieldConfig
import com.krillion.vpn.model.VpnShieldEngine
import com.krillion.vpn.model.WireGuardConfigEngine
import com.wireguard.crypto.KeyPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Base64

@Immutable
data class VpnInstalledApp(
    val packageName: String,
    val label: String,
    val uid: Int,
    val system: Boolean = false,
)

/**
 * Repository for Krillion VPN profiles, Shield rules, Split Tunneling, and Firewall lists,
 * backed by [VpnSecretVault] (Android Keystore AES-256-GCM).
 */
class VpnRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val vault = VpnSecretVault(appContext)
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<VpnDatabase> = _database.asStateFlow()

    val isVaultHardwareEncrypted: Boolean
        get() = vault.isHardwareEncrypted

    private fun loadInitial(): VpnDatabase {
        val raw = vault.read() ?: return VpnDatabase()
        return VpnJsonCodec.decode(raw) ?: VpnDatabase()
    }

    private fun update(transform: (VpnDatabase) -> VpnDatabase) {
        val next = transform(_database.value)
        _database.value = next
        vault.write(VpnJsonCodec.encode(next, includeSecrets = true))
    }

    fun setActiveMode(mode: VpnConnectionMode) = update { it.copy(activeMode = mode) }

    fun selectProfile(profileId: String) = update { it.copy(selectedProfileId = profileId) }

    fun upsertProfile(profile: VpnProfile) = update { db ->
        val exists = db.profiles.any { it.id == profile.id }
        val nextProfiles = if (exists) {
            db.profiles.map { if (it.id == profile.id) profile else it }
        } else {
            db.profiles + profile
        }
        db.copy(
            profiles = nextProfiles,
            selectedProfileId = db.selectedProfileId ?: profile.id,
        )
    }

    fun deleteProfile(profileId: String) = update { db ->
        val remaining = db.profiles.filterNot { it.id == profileId }
        val nextSelected = if (db.selectedProfileId == profileId) remaining.firstOrNull()?.id else db.selectedProfileId
        db.copy(profiles = remaining, selectedProfileId = nextSelected)
    }

    fun toggleFavorite(profileId: String) = update { db ->
        db.copy(
            profiles = db.profiles.map { p ->
                if (p.id == profileId) p.copy(isFavorite = !p.isFavorite) else p
            },
        )
    }

    fun importWgQuick(raw: String, fallbackName: String): VpnProfile? {
        val parsed = WireGuardConfigEngine.parseWgQuick(raw, fallbackName) ?: return null
        upsertProfile(parsed)
        return parsed
    }

    fun updateShield(transform: (VpnShieldConfig) -> VpnShieldConfig) = update { db ->
        db.copy(shield = transform(db.shield))
    }

    fun addBlockedDomain(raw: String) = update { db ->
        val domain = VpnShieldEngine.normalizeDomain(raw)
        if (domain.isEmpty()) return@update db
        db.copy(
            shield = db.shield.copy(
                customBlockedDomains = (db.shield.customBlockedDomains + domain).distinct().sorted(),
                customAllowedDomains = db.shield.customAllowedDomains.filterNot { it == domain },
            ),
        )
    }

    fun removeBlockedDomain(domain: String) = update { db ->
        db.copy(
            shield = db.shield.copy(
                customBlockedDomains = db.shield.customBlockedDomains.filterNot { it == domain },
            ),
        )
    }

    fun addAllowedDomain(raw: String) = update { db ->
        val domain = VpnShieldEngine.normalizeDomain(raw)
        if (domain.isEmpty()) return@update db
        db.copy(
            shield = db.shield.copy(
                customAllowedDomains = (db.shield.customAllowedDomains + domain).distinct().sorted(),
                customBlockedDomains = db.shield.customBlockedDomains.filterNot { it == domain },
            ),
        )
    }

    fun removeAllowedDomain(domain: String) = update { db ->
        db.copy(
            shield = db.shield.copy(
                customAllowedDomains = db.shield.customAllowedDomains.filterNot { it == domain },
            ),
        )
    }

    fun updateSecurity(transform: (VpnSecurityConfig) -> VpnSecurityConfig) = update { db ->
        db.copy(security = transform(db.security))
    }

    fun toggleSplitTunnelApp(packageName: String) = update { db ->
        val current = db.security.splitTunnelPackages
        val next = if (packageName in current) current - packageName else current + packageName
        db.copy(security = db.security.copy(splitTunnelPackages = next.sorted()))
    }

    fun toggleFirewallBlockedApp(packageName: String) = update { db ->
        val current = db.security.firewallBlockedPackages
        val next = if (packageName in current) current - packageName else current + packageName
        db.copy(security = db.security.copy(firewallBlockedPackages = next.sorted()))
    }

    fun exportSanitizedJson(): String = VpnJsonCodec.encode(_database.value, includeSecrets = false)

    fun importBackupJson(raw: String): Boolean {
        val parsed = VpnJsonCodec.decode(raw) ?: return false
        val existingById = _database.value.profiles.associateBy { it.id }
        val mergedProfiles = parsed.profiles.map { incoming ->
            val prev = existingById[incoming.id]
            incoming.copy(
                privateKey = incoming.privateKey.ifBlank { prev?.privateKey.orEmpty() },
                presharedKey = incoming.presharedKey.ifBlank { prev?.presharedKey.orEmpty() },
            )
        }
        val merged = parsed.copy(
            profiles = if (mergedProfiles.isNotEmpty()) mergedProfiles else _database.value.profiles,
            selectedProfileId = parsed.selectedProfileId ?: mergedProfiles.firstOrNull()?.id,
        )
        _database.value = merged
        vault.write(VpnJsonCodec.encode(merged, includeSecrets = true))
        return true
    }

    fun generateKeyPairBase64(): Pair<String, String> {
        val kp = KeyPair()
        return kp.privateKey.toBase64() to kp.publicKey.toBase64()
    }

    fun generatePresharedKeyBase64(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    suspend fun loadInstalledApps(): List<VpnInstalledApp> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val ownPkg = appContext.packageName
        runCatching {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { it.packageName != ownPkg && it.uid >= 10000 && pm.checkPermission(android.Manifest.permission.INTERNET, it.packageName) == PackageManager.PERMISSION_GRANTED }
                .map { info ->
                    VpnInstalledApp(
                        packageName = info.packageName,
                        uid = info.uid,
                        system = info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0,
                        label = pm.getApplicationLabel(info).toString().ifBlank { info.packageName },
                    )
                }
                .sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    companion object {
        @Volatile
        private var instance: VpnRepository? = null

        fun getInstance(context: Context): VpnRepository =
            instance ?: synchronized(this) {
                instance ?: VpnRepository(context.applicationContext).also { instance = it }
            }
    }
}
