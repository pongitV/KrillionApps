package com.krillion.manager.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionJson
import com.krillion.manager.model.AppCategory
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Filtros padrão editáveis do catálogo no Krillion Manager.
 */
fun defaultManagerFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(
        id = "installed",
        label = "Installed",
        rule = "status:installed",
    ),
    KrillionFilterItem(
        id = "updates",
        label = "Updates",
        rule = "status:updates",
    ),
    KrillionFilterItem(
        id = "media",
        label = "Media",
        rule = "cat:MEDIA",
    ),
    KrillionFilterItem(
        id = "communication",
        label = "Communication",
        rule = "cat:COMMUNICATION",
    ),
    KrillionFilterItem(
        id = "system",
        label = "System",
        rule = "cat:SYSTEM",
    ),
    KrillionFilterItem(
        id = "utilities",
        label = "Utilities",
        rule = "cat:UTIL",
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
            when {
                token == "status:installed" -> isInstalled
                token == "status:not_installed" -> !isInstalled
                token == "status:updates" -> matchedUpdate?.status == AppUpdateStatus.UPDATE_AVAILABLE
                token == "status:offline" -> !spec.requiresNetwork
                token == "status:network" -> spec.requiresNetwork
                token.startsWith("cat:") -> {
                    val cat = token.removePrefix("cat:").trim()
                    spec.category.name.equals(cat, ignoreCase = true) ||
                        (cat == "utilities" && spec.category == AppCategory.UTIL)
                }
                else -> {
                    spec.id.lowercase().contains(token) ||
                        spec.packageName.lowercase().contains(token) ||
                        spec.category.name.lowercase().contains(token)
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
            parsed.ifEmpty { defaultManagerFilters() }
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
