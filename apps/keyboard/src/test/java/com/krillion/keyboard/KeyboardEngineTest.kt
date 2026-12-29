package com.krillion.keyboard

import com.krillion.keyboard.model.KeyboardDatabase
import com.krillion.keyboard.model.KeyboardJsonCodec
import com.krillion.keyboard.model.KeyboardLanguage
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardSettings
import com.krillion.keyboard.model.KeyboardSuggestionEngine
import com.krillion.keyboard.model.KeyboardThemeColors
import com.krillion.keyboard.model.KeyboardThemePreset
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardEngineTest {
    @Test
    fun ptBrLayoutIncludesCedillaAndNumberRow() {
        val rows = KeyboardLayoutEngine.buildRows(
            layer = KeyboardLayer.ALPHA,
            language = KeyboardLanguage.PT_BR,
            shiftState = ShiftState.OFF,
            showNumberRow = true,
            spaceLabel = "PT-BR",
        )
        assertEquals(5, rows.size)
        val homeRow = rows[2].map { it.label }
        assertTrue(homeRow.contains("ç"))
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
                keyHeightDp = 54,
                cornerRadiusDp = 16,
                oneHandedMode = OneHandedMode.RIGHT,
            ),
            userWords = listOf("Krillion"),
            clipboardHistory = listOf("snippet"),
        )
        val decoded = KeyboardJsonCodec.decode(KeyboardJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(KeyboardThemePreset.CUSTOM, decoded!!.settings.themePreset)
        assertEquals("#00FFAA", decoded.settings.customColors.accentHex)
        assertEquals(54, decoded.settings.keyHeightDp)
        assertEquals(OneHandedMode.RIGHT, decoded.settings.oneHandedMode)
        assertEquals(listOf("Krillion"), decoded.userWords)
    }
}
