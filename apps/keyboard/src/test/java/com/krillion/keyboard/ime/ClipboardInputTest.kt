package com.krillion.keyboard.ime

import android.text.InputType.*
import org.junit.Assert.*
import org.junit.Test

class ClipboardInputTest {
    @Test fun urlIsNotNumericPassword() {
        assertFalse(passwordInput(TYPE_CLASS_TEXT or TYPE_TEXT_VARIATION_URI))
        assertTrue(passwordInput(TYPE_CLASS_NUMBER or TYPE_NUMBER_VARIATION_PASSWORD))
        assertTrue(passwordInput(TYPE_CLASS_TEXT or TYPE_TEXT_VARIATION_WEB_PASSWORD))
    }
}
