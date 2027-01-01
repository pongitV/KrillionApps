package com.krillion.reader

import android.app.Application
import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.FullTypeReference
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReaderCrashLog {
    private const val FILE_NAME = "last_crash.txt"

    fun write(context: Context, throwable: Throwable) {
        runCatching {
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val content = buildString {
                appendLine("Time: $ts")
                appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine(throwable.stackTraceToString().take(8000))
            }
            AtomicFileStore.writeTextAtomic(File(context.filesDir, FILE_NAME), content)
        }
    }

    fun read(context: Context): String? =
        AtomicFileStore.readTextOrNull(File(context.filesDir, FILE_NAME))?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }
}

/**
 * Application do Krillion Reader que inicializa o contêiner Injekt exigido pelas
 * extensões compatíveis com Mihon/Komikku/Keiyoushi e grava log local de falha inesperada.
 */
class ReaderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val appContext = applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            ReaderCrashLog.write(appContext, throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        KrillionShizukuBridge.init(appContext)
        val networkHelper = NetworkHelper(appContext)
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            isLenient = true
        }
        Injekt.addSingleton(object : FullTypeReference<eu.kanade.tachiyomi.AppInfo>() {}, eu.kanade.tachiyomi.AppInfo)
        Injekt.addSingleton(object : FullTypeReference<Application>() {}, this)
        Injekt.addSingleton(object : FullTypeReference<Context>() {}, appContext)
        Injekt.addSingleton(object : FullTypeReference<NetworkHelper>() {}, networkHelper)
        Injekt.addSingleton(object : FullTypeReference<Json>() {}, json)
    }
}
