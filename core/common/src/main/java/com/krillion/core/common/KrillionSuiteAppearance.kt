package com.krillion.core.common

enum class KrillionDockStyle {
    FLOATING,
    DOCKED,
    COMPACT,
}

enum class KrillionDockAlignment {
    SPREAD,
    LEFT,
    CENTER,
    RIGHT,
}

enum class KrillionDockLabelMode {
    ALWAYS,
    SELECTED_ONLY,
    ICONS_ONLY,
}

/**
 * Paleta de cores editável por tema (escuro ou claro) compartilhada entre todos os apps da suíte Krillion.
 */
data class KrillionThemePalette(
    val accentHex: String,
    val backgroundHex: String,
    val cardSurfaceHex: String,
    val cardBorderHex: String,
    val dockSurfaceHex: String,
) {
    companion object {
        val DefaultDark = KrillionThemePalette(
            accentHex = "#FF7222",
            backgroundHex = "#000000",
            cardSurfaceHex = "#121216",
            cardBorderHex = "#23232A",
            dockSurfaceHex = "#121216",
        )
        val DefaultLight = KrillionThemePalette(
            accentHex = "#5A5E66",
            backgroundHex = "#FFFFFF",
            cardSurfaceHex = "#F0F2F5",
            cardBorderHex = "#DCE0E6",
            dockSurfaceHex = "#F0F2F5",
        )

        private val HEX_6_REGEX = Regex("^#?[0-9A-Fa-f]{6}$")

        fun normalizeHex(raw: String?, fallback: String): String {
            val cleaned = raw?.trim().orEmpty()
            if (!HEX_6_REGEX.matches(cleaned)) return fallback.uppercase()
            val body = cleaned.removePrefix("#").uppercase()
            return "#$body"
        }

        fun parseRgbInt(hex: String, fallbackHex: String): Int {
            val normalized = normalizeHex(hex, fallbackHex).removePrefix("#")
            return (0xFF000000L or normalized.toLong(16)).toInt()
        }
    }
}

/**
 * Configuração global de aparência e dock de navegação sincronizada via Krillion Manager.
 */
data class KrillionSuiteAppearance(
    val dark: KrillionThemePalette = KrillionThemePalette.DefaultDark,
    val light: KrillionThemePalette = KrillionThemePalette.DefaultLight,
    val dockStyle: KrillionDockStyle = KrillionDockStyle.FLOATING,
    val dockAlignment: KrillionDockAlignment = KrillionDockAlignment.SPREAD,
    val dockLabelMode: KrillionDockLabelMode = KrillionDockLabelMode.ALWAYS,
    val dockBottomOffsetDp: Int = 6,
    val dockReverseOrder: Boolean = false,
    val cardCornerRadiusDp: Int = 20,
    val showCardAccentStripe: Boolean = true,
    val appTabOrders: Map<String, List<Int>> = emptyMap(),
    val updatedAtMillis: Long = 0L,
) {
    fun paletteFor(isDark: Boolean): KrillionThemePalette = if (isDark) dark else light

    fun withPalette(isDark: Boolean, palette: KrillionThemePalette): KrillionSuiteAppearance =
        if (isDark) copy(dark = palette) else copy(light = palette)

    companion object {
        val Default = KrillionSuiteAppearance()

        const val MIN_CARD_RADIUS_DP = 8
        const val MAX_CARD_RADIUS_DP = 28
        const val MIN_DOCK_OFFSET_DP = 0
        const val MAX_DOCK_OFFSET_DP = 24

        /**
         * Resolve a ordem visual das abas garantindo permutação segura sem índice inválido.
         */
        fun resolveTabDisplayOrder(
            itemCount: Int,
            customOrder: List<Int>?,
            reverse: Boolean,
        ): List<Int> {
            if (itemCount <= 0) return emptyList()
            val identity = (0 until itemCount).toList()
            val validCustom = customOrder?.takeIf { order ->
                order.size == itemCount && order.toSet() == identity.toSet()
            }
            return when {
                validCustom != null -> validCustom
                reverse -> identity.reversed()
                else -> identity
            }
        }
    }
}

object KrillionSuiteAppearanceJson {
    fun encode(appearance: KrillionSuiteAppearance): String {
        val sb = StringBuilder(384)
        sb.append('{')
        sb.append("\"dark\":")
        appendPalette(sb, appearance.dark, KrillionThemePalette.DefaultDark)
        sb.append(",\"light\":")
        appendPalette(sb, appearance.light, KrillionThemePalette.DefaultLight)
        sb.append(",\"dockStyle\":")
        KrillionJson.appendQuoted(sb, appearance.dockStyle.name)
        sb.append(",\"dockAlignment\":")
        KrillionJson.appendQuoted(sb, appearance.dockAlignment.name)
        sb.append(",\"dockLabelMode\":")
        KrillionJson.appendQuoted(sb, appearance.dockLabelMode.name)
        sb.append(",\"dockBottomOffsetDp\":")
        sb.append(
            appearance.dockBottomOffsetDp.coerceIn(
                KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP,
                KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP,
            ),
        )
        sb.append(",\"dockReverseOrder\":")
        sb.append(appearance.dockReverseOrder)
        sb.append(",\"cardCornerRadiusDp\":")
        sb.append(
            appearance.cardCornerRadiusDp.coerceIn(
                KrillionSuiteAppearance.MIN_CARD_RADIUS_DP,
                KrillionSuiteAppearance.MAX_CARD_RADIUS_DP,
            ),
        )
        sb.append(",\"showCardAccentStripe\":")
        sb.append(appearance.showCardAccentStripe)
        sb.append(",\"updatedAtMillis\":")
        sb.append(appearance.updatedAtMillis)
        sb.append(",\"appTabOrders\":{")
        var first = true
        appearance.appTabOrders.forEach { (pkg, order) ->
            if (!first) sb.append(',')
            first = false
            KrillionJson.appendQuoted(sb, pkg)
            sb.append(":[")
            order.forEachIndexed { idx, v ->
                if (idx > 0) sb.append(',')
                sb.append(v)
            }
            sb.append(']')
        }
        sb.append("}}")
        return sb.toString()
    }

    fun decode(raw: String?): KrillionSuiteAppearance {
        if (raw.isNullOrBlank()) return KrillionSuiteAppearance.Default
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return KrillionSuiteAppearance.Default
            val dark = decodePalette(root["dark"] as? Map<*, *>, KrillionThemePalette.DefaultDark)
            val light = decodePalette(root["light"] as? Map<*, *>, KrillionThemePalette.DefaultLight)
            val dockStyle = runCatching {
                KrillionDockStyle.valueOf(root["dockStyle"] as? String ?: "")
            }.getOrDefault(KrillionDockStyle.FLOATING)
            val dockAlignment = runCatching {
                KrillionDockAlignment.valueOf(root["dockAlignment"] as? String ?: "")
            }.getOrDefault(KrillionDockAlignment.SPREAD)
            val dockLabelMode = runCatching {
                KrillionDockLabelMode.valueOf(root["dockLabelMode"] as? String ?: "")
            }.getOrDefault(KrillionDockLabelMode.ALWAYS)
            val dockBottomOffset = ((root["dockBottomOffsetDp"] as? Number)?.toInt() ?: 6).coerceIn(
                KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP,
                KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP,
            )
            val dockReverse = (root["dockReverseOrder"] as? Boolean) ?: false
            val cardRadius = ((root["cardCornerRadiusDp"] as? Number)?.toInt() ?: 20).coerceIn(
                KrillionSuiteAppearance.MIN_CARD_RADIUS_DP,
                KrillionSuiteAppearance.MAX_CARD_RADIUS_DP,
            )
            val showStripe = (root["showCardAccentStripe"] as? Boolean) ?: true
            val updatedAt = (root["updatedAtMillis"] as? Number)?.toLong() ?: 0L
            val orders = buildMap<String, List<Int>> {
                val ordersMap = root["appTabOrders"] as? Map<*, *> ?: return@buildMap
                ordersMap.forEach { (key, value) ->
                    val pkg = key as? String ?: return@forEach
                    val rawList = value as? List<*> ?: return@forEach
                    val list = rawList.mapNotNull { (it as? Number)?.toInt() }
                    if (list.isNotEmpty() && list.all { it >= 0 }) {
                        put(pkg, list)
                    }
                }
            }
            KrillionSuiteAppearance(
                dark = dark,
                light = light,
                dockStyle = dockStyle,
                dockAlignment = dockAlignment,
                dockLabelMode = dockLabelMode,
                dockBottomOffsetDp = dockBottomOffset,
                dockReverseOrder = dockReverse,
                cardCornerRadiusDp = cardRadius,
                showCardAccentStripe = showStripe,
                appTabOrders = orders,
                updatedAtMillis = updatedAt,
            )
        }.getOrDefault(KrillionSuiteAppearance.Default)
    }

    private fun appendPalette(
        sb: StringBuilder,
        palette: KrillionThemePalette,
        fallback: KrillionThemePalette,
    ) {
        sb.append("{\"accentHex\":")
        KrillionJson.appendQuoted(sb, KrillionThemePalette.normalizeHex(palette.accentHex, fallback.accentHex))
        sb.append(",\"backgroundHex\":")
        KrillionJson.appendQuoted(sb, KrillionThemePalette.normalizeHex(palette.backgroundHex, fallback.backgroundHex))
        sb.append(",\"cardSurfaceHex\":")
        KrillionJson.appendQuoted(sb, KrillionThemePalette.normalizeHex(palette.cardSurfaceHex, fallback.cardSurfaceHex))
        sb.append(",\"cardBorderHex\":")
        KrillionJson.appendQuoted(sb, KrillionThemePalette.normalizeHex(palette.cardBorderHex, fallback.cardBorderHex))
        sb.append(",\"dockSurfaceHex\":")
        KrillionJson.appendQuoted(sb, KrillionThemePalette.normalizeHex(palette.dockSurfaceHex, fallback.dockSurfaceHex))
        sb.append('}')
    }

    private fun decodePalette(
        map: Map<*, *>?,
        fallback: KrillionThemePalette,
    ): KrillionThemePalette {
        if (map == null) return fallback
        return KrillionThemePalette(
            accentHex = KrillionThemePalette.normalizeHex(map["accentHex"] as? String, fallback.accentHex),
            backgroundHex = KrillionThemePalette.normalizeHex(map["backgroundHex"] as? String, fallback.backgroundHex),
            cardSurfaceHex = KrillionThemePalette.normalizeHex(map["cardSurfaceHex"] as? String, fallback.cardSurfaceHex),
            cardBorderHex = KrillionThemePalette.normalizeHex(map["cardBorderHex"] as? String, fallback.cardBorderHex),
            dockSurfaceHex = KrillionThemePalette.normalizeHex(map["dockSurfaceHex"] as? String, fallback.dockSurfaceHex),
        )
    }
}
