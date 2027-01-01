package com.krillion.reader

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.os.Build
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

    @Volatile var chapterStage: String? = null

    fun write(context: Context, throwable: Throwable) {
        runCatching {
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val content = buildString {
                appendLine("Time: $ts")
                appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Android API: ${Build.VERSION.SDK_INT}")
                chapterStage?.let { appendLine("Chapter: $it") }
                appendLine(throwable.stackTraceToString().take(8000))
            }
            AtomicFileStore.writeTextAtomic(File(context.filesDir, FILE_NAME), content)
        }
    }

    fun read(context: Context): String? =
        AtomicFileStore.readTextOrNull(File(context.filesDir, FILE_NAME))?.takeIf { it.isNotBlank() }

    // Native failures and low-memory kills can bypass the Java exception handler.
    fun pending(context: Context): String? = runCatching {
        val file = File(context.filesDir, FILE_NAME)
        val preferences = context.getSharedPreferences("reader_diagnostics", Context.MODE_PRIVATE)
        val seen = preferences.getLong("seen", 0L)
        var timestamp = file.lastModified()
        var report = read(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val exit = runCatching {
                context.getSystemService(ActivityManager::class.java)
                    ?.getHistoricalProcessExitReasons(null, 0, 1)?.firstOrNull()
            }.getOrNull()
            if (exit != null && exit.timestamp > seen && exit.timestamp > timestamp) {
                val reason = when (exit.reason) {
                    ApplicationExitInfo.REASON_CRASH -> "Java crash"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
                    ApplicationExitInfo.REASON_ANR -> "ANR"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "Low memory"
                    else -> null
                }
                if (reason != null) {
                    val stack = report?.takeIf { exit.timestamp - timestamp < 10_000L }
                    report = "Android API ${Build.VERSION.SDK_INT} · $reason · ${Date(exit.timestamp)}\n" +
                        (stack ?: "Status ${exit.status}, PSS ${exit.pss} KB")
                    timestamp = exit.timestamp
                }
            }
        }
        if (timestamp <= seen || report == null) return null
        preferences.edit().putLong("seen", timestamp).apply()
        report
    }.getOrNull()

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
