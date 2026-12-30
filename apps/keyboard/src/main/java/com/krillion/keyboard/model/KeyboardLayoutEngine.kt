package com.krillion.keyboard.model

/**
 * Gerador puro de layouts de teclado: PT-BR (com `ç` e acentos), EN-US, símbolos, numérico e emojis.
 */
object KeyboardLayoutEngine {
    val accentMap: Map<String, List<String>> = mapOf(
        "a" to listOf("á", "à", "â", "ã", "ä", "å"),
        "e" to listOf("é", "è", "ê", "ë"),
        "i" to listOf("í", "ì", "î", "ï"),
        "o" to listOf("ó", "ò", "ô", "õ", "ö"),
        "u" to listOf("ú", "ù", "û", "ü"),
        "c" to listOf("ç"),
        "n" to listOf("ñ"),
        "y" to listOf("ý", "ÿ"),
        "s" to listOf("ß", "ś", "š"),
    )

    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "faces" to listOf("😀", "😃", "😄", "😁", "😅", "😂", "🤣", "😊", "😇", "😉", "😍", "😘", "😎", "🤩", "🤔", "😴", "😢", "😭", "😡", "🤯", "🥳", "🤗", "🙏", "👍", "👎", "👏", "🔥", "❤️"),
        "objects" to listOf("⭐", "✨", "⚡", "💥", "🎉", "🎊", "🏆", "🚀", "💡", "🔒", "🔑", "📱", "💻", "🎧", "🎵", "📸", "🎬", "📝", "📅", "⏰", "☀️", "🌙", "☁️", "🌧️", "🌈", "🌿", "☕", "🍕"),
        "symbols" to listOf("✓", "✔", "✕", "✗", "→", "←", "↑", "↓", "↔", "•", "…", "§", "°", "€", "£", "¥", "R$", "±", "×", "÷", "≈", "≠", "≤", "≥", "∞", "©", "®", "™"),
    )

    fun buildRows(
        layer: KeyboardLayer,
        language: KeyboardLanguage,
        shiftState: ShiftState,
        showNumberRow: Boolean,
        spaceLabel: String,
    ): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        return when (layer) {
            KeyboardLayer.ALPHA -> {
                val rows = mutableListOf<List<KeySpec>>()
                if (showNumberRow) {
                    rows += listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) }
                }
                rows += rowOfChars("qwertyuiop", upper)
                if (language == KeyboardLanguage.PT_BR) {
                    rows += rowOfChars("asdfghjklç", upper)
                } else {
                    rows += rowOfChars("asdfghjkl", upper)
                }
                val shiftLabel = when (shiftState) {
                    ShiftState.OFF -> "⇧"
                    ShiftState.SHIFT -> "⬆"
                    ShiftState.CAPS_LOCK -> "⇪"
                }
                val zRow = mutableListOf(
                    KeySpec(shiftLabel, action = KeyAction.SHIFT, weight = 1.45f, isSpecial = true, isAccent = shiftState != ShiftState.OFF),
                )
                zRow += rowOfChars("zxcvbnm", upper)
                zRow += KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.45f, isSpecial = true)
                rows += zRow
                rows += listOf(
                    KeySpec("?123", action = KeyAction.TOGGLE_SYMBOLS_1, weight = 1.4f, isSpecial = true),
                    KeySpec(",", popupChars = listOf(";", ":")),
                    KeySpec("EMO", action = KeyAction.EMOJI, weight = 1.0f, isSpecial = true),
                    KeySpec(spaceLabel, output = " ", action = KeyAction.SPACE, weight = 4.2f),
                    KeySpec(".", popupChars = listOf("?", "!", ",", ":", ";", "-", "'")),
                    KeySpec("OK", action = KeyAction.ENTER, weight = 1.5f, isAccent = true),
                )
                rows
            }
            KeyboardLayer.SYMBOLS_1 -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) },
                listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").map { KeySpec(it) },
                listOf(
                    KeySpec("=\\<", action = KeyAction.TOGGLE_SYMBOLS_2, weight = 1.5f, isSpecial = true),
                    KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"), KeySpec(";"), KeySpec("!"), KeySpec("?"),
                    KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true),
                ),
                listOf(
                    KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, weight = 1.5f, isSpecial = true),
                    KeySpec(","),
                    KeySpec(language.label, action = KeyAction.SWITCH_LANG, weight = 1.2f, isSpecial = true),
                    KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 3.8f),
                    KeySpec("."),
                    KeySpec("OK", action = KeyAction.ENTER, weight = 1.5f, isAccent = true),
                ),
            )
            KeyboardLayer.SYMBOLS_2 -> listOf(
                listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
                listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
                listOf(
                    KeySpec("?123", action = KeyAction.TOGGLE_SYMBOLS_1, weight = 1.5f, isSpecial = true),
                    KeySpec("%"), KeySpec("©"), KeySpec("®"), KeySpec("™"), KeySpec("+"), KeySpec("["), KeySpec("]"),
                    KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true),
                ),
                listOf(
                    KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, weight = 1.5f, isSpecial = true),
                    KeySpec("<"), KeySpec(">"),
                    KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 3.8f),
                    KeySpec("."),
                    KeySpec("OK", action = KeyAction.ENTER, weight = 1.5f, isAccent = true),
                ),
            )
            KeyboardLayer.NUMPAD -> listOf(
                listOf(KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("-", isSpecial = true)),
                listOf(KeySpec("4"), KeySpec("5"), KeySpec("6"), KeySpec("+", isSpecial = true)),
                listOf(KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("DEL", action = KeyAction.BACKSPACE, isSpecial = true)),
                listOf(
                    KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, isSpecial = true),
                    KeySpec("0"),
                    KeySpec("."),
                    KeySpec("OK", action = KeyAction.ENTER, isAccent = true),
                ),
            )
            KeyboardLayer.EMOJI, KeyboardLayer.CLIPBOARD -> emptyList()
        }
    }

    private fun rowOfChars(chars: String, upper: Boolean): List<KeySpec> =
        chars.map { ch ->
            val base = ch.toString()
            val label = if (upper) base.uppercase() else base
            val accents = accentMap[base].orEmpty().map { if (upper) it.uppercase() else it }
            KeySpec(label = label, output = label, popupChars = accents)
        }

    fun parseHexColor(hex: String, fallback: Int): Int {
        val clean = hex.trim().removePrefix("#")
        return if (clean.length == 6) {
            clean.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() } ?: fallback
        } else {
            fallback
        }
    }
}
