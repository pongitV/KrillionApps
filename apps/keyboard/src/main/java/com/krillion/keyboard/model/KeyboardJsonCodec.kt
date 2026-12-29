package com.krillion.keyboard.model

import com.krillion.core.common.KrillionJson

object KeyboardJsonCodec {
    fun encode(db: KeyboardDatabase): String {
        val s = db.settings
        val c = s.customColors
        val sb = StringBuilder(1024)
        sb.append("{\"settings\":{")
        sb.append("\"themePreset\":"); KrillionJson.appendQuoted(sb, s.themePreset.name)
        sb.append(",\"language\":"); KrillionJson.appendQuoted(sb, s.language.name)
        sb.append(",\"keyHeightDp\":").append(s.keyHeightDp)
        sb.append(",\"cornerRadiusDp\":").append(s.cornerRadiusDp)
        sb.append(",\"keyGapDp\":").append(s.keyGapDp)
        sb.append(",\"bottomPaddingDp\":").append(s.bottomPaddingDp)
        sb.append(",\"keyOpacityPercent\":").append(s.keyOpacityPercent)
        sb.append(",\"showBorders\":").append(s.showBorders)
        sb.append(",\"oneHandedMode\":"); KrillionJson.appendQuoted(sb, s.oneHandedMode.name)
        sb.append(",\"showNumberRow\":").append(s.showNumberRow)
        sb.append(",\"hapticMs\":").append(s.hapticMs)
        sb.append(",\"keySound\":").append(s.keySound)
        sb.append(",\"showKeyPopup\":").append(s.showKeyPopup)
        sb.append(",\"autoCapitalize\":").append(s.autoCapitalize)
        sb.append(",\"doubleSpacePeriod\":").append(s.doubleSpacePeriod)
        sb.append(",\"showSuggestions\":").append(s.showSuggestions)
        sb.append(",\"clipboardHistoryEnabled\":").append(s.clipboardHistoryEnabled)
        sb.append(",\"customColors\":{")
        sb.append("\"bgHex\":"); KrillionJson.appendQuoted(sb, c.bgHex)
        sb.append(",\"keyHex\":"); KrillionJson.appendQuoted(sb, c.keyHex)
        sb.append(",\"specialKeyHex\":"); KrillionJson.appendQuoted(sb, c.specialKeyHex)
        sb.append(",\"accentHex\":"); KrillionJson.appendQuoted(sb, c.accentHex)
        sb.append(",\"textHex\":"); KrillionJson.appendQuoted(sb, c.textHex)
        sb.append(",\"borderHex\":"); KrillionJson.appendQuoted(sb, c.borderHex)
        sb.append("}},\"userWords\":"); KrillionJson.appendStringList(sb, db.userWords)
        sb.append(",\"clipboardHistory\":"); KrillionJson.appendStringList(sb, db.clipboardHistory)
        sb.append('}')
        return sb.toString()
    }

    fun decode(rawJson: String): KeyboardDatabase? {
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val sm = root["settings"] as? Map<*, *>
        val cm = sm?.get("customColors") as? Map<*, *>
        val preset = KeyboardThemePreset.entries.firstOrNull { it.name == sm?.get("themePreset") as? String }
            ?: KeyboardThemePreset.AMOLED
        val lang = KeyboardLanguage.entries.firstOrNull { it.name == sm?.get("language") as? String }
            ?: KeyboardLanguage.PT_BR
        val oneHanded = OneHandedMode.entries.firstOrNull { it.name == sm?.get("oneHandedMode") as? String }
            ?: OneHandedMode.OFF

        fun safeHex(value: Any?, fallback: String): String {
            val s = (value as? String)?.trim().orEmpty()
            return if (Regex("^#[0-9A-Fa-f]{6}$").matches(s)) s.uppercase() else fallback
        }

        val customColors = KeyboardThemeColors(
            bgHex = safeHex(cm?.get("bgHex"), KeyboardThemePreset.AMOLED.bgHex),
            keyHex = safeHex(cm?.get("keyHex"), KeyboardThemePreset.AMOLED.keyHex),
            specialKeyHex = safeHex(cm?.get("specialKeyHex"), KeyboardThemePreset.AMOLED.specialKeyHex),
            accentHex = safeHex(cm?.get("accentHex"), KeyboardThemePreset.AMOLED.accentHex),
            textHex = safeHex(cm?.get("textHex"), KeyboardThemePreset.AMOLED.textHex),
            borderHex = safeHex(cm?.get("borderHex"), KeyboardThemePreset.AMOLED.borderHex),
        )

        val settings = KeyboardSettings(
            themePreset = preset,
            customColors = customColors,
            language = lang,
            keyHeightDp = ((sm?.get("keyHeightDp") as? Number)?.toInt() ?: 46).coerceIn(34, 68),
            cornerRadiusDp = ((sm?.get("cornerRadiusDp") as? Number)?.toInt() ?: 9).coerceIn(0, 24),
            keyGapDp = ((sm?.get("keyGapDp") as? Number)?.toInt() ?: 4).coerceIn(1, 10),
            bottomPaddingDp = ((sm?.get("bottomPaddingDp") as? Number)?.toInt() ?: 10).coerceIn(0, 40),
            keyOpacityPercent = ((sm?.get("keyOpacityPercent") as? Number)?.toInt() ?: 100).coerceIn(40, 100),
            showBorders = sm?.get("showBorders") as? Boolean ?: true,
            oneHandedMode = oneHanded,
            showNumberRow = sm?.get("showNumberRow") as? Boolean ?: true,
            hapticMs = ((sm?.get("hapticMs") as? Number)?.toInt() ?: 14).coerceIn(0, 50),
            keySound = sm?.get("keySound") as? Boolean ?: false,
            showKeyPopup = sm?.get("showKeyPopup") as? Boolean ?: true,
            autoCapitalize = sm?.get("autoCapitalize") as? Boolean ?: true,
            doubleSpacePeriod = sm?.get("doubleSpacePeriod") as? Boolean ?: true,
            showSuggestions = sm?.get("showSuggestions") as? Boolean ?: true,
            clipboardHistoryEnabled = sm?.get("clipboardHistoryEnabled") as? Boolean ?: true,
        )

        val userWords = (root["userWords"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            ?.distinct()?.take(500) ?: emptyList()
        val clipboard = (root["clipboardHistory"] as? List<*>)?.mapNotNull { (it as? String)?.takeIf(String::isNotEmpty) }
            ?.take(25) ?: emptyList()

        return KeyboardDatabase(settings = settings, userWords = userWords, clipboardHistory = clipboard)
    }
}
