package com.krillion.keyboard.model

enum class KeyboardThemePreset(
    val label: String,
    val bgHex: String,
    val keyHex: String,
    val specialKeyHex: String,
    val accentHex: String,
    val textHex: String,
    val borderHex: String,
) {
    AMOLED("AMOLED", "#000000", "#1E1E22", "#141418", "#FF6D1F", "#FFFFFF", "#2C2C30"),
    KRILLION_ORANGE("Krillion", "#0A0A0B", "#1C1A18", "#12100E", "#FF6D1F", "#FFF7F0", "#3D2A1E"),
    OCEAN_NIGHT("Ocean", "#071019", "#102133", "#0B1826", "#38BDF8", "#E6F4FF", "#1E3A54"),
    FOREST("Forest", "#08120C", "#12241A", "#0D1A13", "#34D399", "#E8FFF3", "#1F3D2D"),
    MIDNIGHT("Midnight", "#090714", "#18132B", "#110D20", "#A855F7", "#F5F3FF", "#312456"),
    NORDIC("Nordic", "#131922", "#1E2736", "#18202C", "#60A5FA", "#EDF2F7", "#314158"),
    ROSE_QUARTZ("Rose", "#14090E", "#26131C", "#1B0D14", "#FB7185", "#FFF1F2", "#4C1D30"),
    CYBER_LIME("Cyber", "#060B07", "#111C13", "#0B130D", "#84CC16", "#F7FEE7", "#263F29"),
    PAPER_LIGHT("Paper", "#ECECE7", "#FFFFFF", "#DCDBD5", "#D95B16", "#181818", "#C8C7C1"),
    CUSTOM("Custom", "#000000", "#1C1C1E", "#121214", "#FF6D1F", "#FFFFFF", "#2E2E32"),
}

enum class KeyboardLanguage(val code: String, val label: String) {
    PT_BR("pt-BR", "PT-BR"),
    EN_US("en-US", "EN-US"),
}

enum class KeyboardVariant(val label: String) {
    QWERTY_BR("QWERTY BR"),
    QWERTY("QWERTY"),
    AZERTY("AZERTY"),
    COLEMAK("Colemak"),
}

enum class OneHandedMode {
    OFF,
    LEFT,
    RIGHT,
}

enum class KeyboardLayoutMode {
    NORMAL,
    SPLIT,
    ONE_HANDED_LEFT,
    ONE_HANDED_RIGHT,
}

enum class KeyboardAlignment {
    LEFT,
    CENTER,
    RIGHT,
}

enum class KeyboardLayer {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMPAD,
    EMOJI,
    CLIPBOARD,
}

enum class ShiftState {
    OFF,
    SHIFT,
    CAPS_LOCK,
}

data class KeyboardThemeColors(
    val bgHex: String = KeyboardThemePreset.AMOLED.bgHex,
    val keyHex: String = KeyboardThemePreset.AMOLED.keyHex,
    val specialKeyHex: String = KeyboardThemePreset.AMOLED.specialKeyHex,
    val accentHex: String = KeyboardThemePreset.AMOLED.accentHex,
    val textHex: String = KeyboardThemePreset.AMOLED.textHex,
    val borderHex: String = KeyboardThemePreset.AMOLED.borderHex,
)

data class KeyboardSettings(
    val themePreset: KeyboardThemePreset = KeyboardThemePreset.AMOLED,
    val customColors: KeyboardThemeColors = KeyboardThemeColors(),
    val language: KeyboardLanguage = KeyboardLanguage.PT_BR,
    val variant: KeyboardVariant = KeyboardVariant.QWERTY,
    val layoutMode: KeyboardLayoutMode = KeyboardLayoutMode.NORMAL,
    val alignment: KeyboardAlignment = KeyboardAlignment.CENTER,
    val widthPercent: Int = 100,
    val splitGapDp: Int = 44,
    val sidePaddingDp: Int = 4,
    val keyHeightDp: Int = 50,
    val cornerRadiusDp: Int = 8,
    val keyGapDp: Int = 5,
    val bottomPaddingDp: Int = 12,
    val keyOpacityPercent: Int = 100,
    val keyTextSizeSp: Int = 21,
    val boldKeyLabels: Boolean = false,
    val showKeyHints: Boolean = false,
    val showBorders: Boolean = false,
    val borderWidthDp: Int = 1,
    val keyShadow: Boolean = false,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val showNumberRow: Boolean = true,
    val showToolbar: Boolean = true,
    val showEmojiKey: Boolean = false,
    val hapticMs: Int = 12,
    val keySound: Boolean = false,
    val showKeyPopup: Boolean = true,
    val spaceCursorSwipe: Boolean = true,
    val backspaceSwipeDeleteWord: Boolean = true,
    val longPressDelayMs: Int = 300,
    val enterKeySends: Boolean = false,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val showSuggestions: Boolean = true,
    val dictionaryEnabled: Boolean = true,
    val personalDictionaryEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val incognitoMode: Boolean = false,
) {
    fun effectiveLayoutMode(): KeyboardLayoutMode = when {
        layoutMode != KeyboardLayoutMode.NORMAL -> layoutMode
        oneHandedMode == OneHandedMode.LEFT -> KeyboardLayoutMode.ONE_HANDED_LEFT
        oneHandedMode == OneHandedMode.RIGHT -> KeyboardLayoutMode.ONE_HANDED_RIGHT
        else -> KeyboardLayoutMode.NORMAL
    }

    fun resolvedColors(): KeyboardThemeColors =
        if (themePreset == KeyboardThemePreset.CUSTOM) {
            customColors
        } else {
            KeyboardThemeColors(
                bgHex = themePreset.bgHex,
                keyHex = themePreset.keyHex,
                specialKeyHex = themePreset.specialKeyHex,
                accentHex = themePreset.accentHex,
                textHex = themePreset.textHex,
                borderHex = themePreset.borderHex,
            )
        }
}

data class KeyboardDatabase(
    val settings: KeyboardSettings = KeyboardSettings(),
    val userWords: List<String> = emptyList(),
    val clipboardHistory: List<String> = emptyList(),
)

enum class KeyAction {
    CHAR,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    TOGGLE_SYMBOLS_1,
    TOGGLE_SYMBOLS_2,
    TOGGLE_ALPHA,
    SWITCH_LANG,
    EMOJI,
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val action: KeyAction = KeyAction.CHAR,
    val weight: Float = 1f,
    val isSpecial: Boolean = false,
    val isAccent: Boolean = false,
    val popupChars: List<String> = emptyList(),
)
