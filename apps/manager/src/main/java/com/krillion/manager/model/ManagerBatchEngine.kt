package com.krillion.manager.model

import com.krillion.manager.data.AppUpdateStatus
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.MatchedAppRelease

enum class BatchOperation {
    INSTALL,
    UPDATE,
    INSTALL_AND_UPDATE,
    UNINSTALL,
}

data class BatchPlan(
    val installTargets: List<MatchedAppRelease>,
    val updateTargets: List<MatchedAppRelease>,
    val uninstallTargets: List<KrillionAppSpec>,
    val skippedSelfUninstall: Boolean,
)

/**
 * Motor puro para planejar operações em lote (instalar, atualizar e desinstalar) no Krillion Manager.
 */
object ManagerBatchEngine {
    private val safePackageRegex = Regex("^[A-Za-z0-9._]+$")

    fun buildBatchPlan(
        selectedIds: Set<String>,
        catalog: List<KrillionAppSpec>,
        installedMap: Map<String, InstalledAppInfo>,
        matchedUpdates: Map<String, MatchedAppRelease>,
    ): BatchPlan {
        val selectedSpecs = catalog.filter { it.id in selectedIds }

        val installTargets = selectedSpecs.mapNotNull { spec ->
            matchedUpdates[spec.id]?.takeIf { it.status == AppUpdateStatus.NOT_INSTALLED_AVAILABLE }
        }

        val updateTargets = selectedSpecs
            .mapNotNull { spec ->
                matchedUpdates[spec.id]?.takeIf { it.status == AppUpdateStatus.UPDATE_AVAILABLE }
            }
            .sortedBy { if (it.appId == "manager") 1 else 0 }

        val uninstallTargets = selectedSpecs.filter { spec ->
            spec.id != "manager" && installedMap[spec.packageName]?.installed == true
        }

        val skippedSelfUninstall = selectedSpecs.any { spec ->
            spec.id == "manager" && installedMap[spec.packageName]?.installed == true
        }

        return BatchPlan(
            installTargets = installTargets,
            updateTargets = updateTargets,
            uninstallTargets = uninstallTargets,
            skippedSelfUninstall = skippedSelfUninstall,
        )
    }

    fun sanitizePackageName(packageName: String): String? {
        val trimmed = packageName.trim()
        return trimmed.takeIf { safePackageRegex.matches(it) }
    }
}
