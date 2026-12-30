package com.krillion.reader

import android.app.Application
import android.content.Context
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.FullTypeReference

/**
 * Application do Krillion Reader que inicializa o contêiner Injekt exigido pelas
 * extensões compatíveis com Mihon/Komikku/Keiyoushi.
 */
class ReaderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val appContext = applicationContext
        KrillionShizukuBridge.init(appContext)
        val networkHelper = NetworkHelper(appContext)
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            isLenient = true
        }
        Injekt.addSingleton(object : FullTypeReference<Application>() {}, this)
        Injekt.addSingleton(object : FullTypeReference<Context>() {}, appContext)
        Injekt.addSingleton(object : FullTypeReference<NetworkHelper>() {}, networkHelper)
        Injekt.addSingleton(object : FullTypeReference<Json>() {}, json)
    }
}
