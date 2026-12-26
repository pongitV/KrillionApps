package com.krillion.core.common

import android.content.Context
import android.net.Uri
import androidx.core.content.edit

object KrillionSuiteThemeContract {
    const val AUTHORITY = "com.krillion.manager.suite_theme"
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/appearance")
    const val COL_JSON = "json"
    const val COL_UPDATED_AT = "updated_at"
}

/**
 * Cache local e sincronização somente-leitura da aparência global publicada pelo Krillion Manager.
 */
object KrillionSuiteThemeSync {
    private const val PREFS_NAME = "krillion_suite_appearance_cache"
    private const val KEY_JSON = "appearance_json"

    fun loadCachedSync(context: Context): KrillionSuiteAppearance {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
        return KrillionSuiteAppearanceJson.decode(raw)
    }

    fun saveLocalCache(context: Context, appearance: KrillionSuiteAppearance) {
        val encoded = KrillionSuiteAppearanceJson.encode(appearance)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_JSON, encoded)
            }
    }

    /**
     * Consulta o ContentProvider do Krillion Manager (deve ser chamado em `Dispatchers.IO`)
     * e atualiza o cache local quando válido.
     */
    fun fetchFromManagerOrCache(context: Context): KrillionSuiteAppearance {
        val cached = loadCachedSync(context)
        val remoteJson = runCatching {
            context.applicationContext.contentResolver.query(
                KrillionSuiteThemeContract.CONTENT_URI,
                arrayOf(KrillionSuiteThemeContract.COL_JSON, KrillionSuiteThemeContract.COL_UPDATED_AT),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val jsonIdx = cursor.getColumnIndex(KrillionSuiteThemeContract.COL_JSON)
                if (jsonIdx >= 0) cursor.getString(jsonIdx) else null
            }
        }.getOrNull()

        if (remoteJson.isNullOrBlank()) return cached
        val parsed = KrillionSuiteAppearanceJson.decode(remoteJson)
        saveLocalCache(context, parsed)
        return parsed
    }
}
