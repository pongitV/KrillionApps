package com.krillion.core.common

import android.content.Context
import android.content.SharedPreferences

/**
 * Configuração persistida de visualização (lista/grade, colunas, ordenação e aba ativa)
 * compartilhada por todos os aplicativos da suíte Krillion.
 */
data class KrillionViewPrefs(
    val selectedTabName: String? = null,
    val selectedFilterId: String? = null,
    val isGrid: Boolean = false,
    val gridColumns: Int = 2,
    val sortField: String = "DEFAULT",
    val sortAscending: Boolean = true,
)

/**
 * Repositório leve baseado em [SharedPreferences] para restauração síncrona imediata
 * das escolhas do usuário ao reabrir qualquer aplicativo da suíte (zero flash, zero rede).
 */
class KrillionViewPrefsRepository(
    context: Context,
    appKey: String,
) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        "krillion_view_prefs_$appKey",
        Context.MODE_PRIVATE,
    )

    fun load(): KrillionViewPrefs = KrillionViewPrefs(
        selectedTabName = prefs.getString(KEY_TAB, null),
        selectedFilterId = prefs.getString(KEY_FILTER_ID, null),
        isGrid = prefs.getBoolean(KEY_IS_GRID, false),
        gridColumns = prefs.getInt(KEY_GRID_COLUMNS, 2).coerceIn(1, 6),
        sortField = prefs.getString(KEY_SORT_FIELD, "DEFAULT") ?: "DEFAULT",
        sortAscending = prefs.getBoolean(KEY_SORT_ASC, true),
    )

    fun saveTab(tabName: String) {
        prefs.edit().putString(KEY_TAB, tabName).apply()
    }

    fun saveFilterId(filterId: String?) {
        prefs.edit().apply {
            if (filterId == null) remove(KEY_FILTER_ID) else putString(KEY_FILTER_ID, filterId)
        }.apply()
    }

    fun saveGridSort(isGrid: Boolean, gridColumns: Int, sortField: String, sortAscending: Boolean) {
        prefs.edit()
            .putBoolean(KEY_IS_GRID, isGrid)
            .putInt(KEY_GRID_COLUMNS, gridColumns.coerceIn(1, 6))
            .putString(KEY_SORT_FIELD, sortField)
            .putBoolean(KEY_SORT_ASC, sortAscending)
            .apply()
    }

    fun getString(key: String, default: String = ""): String =
        prefs.getString("custom_$key", default) ?: default

    fun putString(key: String, value: String) {
        prefs.edit().putString("custom_$key", value).apply()
    }

    fun getInt(key: String, default: Int = 0): Int =
        prefs.getInt("custom_$key", default)

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt("custom_$key", value).apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        prefs.getBoolean("custom_$key", default)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean("custom_$key", value).apply()
    }

    private companion object {
        const val KEY_TAB = "selected_tab"
        const val KEY_FILTER_ID = "selected_filter_id"
        const val KEY_IS_GRID = "is_grid"
        const val KEY_GRID_COLUMNS = "grid_columns"
        const val KEY_SORT_FIELD = "sort_field"
        const val KEY_SORT_ASC = "sort_asc"
    }
}
