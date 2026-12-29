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
    AMOLED("AMOLED", "#000000", "#161618", "#0E0E10", "#FF6D1F", "#FFFFFF", "#2C2C30"),
    KRILLION_ORANGE("Krillion", "#0A0A0B", "#1C1A18", "#12100E", "#FF6D1F", "#FFF7F0", "#3D2A1E"),
    OCEAN_NIGHT("Ocean", "#071019", "#102133", "#0B1826", "#38BDF8", "#E6F4FF", "#1E3A54"),
    FOREST("Forest", "#08120C", "#12241A", "#0D1A13", "#34D399", "#E8FFF3", "#1F3D2D"),
    PAPER_LIGHT("Paper", "#ECECE7", "#FFFFFF", "#DCDBD5", "#D95B16", "#181818", "#C8C7C1"),
    CUSTOM("Custom", "#000000", "#1C1C1E", "#121214", "#FF6D1F", "#FFFFFF", "#2E2E32"),
}

enum class KeyboardLanguage(val code: String, val label: String) {
    PT_BR("pt-BR", "PT-BR"),
    EN_US("en-US", "EN-US"),
}

enum class OneHandedMode {
    OFF,
    LEFT,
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
    val keyHeightDp: Int = 46,
    val cornerRadiusDp: Int = 9,
    val keyGapDp: Int = 4,
    val bottomPaddingDp: Int = 10,
    val keyOpacityPercent: Int = 100,
    val showBorders: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val showNumberRow: Boolean = true,
    val hapticMs: Int = 14,
    val keySound: Boolean = false,
    val showKeyPopup: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val showSuggestions: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
) {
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
