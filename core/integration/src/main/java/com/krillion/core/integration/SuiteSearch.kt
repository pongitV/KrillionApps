package com.krillion.core.integration

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.krillion.core.designsystem.locale.appString
import java.io.File
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val LAUNCHER = "com.krillion.launcher"
private fun Context.settings() = getSharedPreferences("launcher_search", Context.MODE_PRIVATE)
private fun Context.signed(name: String) = packageManager.checkSignatures(packageName, name) == PackageManager.SIGNATURE_MATCH
private val accents = Regex("\\p{M}+")
private fun String.foldText() = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(accents, "")

@Composable
fun SearchPermission() {
    val prefs = LocalContext.current.settings()
    var allowed by remember { mutableStateOf(prefs.getBoolean("titles", false)) }
    FilterChip(allowed, {
        allowed = !allowed
        prefs.edit().putBoolean("titles", allowed).apply()
    }, label = { Text(appString(R.string.launcher_opt_in)) })
}

abstract class TitleProvider : ContentProvider() {
    abstract fun titles(files: File): Sequence<Pair<String, String>>
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val c = requireNotNull(context)
        if (callingPackage != LAUNCHER || !c.signed(LAUNCHER)) throw SecurityException()
        val result = MatrixCursor(arrayOf("id", "title"))
        val term = selectionArgs?.singleOrNull()?.trim().orEmpty()
        if (term.length !in 2..100 || !c.settings().getBoolean("titles", false)) return result
        val needle = term.foldText()
        runCatching {
            titles(c.filesDir).filter { needle in it.second.foldText() }.take(8)
                .forEach { (id, title) -> result.addRow(arrayOf(id, title.take(180))) }
        }
        return result
    }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
}

data class SuiteResult(val pkg: String, val id: String, val title: String) {
    fun open(context: Context) {
        if (!context.signed(pkg)) return
        val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        launch.putExtra(if (pkg.endsWith(".notes")) "open_note" else "com.krillion.tasks.EXTRA_OPEN_TASK_ID", id)
        runCatching { context.startActivity(launch) }
    }
}

suspend fun searchSuite(context: Context, term: String): List<SuiteResult> = withContext(Dispatchers.IO) {
    if (term.length !in 2..100) return@withContext emptyList()
    buildList {
        for (pkg in listOf("com.krillion.notes", "com.krillion.tasks")) {
            if (!context.signed(pkg)) continue
            runCatching {
                context.contentResolver.query(Uri.parse("content://$pkg.titles"), null, null, arrayOf(term), null)?.use {
                    while (it.moveToNext()) add(SuiteResult(pkg, it.getString(0), it.getString(1)))
                }
            }
        }
    }
}
