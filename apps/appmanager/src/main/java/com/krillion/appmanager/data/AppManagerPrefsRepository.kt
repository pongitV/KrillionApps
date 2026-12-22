package com.krillion.appmanager.data

import android.content.Context
import com.krillion.appmanager.model.defaultAppManagerFilters
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório local em JSON para filtros editáveis e histórico de fila no Krillion App Manager.
 */
class AppManagerPrefsRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_appmanager_prefs.json")
    private val _filters = MutableStateFlow(loadFilters())
    val filters: StateFlow<List<KrillionFilterItem>> = _filters.asStateFlow()

    fun addFilter(label: String, rule: String) {
        saveAndEmit(KrillionFilterMutations.addFilter(_filters.value, label, rule))
    }

    fun updateFilter(id: String, label: String, rule: String) {
        saveAndEmit(KrillionFilterMutations.updateFilter(_filters.value, id, label, rule))
    }

    fun deleteFilter(id: String) {
        saveAndEmit(KrillionFilterMutations.deleteFilter(_filters.value, id))
    }

    fun moveFilter(id: String, delta: Int) {
        saveAndEmit(KrillionFilterMutations.moveFilter(_filters.value, id, delta))
    }

    fun resetDefaults() {
        saveAndEmit(defaultAppManagerFilters())
    }

    private fun saveAndEmit(next: List<KrillionFilterItem>) {
        _filters.value = next
        val json = buildString {
            append("{\n  \"filters\": ")
            KrillionFilterJson.appendFilterList(this, next)
            append("\n}")
        }
        AtomicFileStore.writeTextAtomic(file, json)
    }

    private fun loadFilters(): List<KrillionFilterItem> {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        if (raw.isBlank()) return defaultAppManagerFilters()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return defaultAppManagerFilters()
            KrillionFilterJson.parseFilterList(root["filters"]).ifEmpty { defaultAppManagerFilters() }
        }.getOrElse { defaultAppManagerFilters() }
    }
}
