package com.krillion.manager.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionJson
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val LEGACY_CATEGORY_FILTER_IDS = setOf("media", "communication", "system", "utilities")

/**
 * Filtros padrão editáveis do catálogo no Krillion Manager (apenas por status).
 */
fun defaultManagerFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(
        id = "installed",
        label = "Installed",
        rule = "status:installed",
    ),
    KrillionFilterItem(
        id = "not_installed",
        label = "Not installed",
        rule = "status:not_installed",
    ),
    KrillionFilterItem(
        id = "updates",
        label = "Updates",
        rule = "status:updates",
    ),
)

/**
 * Avaliador puro de regras customizadas para filtrar aplicativos do catálogo Krillion.
 */
object ManagerFilterEngine {
    fun matches(
        spec: KrillionAppSpec,
        installed: InstalledAppInfo?,
        matchedUpdate: MatchedAppRelease?,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val isInstalled = installed?.installed == true
        return tokens.any { token ->
            when (token) {
                "status:installed" -> isInstalled
                "status:not_installed" -> !isInstalled
                "status:updates" -> matchedUpdate?.status == AppUpdateStatus.UPDATE_AVAILABLE
                "status:offline" -> !spec.requiresNetwork
                "status:network" -> spec.requiresNetwork
                else -> {
                    spec.id.lowercase().contains(token) ||
                        spec.packageName.lowercase().contains(token)
                }
            }
        }
    }
}

/**
 * Persistência local em JSON para filtros editáveis de catálogo do Krillion Manager.
 */
class ManagerFiltersRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_manager_filters.json")
    private val _filters = MutableStateFlow(loadFilters())
    val filters: StateFlow<List<KrillionFilterItem>> = _filters.asStateFlow()

    fun addFilter(label: String, rule: String) {
        updateAndSave(KrillionFilterMutations.addFilter(_filters.value, label, rule))
    }

    fun updateFilter(id: String, label: String, rule: String) {
        updateAndSave(KrillionFilterMutations.updateFilter(_filters.value, id, label, rule))
    }

    fun deleteFilter(id: String) {
        updateAndSave(KrillionFilterMutations.deleteFilter(_filters.value, id))
    }

    fun moveFilter(id: String, delta: Int) {
        updateAndSave(KrillionFilterMutations.moveFilter(_filters.value, id, delta))
    }

    fun resetDefaults() {
        updateAndSave(defaultManagerFilters())
    }

    private fun updateAndSave(next: List<KrillionFilterItem>) {
        _filters.value = next
        saveFilters(next)
    }

    private fun loadFilters(): List<KrillionFilterItem> {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        if (raw.isBlank()) return defaultManagerFilters()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return defaultManagerFilters()
            val parsed = KrillionFilterJson.parseFilterList(root["filters"])
            // Remove filtros legados de categoria persistidos em versões anteriores
            val cleaned = parsed.filterNot { item ->
                item.id.lowercase() in LEGACY_CATEGORY_FILTER_IDS ||
                    item.rule.trim().lowercase().startsWith("cat:")
            }
            if (cleaned.size != parsed.size && cleaned.isNotEmpty()) {
                saveFilters(cleaned)
            }
            cleaned.ifEmpty { defaultManagerFilters() }
        }.getOrElse { defaultManagerFilters() }
    }

    private fun saveFilters(list: List<KrillionFilterItem>) {
        val json = buildString {
            append("{\n  \"filters\": ")
            KrillionFilterJson.appendFilterList(this, list)
            append("\n}")
        }
        AtomicFileStore.writeTextAtomic(file, json)
    }
}
