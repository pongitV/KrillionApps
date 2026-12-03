package com.krillion.core.common

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "krillion_theme_prefs",
)

/**
 * Local user preferences for Material 3 appearance and language.
 */
data class ThemePreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val language: AppLanguage = AppLanguage.EN_US,
)

/**
 * Persists and exposes [ThemePreferences] locally via Preferences DataStore.
 */
class ThemePreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val LANGUAGE = stringPreferencesKey("app_language")
    }

    val themePreferences: Flow<ThemePreferences> = context.themeDataStore.data.map { prefs ->
        val rawMode = prefs[Keys.THEME_MODE]
        val mode = when (rawMode) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK", "AMOLED", "SYSTEM", null -> ThemeMode.DARK
            else -> ThemeMode.DARK
        }
        val dynamic = prefs[Keys.DYNAMIC_COLOR] ?: false
        val language = AppLanguage.fromTag(prefs[Keys.LANGUAGE])
        ThemePreferences(
            themeMode = mode,
            dynamicColor = dynamic,
            language = language,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.tag
        }
    }
}
