package com.krillion.core.common

enum class KrillionSpacing(val factor: Float) { COMPACT(0.75f), STANDARD(1f), COMFORTABLE(1.25f) }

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
 * Sobrescrita parcial de paleta por app (campos `null` herdam o tema global).
 */
data class KrillionPaletteOverride(
    val accentHex: String? = null,
    val backgroundHex: String? = null,
    val cardSurfaceHex: String? = null,
    val cardBorderHex: String? = null,
    val dockSurfaceHex: String? = null,
) {
    val isEmpty: Boolean
        get() = accentHex == null &&
            backgroundHex == null &&
            cardSurfaceHex == null &&
            cardBorderHex == null &&
            dockSurfaceHex == null

    fun applyOver(base: KrillionThemePalette): KrillionThemePalette = KrillionThemePalette(
        accentHex = accentHex ?: base.accentHex,
        backgroundHex = backgroundHex ?: base.backgroundHex,
        cardSurfaceHex = cardSurfaceHex ?: base.cardSurfaceHex,
        cardBorderHex = cardBorderHex ?: base.cardBorderHex,
        dockSurfaceHex = dockSurfaceHex ?: base.dockSurfaceHex,
    )
}

/**
 * Sobrescrita parcial de aparência e dock para um app individual da suíte Krillion.
 */
data class KrillionAppAppearanceOverride(
    val dark: KrillionPaletteOverride? = null,
    val light: KrillionPaletteOverride? = null,
    val spacing: KrillionSpacing? = null,
    val dockStyle: KrillionDockStyle? = null,
    val dockAlignment: KrillionDockAlignment? = null,
    val dockLabelMode: KrillionDockLabelMode? = null,
    val dockBottomOffsetDp: Int? = null,
    val dockReverseOrder: Boolean? = null,
    val cardCornerRadiusDp: Int? = null,
    val showCardAccentStripe: Boolean? = null,
) {
    val isEmpty: Boolean
        get() = (dark == null || dark.isEmpty) &&
            (light == null || light.isEmpty) &&
            spacing == null &&
            dockStyle == null &&
            dockAlignment == null &&
            dockLabelMode == null &&
            dockBottomOffsetDp == null &&
            dockReverseOrder == null &&
            cardCornerRadiusDp == null &&
            showCardAccentStripe == null

    fun paletteOverrideFor(isDark: Boolean): KrillionPaletteOverride? = if (isDark) dark else light

    fun withPaletteOverride(isDark: Boolean, palette: KrillionPaletteOverride?): KrillionAppAppearanceOverride {
        val cleaned = palette?.takeUnless { it.isEmpty }
        return if (isDark) copy(dark = cleaned) else copy(light = cleaned)
    }
}

/**
 * Configuração global de aparência e dock de navegação sincronizada via Krillion Manager.
 */
data class KrillionSuiteAppearance(
    val dark: KrillionThemePalette = KrillionThemePalette.DefaultDark,
    val light: KrillionThemePalette = KrillionThemePalette.DefaultLight,
    val spacing: KrillionSpacing = KrillionSpacing.STANDARD,
    val dockStyle: KrillionDockStyle = KrillionDockStyle.FLOATING,
    val dockAlignment: KrillionDockAlignment = KrillionDockAlignment.SPREAD,
    val dockLabelMode: KrillionDockLabelMode = KrillionDockLabelMode.ALWAYS,
    val dockBottomOffsetDp: Int = 6,
    val dockReverseOrder: Boolean = false,
    val cardCornerRadiusDp: Int = 20,
    val showCardAccentStripe: Boolean = true,
    val globalLanguageCode: String = "",
    val highContrast: Boolean = false,
    val highRefreshRate120Hz: Boolean = false,
    val appTabOrders: Map<String, List<Int>> = emptyMap(),
    val appOverrides: Map<String, KrillionAppAppearanceOverride> = emptyMap(),
    val updatedAtMillis: Long = 0L,
) {
    fun paletteFor(isDark: Boolean): KrillionThemePalette = if (isDark) dark else light

    fun withPalette(isDark: Boolean, palette: KrillionThemePalette): KrillionSuiteAppearance =
        if (isDark) copy(dark = palette) else copy(light = palette)

    fun hasCustomizationsFor(packageName: String): Boolean =
        (appOverrides[packageName]?.isEmpty == false) || (packageName in appTabOrders)

    fun resolveForPackage(packageName: String): KrillionSuiteAppearance {
        val ov = appOverrides[packageName] ?: return this
        if (ov.isEmpty) return this
        return copy(
            dark = ov.dark?.applyOver(dark) ?: dark,
            light = ov.light?.applyOver(light) ?: light,
            spacing = ov.spacing ?: spacing,
            dockStyle = ov.dockStyle ?: dockStyle,
            dockAlignment = ov.dockAlignment ?: dockAlignment,
            dockLabelMode = ov.dockLabelMode ?: dockLabelMode,
            dockBottomOffsetDp = (ov.dockBottomOffsetDp ?: dockBottomOffsetDp).coerceIn(
                MIN_DOCK_OFFSET_DP,
                MAX_DOCK_OFFSET_DP,
            ),
            dockReverseOrder = ov.dockReverseOrder ?: dockReverseOrder,
            cardCornerRadiusDp = (ov.cardCornerRadiusDp ?: cardCornerRadiusDp).coerceIn(
                MIN_CARD_RADIUS_DP,
                MAX_CARD_RADIUS_DP,
            ),
            showCardAccentStripe = ov.showCardAccentStripe ?: showCardAccentStripe,
        )
    }

    fun withAppOverride(
        packageName: String,
        transform: (KrillionAppAppearanceOverride) -> KrillionAppAppearanceOverride,
    ): KrillionSuiteAppearance {
        val current = appOverrides[packageName] ?: KrillionAppAppearanceOverride()
        val updated = transform(current)
        val cleaned = updated.copy(
            dark = updated.dark?.takeUnless { it.isEmpty },
            light = updated.light?.takeUnless { it.isEmpty },
        )
        return if (cleaned.isEmpty) {
            copy(appOverrides = appOverrides - packageName)
        } else {
            copy(appOverrides = appOverrides + (packageName to cleaned))
        }
    }

    fun clearAppCustomizations(packageName: String): KrillionSuiteAppearance =
        copy(
            appOverrides = appOverrides - packageName,
            appTabOrders = appTabOrders - packageName,
        )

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
        sb.append(",\"spacing\":")
        KrillionJson.appendQuoted(sb, appearance.spacing.name)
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
        sb.append(",\"globalLanguageCode\":")
        KrillionJson.appendQuoted(sb, appearance.globalLanguageCode)
        sb.append(",\"highContrast\":")
        sb.append(appearance.highContrast)
        sb.append(",\"highRefreshRate120Hz\":")
        sb.append(appearance.highRefreshRate120Hz)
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
        sb.append("},\"appOverrides\":{")
        var firstOverride = true
        appearance.appOverrides.forEach { (pkg, ov) ->
            if (ov.isEmpty) return@forEach
            if (!firstOverride) sb.append(',')
            firstOverride = false
            KrillionJson.appendQuoted(sb, pkg)
            sb.append(':')
            appendAppOverride(sb, ov)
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
            val globalLanguageCode = (root["globalLanguageCode"] as? String).orEmpty()
            val highContrast = (root["highContrast"] as? Boolean) ?: false
            val highRefreshRate120Hz = (root["highRefreshRate120Hz"] as? Boolean) ?: false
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
            val appOverrides = buildMap<String, KrillionAppAppearanceOverride> {
                val overridesMap = root["appOverrides"] as? Map<*, *> ?: return@buildMap
                overridesMap.forEach { (key, value) ->
                    val pkg = key as? String ?: return@forEach
                    val ovMap = value as? Map<*, *> ?: return@forEach
                    val decoded = decodeAppOverride(ovMap)
                    if (!decoded.isEmpty) {
                        put(pkg, decoded)
                    }
                }
            }
            KrillionSuiteAppearance(
                dark = dark,
                light = light,
                spacing = KrillionSpacing.entries.find { it.name == root["spacing"] } ?: KrillionSpacing.STANDARD,
                dockStyle = dockStyle,
                dockAlignment = dockAlignment,
                dockLabelMode = dockLabelMode,
                dockBottomOffsetDp = dockBottomOffset,
                dockReverseOrder = dockReverse,
                cardCornerRadiusDp = cardRadius,
                showCardAccentStripe = showStripe,
                globalLanguageCode = globalLanguageCode,
                highContrast = highContrast,
                highRefreshRate120Hz = highRefreshRate120Hz,
                appTabOrders = orders,
                appOverrides = appOverrides,
                updatedAtMillis = updatedAt,
            )
        }.getOrDefault(KrillionSuiteAppearance.Default)
    }

    private fun appendPaletteOverride(sb: StringBuilder, palette: KrillionPaletteOverride) {
        sb.append('{')
        var first = true
        fun putHex(key: String, raw: String?) {
            if (raw == null) return
            val normalized = KrillionThemePalette.normalizeHex(raw, "")
            if (normalized.length != 7) return
            if (!first) sb.append(',')
            first = false
            KrillionJson.appendQuoted(sb, key)
            sb.append(':')
            KrillionJson.appendQuoted(sb, normalized)
        }
        putHex("accentHex", palette.accentHex)
        putHex("backgroundHex", palette.backgroundHex)
        putHex("cardSurfaceHex", palette.cardSurfaceHex)
        putHex("cardBorderHex", palette.cardBorderHex)
        putHex("dockSurfaceHex", palette.dockSurfaceHex)
        sb.append('}')
    }

    private fun decodePaletteOverride(map: Map<*, *>?): KrillionPaletteOverride? {
        if (map == null) return null
        fun readHex(key: String): String? {
            val raw = map[key] as? String ?: return null
            val normalized = KrillionThemePalette.normalizeHex(raw, "")
            return normalized.takeIf { it.length == 7 }
        }
        val parsed = KrillionPaletteOverride(
            accentHex = readHex("accentHex"),
            backgroundHex = readHex("backgroundHex"),
            cardSurfaceHex = readHex("cardSurfaceHex"),
            cardBorderHex = readHex("cardBorderHex"),
            dockSurfaceHex = readHex("dockSurfaceHex"),
        )
        return parsed.takeUnless { it.isEmpty }
    }

    private fun appendAppOverride(sb: StringBuilder, ov: KrillionAppAppearanceOverride) {
        sb.append('{')
        var first = true
        fun sep(key: String) {
            if (!first) sb.append(',')
            first = false
            KrillionJson.appendQuoted(sb, key)
            sb.append(':')
        }
        ov.dark?.takeUnless { it.isEmpty }?.let {
            sep("dark")
            appendPaletteOverride(sb, it)
        }
        ov.light?.takeUnless { it.isEmpty }?.let {
            sep("light")
            appendPaletteOverride(sb, it)
        }
        ov.spacing?.let {
            sep("spacing")
            KrillionJson.appendQuoted(sb, it.name)
        }
        ov.dockStyle?.let {
            sep("dockStyle")
            KrillionJson.appendQuoted(sb, it.name)
        }
        ov.dockAlignment?.let {
            sep("dockAlignment")
            KrillionJson.appendQuoted(sb, it.name)
        }
        ov.dockLabelMode?.let {
            sep("dockLabelMode")
            KrillionJson.appendQuoted(sb, it.name)
        }
        ov.dockBottomOffsetDp?.let {
            sep("dockBottomOffsetDp")
            sb.append(
                it.coerceIn(
                    KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP,
                    KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP,
                ),
            )
        }
        ov.dockReverseOrder?.let {
            sep("dockReverseOrder")
            sb.append(it)
        }
        ov.cardCornerRadiusDp?.let {
            sep("cardCornerRadiusDp")
            sb.append(
                it.coerceIn(
                    KrillionSuiteAppearance.MIN_CARD_RADIUS_DP,
                    KrillionSuiteAppearance.MAX_CARD_RADIUS_DP,
                ),
            )
        }
        ov.showCardAccentStripe?.let {
            sep("showCardAccentStripe")
            sb.append(it)
        }
        sb.append('}')
    }

    private fun decodeAppOverride(map: Map<*, *>): KrillionAppAppearanceOverride {
        val dockStyle = (map["dockStyle"] as? String)?.let { raw ->
            runCatching { KrillionDockStyle.valueOf(raw) }.getOrNull()
        }
        val dockAlignment = (map["dockAlignment"] as? String)?.let { raw ->
            runCatching { KrillionDockAlignment.valueOf(raw) }.getOrNull()
        }
        val dockLabelMode = (map["dockLabelMode"] as? String)?.let { raw ->
            runCatching { KrillionDockLabelMode.valueOf(raw) }.getOrNull()
        }
        val dockOffset = (map["dockBottomOffsetDp"] as? Number)?.toInt()?.coerceIn(
            KrillionSuiteAppearance.MIN_DOCK_OFFSET_DP,
            KrillionSuiteAppearance.MAX_DOCK_OFFSET_DP,
        )
        val cardRadius = (map["cardCornerRadiusDp"] as? Number)?.toInt()?.coerceIn(
            KrillionSuiteAppearance.MIN_CARD_RADIUS_DP,
            KrillionSuiteAppearance.MAX_CARD_RADIUS_DP,
        )
        return KrillionAppAppearanceOverride(
            dark = decodePaletteOverride(map["dark"] as? Map<*, *>),
            light = decodePaletteOverride(map["light"] as? Map<*, *>),
            spacing = KrillionSpacing.entries.find { it.name == map["spacing"] },
            dockStyle = dockStyle,
            dockAlignment = dockAlignment,
            dockLabelMode = dockLabelMode,
            dockBottomOffsetDp = dockOffset,
            dockReverseOrder = map["dockReverseOrder"] as? Boolean,
            cardCornerRadiusDp = cardRadius,
            showCardAccentStripe = map["showCardAccentStripe"] as? Boolean,
        )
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
