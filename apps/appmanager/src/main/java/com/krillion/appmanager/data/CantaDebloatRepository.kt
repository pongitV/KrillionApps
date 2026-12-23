package com.krillion.appmanager.data

import android.content.Context
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class CantaPackageEntry(
    val packageName: String,
    val listCategory: String, // Google, OEM, Carrier, Misc, Aosp, Pending
    val removal: String,      // Recommended, Advanced, Expert, Unsafe, Unlisted
    val description: String,
)

/**
 * Cliente opt-in para baixar e fazer cache local da lista oficial de debloat do Canta / UAD-NG
 * diretamente do GitHub (`uad_lists.json`), com fallback offline automático.
 */
object CantaDebloatRepository {
    const val CANTA_UAD_URL =
        "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
    private const val CACHE_FILE = "canta_uad_lists.json"

    suspend fun loadCached(context: Context): Map<String, CantaPackageEntry> = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, CACHE_FILE)
        if (!file.exists()) return@withContext emptyMap()
        parseUadJson(runCatching { file.readText(Charsets.UTF_8) }.getOrNull())
    }

    suspend fun fetchFromGitHub(context: Context): Result<Map<String, CantaPackageEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(CANTA_UAD_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 25_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "KrillionAppManager/0.2.0")
            }
            try {
                if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val parsed = parseUadJson(raw)
                if (parsed.isEmpty()) error("Empty UAD-NG JSON")
                File(context.filesDir, CACHE_FILE).writeText(raw, Charsets.UTF_8)
                parsed
            } finally {
                conn.disconnect()
            }
        }
    }

    fun parseUadJson(raw: String?): Map<String, CantaPackageEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return@runCatching emptyMap()
            val out = LinkedHashMap<String, CantaPackageEntry>(root.size)
            root.forEach { (k, v) ->
                val pkg = k as? String ?: return@forEach
                val o = v as? Map<*, *> ?: return@forEach
                out[pkg] = CantaPackageEntry(
                    packageName = pkg,
                    listCategory = (o["list"] as? String).orEmpty().ifBlank { "Misc" },
                    removal = (o["removal"] as? String).orEmpty().ifBlank { "Unlisted" },
                    description = (o["description"] as? String).orEmpty().trim(),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }
}
