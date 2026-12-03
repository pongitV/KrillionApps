package com.krillion.core.common

import android.content.Context
import androidx.core.content.edit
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
        cacheThemeModeSync(context, mode)
        context.themeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        cacheDynamicColorSync(context, enabled)
        context.themeDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.themeDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.tag
        }
    }

    companion object {
        private const val SYNC_PREFS_NAME = "krillion_theme_sync"
        private const val KEY_IS_DARK = "is_dark_theme"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"

        fun isDarkThemeSync(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_IS_DARK, true)

        fun cacheThemeModeSync(context: Context, mode: ThemeMode) {
            context.applicationContext
                .getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    putBoolean(KEY_IS_DARK, mode == ThemeMode.DARK)
                }
        }

        fun isDynamicColorSync(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_DYNAMIC_COLOR, false)

        fun cacheDynamicColorSync(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    putBoolean(KEY_DYNAMIC_COLOR, enabled)
                }
        }
    }
}
