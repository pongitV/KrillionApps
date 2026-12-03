package com.krillion.calculator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.calculatorHistoryStore: DataStore<Preferences> by preferencesDataStore(
    name = "krillion_calculator_history",
)

data class HistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val isSymbolic: Boolean,
)

class HistoryRepository(
    private val context: Context,
) {
    private object Keys {
        val ENTRIES = stringPreferencesKey("history_entries_json")
    }

    val history: Flow<List<HistoryEntry>> = context.calculatorHistoryStore.data.map { prefs ->
        parseEntries(prefs[Keys.ENTRIES])
    }

    suspend fun addEntry(
        expression: String,
        result: String,
        isSymbolic: Boolean,
    ): HistoryEntry {
        val cleanExpr = expression.trim()
        val newEntry = HistoryEntry(
            id = System.currentTimeMillis(),
            expression = cleanExpr,
            result = result,
            isSymbolic = isSymbolic,
        )
        context.calculatorHistoryStore.edit { prefs ->
            val current = parseEntries(prefs[Keys.ENTRIES]).toMutableList()
            current.removeAll { it.expression == cleanExpr && it.result == result }
            current.add(0, newEntry)
            val trimmed = current.take(MAX_ENTRIES)
            prefs[Keys.ENTRIES] = serializeEntries(trimmed)
        }
        return newEntry
    }

    suspend fun removeEntry(id: Long) {
        context.calculatorHistoryStore.edit { prefs ->
            val filtered = parseEntries(prefs[Keys.ENTRIES]).filterNot { it.id == id }
            prefs[Keys.ENTRIES] = serializeEntries(filtered)
        }
    }

    suspend fun clearAll() {
        context.calculatorHistoryStore.edit { prefs ->
            prefs[Keys.ENTRIES] = "[]"
        }
    }

    private fun parseEntries(rawJson: String?): List<HistoryEntry> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = obj.getLong("id"),
                            expression = obj.getString("expression"),
                            result = obj.getString("result"),
                            isSymbolic = obj.optBoolean("isSymbolic", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeEntries(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("expression", entry.expression)
                    put("result", entry.result)
                    put("isSymbolic", entry.isSymbolic)
                },
            )
        }
        return array.toString()
    }

    companion object {
        private const val MAX_ENTRIES = 50
    }
}
