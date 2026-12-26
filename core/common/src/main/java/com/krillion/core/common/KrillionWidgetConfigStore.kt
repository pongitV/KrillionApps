package com.krillion.core.common

import android.content.Context
import java.io.File
import java.util.Locale

data class KrillionWidgetConfig(
    val appWidgetId: Int,
    val mode: String = "default",
    val titleOverride: String = "",
    val bgColorHex: String = "#121418",
    val bgOpacityPct: Int = 88,
    val accentColorHex: String = "#FF6D1A",
    val maxItems: Int = 4,
    val showMeta: Boolean = true,
)

data class KrillionWidgetMetrics(
    val paddingDp: Int,
    val titleSp: Float,
    val itemSp: Float,
    val metaSp: Float,
    val visibleRows: Int,
    val showSubtitle: Boolean,
    val showActionRow: Boolean,
)

/**
 * Shared atomic JSON store and responsive layout helpers for editable Krillion app widgets.
 */
object KrillionWidgetConfigStore {
    private const val FILE_NAME = "krillion_widget_configs.json"
    private val hexRegex = Regex("^[0-9A-Fa-f]{6}$")

    fun loadAll(context: Context): Map<Int, KrillionWidgetConfig> {
        val raw = AtomicFileStore.readTextOrNull(File(context.filesDir, FILE_NAME)).orEmpty()
        return decode(raw)
    }

    fun get(
        context: Context,
        appWidgetId: Int,
        defaultMode: String = "default",
    ): KrillionWidgetConfig {
        return loadAll(context)[appWidgetId] ?: KrillionWidgetConfig(
            appWidgetId = appWidgetId,
            mode = defaultMode,
        )
    }

    fun save(context: Context, config: KrillionWidgetConfig) {
        val current = loadAll(context).toMutableMap()
        current[config.appWidgetId] = config.copy(
            bgColorHex = normalizeHex(config.bgColorHex) ?: "#121418",
            bgOpacityPct = config.bgOpacityPct.coerceIn(0, 100),
            accentColorHex = normalizeHex(config.accentColorHex) ?: "#FF6D1A",
            maxItems = config.maxItems.coerceIn(1, 6),
        )
        AtomicFileStore.writeTextAtomic(
            File(context.filesDir, FILE_NAME),
            encode(current.values.toList()),
        )
    }

    fun delete(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val current = loadAll(context).toMutableMap()
        var changed = false
        appWidgetIds.forEach { id ->
            if (current.remove(id) != null) changed = true
        }
        if (changed) {
            AtomicFileStore.writeTextAtomic(
                File(context.filesDir, FILE_NAME),
                encode(current.values.toList()),
            )
        }
    }

    fun encode(configs: List<KrillionWidgetConfig>): String = buildString {
        append("{\"widgets\":[")
        configs.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append("{\"id\":").append(c.appWidgetId)
            append(",\"mode\":"); KrillionJson.appendQuoted(this, c.mode)
            append(",\"title\":"); KrillionJson.appendQuoted(this, c.titleOverride)
            append(",\"bg\":"); KrillionJson.appendQuoted(this, normalizeHex(c.bgColorHex) ?: "#121418")
            append(",\"alpha\":").append(c.bgOpacityPct.coerceIn(0, 100))
            append(",\"accent\":"); KrillionJson.appendQuoted(this, normalizeHex(c.accentColorHex) ?: "#FF6D1A")
            append(",\"max\":").append(c.maxItems.coerceIn(1, 6))
            append(",\"meta\":").append(c.showMeta)
            append('}')
        }
        append("]}")
    }

    fun decode(raw: String): Map<Int, KrillionWidgetConfig> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return emptyMap()
            val list = root["widgets"] as? List<*> ?: return emptyMap()
            buildMap {
                list.forEach { entry ->
                    val o = entry as? Map<*, *> ?: return@forEach
                    val id = (o["id"] as? Number)?.toInt() ?: return@forEach
                    put(
                        id,
                        KrillionWidgetConfig(
                            appWidgetId = id,
                            mode = (o["mode"] as? String).orEmpty().ifBlank { "default" },
                            titleOverride = (o["title"] as? String).orEmpty(),
                            bgColorHex = normalizeHex((o["bg"] as? String).orEmpty()) ?: "#121418",
                            bgOpacityPct = ((o["alpha"] as? Number)?.toInt() ?: 88).coerceIn(0, 100),
                            accentColorHex = normalizeHex((o["accent"] as? String).orEmpty()) ?: "#FF6D1A",
                            maxItems = ((o["max"] as? Number)?.toInt() ?: 4).coerceIn(1, 6),
                            showMeta = (o["meta"] as? Boolean) ?: true,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun normalizeHex(raw: String): String? {
        val clean = raw.trim().removePrefix("#")
        return if (hexRegex.matches(clean)) "#${clean.uppercase(Locale.US)}" else null
    }

    fun parseRgb(hex: String): Triple<Int, Int, Int> {
        val normalized = normalizeHex(hex) ?: "#121418"
        val r = normalized.substring(1, 3).toInt(16)
        val g = normalized.substring(3, 5).toInt(16)
        val b = normalized.substring(5, 7).toInt(16)
        return Triple(r, g, b)
    }

    fun isLightColorHex(hex: String): Boolean {
        val (r, g, b) = parseRgb(hex)
        val luma = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luma >= 150.0
    }

    fun computeWidgetMetrics(
        widthDp: Int,
        heightDp: Int,
        maxItemsCap: Int = 4,
    ): KrillionWidgetMetrics {
        val w = if (widthDp > 0) widthDp else 240
        val h = if (heightDp > 0) heightDp else 140
        val paddingDp = when {
            w < 150 || h < 90 -> 8
            w < 220 || h < 130 -> 11
            else -> 14
        }
        val titleSp = when {
            w < 150 || h < 90 -> 11.5f
            w >= 290 && h >= 140 -> 14f
            else -> 12.5f
        }
        val itemSp = when {
            w < 150 || h < 90 -> 11f
            w >= 290 && h >= 150 -> 13f
            else -> 12f
        }
        val metaSp = if (w < 160 || h < 100) 9.5f else 10.5f
        val rowCapByHeight = when {
            h < 95 -> 2
            h < 135 -> 3
            h < 175 -> 4
            h < 220 -> 5
            else -> 6
        }
        return KrillionWidgetMetrics(
            paddingDp = paddingDp,
            titleSp = titleSp,
            itemSp = itemSp,
            metaSp = metaSp,
            visibleRows = minOf(maxItemsCap.coerceIn(1, 6), rowCapByHeight),
            showSubtitle = h >= 100,
            showActionRow = h >= 108,
        )
    }
}
