package com.krillion.keyboard

import com.krillion.keyboard.model.KeyAction
import com.krillion.keyboard.model.KeyboardAlignment
import com.krillion.keyboard.model.KeyboardDatabase
import com.krillion.keyboard.model.KeyboardJsonCodec
import com.krillion.keyboard.model.KeyboardLanguage
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardLayoutMode
import com.krillion.keyboard.model.KeyboardSettings
import com.krillion.keyboard.model.KeyboardSuggestionEngine
import com.krillion.keyboard.model.KeyboardThemeColors
import com.krillion.keyboard.model.KeyboardThemePreset
import com.krillion.keyboard.model.KeyboardVariant
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineTest {
    @Test
    fun ptBrLayoutIncludesCedillaAndNumberRow() {
        val samsungDefault = KeyboardLayoutEngine.buildRows(
            layer = KeyboardLayer.ALPHA,
            language = KeyboardLanguage.PT_BR,
            shiftState = ShiftState.OFF,
            showNumberRow = true,
            spaceLabel = "PT-BR",
        )
        assertEquals(5, samsungDefault.size)
        assertEquals(9, samsungDefault[2].size) // staggered 9-key home row
        assertEquals(KeyAction.TOGGLE_SYMBOLS_1, samsungDefault[4].first().action)
        assertEquals("!#1", samsungDefault[4].first().label)
        assertEquals(KeyAction.SWITCH_LANG, samsungDefault[4][1].action)
        assertEquals(KeyAction.ENTER, samsungDefault[4].last().action)
        assertEquals(10.0f, samsungDefault[1].sumOf { it.weight.toDouble() }.toFloat(), 0.01f)
        assertEquals(10.0f, samsungDefault[3].sumOf { it.weight.toDouble() }.toFloat(), 0.01f)
        assertEquals(10.0f, samsungDefault[4].sumOf { it.weight.toDouble() }.toFloat(), 0.01f)

        val ptBrRows = KeyboardLayoutEngine.buildRows(
            layer = KeyboardLayer.ALPHA,
            language = KeyboardLanguage.PT_BR,
            shiftState = ShiftState.OFF,
            showNumberRow = true,
            spaceLabel = "PT-BR",
            variant = KeyboardVariant.QWERTY_BR,
        )
        assertTrue(ptBrRows[2].map { it.label }.contains("ç"))
    }

    @Test
    fun suggestionEnginePrioritizesUserWords() {
        val suggestions = KeyboardSuggestionEngine.suggest(
            prefix = "kril",
            language = KeyboardLanguage.PT_BR,
            userWords = listOf("Krillion", "krill"),
        )
        assertTrue(suggestions.any { it.equals("krillion", ignoreCase = true) })
        assertEquals("ola", KeyboardSuggestionEngine.extractTrailingWord("oi ola"))
    }

    @Test
    fun keyboardJsonCodecRoundTripsCustomization() {
        val db = KeyboardDatabase(
            settings = KeyboardSettings(
                themePreset = KeyboardThemePreset.CUSTOM,
                customColors = KeyboardThemeColors(accentHex = "#00FFAA"),
                variant = KeyboardVariant.AZERTY,
                layoutMode = KeyboardLayoutMode.SPLIT,
                alignment = KeyboardAlignment.RIGHT,
                widthPercent = 88,
                splitGapDp = 52,
                sidePaddingDp = 8,
                keyHeightDp = 54,
                cornerRadiusDp = 16,
                keyTextSizeSp = 21,
                boldKeyLabels = true,
                showKeyHints = false,
                borderWidthDp = 2,
                keyShadow = true,
                showToolbar = false,
                showEmojiKey = false,
                longPressDelayMs = 240,
                enterKeySends = true,
                dictionaryEnabled = false,
                personalDictionaryEnabled = false,
                incognitoMode = true,
                oneHandedMode = OneHandedMode.RIGHT,
            ),
            userWords = listOf("Krillion"),
            clipboardHistory = listOf("snippet"),
        )
        val decoded = KeyboardJsonCodec.decode(KeyboardJsonCodec.encode(db))
        assertNotNull(decoded)
        val s = decoded!!.settings
        assertEquals(KeyboardThemePreset.CUSTOM, s.themePreset)
        assertEquals("#00FFAA", s.customColors.accentHex)
        assertEquals(KeyboardVariant.AZERTY, s.variant)
        assertEquals(KeyboardLayoutMode.SPLIT, s.layoutMode)
        assertEquals(KeyboardAlignment.RIGHT, s.alignment)
        assertEquals(88, s.widthPercent)
        assertEquals(52, s.splitGapDp)
        assertEquals(8, s.sidePaddingDp)
        assertEquals(54, s.keyHeightDp)
        assertEquals(21, s.keyTextSizeSp)
        assertTrue(s.boldKeyLabels)
        assertTrue(!s.showKeyHints)
        assertEquals(2, s.borderWidthDp)
        assertTrue(s.keyShadow)
        assertTrue(!s.showToolbar)
        assertTrue(!s.showEmojiKey)
        assertEquals(240, s.longPressDelayMs)
        assertTrue(s.enterKeySends)
        assertTrue(!s.dictionaryEnabled)
        assertTrue(!s.personalDictionaryEnabled)
        assertTrue(s.incognitoMode)
        assertEquals(OneHandedMode.RIGHT, s.oneHandedMode)
        assertEquals(listOf("Krillion"), decoded.userWords)
    }

    @Test
    fun splitLayoutAndVariantsAndPrivacyFiltersWork() {
        val splitRows = KeyboardLayoutEngine.buildRows(
            layer = KeyboardLayer.ALPHA,
            language = KeyboardLanguage.PT_BR,
            shiftState = ShiftState.OFF,
            showNumberRow = false,
            spaceLabel = "PT-BR",
            variant = KeyboardVariant.AZERTY,
            showEmojiKey = false,
            splitMode = true,
        )
        assertEquals("a", splitRows[0].first().label)
        val bottomRow = splitRows.last()
        assertEquals(2, bottomRow.count { it.action == KeyAction.SPACE })
        assertTrue(bottomRow.none { it.action == KeyAction.EMOJI })
        val splitIdx = KeyboardLayoutEngine.splitRowIndex(bottomRow)
        assertEquals(KeyAction.SPACE, bottomRow[splitIdx - 1].action)
        assertEquals(KeyAction.SPACE, bottomRow[splitIdx].action)

        val colemakRows = KeyboardLayoutEngine.buildRows(
            layer = KeyboardLayer.ALPHA,
            language = KeyboardLanguage.EN_US,
            shiftState = ShiftState.OFF,
            showNumberRow = false,
            spaceLabel = "EN",
            variant = KeyboardVariant.COLEMAK,
        )
        assertEquals("f", colemakRows[0][2].label)

        assertTrue(
            KeyboardSuggestionEngine.suggest(
                prefix = "kril",
                language = KeyboardLanguage.PT_BR,
                userWords = listOf("Krillion"),
                useBuiltInDictionary = false,
                usePersonalDictionary = false,
            ).isEmpty(),
        )
        assertTrue(
            KeyboardSuggestionEngine.suggest(
                prefix = "kril",
                language = KeyboardLanguage.PT_BR,
                userWords = listOf("Krillion"),
                useBuiltInDictionary = true,
                usePersonalDictionary = false,
            ).none { it.equals("krillion", ignoreCase = true) },
        )
    }

    @Test
    fun enterKeyDefaultsToNewlineForMultilineAndSendFields() {
        val mask = 0xFF
        val none = 0
        val unspec = 1
        val send = 4
        val search = 3
        val flagNoEnter = 0x40000000
        val multiLine = 0x00020000

        // Send action with enterKeySends=false must insert newline
        assertTrue(
            KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                inputType = 0, imeOptions = send, enterKeySends = false,
                imeMaskAction = mask, imeActionNone = none, imeActionUnspecified = unspec,
                imeActionSend = send, imeFlagNoEnterAction = flagNoEnter, typeTextFlagMultiLine = multiLine,
            ),
        )
        // Send action with enterKeySends=true sends
        assertTrue(
            !KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                inputType = 0, imeOptions = send, enterKeySends = true,
                imeMaskAction = mask, imeActionNone = none, imeActionUnspecified = unspec,
                imeActionSend = send, imeFlagNoEnterAction = flagNoEnter, typeTextFlagMultiLine = multiLine,
            ),
        )
        // Multi-line field always breaks line when enterKeySends=false
        assertTrue(
            KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                inputType = multiLine, imeOptions = search, enterKeySends = false,
                imeMaskAction = mask, imeActionNone = none, imeActionUnspecified = unspec,
                imeActionSend = send, imeFlagNoEnterAction = flagNoEnter, typeTextFlagMultiLine = multiLine,
            ),
        )
        // Single-line Search action performs search
        assertTrue(
            !KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                inputType = 0, imeOptions = search, enterKeySends = false,
                imeMaskAction = mask, imeActionNone = none, imeActionUnspecified = unspec,
                imeActionSend = send, imeFlagNoEnterAction = flagNoEnter, typeTextFlagMultiLine = multiLine,
            ),
        )
        // IME_FLAG_NO_ENTER_ACTION always inserts newline
        assertTrue(
            KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                inputType = 0, imeOptions = send or flagNoEnter, enterKeySends = true,
                imeMaskAction = mask, imeActionNone = none, imeActionUnspecified = unspec,
                imeActionSend = send, imeFlagNoEnterAction = flagNoEnter, typeTextFlagMultiLine = multiLine,
            ),
        )
    }

    @Test
    fun enterKeyIsNeverAccentAndBottomRowHasNoEmojiKey() {
        listOf(KeyboardLayer.ALPHA, KeyboardLayer.SYMBOLS_1, KeyboardLayer.SYMBOLS_2, KeyboardLayer.NUMPAD).forEach { layer ->
            val rows = KeyboardLayoutEngine.buildRows(
                layer = layer,
                language = KeyboardLanguage.PT_BR,
                shiftState = ShiftState.OFF,
                showNumberRow = true,
                spaceLabel = "PT-BR",
                showEmojiKey = true,
            )
            val enterKey = rows.flatten().first { it.action == KeyAction.ENTER }
            assertTrue("Enter must not be accent on $layer", !enterKey.isAccent)
            assertTrue("Enter must be special on $layer", enterKey.isSpecial)
            if (layer == KeyboardLayer.ALPHA) {
                assertTrue(rows.last().none { it.action == KeyAction.EMOJI })
                assertTrue(rows.last().any { it.action == KeyAction.SWITCH_LANG })
            }
        }
        assertTrue(KeyboardLayoutEngine.accentMap["a"].orEmpty().contains("ã"))
        assertTrue(KeyboardLayoutEngine.accentMap["c"].orEmpty().contains("ç"))
    }

    @Test
    fun longPressEnterResolvesExplicitActionOrFallsBackToSend() {
        val mask = 0xFF
        val none = 1
        val unspec = 0
        val send = 4
        val search = 3
        val flagNoEnter = 0x40000000

        assertEquals(
            search,
            KeyboardLayoutEngine.resolveLongPressEnterAction(
                imeOptions = search or flagNoEnter,
                imeMaskAction = mask,
                imeActionNone = none,
                imeActionUnspecified = unspec,
                imeActionSend = send,
            ),
        )
        assertEquals(
            send,
            KeyboardLayoutEngine.resolveLongPressEnterAction(
                imeOptions = none,
                imeMaskAction = mask,
                imeActionNone = none,
                imeActionUnspecified = unspec,
                imeActionSend = send,
            ),
        )
        assertEquals(
            send,
            KeyboardLayoutEngine.resolveLongPressEnterAction(
                imeOptions = unspec,
                imeMaskAction = mask,
                imeActionNone = none,
                imeActionUnspecified = unspec,
                imeActionSend = send,
            ),
        )
    }

    @Test
    fun accentPopupPaletteFollowsCurrentTheme() {
        val amoled = KeyboardLayoutEngine.resolveAccentPopupPalette(
            bgColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.bgHex, 0),
            keyBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.keyHex, 0),
            specialBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.specialKeyHex, 0),
            borderColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.borderHex, 0),
            textColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.textHex, 0),
            accentColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.AMOLED.accentHex, 0),
        )
        assertEquals(0xFF141418.toInt(), amoled.surfaceColor)
        assertEquals(0xFF2C2C30.toInt(), amoled.borderColor)
        assertEquals(0xFFFFFFFF.toInt(), amoled.textColor)
        assertEquals(0xFFFF6D1F.toInt(), amoled.selectedBgColor)

        val ocean = KeyboardLayoutEngine.resolveAccentPopupPalette(
            bgColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.bgHex, 0),
            keyBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.keyHex, 0),
            specialBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.specialKeyHex, 0),
            borderColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.borderHex, 0),
            textColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.textHex, 0),
            accentColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.OCEAN_NIGHT.accentHex, 0),
        )
        assertEquals(0xFF0B1826.toInt(), ocean.surfaceColor)
        assertEquals(0xFF1E3A54.toInt(), ocean.borderColor)

        val paper = KeyboardLayoutEngine.resolveAccentPopupPalette(
            bgColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.bgHex, 0),
            keyBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.keyHex, 0),
            specialBase = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.specialKeyHex, 0),
            borderColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.borderHex, 0),
            textColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.textHex, 0),
            accentColor = KeyboardLayoutEngine.parseHexColor(KeyboardThemePreset.PAPER_LIGHT.accentHex, 0),
        )
        assertEquals(0xFFFFFFFF.toInt(), paper.surfaceColor)
        assertEquals(0xFFC8C7C1.toInt(), paper.borderColor)
        assertEquals(0xFF181818.toInt(), paper.textColor)
    }

    @Test
    fun acuteIsFirstAccentForVowels() {
        assertEquals("á", KeyboardLayoutEngine.accentMap["a"]?.first())
        assertEquals("é", KeyboardLayoutEngine.accentMap["e"]?.first())
        assertEquals("í", KeyboardLayoutEngine.accentMap["i"]?.first())
        assertEquals("ó", KeyboardLayoutEngine.accentMap["o"]?.first())
        assertEquals("ú", KeyboardLayoutEngine.accentMap["u"]?.first())
        assertEquals("ý", KeyboardLayoutEngine.accentMap["y"]?.first())
        assertEquals("ś", KeyboardLayoutEngine.accentMap["s"]?.first())
        assertEquals("ç", KeyboardLayoutEngine.accentMap["c"]?.first())
    }

    @Test
    fun planBackspaceHandlesCutLeadingBlankSelectionAndSurrogates() {
        // Active selected text
        val sel = KeyboardLayoutEngine.planBackspace("cut", 0, 3, "a", "b", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_SELECTION, sel.mode)

        // Null selectedText but selection range differs
        val selRange = KeyboardLayoutEngine.planBackspace(null, 2, 5, "ab", "cd", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_SELECTION, selRange.mode)

        // Trailing space before cursor
        val trail = KeyboardLayoutEngine.planBackspace(null, 4, 4, "abc ", "def", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_BEFORE_CODE_UNITS, trail.mode)
        assertEquals(1, trail.count)

        // Surrogate pair emoji and CRLF before cursor
        val emoji = KeyboardLayoutEngine.planBackspace(null, 2, 2, "\uD83D\uDE00", "", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_BEFORE_CODE_UNITS, emoji.mode)
        assertEquals(2, emoji.count)

        val crlf = KeyboardLayoutEngine.planBackspace(null, 2, 2, "\r\n", "", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_BEFORE_CODE_UNITS, crlf.mode)
        assertEquals(2, crlf.count)

        // Cut from start leaving leading space or newline
        val leadSpace = KeyboardLayoutEngine.planBackspace(null, 0, 0, "", " mundo", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_FORWARD_LEADING_WHITESPACE, leadSpace.mode)
        assertEquals(1, leadSpace.count)

        val leadNl = KeyboardLayoutEngine.planBackspace(null, 0, 0, "", "\nlinha", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_FORWARD_LEADING_WHITESPACE, leadNl.mode)
        assertEquals(1, leadNl.count)

        val leadCrlf = KeyboardLayoutEngine.planBackspace(null, 0, 0, "", "\r\nlinha", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.DELETE_FORWARD_LEADING_WHITESPACE, leadCrlf.mode)
        assertEquals(2, leadCrlf.count)

        // Normal letter after cursor at start must NOT delete forward
        val leadLetter = KeyboardLayoutEngine.planBackspace(null, 0, 0, "", "mundo", false)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.SEND_KEYCODE_DEL, leadLetter.mode)

        // inputTypeIsNull uses hardware DEL
        val rawField = KeyboardLayoutEngine.planBackspace(null, 0, 0, "abc", "", true)
        assertEquals(KeyboardLayoutEngine.BackspaceMode.SEND_KEYCODE_DEL, rawField.mode)
    }

    @Test
    fun reopeningStartsWithOneShotShiftEvenAfterCapsLockOrRecentTap() {
        val first = KeyboardLayoutEngine.ShiftSession()
        first.tap(1000)
        first.tap(1100)
        first.consume()
        assertEquals(ShiftState.CAPS_LOCK, first.state)

        val reopened = KeyboardLayoutEngine.ShiftSession()
        assertEquals(ShiftState.SHIFT, reopened.state)
        reopened.tap(1200)
        assertEquals(ShiftState.OFF, reopened.state)

        val next = KeyboardLayoutEngine.ShiftSession()
        assertEquals(ShiftState.SHIFT, next.state)
        next.consume()
        assertEquals(ShiftState.OFF, next.state)
    }
}
