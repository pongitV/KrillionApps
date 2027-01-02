package com.krillion.keyboard.ime

import androidx.customview.widget.ExploreByTouchHelper
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.krillion.keyboard.R
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import com.krillion.core.common.KrillionSuiteThemeSync
import com.krillion.keyboard.model.KeyAction
import com.krillion.keyboard.model.KeySpec
import com.krillion.keyboard.model.KeyboardAlignment
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardLayoutMode
import com.krillion.keyboard.model.KeyboardSettings
import com.krillion.keyboard.model.ShiftState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

interface KeyboardListener {
    fun onKeyDownFeedback() {}
    fun onKeyPressed(key: KeySpec)
    fun onEnterLongPressed() {}
    fun onCharCommitted(text: String)
    fun onCursorMove(deltaChars: Int)
    fun onDeletePreviousWord()
    fun onSuggestionPicked(word: String)
    fun onTranslateClip(text: String) {}
    fun onClipboardPicked(text: String)
    fun onToolbarLayer(layer: KeyboardLayer)
    fun onToggleOneHanded()
    fun onOpenSettings()
}

/**
 * View Android customizada de baixa latencia para o Krillion Keyboard:
 * - Geometria de teclas pre-computada fora do onDraw() (zero alocacoes por frame)
 * - Hit-test inteligente com snap para tecla mais proxima
 * - Rollover multi-touch rapido e chording Shift + letra para dois polegares
 * - Suporte a largura, alinhamento, teclado dividido, sombra, fonte, dicas e preview interativo
 */
class KrillionKeyboardView(
    context: Context,
    private val previewOnly: Boolean = false,
    private val interactivePreview: Boolean = false,
) : View(context) {

    var listener: KeyboardListener? = null

    private var settings: KeyboardSettings = KeyboardSettings()
    private var layer: KeyboardLayer = KeyboardLayer.ALPHA
    private var shiftState: ShiftState = ShiftState.OFF
    private var suggestions: List<String> = emptyList()
    private var clipboardItems: List<String> = emptyList()
    private var spaceLabel: String = "PT-BR"
    private var emojiCategoryIndex: Int = 0

    private val density = resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val specialPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }
    private val toolbarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconPath = Path()
    private val scratchRect = RectF()

    private data class KeyRect(val key: KeySpec, val rect: RectF)
    private data class ToolbarRect(val id: String, val label: String, val rect: RectF)
    private data class ReleaseAnim(val rect: RectF, val startMs: Long, val popupLabel: String?, val isChar: Boolean)

    private val keyRects = mutableListOf<KeyRect>()
    private val keyAccessibility = object : ExploreByTouchHelper(this) {
        override fun getVirtualViewAt(x: Float, y: Float): Int {
            val index = keyRects.indexOfFirst { it.rect.contains(x, y) }
            if (index >= 0) return index
            val tool = toolbarRects.indexOfFirst { it.rect.contains(x, y) }
            if (tool >= 0) return 1000 + tool
            val cell = gridRects.indexOfFirst { it.second.contains(x, y) }
            return if (cell >= 0) 2000 + cell else INVALID_ID
        }

        override fun getVisibleVirtualViews(ids: MutableList<Int>) {
            toolbarRects.indices.forEach { ids.add(1000 + it) }
            ids.addAll(keyRects.indices)
            gridRects.indices.forEach { ids.add(2000 + it) }
        }

        private fun bounds(id: Int) = when {
            id >= 2000 -> gridRects.getOrNull(id - 2000)?.second
            id >= 1000 -> toolbarRects.getOrNull(id - 1000)?.rect
            else -> keyRects.getOrNull(id)?.rect
        }

        override fun onPopulateNodeForVirtualView(id: Int, node: AccessibilityNodeInfoCompat) {
            val rect = android.graphics.Rect()
            bounds(id)?.roundOut(rect)
            node.setBoundsInParent(rect)
            node.className = "android.widget.Button"
            val spec = keyRects.getOrNull(id)?.key
            node.contentDescription = when (spec?.action) {
                KeyAction.SHIFT -> context.getString(when (shiftState) {
                    ShiftState.OFF -> R.string.key_shift_off
                    ShiftState.SHIFT -> R.string.key_shift_on
                    ShiftState.CAPS_LOCK -> R.string.key_caps_on
                })
                KeyAction.BACKSPACE -> context.getString(R.string.key_backspace_cd)
                KeyAction.ENTER -> context.getString(R.string.key_enter_cd)
                KeyAction.SPACE -> context.getString(R.string.key_space_cd)
                KeyAction.SWITCH_LANG -> context.getString(R.string.key_language_cd)
                else -> spec?.label ?: toolbarRects.getOrNull(id - 1000)?.label
                    ?: gridRects.getOrNull(id - 2000)?.first?.substringAfter(':').orEmpty()
            }
            node.isClickable = true
            node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK)
        }

        override fun onPerformActionForVirtualView(id: Int, action: Int, args: android.os.Bundle?): Boolean {
            if (action != AccessibilityNodeInfoCompat.ACTION_CLICK || !isEnabled) return false
            val rect = bounds(id) ?: return false
            val key = keyRects.getOrNull(id)?.key
            if (key != null) {
                listener?.onKeyDownFeedback()
                listener?.onKeyPressed(key)
            } else {
                handlePointerPress(rect.centerX(), rect.centerY())
            }
            return true
        }
    }

    init {
        if (!previewOnly || interactivePreview) ViewCompat.setAccessibilityDelegate(this, keyAccessibility)
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean =
        ((!previewOnly || interactivePreview) && keyAccessibility.dispatchHoverEvent(event)) ||
            super.dispatchHoverEvent(event)

    private val toolbarRects = mutableListOf<ToolbarRect>()
    private val gridRects = mutableListOf<Pair<String, RectF>>()
    private val releaseAnims = mutableListOf<ReleaseAnim>()

    private var areaLeftPx = 0f
    private var areaWidthPx = 0f
    private var contentTopPx = 0f
    private var contentHeightPx = 0f

    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var shiftPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var shiftChordUsed: Boolean = false
    private var pressedKey: KeyRect? = null
    private var pressStartMs: Long = 0L
    private var activeAccentKey: KeyRect? = null
    private var accentRects = mutableListOf<Pair<String, RectF>>()
    private var selectedAccentChar: String? = null
    private var accentPopupDragged: Boolean = false

    private var touchDownX = 0f
    private var touchDownY = 0f
    private var lastCursorX = 0f
    private var spaceSwiped = false
    private var backspaceSwiped = false
    private var backspaceRepeating = false
    private var backspaceRepeatCount = 0
    private var enterLongPressArmed = false
    private var highRefreshRate120Hz = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        highRefreshRate120Hz = runCatching {
            KrillionSuiteThemeSync.loadCachedSync(context).highRefreshRate120Hz
        }.getOrDefault(false)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable {
        val pk = pressedKey ?: return@Runnable
        if (pk.key.action == KeyAction.BACKSPACE) {
            backspaceRepeating = true
            backspaceRepeatCount = 0
            mainHandler.post(backspaceRepeatRunnable)
        } else if (pk.key.action == KeyAction.ENTER) {
            enterLongPressArmed = true
            listener?.onKeyDownFeedback()
            invalidate()
        } else if (pk.key.popupChars.isNotEmpty()) {
            activeAccentKey = pk
            selectedAccentChar = pk.key.popupChars.first()
            buildAccentPopup(pk)
            invalidate()
        }
    }
    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating) return
            backspaceRepeatCount++
            listener?.onKeyPressed(KeySpec("DEL", action = KeyAction.BACKSPACE))
            val delay = if (backspaceRepeatCount > 8) 28L else 54L
            mainHandler.postDelayed(this, delay)
        }
    }

    fun updateState(
        settings: KeyboardSettings,
        layer: KeyboardLayer,
        shiftState: ShiftState,
        suggestions: List<String>,
        clipboardItems: List<String>,
        spaceLabel: String,
    ) {
        val prevLayer = this.layer
        val prevShowToolbar = shouldShowToolbar()
        val needsRelayout = this.settings.showNumberRow != settings.showNumberRow ||
            this.settings.keyHeightDp != settings.keyHeightDp ||
            this.settings.keyGapDp != settings.keyGapDp ||
            this.settings.bottomPaddingDp != settings.bottomPaddingDp ||
            this.settings.showToolbar != settings.showToolbar ||
            this.settings.showSuggestions != settings.showSuggestions ||
            this.settings.incognitoMode != settings.incognitoMode ||
            this.settings.dictionaryEnabled != settings.dictionaryEnabled

        this.settings = settings
        this.layer = layer
        this.shiftState = shiftState
        this.suggestions = suggestions
        this.clipboardItems = clipboardItems
        this.spaceLabel = spaceLabel

        if (prevLayer != layer) {
            mainHandler.removeCallbacks(longPressRunnable)
            mainHandler.removeCallbacks(backspaceRepeatRunnable)
            pressedKey = null
            activeAccentKey = null
            selectedAccentChar = null
            accentRects.clear()
            accentPopupDragged = false
            backspaceRepeating = false
            enterLongPressArmed = false
            activePointerId = MotionEvent.INVALID_POINTER_ID
            shiftPointerId = MotionEvent.INVALID_POINTER_ID
            shiftChordUsed = false
        }

        val nextShowToolbar = shouldShowToolbar()
        if (needsRelayout || prevShowToolbar != nextShowToolbar) {
            requestLayout()
        }
        rebuildKeyLayout()
        keyAccessibility.invalidateRoot()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildKeyLayout()
        keyAccessibility.invalidateRoot()
    }

    private fun dp(v: Float): Float = v * density
    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun shouldShowSuggestions(): Boolean =
        settings.showSuggestions && settings.dictionaryEnabled && !settings.incognitoMode && suggestions.isNotEmpty()

    private fun shouldShowToolbar(): Boolean =
        settings.showToolbar || shouldShowSuggestions()

    private fun toolbarHeightPx(): Float = if (shouldShowToolbar()) dp(40f) else 0f

    private fun numberRowHeightPx(): Float = dp((settings.keyHeightDp * 0.82f).coerceAtLeast(30f))

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val keyH = dp(settings.keyHeightDp.toFloat())
        val gap = dp(settings.keyGapDp.toFloat())
        val bottomPad = dp(settings.bottomPaddingDp.toFloat())
        val rowsHeight = if (settings.showNumberRow) {
            numberRowHeightPx() + gap + 4f * (keyH + gap)
        } else {
            4f * (keyH + gap)
        }
        val height = (toolbarHeightPx() + rowsHeight + gap * 2f + bottomPad).toInt()
        setMeasuredDimension(width, height)
    }

    private fun rebuildKeyLayout() {
        keyRects.clear()
        toolbarRects.clear()
        gridRects.clear()
        if (width <= 0 || height <= 0) return

        val sidePad = dp(settings.sidePaddingDp.toFloat())
        val maxContentW = (width - sidePad * 2f).coerceAtLeast(dp(180f))
        val effectiveMode = settings.effectiveLayoutMode()
        val widthPct = when (effectiveMode) {
            KeyboardLayoutMode.ONE_HANDED_LEFT, KeyboardLayoutMode.ONE_HANDED_RIGHT ->
                settings.widthPercent.coerceAtMost(84) / 100f
            else -> settings.widthPercent.coerceIn(70, 100) / 100f
        }
        areaWidthPx = (maxContentW * widthPct).coerceAtLeast(dp(180f))
        areaLeftPx = when (effectiveMode) {
            KeyboardLayoutMode.ONE_HANDED_LEFT -> sidePad
            KeyboardLayoutMode.ONE_HANDED_RIGHT -> width - sidePad - areaWidthPx
            else -> when (settings.alignment) {
                KeyboardAlignment.LEFT -> sidePad
                KeyboardAlignment.CENTER -> (width - areaWidthPx) / 2f
                KeyboardAlignment.RIGHT -> width - sidePad - areaWidthPx
            }
        }

        val gap = dp(settings.keyGapDp.toFloat())
        contentTopPx = toolbarHeightPx() + gap
        contentHeightPx = (height - contentTopPx - dp(settings.bottomPaddingDp.toFloat())).coerceAtLeast(dp(60f))

        // Toolbar rects
        if (shouldShowToolbar()) {
            val h = toolbarHeightPx()
            if (shouldShowSuggestions()) {
                val slots = suggestions.take(3)
                val w = (areaWidthPx - dp(44f)) / slots.size.coerceAtLeast(1)
                slots.forEachIndexed { idx, word ->
                    val r = RectF(areaLeftPx + idx * w, 0f, areaLeftPx + (idx + 1) * w, h)
                    toolbarRects += ToolbarRect("sug:$word", word, r)
                }
                val backRect = RectF(areaLeftPx + areaWidthPx - dp(42f), 0f, areaLeftPx + areaWidthPx, h)
                toolbarRects += ToolbarRect("layer:ALPHA", "", backRect)
            } else {
                val items = buildList {
                    add("layer:EMOJI")
                    if (settings.clipboardHistoryEnabled && !settings.incognitoMode) {
                        add("layer:CLIPBOARD")
                    }
                    add("layer:NUMPAD")
                    add("onehand")
                    add("settings")
                }
                val slotW = areaWidthPx / items.size
                items.forEachIndexed { idx, id ->
                    val r = RectF(areaLeftPx + idx * slotW, 0f, areaLeftPx + (idx + 1) * slotW, h)
                    toolbarRects += ToolbarRect(id, "", r)
                }
            }
        }

        // Layer rects
        when (layer) {
            KeyboardLayer.EMOJI -> {
                val catH = dp(34f)
                val cats = KeyboardLayoutEngine.emojiCategories
                val catW = areaWidthPx / (cats.size + 1)
                cats.forEachIndexed { idx, _ ->
                    val r = RectF(areaLeftPx + idx * catW + gap, contentTopPx, areaLeftPx + (idx + 1) * catW - gap, contentTopPx + catH)
                    gridRects += "cat:$idx" to r
                }
                val backR = RectF(areaLeftPx + cats.size * catW + gap, contentTopPx, areaLeftPx + areaWidthPx - gap, contentTopPx + catH)
                gridRects += "abc" to backR

                val emojis = cats.getOrNull(emojiCategoryIndex)?.second.orEmpty()
                val cols = 7
                val rows = 4
                val gridTop = contentTopPx + catH + gap
                val cellW = (areaWidthPx - gap * (cols + 1)) / cols
                val cellH = ((contentHeightPx - catH - gap * (rows + 2)) / rows).coerceAtLeast(dp(32f))
                emojis.take(cols * rows).forEachIndexed { idx, emoji ->
                    val col = idx % cols
                    val row = idx / cols
                    val r = RectF(
                        areaLeftPx + gap + col * (cellW + gap),
                        gridTop + row * (cellH + gap),
                        areaLeftPx + gap + col * (cellW + gap) + cellW,
                        gridTop + row * (cellH + gap) + cellH,
                    )
                    gridRects += "emoji:$emoji" to r
                }
            }

            KeyboardLayer.CLIPBOARD -> {
                val backR = RectF(areaLeftPx + gap, contentTopPx, areaLeftPx + dp(72f), contentTopPx + dp(34f))
                gridRects += "abc" to backR
                val rowH = dp(40f)
                var y = contentTopPx + dp(40f)
                clipboardItems.take(4).forEach { clip ->
                    val end = areaLeftPx + areaWidthPx - gap
                    val r = RectF(areaLeftPx + gap, y, end - dp(46f), y + rowH)
                    gridRects += "translate:$clip" to RectF(end - dp(42f), y, end, y + rowH)
                    gridRects += "clip:$clip" to r
                    y += rowH + gap
                }
            }

            else -> {
                val isSplit = effectiveMode == KeyboardLayoutMode.SPLIT && layer != KeyboardLayer.NUMPAD
                val rows = KeyboardLayoutEngine.buildRows(
                    layer = layer,
                    language = settings.language,
                    shiftState = shiftState,
                    showNumberRow = settings.showNumberRow,
                    spaceLabel = spaceLabel,
                    variant = settings.variant,
                    showEmojiKey = settings.showEmojiKey,
                    splitMode = isSplit,
                )
                val keyH = dp(settings.keyHeightDp.toFloat())
                val numRowH = numberRowHeightPx()
                val uniformFourRowH = ((contentHeightPx - gap * 5f) / 4f).coerceAtLeast(keyH)
                var y = contentTopPx
                for ((rowIdx, row) in rows.withIndex()) {
                    val rowH = when {
                        layer == KeyboardLayer.ALPHA && settings.showNumberRow && rowIdx == 0 -> numRowH
                        layer != KeyboardLayer.ALPHA -> uniformFourRowH
                        else -> keyH
                    }
                    if (isSplit) {
                        val splitIdx = KeyboardLayoutEngine.splitRowIndex(row)
                        val leftKeys = row.subList(0, splitIdx)
                        val rightKeys = row.subList(splitIdx, row.size)
                        val leftWeight = leftKeys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
                        val rightWeight = rightKeys.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
                        val totalWeight = leftWeight + rightWeight
                        val splitGapPx = dp(settings.splitGapDp.toFloat()).coerceAtMost(areaWidthPx * 0.34f)
                        val keysSpan = (areaWidthPx - splitGapPx - gap * (row.size + 2)).coerceAtLeast(dp(120f))
                        val leftSpan = keysSpan * (leftWeight / totalWeight)
                        val rightSpan = keysSpan * (rightWeight / totalWeight)

                        var x = areaLeftPx + gap
                        for (spec in leftKeys) {
                            val kw = leftSpan * (spec.weight / leftWeight)
                            keyRects += KeyRect(spec, RectF(x, y, x + kw, y + rowH))
                            x += kw + gap
                        }
                        x += splitGapPx
                        for (spec in rightKeys) {
                            val kw = rightSpan * (spec.weight / rightWeight)
                            keyRects += KeyRect(spec, RectF(x, y, x + kw, y + rowH))
                            x += kw + gap
                        }
                    } else if (layer == KeyboardLayer.ALPHA && row.size == 9 && row.all { it.action == KeyAction.CHAR }) {
                        // Recuo anatomico de 0.5 tecla na fileira central (estilo Samsung Keyboard)
                        val unitKeyW = (areaWidthPx - gap * 11f) / 10f
                        val rowTotalW = 9f * unitKeyW + 8f * gap
                        var x = areaLeftPx + (areaWidthPx - rowTotalW) / 2f
                        for (spec in row) {
                            keyRects += KeyRect(spec, RectF(x, y, x + unitKeyW, y + rowH))
                            x += unitKeyW + gap
                        }
                    } else {
                        val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
                        val availW = areaWidthPx - gap * (row.size + 1)
                        var x = areaLeftPx + gap
                        for (spec in row) {
                            val kw = availW * (spec.weight / totalWeight)
                            keyRects += KeyRect(spec, RectF(x, y, x + kw, y + rowH))
                            x += kw + gap
                        }
                    }
                    y += rowH + gap
                }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        var needsNextFrame = false

        val colors = settings.resolvedColors()
        val bgColor = KeyboardLayoutEngine.parseHexColor(colors.bgHex, 0xFF000000.toInt())
        val keyBase = KeyboardLayoutEngine.parseHexColor(colors.keyHex, 0xFF161618.toInt())
        val specialBase = KeyboardLayoutEngine.parseHexColor(colors.specialKeyHex, 0xFF0E0E10.toInt())
        val accentColor = KeyboardLayoutEngine.parseHexColor(colors.accentHex, 0xFFFF6D1F.toInt())
        val textColor = KeyboardLayoutEngine.parseHexColor(colors.textHex, 0xFFFFFFFF.toInt())
        val borderColor = KeyboardLayoutEngine.parseHexColor(colors.borderHex, 0xFF2C2C30.toInt())
        val keyAlpha = (settings.keyOpacityPercent * 255 / 100).coerceIn(100, 255)

        bgPaint.color = bgColor
        keyPaint.color = (keyBase and 0x00FFFFFF) or (keyAlpha shl 24)
        specialPaint.color = (specialBase and 0x00FFFFFF) or (keyAlpha shl 24)
        accentPaint.color = accentColor
        borderPaint.color = borderColor
        borderPaint.strokeWidth = dp(settings.borderWidthDp.toFloat())
        textPaint.color = textColor
        textPaint.typeface = if (settings.boldKeyLabels) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        hintPaint.color = (textColor and 0x00FFFFFF) or (0x88 shl 24)
        hintPaint.textSize = sp(9.5f)
        toolbarTextPaint.color = textColor
        toolbarTextPaint.textSize = sp(13f)

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        if (shouldShowToolbar()) {
            drawToolbar(canvas, accentColor, textColor)
        }

        val radius = dp(settings.cornerRadiusDp.toFloat())

        when (layer) {
            KeyboardLayer.EMOJI -> drawEmojiPanel(canvas, radius, accentColor, textColor)
            KeyboardLayer.CLIPBOARD -> drawClipboardPanel(canvas, radius, textColor)
            else -> {
                if (drawCachedKeys(canvas, radius, accentColor, textColor, now)) {
                    needsNextFrame = true
                }
            }
        }

        // Animacoes suaves de soltura (glow fade + popup fade)
        val iter = releaseAnims.iterator()
        while (iter.hasNext()) {
            val anim = iter.next()
            val elapsed = now - anim.startMs
            if (elapsed >= RELEASE_ANIM_MS) {
                iter.remove()
                continue
            }
            needsNextFrame = true
            val t = (elapsed.toFloat() / RELEASE_ANIM_MS).coerceIn(0f, 1f)
            val alpha = ((1f - t) * 76).toInt()
            ripplePaint.color = (accentColor and 0x00FFFFFF) or (alpha shl 24)
            canvas.drawRoundRect(anim.rect, radius, radius, ripplePaint)
            if (!previewOnly && settings.showKeyPopup && anim.isChar && !anim.popupLabel.isNullOrEmpty() && elapsed < POPUP_FADE_MS) {
                val pt = (elapsed.toFloat() / POPUP_FADE_MS).coerceIn(0f, 1f)
                drawKeyPopup(canvas, anim.rect, anim.popupLabel, accentColor, radius, scale = 1f - 0.06f * pt, alpha = (1f - pt))
            }
        }

        val ak = activeAccentKey
        if (!previewOnly && ak != null && accentRects.isNotEmpty()) {
            drawAccentPopup(canvas, bgColor, keyBase, specialBase, borderColor, accentColor, textColor, radius)
        } else if (!previewOnly && settings.showKeyPopup) {
            val pk = pressedKey
            if (pk != null && pk.key.action == KeyAction.CHAR) {
                val elapsed = (now - pressStartMs).coerceAtLeast(0L)
                val popT = (elapsed.toFloat() / 45f).coerceIn(0f, 1f)
                if (popT < 1f) needsNextFrame = true
                val scale = 0.9f + 0.1f * popT
                drawKeyPopup(canvas, pk.rect, pk.key.label, accentColor, radius, scale = scale, alpha = 1f)
            }
        }

        if (needsNextFrame) {
            if (highRefreshRate120Hz) {
                postInvalidateOnAnimation()
            } else {
                postInvalidateDelayed(41L)
            }
        }
    }

    private fun drawToolbar(canvas: Canvas, accentColor: Int, textColor: Int) {
        if (shouldShowSuggestions()) {
            toolbarRects.forEachIndexed { idx, tb ->
                if (tb.id.startsWith("sug:")) {
                    toolbarTextPaint.color = if (idx == 0) accentColor else textColor
                    val by = tb.rect.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
                    canvas.drawText(tb.label, tb.rect.centerX(), by, toolbarTextPaint)
                } else {
                    drawVectorIcon(canvas, IconKind.KEYBOARD, tb.rect.centerX(), tb.rect.centerY(), dp(10f), textColor)
                }
            }
            return
        }

        val activeMode = settings.effectiveLayoutMode()
        toolbarRects.forEach { tb ->
            val r = tb.rect
            val active = (tb.id == "layer:${layer.name}") ||
                (tb.id == "onehand" && activeMode != KeyboardLayoutMode.NORMAL)
            val tint = if (active) accentColor else textColor
            when (tb.id) {
                "layer:EMOJI" -> drawVectorIcon(canvas, IconKind.SMILE, r.centerX(), r.centerY(), dp(9.5f), tint)
                "layer:CLIPBOARD" -> drawVectorIcon(canvas, IconKind.CLIPBOARD, r.centerX(), r.centerY(), dp(9.5f), tint)
                "layer:NUMPAD" -> {
                    toolbarTextPaint.color = tint
                    toolbarTextPaint.isFakeBoldText = true
                    val by = r.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
                    canvas.drawText("123", r.centerX(), by, toolbarTextPaint)
                    toolbarTextPaint.isFakeBoldText = false
                }
                "onehand" -> drawVectorIcon(canvas, IconKind.ONEHAND, r.centerX(), r.centerY(), dp(9.5f), tint)
                "settings" -> drawVectorIcon(canvas, IconKind.SETTINGS, r.centerX(), r.centerY(), dp(9.5f), tint)
            }
        }
    }

    private fun drawCachedKeys(
        canvas: Canvas,
        radius: Float,
        accentColor: Int,
        textColor: Int,
        now: Long,
    ): Boolean {
        val shadowOffset = dp(1.8f)
        val charTextSize = sp(settings.keyTextSizeSp.toFloat())
        val labelTextSize = sp((settings.keyTextSizeSp - 6).coerceAtLeast(11).toFloat())
        var animating = false

        for (i in 0 until keyRects.size) {
            val kr = keyRects[i]
            val spec = kr.key
            val rect = kr.rect

            val isPressed = pressedKey?.key === spec
            var scale = 1f
            if (isPressed) {
                val elapsed = (now - pressStartMs).coerceAtLeast(0L)
                val pt = (elapsed.toFloat() / 42f).coerceIn(0f, 1f)
                if (pt < 1f) animating = true
                scale = 1f - 0.07f * pt
            }

            canvas.save()
            if (scale < 0.999f) {
                canvas.scale(scale, scale, rect.centerX(), rect.centerY())
            }

            if (settings.keyShadow && !isPressed) {
                scratchRect.set(rect.left, rect.top + shadowOffset, rect.right, rect.bottom + shadowOffset)
                canvas.drawRoundRect(scratchRect, radius, radius, shadowPaint)
            }

            val isEnterSendArmed = spec.action == KeyAction.ENTER && isPressed && enterLongPressArmed
            val paint = when {
                spec.isAccent || isEnterSendArmed -> accentPaint
                spec.isSpecial -> specialPaint
                else -> keyPaint
            }
            canvas.drawRoundRect(rect, radius, radius, paint)
            if (isPressed && !isEnterSendArmed) {
                popupPaint.color = 0x2EFFFFFF
                canvas.drawRoundRect(rect, radius, radius, popupPaint)
            }
            if (settings.showBorders && !spec.isAccent && !isEnterSendArmed) {
                canvas.drawRoundRect(rect, radius, radius, borderPaint)
            }

            val fg = if (spec.isAccent || isEnterSendArmed) contrastText(accentColor) else textColor
            if (settings.showKeyHints && spec.action == KeyAction.CHAR && spec.popupChars.isNotEmpty()) {
                val hint = spec.popupChars.first()
                hintPaint.color = (fg and 0x00FFFFFF) or (0x78 shl 24)
                canvas.drawText(hint, rect.right - dp(4f), rect.top + dp(10.5f), hintPaint)
            }

            when (spec.action) {
                KeyAction.SHIFT -> drawShiftIcon(canvas, rect.centerX(), rect.centerY(), dp(9.5f), fg, shiftState)
                KeyAction.BACKSPACE -> drawVectorIcon(canvas, IconKind.BACKSPACE, rect.centerX(), rect.centerY(), dp(10f), fg)
                KeyAction.ENTER -> drawVectorIcon(canvas, if (isEnterSendArmed) IconKind.SEND else IconKind.ENTER, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                KeyAction.EMOJI -> drawVectorIcon(canvas, IconKind.SMILE, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                KeyAction.SWITCH_LANG -> drawVectorIcon(canvas, IconKind.GLOBE, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                else -> {
                    textPaint.color = fg
                    textPaint.textSize = when {
                        spec.action == KeyAction.SPACE -> sp(12f)
                        spec.label.length > 2 -> labelTextSize
                        else -> charTextSize
                    }
                    val by = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                    canvas.drawText(spec.label, rect.centerX(), by, textPaint)
                }
            }
            canvas.restore()
        }
        return animating
    }

    private fun drawKeyPopup(
        canvas: Canvas,
        keyRect: RectF,
        label: String,
        accentColor: Int,
        radius: Float,
        scale: Float,
        alpha: Float,
    ) {
        val popupW = keyRect.width().coerceAtLeast(dp(44f))
        val popupH = dp(52f)
        val px = (keyRect.centerX() - popupW / 2f).coerceIn(dp(4f), (width - popupW - dp(4f)).coerceAtLeast(dp(4f)))
        val py = (keyRect.top - popupH - dp(6f)).coerceAtLeast(0f)
        scratchRect.set(px, py, px + popupW, py + popupH)
        val aInt = (alpha * 255).toInt().coerceIn(0, 255)

        canvas.save()
        canvas.scale(scale, scale, scratchRect.centerX(), scratchRect.bottom)
        popupPaint.color = (accentColor and 0x00FFFFFF) or (aInt shl 24)
        canvas.drawRoundRect(scratchRect, radius, radius, popupPaint)
        textPaint.textSize = sp(22f)
        val fg = contrastText(accentColor)
        textPaint.color = (fg and 0x00FFFFFF) or (aInt shl 24)
        val baseline = scratchRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, scratchRect.centerX(), baseline, textPaint)
        canvas.restore()
    }

    private fun drawEmojiPanel(
        canvas: Canvas,
        radius: Float,
        accentColor: Int,
        textColor: Int,
    ) {
        val catIcons = listOf(IconKind.SMILE, IconKind.SPARK, IconKind.SYMBOL)
        gridRects.forEach { (id, r) ->
            when {
                id.startsWith("cat:") -> {
                    val idx = id.removePrefix("cat:").toIntOrNull() ?: 0
                    canvas.drawRoundRect(r, radius, radius, if (idx == emojiCategoryIndex) accentPaint else specialPaint)
                    val tint = if (idx == emojiCategoryIndex) contrastText(accentColor) else textColor
                    drawVectorIcon(canvas, catIcons.getOrElse(idx) { IconKind.SMILE }, r.centerX(), r.centerY(), dp(8.5f), tint)
                }
                id == "abc" -> {
                    canvas.drawRoundRect(r, radius, radius, specialPaint)
                    textPaint.color = textColor
                    textPaint.textSize = sp(13f)
                    canvas.drawText("ABC", r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
                }
                id.startsWith("emoji:") -> {
                    val emoji = id.removePrefix("emoji:")
                    canvas.drawRoundRect(r, radius, radius, keyPaint)
                    textPaint.color = textColor
                    textPaint.textSize = sp(21f)
                    canvas.drawText(emoji, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
                }
            }
        }
    }

    private fun drawClipboardPanel(
        canvas: Canvas,
        radius: Float,
        textColor: Int,
    ) {
        if (clipboardItems.isEmpty()) {
            val back = gridRects.firstOrNull { it.first == "abc" }
            if (back != null) {
                canvas.drawRoundRect(back.second, radius, radius, specialPaint)
                textPaint.color = textColor
                textPaint.textSize = sp(13f)
                canvas.drawText("ABC", back.second.centerX(), back.second.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
            }
            drawVectorIcon(canvas, IconKind.CLIPBOARD, areaLeftPx + areaWidthPx / 2f, contentTopPx + contentHeightPx / 2f, dp(16f), textColor)
            return
        }
        gridRects.forEach { (id, r) ->
            if (id == "abc") {
                canvas.drawRoundRect(r, radius, radius, specialPaint)
                textPaint.color = textColor
                textPaint.textSize = sp(13f)
                canvas.drawText("ABC", r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
            } else if (id.startsWith("translate:")) {
                canvas.drawRoundRect(r, radius, radius, specialPaint)
                textPaint.color = textColor
                textPaint.textSize = sp(13f)
                canvas.drawText("A⇄文", r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
            } else if (id.startsWith("clip:")) {
                val clip = id.removePrefix("clip:")
                canvas.drawRoundRect(r, radius, radius, keyPaint)
                if (settings.showBorders) canvas.drawRoundRect(r, radius, radius, borderPaint)
                val raw = clip.take(100).replace('\n', ' ')
                textPaint.color = textColor
                textPaint.textSize = sp(13f)
                val end = textPaint.breakText(raw, true, (r.width() - dp(20f)).coerceAtLeast(1f), null)
                val label = if (end < clip.length) raw.take(end) + "…" else raw
                canvas.drawText(label, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
            }
        }
    }

    private enum class IconKind { SMILE, CLIPBOARD, ONEHAND, SETTINGS, KEYBOARD, BACKSPACE, ENTER, SEND, GLOBE, SPARK, SYMBOL }

    private fun drawVectorIcon(canvas: Canvas, kind: IconKind, cx: Float, cy: Float, r: Float, color: Int) {
        iconStrokePaint.color = color
        iconStrokePaint.strokeWidth = dp(1.8f)
        iconFillPaint.color = color
        when (kind) {
            IconKind.SMILE -> {
                canvas.drawCircle(cx, cy, r * 0.92f, iconStrokePaint)
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.2f, dp(1.25f), iconFillPaint)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.2f, dp(1.25f), iconFillPaint)
                scratchRect.set(cx - r * 0.45f, cy - r * 0.15f, cx + r * 0.45f, cy + r * 0.52f)
                canvas.drawArc(scratchRect, 20f, 140f, false, iconStrokePaint)
            }
            IconKind.CLIPBOARD -> {
                scratchRect.set(cx - r * 0.68f, cy - r * 0.68f, cx + r * 0.68f, cy + r * 0.88f)
                canvas.drawRoundRect(scratchRect, dp(2f), dp(2f), iconStrokePaint)
                scratchRect.set(cx - r * 0.34f, cy - r * 0.95f, cx + r * 0.34f, cy - r * 0.5f)
                canvas.drawRoundRect(scratchRect, dp(1.5f), dp(1.5f), iconStrokePaint)
                canvas.drawLine(cx - r * 0.35f, cy - r * 0.05f, cx + r * 0.35f, cy - r * 0.05f, iconStrokePaint)
                canvas.drawLine(cx - r * 0.35f, cy + r * 0.35f, cx + r * 0.2f, cy + r * 0.35f, iconStrokePaint)
            }
            IconKind.ONEHAND -> {
                scratchRect.set(cx - r * 0.95f, cy - r * 0.68f, cx + r * 0.95f, cy + r * 0.68f)
                canvas.drawRoundRect(scratchRect, dp(2f), dp(2f), iconStrokePaint)
                canvas.drawLine(cx + r * 0.25f, cy - r * 0.68f, cx + r * 0.25f, cy + r * 0.68f, iconStrokePaint)
            }
            IconKind.SETTINGS -> {
                iconStrokePaint.strokeWidth = dp(1.65f)
                iconPath.reset()
                val teeth = 8
                val outerR = r * 0.98f
                val innerR = r * 0.68f
                for (i in 0 until teeth) {
                    val baseDeg = i * (360.0 / teeth)
                    val angles = doubleArrayOf(
                        baseDeg - 22.5,
                        baseDeg - 13.0,
                        baseDeg - 7.5,
                        baseDeg + 7.5,
                        baseDeg + 13.0,
                    )
                    val radii = floatArrayOf(innerR, innerR, outerR, outerR, innerR)
                    for (j in angles.indices) {
                        val rad = Math.toRadians(angles[j])
                        val px = cx + (cos(rad) * radii[j]).toFloat()
                        val py = cy + (sin(rad) * radii[j]).toFloat()
                        if (i == 0 && j == 0) iconPath.moveTo(px, py) else iconPath.lineTo(px, py)
                    }
                }
                iconPath.close()
                canvas.drawPath(iconPath, iconStrokePaint)
                canvas.drawCircle(cx, cy, r * 0.30f, iconStrokePaint)
            }
            IconKind.KEYBOARD -> {
                scratchRect.set(cx - r * 0.95f, cy - r * 0.62f, cx + r * 0.95f, cy + r * 0.62f)
                canvas.drawRoundRect(scratchRect, dp(2f), dp(2f), iconStrokePaint)
                for (dx in listOf(-0.48f, 0f, 0.48f)) {
                    canvas.drawPoint(cx + r * dx, cy - r * 0.2f, iconFillPaint)
                    canvas.drawPoint(cx + r * dx, cy + r * 0.08f, iconFillPaint)
                }
                canvas.drawLine(cx - r * 0.45f, cy + r * 0.34f, cx + r * 0.45f, cy + r * 0.34f, iconStrokePaint)
            }
            IconKind.BACKSPACE -> {
                iconPath.reset()
                iconPath.moveTo(cx - r * 0.95f, cy)
                iconPath.lineTo(cx - r * 0.38f, cy - r * 0.62f)
                iconPath.lineTo(cx + r * 0.9f, cy - r * 0.62f)
                iconPath.lineTo(cx + r * 0.9f, cy + r * 0.62f)
                iconPath.lineTo(cx - r * 0.38f, cy + r * 0.62f)
                iconPath.close()
                canvas.drawPath(iconPath, iconStrokePaint)
                canvas.drawLine(cx - r * 0.05f, cy - r * 0.26f, cx + r * 0.45f, cy + r * 0.26f, iconStrokePaint)
                canvas.drawLine(cx + r * 0.45f, cy - r * 0.26f, cx - r * 0.05f, cy + r * 0.26f, iconStrokePaint)
            }
            IconKind.ENTER -> {
                iconPath.reset()
                iconPath.moveTo(cx + r * 0.72f, cy - r * 0.48f)
                iconPath.lineTo(cx + r * 0.72f, cy + r * 0.16f)
                iconPath.lineTo(cx - r * 0.68f, cy + r * 0.16f)
                canvas.drawPath(iconPath, iconStrokePaint)
                canvas.drawLine(cx - r * 0.68f, cy + r * 0.16f, cx - r * 0.28f, cy - r * 0.22f, iconStrokePaint)
                canvas.drawLine(cx - r * 0.68f, cy + r * 0.16f, cx - r * 0.28f, cy + r * 0.54f, iconStrokePaint)
            }
            IconKind.SEND -> {
                iconPath.reset()
                iconPath.moveTo(cx - r * 0.85f, cy - r * 0.72f)
                iconPath.lineTo(cx + r * 0.92f, cy)
                iconPath.lineTo(cx - r * 0.85f, cy + r * 0.72f)
                iconPath.lineTo(cx - r * 0.45f, cy)
                iconPath.close()
                canvas.drawPath(iconPath, iconFillPaint)
            }
            IconKind.GLOBE -> {
                canvas.drawCircle(cx, cy, r * 0.86f, iconStrokePaint)
                scratchRect.set(cx - r * 0.42f, cy - r * 0.86f, cx + r * 0.42f, cy + r * 0.86f)
                canvas.drawOval(scratchRect, iconStrokePaint)
                canvas.drawLine(cx - r * 0.86f, cy, cx + r * 0.86f, cy, iconStrokePaint)
            }
            IconKind.SPARK -> {
                iconPath.reset()
                iconPath.moveTo(cx, cy - r * 0.9f)
                iconPath.lineTo(cx + r * 0.26f, cy - r * 0.26f)
                iconPath.lineTo(cx + r * 0.9f, cy)
                iconPath.lineTo(cx + r * 0.26f, cy + r * 0.26f)
                iconPath.lineTo(cx, cy + r * 0.9f)
                iconPath.lineTo(cx - r * 0.26f, cy + r * 0.26f)
                iconPath.lineTo(cx - r * 0.9f, cy)
                iconPath.lineTo(cx - r * 0.26f, cy - r * 0.26f)
                iconPath.close()
                canvas.drawPath(iconPath, iconStrokePaint)
            }
            IconKind.SYMBOL -> {
                canvas.drawLine(cx - r * 0.72f, cy - r * 0.25f, cx + r * 0.72f, cy - r * 0.25f, iconStrokePaint)
                canvas.drawLine(cx - r * 0.72f, cy + r * 0.25f, cx + r * 0.72f, cy + r * 0.25f, iconStrokePaint)
                canvas.drawLine(cx - r * 0.25f, cy - r * 0.72f, cx - r * 0.42f, cy + r * 0.72f, iconStrokePaint)
                canvas.drawLine(cx + r * 0.42f, cy - r * 0.72f, cx + r * 0.25f, cy + r * 0.72f, iconStrokePaint)
            }
        }
    }

    private fun drawShiftIcon(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, state: ShiftState) {
        iconStrokePaint.color = color
        iconStrokePaint.strokeWidth = dp(1.8f)
        iconFillPaint.color = color
        iconPath.reset()
        iconPath.moveTo(cx, cy - r * 0.8f)
        iconPath.lineTo(cx + r * 0.82f, cy + r * 0.04f)
        iconPath.lineTo(cx + r * 0.36f, cy + r * 0.04f)
        iconPath.lineTo(cx + r * 0.36f, cy + r * 0.62f)
        iconPath.lineTo(cx - r * 0.36f, cy + r * 0.62f)
        iconPath.lineTo(cx - r * 0.36f, cy + r * 0.04f)
        iconPath.lineTo(cx - r * 0.82f, cy + r * 0.04f)
        iconPath.close()
        if (state == ShiftState.OFF) {
            canvas.drawPath(iconPath, iconStrokePaint)
        } else {
            canvas.drawPath(iconPath, iconFillPaint)
            if (state == ShiftState.CAPS_LOCK) {
                canvas.drawLine(cx - r * 0.46f, cy + r * 0.9f, cx + r * 0.46f, cy + r * 0.9f, iconStrokePaint)
            }
        }
    }

    private fun buildAccentPopup(kr: KeyRect) {
        accentRects.clear()
        val chars = kr.key.popupChars
        val cellW = dp(40f)
        val cellH = dp(46f)
        val totalW = cellW * chars.size
        val startX = (kr.rect.centerX() - cellW / 2f).coerceIn(dp(6f), (width - totalW - dp(6f)).coerceAtLeast(dp(6f)))
        val topY = (kr.rect.top - cellH - dp(10f)).coerceAtLeast(dp(4f))
        chars.forEachIndexed { idx, ch ->
            accentRects += ch to RectF(startX + idx * cellW, topY, startX + (idx + 1) * cellW, topY + cellH)
        }
        accentPopupDragged = false
        selectedAccentChar = chars.firstOrNull()
    }

    private fun drawAccentPopup(
        canvas: Canvas,
        bgColor: Int,
        keyBase: Int,
        specialBase: Int,
        borderColor: Int,
        accentColor: Int,
        textColor: Int,
        radius: Float,
    ) {
        if (accentRects.isEmpty()) return
        val first = accentRects.first().second
        val last = accentRects.last().second
        val pad = dp(4f)
        val boxLeft = first.left - pad
        val boxTop = first.top - pad
        val boxRight = last.right + pad
        val boxBottom = last.bottom + pad
        val palette = KeyboardLayoutEngine.resolveAccentPopupPalette(
            bgColor = bgColor,
            keyBase = keyBase,
            specialBase = specialBase,
            borderColor = borderColor,
            textColor = textColor,
            accentColor = accentColor,
        )

        scratchRect.set(boxLeft, boxTop + dp(2.5f), boxRight, boxBottom + dp(2.5f))
        canvas.drawRoundRect(scratchRect, radius + dp(3f), radius + dp(3f), shadowPaint)

        scratchRect.set(boxLeft, boxTop, boxRight, boxBottom)
        popupPaint.color = palette.surfaceColor
        canvas.drawRoundRect(scratchRect, radius + dp(3f), radius + dp(3f), popupPaint)
        borderPaint.color = palette.borderColor
        borderPaint.strokeWidth = dp(1.1f)
        canvas.drawRoundRect(scratchRect, radius + dp(3f), radius + dp(3f), borderPaint)

        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textSize = sp(20f)
        accentRects.forEach { (ch, r) ->
            val selected = ch == selectedAccentChar
            if (selected) {
                popupPaint.color = palette.selectedBgColor
                canvas.drawRoundRect(r, radius, radius, popupPaint)
                textPaint.color = contrastText(palette.selectedBgColor)
            } else {
                textPaint.color = palette.textColor
            }
            canvas.drawText(ch, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
        }
        textPaint.typeface = if (settings.boldKeyLabels) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textPaint.color = textColor
    }

    private fun findKeyAt(ex: Float, ey: Float): KeyRect? {
        for (i in 0 until keyRects.size) {
            val kr = keyRects[i]
            if (kr.rect.contains(ex, ey)) return kr
        }
        val maxSnapDist = dp(22f)
        val maxSnapSq = maxSnapDist * maxSnapDist
        var best: KeyRect? = null
        var bestDistSq = maxSnapSq
        for (i in 0 until keyRects.size) {
            val kr = keyRects[i]
            val r = kr.rect
            val cx = ex.coerceIn(r.left, r.right)
            val cy = ey.coerceIn(r.top, r.bottom)
            val dx = ex - cx
            val dy = ey - cy
            val dSq = dx * dx + dy * dy
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                best = kr
            }
        }
        return best
    }

    private fun commitActivePointerKey() {
        mainHandler.removeCallbacks(longPressRunnable)
        mainHandler.removeCallbacks(backspaceRepeatRunnable)
        val pk = pressedKey ?: return
        val accentChar = selectedAccentChar
        val sendArmed = enterLongPressArmed && pk.key.action == KeyAction.ENTER
        enterLongPressArmed = false
        releaseAnims += ReleaseAnim(RectF(pk.rect), SystemClock.uptimeMillis(), accentChar ?: pk.key.label, pk.key.action == KeyAction.CHAR)
        pressedKey = null
        activeAccentKey = null
        selectedAccentChar = null
        accentRects.clear()
        accentPopupDragged = false
        val skipShiftRelease = pk.key.action == KeyAction.SHIFT && shiftChordUsed
        if (sendArmed) {
            listener?.onEnterLongPressed()
        } else if (accentChar != null) {
            listener?.onCharCommitted(accentChar)
        } else if (!skipShiftRelease && !spaceSwiped && !backspaceSwiped && !backspaceRepeating) {
            listener?.onKeyPressed(pk.key)
        }
        backspaceRepeating = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (previewOnly && !interactivePreview) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                shiftPointerId = MotionEvent.INVALID_POINTER_ID
                shiftChordUsed = false
                enterLongPressArmed = false
                accentPopupDragged = false
                activePointerId = event.getPointerId(0)
                return handlePointerPress(event.x, event.y)
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                val pIdx = event.actionIndex
                val newPointerId = event.getPointerId(pIdx)
                val pk = pressedKey
                if (pk != null && pk.key.action == KeyAction.SHIFT) {
                    // Chording Shift + Letra: ativa Shift e mantem o dedo no Shift
                    shiftPointerId = activePointerId
                    shiftChordUsed = true
                    if (shiftState == ShiftState.OFF) {
                        listener?.onKeyPressed(pk.key)
                    }
                    pressedKey = null
                    activePointerId = newPointerId
                    return handlePointerPress(event.getX(pIdx), event.getY(pIdx))
                }
                // Rollover rapido de dois polegares: confirma a tecla anterior imediatamente e usa keyRects atualizados
                if (pk != null && activeAccentKey == null && !spaceSwiped && !backspaceSwiped) {
                    commitActivePointerKey()
                }
                activePointerId = newPointerId
                return handlePointerPress(event.getX(pIdx), event.getY(pIdx))
            }

            MotionEvent.ACTION_MOVE -> {
                val pIdx = event.findPointerIndex(activePointerId)
                if (pIdx < 0) return true
                val ex = event.getX(pIdx)
                val ey = event.getY(pIdx)
                val pk = pressedKey ?: return true
                if (activeAccentKey != null) {
                    if (!accentPopupDragged) {
                        if (abs(ex - touchDownX) > dp(12f)) {
                            accentPopupDragged = true
                        } else {
                            return true
                        }
                    }
                    val found = accentRects.minByOrNull { abs(it.second.centerX() - ex) }
                    if (found != null && found.first != selectedAccentChar) {
                        selectedAccentChar = found.first
                        invalidate()
                    }
                    return true
                }
                if (pk.key.action == KeyAction.SPACE && settings.spaceCursorSwipe) {
                    val dx = ex - lastCursorX
                    val step = dp(16f)
                    if (abs(dx) >= step) {
                        spaceSwiped = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        val delta = (dx / step).toInt()
                        if (delta != 0) {
                            listener?.onCursorMove(delta)
                            lastCursorX = ex
                        }
                    }
                } else if (pk.key.action == KeyAction.BACKSPACE && settings.backspaceSwipeDeleteWord && !backspaceSwiped && !backspaceRepeating) {
                    if (touchDownX - ex > dp(42f)) {
                        backspaceSwiped = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        listener?.onDeletePreviousWord()
                    }
                } else if (pk.key.action == KeyAction.CHAR && !pk.rect.contains(ex, ey)) {
                    val movedEnough = abs(ex - touchDownX) > dp(14f) || abs(ey - touchDownY) > dp(14f)
                    if (movedEnough) {
                        val slidKey = findKeyAt(ex, ey)
                        if (slidKey != null && slidKey.key !== pk.key && slidKey.key.action == KeyAction.CHAR) {
                            pressedKey = slidKey
                            touchDownX = ex
                            touchDownY = ey
                            pressStartMs = SystemClock.uptimeMillis()
                            mainHandler.removeCallbacks(longPressRunnable)
                            mainHandler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
                            invalidate()
                        }
                    }
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pIdx = event.actionIndex
                val pid = event.getPointerId(pIdx)
                if (pid == shiftPointerId) {
                    shiftPointerId = MotionEvent.INVALID_POINTER_ID
                    shiftChordUsed = false
                    return true
                }
                if (pid == activePointerId) {
                    commitActivePointerKey()
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (pressedKey != null) commitActivePointerKey()
                activePointerId = MotionEvent.INVALID_POINTER_ID
                shiftPointerId = MotionEvent.INVALID_POINTER_ID
                shiftChordUsed = false
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                pressedKey = null
                activeAccentKey = null
                selectedAccentChar = null
                accentRects.clear()
                accentPopupDragged = false
                backspaceRepeating = false
                enterLongPressArmed = false
                activePointerId = MotionEvent.INVALID_POINTER_ID
                shiftPointerId = MotionEvent.INVALID_POINTER_ID
                shiftChordUsed = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handlePointerPress(ex: Float, ey: Float): Boolean {
        touchDownX = ex
        touchDownY = ey
        lastCursorX = ex
        spaceSwiped = false
        backspaceSwiped = false
        backspaceRepeating = false
        enterLongPressArmed = false
        activeAccentKey = null
        selectedAccentChar = null
        accentPopupDragged = false

        if (shouldShowToolbar() && ey <= toolbarHeightPx()) {
            toolbarRects.firstOrNull { it.rect.contains(ex, ey) }?.let { tb ->
                listener?.onKeyDownFeedback()
                when {
                    tb.id.startsWith("sug:") -> listener?.onSuggestionPicked(tb.id.removePrefix("sug:"))
                    tb.id == "layer:ALPHA" -> listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                    tb.id == "layer:EMOJI" -> listener?.onToolbarLayer(if (layer == KeyboardLayer.EMOJI) KeyboardLayer.ALPHA else KeyboardLayer.EMOJI)
                    tb.id == "layer:CLIPBOARD" -> listener?.onToolbarLayer(if (layer == KeyboardLayer.CLIPBOARD) KeyboardLayer.ALPHA else KeyboardLayer.CLIPBOARD)
                    tb.id == "layer:NUMPAD" -> listener?.onToolbarLayer(if (layer == KeyboardLayer.NUMPAD) KeyboardLayer.ALPHA else KeyboardLayer.NUMPAD)
                    tb.id == "onehand" -> listener?.onToggleOneHanded()
                    tb.id == "settings" -> listener?.onOpenSettings()
                }
            }
            return true
        }

        if (layer == KeyboardLayer.EMOJI || layer == KeyboardLayer.CLIPBOARD) {
            gridRects.firstOrNull { it.second.contains(ex, ey) }?.let { (id, _) ->
                listener?.onKeyDownFeedback()
                when {
                    id == "abc" -> listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                    id.startsWith("cat:") -> {
                        emojiCategoryIndex = id.removePrefix("cat:").toIntOrNull() ?: 0
                        rebuildKeyLayout()
                        invalidate()
                    }
                    id.startsWith("emoji:") -> listener?.onCharCommitted(id.removePrefix("emoji:"))
                    id.startsWith("translate:") -> listener?.onTranslateClip(id.removePrefix("translate:"))
                    id.startsWith("clip:") -> {
                        listener?.onClipboardPicked(id.removePrefix("clip:"))
                        listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                    }
                }
            }
            return true
        }

        pressedKey = findKeyAt(ex, ey)
        if (pressedKey != null) {
            pressStartMs = SystemClock.uptimeMillis()
            listener?.onKeyDownFeedback()
            mainHandler.removeCallbacks(longPressRunnable)
            mainHandler.postDelayed(longPressRunnable, settings.longPressDelayMs.toLong())
            invalidate()
        }
        return true
    }

    private fun contrastText(bgColor: Int): Int {
        val r = (bgColor shr 16) and 0xFF
        val g = (bgColor shr 8) and 0xFF
        val b = bgColor and 0xFF
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        return if (lum > 155) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }

    private companion object {
        const val RELEASE_ANIM_MS = 120L
        const val POPUP_FADE_MS = 70L
    }
}
