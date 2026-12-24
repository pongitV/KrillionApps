package com.krillion.appmanager.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Filtros padrão editáveis do App Manager para triagem rápida de pacotes.
 */
fun defaultAppManagerFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "user", label = "User", rule = "type:user"),
    KrillionFilterItem(id = "system", label = "System", rule = "type:system"),
    KrillionFilterItem(id = "disabled", label = "Disabled", rule = "state:disabled"),
    KrillionFilterItem(id = "recommended", label = "Debloat", rule = "debloat:recommended"),
    KrillionFilterItem(id = "trackers", label = "Trackers", rule = "trackers:true"),
    KrillionFilterItem(id = "large", label = ">50 MB", rule = "size_mb:>50"),
)

/**
 * Avaliador puro das regras editáveis para aplicativos instalados no aparelho.
 */
object AppManagerFilterEngine {
    fun matches(entry: ManagedAppEntry, filter: KrillionFilterItem): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return tokens.any { token ->
            when {
                token == "type:user" -> !entry.isSystem
                token == "type:system" -> entry.isSystem
                token == "state:enabled" -> entry.isEnabled
                token == "state:disabled" -> !entry.isEnabled
                token == "trackers:true" -> entry.trackers.isNotEmpty()
                token == "trackers:false" -> entry.trackers.isEmpty()
                token.startsWith("debloat:") -> {
                    val wanted = token.removePrefix("debloat:").trim()
                    entry.debloatTier.name.lowercase() == wanted
                }
                token.startsWith("size_mb:>") -> {
                    val mb = token.removePrefix("size_mb:>").toLongOrNull() ?: 0L
                    entry.apkSizeBytes >= mb * 1024L * 1024L
                }
                token.startsWith("target_sdk:<") -> {
                    val sdk = token.removePrefix("target_sdk:<").toIntOrNull() ?: Int.MAX_VALUE
                    entry.targetSdk in 1 until sdk
                }
                token.startsWith("perm:") -> {
                    val p = token.removePrefix("perm:").trim()
                    p.isEmpty() || entry.requestedPermissions.any { it.lowercase().contains(p) }
                }
                else -> {
                    entry.label.lowercase().contains(token) ||
                        entry.packageName.lowercase().contains(token) ||
                        entry.installerPackage.lowercase().contains(token)
                }
            }
        }
    }

    /**
     * Agrupa apps por nome completo da permissão (deduplicando por packageName) para evitar
     * chaves duplicadas em listas Compose quando um app repete permissões ou sufixos iguais.
     */
    fun buildAppOpsPermissionGroups(packages: List<ManagedAppEntry>): List<AppOpsPermissionGroup> {
        val map = LinkedHashMap<String, LinkedHashMap<String, ManagedAppEntry>>()
        packages.forEach { entry ->
            entry.requestedPermissions.forEach { rawPerm ->
                val fullPerm = rawPerm.trim()
                if (fullPerm.isEmpty()) return@forEach
                val appMap = map.getOrPut(fullPerm) { LinkedHashMap() }
                appMap.putIfAbsent(entry.packageName, entry)
            }
        }
        return map.entries.map { (fullPerm, appMap) ->
            AppOpsPermissionGroup(
                fullPermission = fullPerm,
                shortName = fullPerm.substringAfterLast('.').ifBlank { fullPerm },
                apps = appMap.values.sortedBy { it.label.lowercase() },
            )
        }.sortedWith(
            compareByDescending<AppOpsPermissionGroup> { it.apps.size }
                .thenBy { it.shortName.lowercase() }
                .thenBy { it.fullPermission.lowercase() },
        )
    }
}
