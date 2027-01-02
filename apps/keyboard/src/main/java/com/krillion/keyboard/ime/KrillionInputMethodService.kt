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
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardLayoutMode
import com.krillion.keyboard.model.KeyboardSuggestionEngine
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState

class KrillionInputMethodService : InputMethodService(), KeyboardListener {
    private lateinit var repository: KeyboardRepository
    private var keyboardView: KrillionKeyboardView? = null
    private var currentLayer: KeyboardLayer = KeyboardLayer.ALPHA
    private var shift = KeyboardLayoutEngine.ShiftSession()
    private var lastSpaceTapMs: Long = 0L
    private var isPasswordField: Boolean = false

    // Servicos e efeitos de vibracao cacheados para latencia minima
    private var cachedVibrator: Vibrator? = null
    private var cachedAudioManager: AudioManager? = null
    private var cachedHapticMs: Int = -1
    private var cachedVibrationEffect: VibrationEffect? = null

    // Buffer local da palavra atual para evitar IPC getTextBeforeCursor() a cada tecla
    private val composingWord = StringBuilder(32)
    private var lastCommittedChar: Char? = null
    private var selectionStart: Int = -1
    private var selectionEnd: Int = -1

    private val handlerClips = android.os.Handler(android.os.Looper.getMainLooper())
    private val clipState by lazy { getSharedPreferences("clip_state", MODE_PRIVATE) }
    private val retryClip = Runnable { captureClipboard() }
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        handlerClips.removeCallbacks(retryClip)
        captureClipboard()
        handlerClips.postDelayed(retryClip, 180)
    }

    private fun captureClipboard() {
        val s = repository.database.value.settings
        runCatching {
            val cm = getSystemService(ClipboardManager::class.java) ?: return
            val description = cm.primaryClipDescription ?: return
            val stamp = description.timestamp
            if (stamp > 0 && clipState.getLong("seen", -1) == stamp) return
            fun markSeen() {
                if (stamp > 0) clipState.edit().putLong("seen", stamp).apply()
            }
            if (!s.clipboardHistoryEnabled || s.incognitoMode || isPasswordField) {
                markSeen()
                return
            }
            val clip = cm.primaryClip ?: return
            if (clip.description.timestamp != stamp) return
            markSeen()
            val extras = clip.description?.extras
            val isSensitive = extras?.getBoolean(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    android.content.ClipDescription.EXTRA_IS_SENSITIVE
                } else {
                    com.krillion.core.common.KrillionClipboard.EXTRA_IS_SENSITIVE_COMPAT
                },
                false,
            ) == true || extras?.getBoolean(com.krillion.core.common.KrillionClipboard.EXTRA_IS_SENSITIVE_COMPAT, false) == true
            if (isSensitive) return@runCatching
            val text = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).text }.joinToString("\n")
            if (text.isNotBlank()) {
                repository.pushClipboardSnippet(text)
                syncView()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = KeyboardRepository.getInstance(this)
        cachedVibrator = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
        cachedAudioManager = runCatching {
            getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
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
        handlerClips.removeCallbacks(retryClip)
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

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        isPasswordField = passwordInput(attribute?.inputType ?: 0)
        captureClipboard()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        captureClipboard()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        repository.reloadFromDisk()
        val inputClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        isPasswordField = passwordInput(info?.inputType ?: 0)
        captureClipboard()
        currentLayer = when (inputClass) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> KeyboardLayer.NUMPAD
            else -> KeyboardLayer.ALPHA
        }
        selectionStart = info?.initialSelStart ?: -1
        selectionEnd = info?.initialSelEnd ?: -1
        shift = KeyboardLayoutEngine.ShiftSession()
        lastSpaceTapMs = 0L
        seedComposingBufferFromCursor()
        syncView()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        resetTransientSessionState()
        syncView()
    }

    override fun onFinishInput() {
        if (isPasswordField) captureClipboard()
        isPasswordField = false
        super.onFinishInput()
        resetTransientSessionState()
    }

    private fun resetTransientSessionState() {
        shift = KeyboardLayoutEngine.ShiftSession()
        lastSpaceTapMs = 0L
        lastCommittedChar = null
        composingWord.setLength(0)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (selectionStart == newSelStart && selectionEnd == newSelEnd) return
        selectionStart = newSelStart
        selectionEnd = newSelEnd
        seedComposingBufferFromCursor()
        updateAutoCap(forceFromConnection = true)
        syncView()
    }

    private fun seedComposingBufferFromCursor() {
        composingWord.setLength(0)
        if (isPasswordField || repository.database.value.settings.incognitoMode) {
            lastCommittedChar = null
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        lastCommittedChar = before.lastOrNull()
        val trailing = KeyboardSuggestionEngine.extractTrailingWord(before)
        if (trailing.isNotEmpty()) composingWord.append(trailing)
    }

    private fun syncView() {
        val db = repository.database.value
        val s = db.settings
        val allowSuggestions = !isPasswordField &&
            !s.incognitoMode &&
            s.showSuggestions &&
            (s.dictionaryEnabled || s.personalDictionaryEnabled)
        val prefix = if (allowSuggestions) composingWord.toString() else ""
        val suggestions = if (prefix.isNotEmpty()) {
            KeyboardSuggestionEngine.suggest(
                prefix = prefix,
                language = s.language,
                userWords = db.userWords,
                useBuiltInDictionary = s.dictionaryEnabled,
                usePersonalDictionary = s.personalDictionaryEnabled,
            )
        } else {
            emptyList()
        }
        val spaceLabel = getString(
            if (s.language == KeyboardLanguage.PT_BR) R.string.label_space_pt else R.string.label_space_en,
        )
        keyboardView?.updateState(
            settings = s,
            layer = currentLayer,
            shiftState = shift.state,
            suggestions = suggestions,
            clipboardItems = if (!isPasswordField && s.clipboardHistoryEnabled && !s.incognitoMode) db.clipboardHistory else emptyList(),
            spaceLabel = spaceLabel,
        )
    }

    private fun updateAutoCap(forceFromConnection: Boolean = false) {
        if (isPasswordField) return
        val s = repository.database.value.settings
        if (!s.autoCapitalize || shift.state == ShiftState.CAPS_LOCK) return
        val shouldCap = if (forceFromConnection || lastCommittedChar == null) {
            val before = currentInputConnection?.getTextBeforeCursor(4, 0)?.toString().orEmpty()
            lastCommittedChar = before.lastOrNull()
            before.isEmpty() || before.endsWith(". ") || before.endsWith("? ") || before.endsWith("! ") || before.endsWith("\n")
        } else {
            val c = lastCommittedChar
            c == '\n' || c == '.' || c == '?' || c == '!'
        }
        shift.state = if (shouldCap) ShiftState.SHIFT else ShiftState.OFF
    }

    override fun onKeyDownFeedback() {
        performFeedback()
    }

    private fun performFeedback() {
        val s = repository.database.value.settings
        if (s.hapticMs > 0) {
            val vib = cachedVibrator
            if (vib != null) {
                if (cachedHapticMs != s.hapticMs || cachedVibrationEffect == null) {
                    cachedHapticMs = s.hapticMs
                    cachedVibrationEffect = VibrationEffect.createOneShot(
                        s.hapticMs.toLong(),
                        VibrationEffect.DEFAULT_AMPLITUDE,
                    )
                }
                val eff = cachedVibrationEffect
                if (eff != null) {
                    runCatching { vib.vibrate(eff) }
                }
            }
        }
        if (s.keySound) {
            runCatching { cachedAudioManager?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD) }
        }
    }

    override fun onKeyPressed(key: KeySpec) {
        val ic = currentInputConnection ?: return
        val s = repository.database.value.settings
        when (key.action) {
            KeyAction.CHAR -> {
                ic.commitText(key.output, 1)
                val out = key.output
                if (out.length == 1) {
                    val ch = out[0]
                    lastCommittedChar = ch
                    if (ch.isLetterOrDigit() || ch == '\'') {
                        if (composingWord.length < 32) composingWord.append(ch)
                    } else {
                        composingWord.setLength(0)
                    }
                } else {
                    composingWord.setLength(0)
                    lastCommittedChar = out.lastOrNull()
                }
                shift.consume()
                if (out == "." || out == "?" || out == "!") {
                    lastSpaceTapMs = 0L
                }
            }
            KeyAction.SHIFT -> shift.tap(android.os.SystemClock.elapsedRealtime())
            KeyAction.BACKSPACE -> {
                handleBackspace(ic)
            }
            KeyAction.SPACE -> {
                val now = System.currentTimeMillis()
                val doubleSpaceTriggered = if (s.doubleSpacePeriod && now - lastSpaceTapMs < 360L && lastCommittedChar == ' ') {
                    val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                    before.endsWith(" ") && before.length >= 2 && before[0].isLetterOrDigit()
                } else {
                    false
                }
                val token = if (!isPasswordField && !s.incognitoMode && !doubleSpaceTriggered && ic.getSelectedText(0).isNullOrEmpty()) {
                    ic.getTextBeforeCursor(33, 0)?.toString()?.takeLastWhile { !it.isWhitespace() }.orEmpty()
                } else ""
                val expansion = if (token.length in 1..32) getSharedPreferences("templates", 0).getString(token.lowercase(), null) else null
                if (expansion != null) {
                    ic.beginBatchEdit()
                    try {
                        if (ic.deleteSurroundingText(token.length, 0)) ic.commitText("$expansion ", 1)
                        else ic.commitText(" ", 1)
                    } finally { ic.endBatchEdit() }
                    lastCommittedChar = ' '
                    lastSpaceTapMs = 0L
                } else if (doubleSpaceTriggered) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    lastCommittedChar = '.'
                    lastSpaceTapMs = 0L
                    updateAutoCap(forceFromConnection = false)
                } else {
                    ic.commitText(" ", 1)
                    lastSpaceTapMs = now
                    val shouldCapAfterPunct = lastCommittedChar == '.' || lastCommittedChar == '?' || lastCommittedChar == '!'
                    lastCommittedChar = ' '
                    if (s.autoCapitalize && !isPasswordField && shift.state != ShiftState.CAPS_LOCK) {
                        shift.state = if (shouldCapAfterPunct) ShiftState.SHIFT else ShiftState.OFF
                    }
                }
                composingWord.setLength(0)
            }
            KeyAction.ENTER -> {
                val info = currentInputEditorInfo
                val inputType = info?.inputType ?: 0
                val imeOptions = info?.imeOptions ?: 0
                val insertNewline = KeyboardLayoutEngine.shouldInsertNewlineOnEnter(
                    inputType = inputType,
                    imeOptions = imeOptions,
                    enterKeySends = s.enterKeySends,
                    imeMaskAction = EditorInfo.IME_MASK_ACTION,
                    imeActionNone = EditorInfo.IME_ACTION_NONE,
                    imeActionUnspecified = EditorInfo.IME_ACTION_UNSPECIFIED,
                    imeActionSend = EditorInfo.IME_ACTION_SEND,
                    imeFlagNoEnterAction = EditorInfo.IME_FLAG_NO_ENTER_ACTION,
                    typeTextFlagMultiLine = InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                )
                if (insertNewline) {
                    if (inputType == InputType.TYPE_NULL) {
                        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                    } else {
                        ic.commitText("\n", 1)
                    }
                } else {
                    val actionId = imeOptions and EditorInfo.IME_MASK_ACTION
                    ic.performEditorAction(actionId)
                }
                composingWord.setLength(0)
                lastCommittedChar = '\n'
                updateAutoCap(forceFromConnection = false)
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

    override fun onEnterLongPressed() {
        val ic = currentInputConnection ?: return
        val imeOptions = currentInputEditorInfo?.imeOptions ?: 0
        val actionId = KeyboardLayoutEngine.resolveLongPressEnterAction(
            imeOptions = imeOptions,
            imeMaskAction = EditorInfo.IME_MASK_ACTION,
            imeActionNone = EditorInfo.IME_ACTION_NONE,
            imeActionUnspecified = EditorInfo.IME_ACTION_UNSPECIFIED,
            imeActionSend = EditorInfo.IME_ACTION_SEND,
        )
        var handled = ic.performEditorAction(actionId)
        if (!handled && actionId != EditorInfo.IME_ACTION_SEND) {
            handled = ic.performEditorAction(EditorInfo.IME_ACTION_SEND)
        }
        if (!handled) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        composingWord.setLength(0)
        lastCommittedChar = null
        updateAutoCap(forceFromConnection = true)
        syncView()
    }

    override fun onCharCommitted(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        if (text.length == 1 && (text[0].isLetterOrDigit() || text[0] == '\'')) {
            if (composingWord.length < 32) composingWord.append(text[0])
        } else {
            composingWord.setLength(0)
        }
        lastCommittedChar = text.lastOrNull()
        shift.consume()
        syncView()
    }

    override fun onCursorMove(deltaChars: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (deltaChars > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaChars).coerceAtMost(6)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        composingWord.setLength(0)
        lastCommittedChar = null
    }

    private fun handleBackspace(ic: android.view.inputmethod.InputConnection) {
        val selected = ic.getSelectedText(0)
        val before = ic.getTextBeforeCursor(4, 0)
        val after = ic.getTextAfterCursor(4, 0)
        val inputTypeIsNull = (currentInputEditorInfo?.inputType ?: 0) == InputType.TYPE_NULL
        val plan = KeyboardLayoutEngine.planBackspace(
            selectedText = selected,
            selectionStart = selectionStart,
            selectionEnd = selectionEnd,
            textBeforeCursor = before,
            textAfterCursor = after,
            inputTypeIsNull = inputTypeIsNull,
        )
        when (plan.mode) {
            KeyboardLayoutEngine.BackspaceMode.DELETE_SELECTION -> {
                ic.finishComposingText()
                val ok = ic.commitText("", 1)
                if (!ok || !ic.getSelectedText(0).isNullOrEmpty()) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
            }
            KeyboardLayoutEngine.BackspaceMode.DELETE_BEFORE_CODE_UNITS -> {
                val snap = before?.toString().orEmpty()
                val ok = ic.deleteSurroundingText(plan.count, 0)
                val nowBefore = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()
                if (!ok || nowBefore == snap) {
                    ic.finishComposingText()
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
            }
            KeyboardLayoutEngine.BackspaceMode.DELETE_FORWARD_LEADING_WHITESPACE -> {
                val snap = after?.toString().orEmpty()
                val ok = ic.deleteSurroundingText(0, plan.count)
                val nowAfter = ic.getTextAfterCursor(4, 0)?.toString().orEmpty()
                if (!ok || nowAfter == snap) {
                    ic.finishComposingText()
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_FORWARD_DEL)
                }
            }
            KeyboardLayoutEngine.BackspaceMode.SEND_KEYCODE_DEL -> {
                ic.finishComposingText()
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            }
        }
        seedComposingBufferFromCursor()
        updateAutoCap(forceFromConnection = true)
    }

    override fun onDeletePreviousWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (before.isEmpty()) {
            val after = ic.getTextAfterCursor(12, 0)?.toString().orEmpty()
            var fwd = 0
            while (fwd < after.length && KeyboardLayoutEngine.isRemovableLeadingBlank(after[fwd])) fwd++
            if (fwd > 0) {
                ic.finishComposingText()
                val ok = ic.deleteSurroundingText(0, fwd)
                if (!ok || ic.getTextAfterCursor(12, 0)?.toString().orEmpty() == after) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_FORWARD_DEL)
                }
            }
            seedComposingBufferFromCursor()
            syncView()
            return
        }
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        ic.finishComposingText()
        val ok = ic.deleteSurroundingText(before.length - idx, 0)
        if (!ok || ic.getTextBeforeCursor(60, 0)?.toString().orEmpty() == before) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        seedComposingBufferFromCursor()
        syncView()
    }

    override fun onSuggestionPicked(word: String) {
        val ic = currentInputConnection ?: return
        val trailingLen = composingWord.length
        if (trailingLen > 0) {
            ic.deleteSurroundingText(trailingLen, 0)
        } else {
            val before = ic.getTextBeforeCursor(40, 0)
            val trailing = KeyboardSuggestionEngine.extractTrailingWord(before)
            if (trailing.isNotEmpty()) ic.deleteSurroundingText(trailing.length, 0)
        }
        ic.commitText("$word ", 1)
        composingWord.setLength(0)
        lastCommittedChar = ' '
        syncView()
    }

    override fun onTranslateClip(text: String) {
        val settings = repository.database.value.settings
        if (isPasswordField || settings.incognitoMode || !settings.clipboardHistoryEnabled) return
        val intent = Intent("android.intent.action.TRANSLATE").putExtra(Intent.EXTRA_TEXT, text)
        runCatching {
            startActivity(Intent.createChooser(intent, getString(R.string.translate_clip)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            android.widget.Toast.makeText(this, R.string.translate_unavailable, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    override fun onClipboardPicked(text: String) {
        currentInputConnection?.commitText(text, 1)
        composingWord.setLength(0)
        lastCommittedChar = text.lastOrNull()
        syncView()
    }

    override fun onToolbarLayer(layer: KeyboardLayer) {
        captureClipboard()
        currentLayer = layer
        syncView()
    }

    override fun onToggleOneHanded() {
        repository.updateSettings {
            val nextMode = when (it.effectiveLayoutMode()) {
                KeyboardLayoutMode.NORMAL -> KeyboardLayoutMode.ONE_HANDED_RIGHT
                KeyboardLayoutMode.ONE_HANDED_RIGHT -> KeyboardLayoutMode.ONE_HANDED_LEFT
                KeyboardLayoutMode.ONE_HANDED_LEFT -> KeyboardLayoutMode.SPLIT
                KeyboardLayoutMode.SPLIT -> KeyboardLayoutMode.NORMAL
            }
            val legacyOneHand = when (nextMode) {
                KeyboardLayoutMode.ONE_HANDED_LEFT -> OneHandedMode.LEFT
                KeyboardLayoutMode.ONE_HANDED_RIGHT -> OneHandedMode.RIGHT
                else -> OneHandedMode.OFF
            }
            it.copy(layoutMode = nextMode, oneHandedMode = legacyOneHand)
        }
        syncView()
    }

    override fun onOpenSettings() {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

internal fun passwordInput(type: Int): Boolean {
    val variation = type and InputType.TYPE_MASK_VARIATION
    return when (type and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}
