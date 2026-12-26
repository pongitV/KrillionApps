package com.krillion.manager.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionSuiteAppearanceJson
import com.krillion.core.common.KrillionSuiteThemeContract
import com.krillion.core.common.KrillionSuiteThemeSync
import java.io.File

/**
 * Repositório atômico no Krillion Manager que publica a aparência global para todos os demais apps.
 */
object KrillionSuiteThemeStore {
    private const val FILE_NAME = "suite_appearance.json"

    private fun storeFile(context: Context): File =
        File(context.applicationContext.filesDir, FILE_NAME)

    fun load(context: Context): KrillionSuiteAppearance {
        val raw = AtomicFileStore.readTextOrNull(storeFile(context))
        if (!raw.isNullOrBlank()) {
            return KrillionSuiteAppearanceJson.decode(raw)
        }
        return KrillionSuiteThemeSync.loadCachedSync(context)
    }

    fun save(context: Context, appearance: KrillionSuiteAppearance): KrillionSuiteAppearance {
        val stamped = appearance.copy(updatedAtMillis = System.currentTimeMillis())
        val encoded = KrillionSuiteAppearanceJson.encode(stamped)
        AtomicFileStore.writeTextAtomic(storeFile(context), encoded)
        KrillionSuiteThemeSync.saveLocalCache(context, stamped)
        runCatching {
            context.applicationContext.contentResolver.notifyChange(
                KrillionSuiteThemeContract.CONTENT_URI,
                null,
            )
        }
        return stamped
    }
}

/**
 * ContentProvider somente-leitura expondo a configuração global de aparência aos apps Krillion.
 */
class KrillionSuiteThemeProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val ctx = context ?: return null
        val appearance = KrillionSuiteThemeStore.load(ctx)
        val encoded = KrillionSuiteAppearanceJson.encode(appearance)
        return MatrixCursor(
            arrayOf(
                KrillionSuiteThemeContract.COL_JSON,
                KrillionSuiteThemeContract.COL_UPDATED_AT,
            ),
        ).apply {
            addRow(arrayOf<Any>(encoded, appearance.updatedAtMillis))
        }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.krillion.suite_theme"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
