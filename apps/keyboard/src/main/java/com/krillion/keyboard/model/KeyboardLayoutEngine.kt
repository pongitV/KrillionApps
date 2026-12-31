package com.krillion.keyboard.model

/**
 * Gerador puro de layouts de teclado: PT-BR, QWERTY, AZERTY, Colemak, dividido, simbolos, numerico e emojis.
 */
object KeyboardLayoutEngine {
    val accentMap: Map<String, List<String>> = mapOf(
        "a" to listOf("á", "ã", "â", "à", "ä", "å"),
        "e" to listOf("é", "ê", "è", "ë"),
        "i" to listOf("í", "î", "ì", "ï"),
        "o" to listOf("ó", "õ", "ô", "ò", "ö"),
        "u" to listOf("ú", "û", "ù", "ü"),
        "c" to listOf("ç"),
        "n" to listOf("ñ"),
        "y" to listOf("ý", "ÿ"),
        "s" to listOf("ś", "ß", "š"),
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
        variant: KeyboardVariant = KeyboardVariant.QWERTY,
        showEmojiKey: Boolean = false,
        splitMode: Boolean = false,
    ): List<List<KeySpec>> {
        val upper = shiftState != ShiftState.OFF
        return when (layer) {
            KeyboardLayer.ALPHA -> {
                val (row1Chars, row2Chars, row3Chars) = when (variant) {
                    KeyboardVariant.QWERTY_BR -> Triple("qwertyuiop", "asdfghjklç", "zxcvbnm")
                    KeyboardVariant.QWERTY -> Triple("qwertyuiop", "asdfghjkl", "zxcvbnm")
                    KeyboardVariant.AZERTY -> Triple("azertyuiop", "qsdfghjklm", "wxcvbn")
                    KeyboardVariant.COLEMAK -> Triple("qwfpgjluy", "arstdhneio", "zxcvbkm")
                }
                val rows = mutableListOf<List<KeySpec>>()
                if (showNumberRow) {
                    rows += listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) }
                }
                rows += rowOfChars(row1Chars, upper)
                rows += rowOfChars(row2Chars, upper)
                val zRow = mutableListOf(
                    KeySpec("SH", action = KeyAction.SHIFT, weight = 1.5f, isSpecial = true, isAccent = shiftState != ShiftState.OFF),
                )
                zRow += rowOfChars(row3Chars, upper)
                zRow += KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true)
                rows += zRow

                val bottomRow = mutableListOf<KeySpec>()
                bottomRow += KeySpec("!#1", action = KeyAction.TOGGLE_SYMBOLS_1, weight = 1.45f, isSpecial = true)
                bottomRow += KeySpec(language.label, action = KeyAction.SWITCH_LANG, weight = 1.0f, isSpecial = true)
                bottomRow += KeySpec(",", popupChars = listOf(";", ":"), weight = 1.0f)
                val spaceWeight = 3.9f
                if (splitMode) {
                    val halfWeight = spaceWeight / 2f
                    bottomRow += KeySpec(spaceLabel, output = " ", action = KeyAction.SPACE, weight = halfWeight)
                    bottomRow += KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = halfWeight)
                } else {
                    bottomRow += KeySpec(spaceLabel, output = " ", action = KeyAction.SPACE, weight = spaceWeight)
                }
                bottomRow += KeySpec(".", popupChars = listOf("?", "!", ",", ":", ";", "-", "'"), weight = 1.0f)
                bottomRow += KeySpec("OK", action = KeyAction.ENTER, weight = 1.65f, isSpecial = true)
                rows += bottomRow
                rows
            }
            KeyboardLayer.SYMBOLS_1 -> {
                val spaceRow = buildList {
                    add(KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, weight = 1.5f, isSpecial = true))
                    add(KeySpec(","))
                    add(KeySpec(language.label, action = KeyAction.SWITCH_LANG, weight = 1.2f, isSpecial = true))
                    if (splitMode) {
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 1.9f))
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 1.9f))
                    } else {
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 3.8f))
                    }
                    add(KeySpec("."))
                    add(KeySpec("OK", action = KeyAction.ENTER, weight = 1.5f, isSpecial = true))
                }
                listOf(
                    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { KeySpec(it) },
                    listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").map { KeySpec(it) },
                    listOf(
                        KeySpec("=\\<", action = KeyAction.TOGGLE_SYMBOLS_2, weight = 1.5f, isSpecial = true),
                        KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"), KeySpec(";"), KeySpec("!"), KeySpec("?"),
                        KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true),
                    ),
                    spaceRow,
                )
            }
            KeyboardLayer.SYMBOLS_2 -> {
                val spaceRow = buildList {
                    add(KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, weight = 1.5f, isSpecial = true))
                    add(KeySpec("<"))
                    add(KeySpec(">"))
                    if (splitMode) {
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 1.9f))
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 1.9f))
                    } else {
                        add(KeySpec(" ", output = " ", action = KeyAction.SPACE, weight = 3.8f))
                    }
                    add(KeySpec("."))
                    add(KeySpec("OK", action = KeyAction.ENTER, weight = 1.5f, isSpecial = true))
                }
                listOf(
                    listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆").map { KeySpec(it) },
                    listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").map { KeySpec(it) },
                    listOf(
                        KeySpec("?123", action = KeyAction.TOGGLE_SYMBOLS_1, weight = 1.5f, isSpecial = true),
                        KeySpec("%"), KeySpec("©"), KeySpec("®"), KeySpec("™"), KeySpec("+"), KeySpec("["), KeySpec("]"),
                        KeySpec("DEL", action = KeyAction.BACKSPACE, weight = 1.5f, isSpecial = true),
                    ),
                    spaceRow,
                )
            }
            KeyboardLayer.NUMPAD -> listOf(
                listOf(KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("-", isSpecial = true)),
                listOf(KeySpec("4"), KeySpec("5"), KeySpec("6"), KeySpec("+", isSpecial = true)),
                listOf(KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("DEL", action = KeyAction.BACKSPACE, isSpecial = true)),
                listOf(
                    KeySpec("ABC", action = KeyAction.TOGGLE_ALPHA, isSpecial = true),
                    KeySpec("0"),
                    KeySpec("."),
                    KeySpec("OK", action = KeyAction.ENTER, isSpecial = true),
                ),
            )
            KeyboardLayer.EMOJI, KeyboardLayer.CLIPBOARD -> emptyList()
        }
    }

    fun shouldInsertNewlineOnEnter(
        inputType: Int,
        imeOptions: Int,
        enterKeySends: Boolean,
        imeMaskAction: Int,
        imeActionNone: Int,
        imeActionUnspecified: Int,
        imeActionSend: Int,
        imeFlagNoEnterAction: Int,
        typeTextFlagMultiLine: Int,
    ): Boolean {
        val noEnterAction = (imeOptions and imeFlagNoEnterAction) != 0
        if (noEnterAction) return true
        val isMultiLine = (inputType and typeTextFlagMultiLine) != 0
        val actionId = imeOptions and imeMaskAction
        if (actionId == imeActionNone || actionId == imeActionUnspecified) return true
        if (actionId == imeActionSend && !enterKeySends) return true
        if (isMultiLine && !enterKeySends) return true
        return false
    }

    fun resolveLongPressEnterAction(
        imeOptions: Int,
        imeMaskAction: Int,
        imeActionNone: Int,
        imeActionUnspecified: Int,
        imeActionSend: Int,
    ): Int {
        val actionId = imeOptions and imeMaskAction
        return if (actionId != imeActionNone && actionId != imeActionUnspecified) {
            actionId
        } else {
            imeActionSend
        }
    }

    fun splitRowIndex(row: List<KeySpec>): Int {
        val firstSpace = row.indexOfFirst { it.action == KeyAction.SPACE }
        val lastSpace = row.indexOfLast { it.action == KeyAction.SPACE }
        if (firstSpace >= 0 && lastSpace > firstSpace) {
            return firstSpace + 1
        }
        return (row.size + 1) / 2
    }

    private fun rowOfChars(chars: String, upper: Boolean): List<KeySpec> =
        chars.map { ch ->
            val base = ch.toString()
            val label = if (upper) base.uppercase() else base
            val accents = accentMap[base].orEmpty().map { if (upper) it.uppercase() else it }
            KeySpec(label = label, output = label, popupChars = accents)
        }

    data class AccentPopupPalette(
        val surfaceColor: Int,
        val borderColor: Int,
        val textColor: Int,
        val selectedBgColor: Int,
    )

    fun resolveAccentPopupPalette(
        bgColor: Int,
        keyBase: Int,
        specialBase: Int,
        borderColor: Int,
        textColor: Int,
        accentColor: Int,
    ): AccentPopupPalette {
        val r = (bgColor shr 16) and 0xFF
        val g = (bgColor shr 8) and 0xFF
        val b = bgColor and 0xFF
        val isDarkBg = (0.299 * r + 0.587 * g + 0.114 * b) <= 155.0
        val surface = (if (isDarkBg) specialBase else keyBase) or 0xFF000000.toInt()
        val border = borderColor or 0xFF000000.toInt()
        return AccentPopupPalette(
            surfaceColor = surface,
            borderColor = border,
            textColor = textColor,
            selectedBgColor = accentColor,
        )
    }

    enum class BackspaceMode {
        DELETE_SELECTION,
        DELETE_BEFORE_CODE_UNITS,
        DELETE_FORWARD_LEADING_WHITESPACE,
        SEND_KEYCODE_DEL,
    }

    data class BackspacePlan(
        val mode: BackspaceMode,
        val count: Int = 1,
    )

    fun isRemovableLeadingBlank(ch: Char): Boolean =
        ch == ' ' || ch == '\u00A0' || ch == '\t' || ch == '\n' || ch == '\r' || ch == '\u200B' || ch == '\uFEFF'

    fun planBackspace(
        selectedText: CharSequence?,
        selectionStart: Int,
        selectionEnd: Int,
        textBeforeCursor: CharSequence?,
        textAfterCursor: CharSequence?,
        inputTypeIsNull: Boolean,
    ): BackspacePlan {
        if (!selectedText.isNullOrEmpty() || (selectionStart >= 0 && selectionEnd >= 0 && selectionStart != selectionEnd)) {
            return BackspacePlan(BackspaceMode.DELETE_SELECTION, 0)
        }
        if (inputTypeIsNull) {
            return BackspacePlan(BackspaceMode.SEND_KEYCODE_DEL, 1)
        }
        if (!textBeforeCursor.isNullOrEmpty()) {
            val len = textBeforeCursor.length
            val count = when {
                textBeforeCursor.endsWith("\r\n") -> 2
                len >= 2 &&
                    Character.isLowSurrogate(textBeforeCursor[len - 1]) &&
                    Character.isHighSurrogate(textBeforeCursor[len - 2]) -> 2
                else -> 1
            }
            return BackspacePlan(BackspaceMode.DELETE_BEFORE_CODE_UNITS, count)
        }
        if (!textAfterCursor.isNullOrEmpty() && isRemovableLeadingBlank(textAfterCursor[0])) {
            val count = if (textAfterCursor.startsWith("\r\n")) 2 else 1
            return BackspacePlan(BackspaceMode.DELETE_FORWARD_LEADING_WHITESPACE, count)
        }
        return BackspacePlan(BackspaceMode.SEND_KEYCODE_DEL, 1)
    }

    class ShiftSession {
        var state = ShiftState.SHIFT
        private var lastTapMs: Long? = null

        fun tap(nowMs: Long) {
            val previous = lastTapMs
            state = when {
                state == ShiftState.CAPS_LOCK -> ShiftState.OFF
                previous != null && nowMs - previous in 0L until 360L -> ShiftState.CAPS_LOCK
                state == ShiftState.SHIFT -> ShiftState.OFF
                else -> ShiftState.SHIFT
            }
            lastTapMs = nowMs
        }

        fun consume() {
            if (state == ShiftState.SHIFT) state = ShiftState.OFF
            lastTapMs = null
        }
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
