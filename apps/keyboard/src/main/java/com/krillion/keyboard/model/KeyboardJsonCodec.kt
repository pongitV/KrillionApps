package com.krillion.keyboard.model

import com.krillion.core.common.KrillionJson

object KeyboardJsonCodec {
    fun encode(db: KeyboardDatabase): String {
        val s = db.settings
        val c = s.customColors
        val sb = StringBuilder(1536)
        sb.append("{\"settings\":{")
        sb.append("\"themePreset\":"); KrillionJson.appendQuoted(sb, s.themePreset.name)
        sb.append(",\"language\":"); KrillionJson.appendQuoted(sb, s.language.name)
        sb.append(",\"variant\":"); KrillionJson.appendQuoted(sb, s.variant.name)
        sb.append(",\"layoutMode\":"); KrillionJson.appendQuoted(sb, s.layoutMode.name)
        sb.append(",\"alignment\":"); KrillionJson.appendQuoted(sb, s.alignment.name)
        sb.append(",\"widthPercent\":").append(s.widthPercent)
        sb.append(",\"splitGapDp\":").append(s.splitGapDp)
        sb.append(",\"sidePaddingDp\":").append(s.sidePaddingDp)
        sb.append(",\"keyHeightDp\":").append(s.keyHeightDp)
        sb.append(",\"cornerRadiusDp\":").append(s.cornerRadiusDp)
        sb.append(",\"keyGapDp\":").append(s.keyGapDp)
        sb.append(",\"bottomPaddingDp\":").append(s.bottomPaddingDp)
        sb.append(",\"keyOpacityPercent\":").append(s.keyOpacityPercent)
        sb.append(",\"keyTextSizeSp\":").append(s.keyTextSizeSp)
        sb.append(",\"boldKeyLabels\":").append(s.boldKeyLabels)
        sb.append(",\"showKeyHints\":").append(s.showKeyHints)
        sb.append(",\"showBorders\":").append(s.showBorders)
        sb.append(",\"borderWidthDp\":").append(s.borderWidthDp)
        sb.append(",\"keyShadow\":").append(s.keyShadow)
        sb.append(",\"oneHandedMode\":"); KrillionJson.appendQuoted(sb, s.oneHandedMode.name)
        sb.append(",\"showNumberRow\":").append(s.showNumberRow)
        sb.append(",\"showToolbar\":").append(s.showToolbar)
        sb.append(",\"showEmojiKey\":").append(s.showEmojiKey)
        sb.append(",\"hapticMs\":").append(s.hapticMs)
        sb.append(",\"keySound\":").append(s.keySound)
        sb.append(",\"showKeyPopup\":").append(s.showKeyPopup)
        sb.append(",\"spaceCursorSwipe\":").append(s.spaceCursorSwipe)
        sb.append(",\"backspaceSwipeDeleteWord\":").append(s.backspaceSwipeDeleteWord)
        sb.append(",\"longPressDelayMs\":").append(s.longPressDelayMs)
        sb.append(",\"enterKeySends\":").append(s.enterKeySends)
        sb.append(",\"autoCapitalize\":").append(s.autoCapitalize)
        sb.append(",\"doubleSpacePeriod\":").append(s.doubleSpacePeriod)
        sb.append(",\"showSuggestions\":").append(s.showSuggestions)
        sb.append(",\"dictionaryEnabled\":").append(s.dictionaryEnabled)
        sb.append(",\"personalDictionaryEnabled\":").append(s.personalDictionaryEnabled)
        sb.append(",\"clipboardHistoryEnabled\":").append(s.clipboardHistoryEnabled)
        sb.append(",\"incognitoMode\":").append(s.incognitoMode)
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
        val variant = KeyboardVariant.entries.firstOrNull { it.name == sm?.get("variant") as? String }
            ?: KeyboardVariant.QWERTY
        val oneHanded = OneHandedMode.entries.firstOrNull { it.name == sm?.get("oneHandedMode") as? String }
            ?: OneHandedMode.OFF
        val rawLayoutMode = sm?.get("layoutMode") as? String
        val layoutMode = KeyboardLayoutMode.entries.firstOrNull { it.name == rawLayoutMode }
            ?: when (oneHanded) {
                OneHandedMode.LEFT -> KeyboardLayoutMode.ONE_HANDED_LEFT
                OneHandedMode.RIGHT -> KeyboardLayoutMode.ONE_HANDED_RIGHT
                OneHandedMode.OFF -> KeyboardLayoutMode.NORMAL
            }
        val alignment = KeyboardAlignment.entries.firstOrNull { it.name == sm?.get("alignment") as? String }
            ?: KeyboardAlignment.CENTER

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
            variant = variant,
            layoutMode = layoutMode,
            alignment = alignment,
            widthPercent = ((sm?.get("widthPercent") as? Number)?.toInt() ?: 100).coerceIn(70, 100),
            splitGapDp = ((sm?.get("splitGapDp") as? Number)?.toInt() ?: 44).coerceIn(16, 96),
            sidePaddingDp = ((sm?.get("sidePaddingDp") as? Number)?.toInt() ?: 4).coerceIn(0, 24),
            keyHeightDp = ((sm?.get("keyHeightDp") as? Number)?.toInt() ?: 50).coerceIn(34, 68),
            cornerRadiusDp = ((sm?.get("cornerRadiusDp") as? Number)?.toInt() ?: 8).coerceIn(0, 24),
            keyGapDp = ((sm?.get("keyGapDp") as? Number)?.toInt() ?: 5).coerceIn(1, 10),
            bottomPaddingDp = ((sm?.get("bottomPaddingDp") as? Number)?.toInt() ?: 12).coerceIn(0, 44),
            keyOpacityPercent = ((sm?.get("keyOpacityPercent") as? Number)?.toInt() ?: 100).coerceIn(40, 100),
            keyTextSizeSp = ((sm?.get("keyTextSizeSp") as? Number)?.toInt() ?: 21).coerceIn(14, 26),
            boldKeyLabels = sm?.get("boldKeyLabels") as? Boolean ?: false,
            showKeyHints = sm?.get("showKeyHints") as? Boolean ?: false,
            showBorders = sm?.get("showBorders") as? Boolean ?: false,
            borderWidthDp = ((sm?.get("borderWidthDp") as? Number)?.toInt() ?: 1).coerceIn(1, 3),
            keyShadow = sm?.get("keyShadow") as? Boolean ?: false,
            oneHandedMode = oneHanded,
            showNumberRow = sm?.get("showNumberRow") as? Boolean ?: true,
            showToolbar = sm?.get("showToolbar") as? Boolean ?: true,
            showEmojiKey = sm?.get("showEmojiKey") as? Boolean ?: false,
            hapticMs = ((sm?.get("hapticMs") as? Number)?.toInt() ?: 12).coerceIn(0, 50),
            keySound = sm?.get("keySound") as? Boolean ?: false,
            showKeyPopup = sm?.get("showKeyPopup") as? Boolean ?: true,
            spaceCursorSwipe = sm?.get("spaceCursorSwipe") as? Boolean ?: true,
            backspaceSwipeDeleteWord = sm?.get("backspaceSwipeDeleteWord") as? Boolean ?: true,
            longPressDelayMs = ((sm?.get("longPressDelayMs") as? Number)?.toInt() ?: 300).coerceIn(180, 550),
            enterKeySends = sm?.get("enterKeySends") as? Boolean ?: false,
            autoCapitalize = sm?.get("autoCapitalize") as? Boolean ?: true,
            doubleSpacePeriod = sm?.get("doubleSpacePeriod") as? Boolean ?: true,
            showSuggestions = sm?.get("showSuggestions") as? Boolean ?: true,
            dictionaryEnabled = sm?.get("dictionaryEnabled") as? Boolean ?: true,
            personalDictionaryEnabled = sm?.get("personalDictionaryEnabled") as? Boolean ?: true,
            clipboardHistoryEnabled = sm?.get("clipboardHistoryEnabled") as? Boolean ?: true,
            incognitoMode = sm?.get("incognitoMode") as? Boolean ?: false,
        )

        val userWords = (root["userWords"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
            ?.distinct()?.take(500) ?: emptyList()
        val clipboard = (root["clipboardHistory"] as? List<*>)?.mapNotNull { (it as? String)?.takeIf(String::isNotEmpty) }
            ?.take(25) ?: emptyList()

        return KeyboardDatabase(settings = settings, userWords = userWords, clipboardHistory = clipboard)
    }
}
