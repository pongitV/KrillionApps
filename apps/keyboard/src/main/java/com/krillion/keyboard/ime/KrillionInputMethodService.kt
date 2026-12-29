package com.krillion.keyboard.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import com.krillion.keyboard.MainActivity
import com.krillion.keyboard.R
import com.krillion.keyboard.data.KeyboardRepository
import com.krillion.keyboard.model.KeyAction
import com.krillion.keyboard.model.KeySpec
import com.krillion.keyboard.model.KeyboardLanguage
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardSuggestionEngine
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState

class KrillionInputMethodService : InputMethodService(), KeyboardListener {
    private lateinit var repository: KeyboardRepository
    private var keyboardView: KrillionKeyboardView? = null
    private var currentLayer: KeyboardLayer = KeyboardLayer.ALPHA
    private var shiftState: ShiftState = ShiftState.OFF
    private var lastShiftTapMs: Long = 0L
    private var lastSpaceTapMs: Long = 0L
    private var isPasswordField: Boolean = false

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
            if (text.isNotBlank() && !isPasswordField) {
                repository.pushClipboardSnippet(text)
                syncView()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = KeyboardRepository.getInstance(this)
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.addPrimaryClipChangedListener(clipboardListener)
        }
    }

    override fun onDestroy() {
        runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.removePrimaryClipChangedListener(clipboardListener)
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = KrillionKeyboardView(this, previewOnly = false).apply {
            listener = this@KrillionInputMethodService
        }
        keyboardView = view
        syncView()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        repository.reloadFromDisk()
        val inputClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        val variation = (info?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        isPasswordField = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        currentLayer = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> KeyboardLayer.NUMPAD
            else -> KeyboardLayer.ALPHA
        }
        updateAutoCap()
        syncView()
    }

    private fun syncView() {
        val db = repository.database.value
        val s = db.settings
        val prefix = if (isPasswordField || !s.showSuggestions) {
            ""
        } else {
            val before = currentInputConnection?.getTextBeforeCursor(40, 0)
            KeyboardSuggestionEngine.extractTrailingWord(before)
        }
        val suggestions = if (prefix.isNotEmpty()) {
            KeyboardSuggestionEngine.suggest(prefix, s.language, db.userWords)
        } else {
            emptyList()
        }
        val spaceLabel = getString(
            if (s.language == KeyboardLanguage.PT_BR) R.string.label_space_pt else R.string.label_space_en,
        )
        keyboardView?.updateState(
            settings = s,
            layer = currentLayer,
            shiftState = shiftState,
            suggestions = suggestions,
            clipboardItems = db.clipboardHistory,
            spaceLabel = spaceLabel,
        )
    }

    private fun updateAutoCap() {
        val s = repository.database.value.settings
        if (!s.autoCapitalize || isPasswordField || shiftState == ShiftState.CAPS_LOCK) return
        val before = currentInputConnection?.getTextBeforeCursor(4, 0)?.toString().orEmpty()
        shiftState = if (before.isEmpty() || before.endsWith(". ") || before.endsWith("? ") || before.endsWith("! ") || before.endsWith("\n")) {
            ShiftState.SHIFT
        } else {
            ShiftState.OFF
        }
    }

    private fun performFeedback() {
        val s = repository.database.value.settings
        if (s.hapticMs > 0) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createOneShot(s.hapticMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if (s.keySound) {
            runCatching {
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
            }
        }
    }

    override fun onKeyPressed(key: KeySpec) {
        val ic = currentInputConnection ?: return
        performFeedback()
        val s = repository.database.value.settings
        when (key.action) {
            KeyAction.CHAR -> {
                ic.commitText(key.output, 1)
                if (shiftState == ShiftState.SHIFT) shiftState = ShiftState.OFF
                if (key.output == "." || key.output == "?" || key.output == "!") {
                    lastSpaceTapMs = 0L
                }
            }
            KeyAction.SHIFT -> {
                val now = System.currentTimeMillis()
                shiftState = when {
                    shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
                    now - lastShiftTapMs < 360L -> ShiftState.CAPS_LOCK
                    shiftState == ShiftState.SHIFT -> ShiftState.OFF
                    else -> ShiftState.SHIFT
                }
                lastShiftTapMs = now
            }
            KeyAction.BACKSPACE -> {
                val selected = ic.getSelectedText(0)
                if (!selected.isNullOrEmpty()) {
                    ic.commitText("", 1)
                } else {
                    ic.deleteSurroundingText(1, 0)
                }
                updateAutoCap()
            }
            KeyAction.SPACE -> {
                val now = System.currentTimeMillis()
                val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                if (s.doubleSpacePeriod && now - lastSpaceTapMs < 360L && before.endsWith(" ") && before.length >= 2 && before[0].isLetterOrDigit()) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    lastSpaceTapMs = 0L
                } else {
                    ic.commitText(" ", 1)
                    lastSpaceTapMs = now
                }
                updateAutoCap()
            }
            KeyAction.ENTER -> {
                val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(actionId)
                } else {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
                updateAutoCap()
            }
            KeyAction.TOGGLE_SYMBOLS_1 -> currentLayer = KeyboardLayer.SYMBOLS_1
            KeyAction.TOGGLE_SYMBOLS_2 -> currentLayer = KeyboardLayer.SYMBOLS_2
            KeyAction.TOGGLE_ALPHA -> currentLayer = KeyboardLayer.ALPHA
            KeyAction.EMOJI -> currentLayer = KeyboardLayer.EMOJI
            KeyAction.SWITCH_LANG -> {
                val nextLang = if (s.language == KeyboardLanguage.PT_BR) KeyboardLanguage.EN_US else KeyboardLanguage.PT_BR
                repository.updateSettings { it.copy(language = nextLang) }
            }
        }
        syncView()
    }

    override fun onCharCommitted(text: String) {
        val ic = currentInputConnection ?: return
        performFeedback()
        ic.commitText(text, 1)
        if (shiftState == ShiftState.SHIFT) shiftState = ShiftState.OFF
        syncView()
    }

    override fun onCursorMove(deltaChars: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (deltaChars > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaChars).coerceAtMost(6)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    override fun onDeletePreviousWord() {
        val ic = currentInputConnection ?: return
        performFeedback()
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        ic.deleteSurroundingText(before.length - idx, 0)
        syncView()
    }

    override fun onSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        performFeedback()
        val before = ic.getTextBeforeCursor(40, 0)
        val trailing = KeyboardSuggestionEngine.extractTrailingWord(before)
        if (trailing.isNotEmpty()) {
            ic.deleteSurroundingText(trailing.length, 0)
        }
        ic.commitText("$word ", 1)
        syncView()
    }

    override fun onClipboardPicked(text: String) {
        currentInputConnection?.commitText(text, 1)
        performFeedback()
        syncView()
    }

    override fun onToolbarLayer(layer: KeyboardLayer) {
        currentLayer = layer
        syncView()
    }

    override fun onToggleOneHanded() {
        repository.updateSettings {
            val next = when (it.oneHandedMode) {
                OneHandedMode.OFF -> OneHandedMode.RIGHT
                OneHandedMode.RIGHT -> OneHandedMode.LEFT
                OneHandedMode.LEFT -> OneHandedMode.OFF
            }
            it.copy(oneHandedMode = next)
        }
        syncView()
    }

    override fun onOpenSettings() {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
