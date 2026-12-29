package com.krillion.keyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import com.krillion.keyboard.model.KeyAction
import com.krillion.keyboard.model.KeySpec
import com.krillion.keyboard.model.KeyboardLayer
import com.krillion.keyboard.model.KeyboardLayoutEngine
import com.krillion.keyboard.model.KeyboardSettings
import com.krillion.keyboard.model.OneHandedMode
import com.krillion.keyboard.model.ShiftState
import kotlin.math.abs

interface KeyboardListener {
    fun onKeyPressed(key: KeySpec)
    fun onCharCommitted(text: String)
    fun onCursorMove(deltaChars: Int)
    fun onDeletePreviousWord()
    fun onSuggestionPicked(word: String)
    fun onClipboardPicked(text: String)
    fun onToolbarLayer(layer: KeyboardLayer)
    fun onToggleOneHanded()
    fun onOpenSettings()
}

/**
 * View Android customizada de baixa latência para o Krillion Keyboard (sem overhead de Compose no IME).
 */
class KrillionKeyboardView(
    context: Context,
    private val previewOnly: Boolean = false,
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
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val toolbarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private data class KeyRect(val key: KeySpec, val rect: RectF)
    private data class ToolbarRect(val id: String, val label: String, val rect: RectF)

    private val keyRects = mutableListOf<KeyRect>()
    private val toolbarRects = mutableListOf<ToolbarRect>()
    private val gridRects = mutableListOf<Pair<String, RectF>>()

    private var pressedKey: KeyRect? = null
    private var activeAccentKey: KeyRect? = null
    private var accentRects = mutableListOf<Pair<String, RectF>>()
    private var selectedAccentChar: String? = null

    private var touchDownX = 0f
    private var touchDownY = 0f
    private var lastCursorX = 0f
    private var spaceSwiped = false
    private var backspaceSwiped = false
    private var backspaceRepeating = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable {
        val pk = pressedKey ?: return@Runnable
        if (pk.key.action == KeyAction.BACKSPACE) {
            backspaceRepeating = true
            mainHandler.post(backspaceRepeatRunnable)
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
            listener?.onKeyPressed(KeySpec("⌫", action = KeyAction.BACKSPACE))
            mainHandler.postDelayed(this, 65L)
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
        this.settings = settings
        this.layer = layer
        this.shiftState = shiftState
        this.suggestions = suggestions
        this.clipboardItems = clipboardItems
        this.spaceLabel = spaceLabel
        requestLayout()
        invalidate()
    }

    private fun dp(v: Float): Float = v * density
    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun toolbarHeightPx(): Float = dp(40f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rowsCount = when (layer) {
            KeyboardLayer.ALPHA -> if (settings.showNumberRow) 5 else 4
            KeyboardLayer.EMOJI, KeyboardLayer.CLIPBOARD -> 4
            else -> 4
        }
        val keyH = dp(settings.keyHeightDp.toFloat())
        val gap = dp(settings.keyGapDp.toFloat())
        val bottomPad = dp(settings.bottomPaddingDp.toFloat())
        val height = (toolbarHeightPx() + rowsCount * (keyH + gap) + gap * 2f + bottomPad).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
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
        borderPaint.strokeWidth = dp(1f)
        textPaint.color = textColor
        toolbarTextPaint.color = textColor
        toolbarTextPaint.textSize = sp(13f)

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val sidePad = dp(4f)
        val oneHandMargin = width * 0.16f
        val areaLeft = when (settings.oneHandedMode) {
            OneHandedMode.RIGHT -> sidePad + oneHandMargin
            else -> sidePad
        }
        val areaRight = when (settings.oneHandedMode) {
            OneHandedMode.LEFT -> width - sidePad - oneHandMargin
            else -> width - sidePad
        }
        val areaWidth = (areaRight - areaLeft).coerceAtLeast(dp(180f))

        drawToolbar(canvas, areaLeft, areaWidth, accentColor, textColor)

        val contentTop = toolbarHeightPx() + dp(settings.keyGapDp.toFloat())
        val contentHeight = height - contentTop - dp(settings.bottomPaddingDp.toFloat())
        val radius = dp(settings.cornerRadiusDp.toFloat())
        val gap = dp(settings.keyGapDp.toFloat())

        keyRects.clear()
        gridRects.clear()

        when (layer) {
            KeyboardLayer.EMOJI -> drawEmojiPanel(canvas, areaLeft, contentTop, areaWidth, contentHeight, radius, gap, accentColor, textColor)
            KeyboardLayer.CLIPBOARD -> drawClipboardPanel(canvas, areaLeft, contentTop, areaWidth, contentHeight, radius, gap, textColor)
            else -> drawKeyRows(canvas, areaLeft, contentTop, areaWidth, gap, radius, accentColor, textColor)
        }

        if (!previewOnly && settings.showKeyPopup) {
            val pk = pressedKey
            val ak = activeAccentKey
            if (ak != null && accentRects.isNotEmpty()) {
                drawAccentPopup(canvas, accentColor, textColor, radius)
            } else if (pk != null && pk.key.action == KeyAction.CHAR) {
                val popupW = pk.rect.width().coerceAtLeast(dp(44f))
                val popupH = dp(52f)
                val px = pk.rect.centerX() - popupW / 2f
                val py = (pk.rect.top - popupH - dp(6f)).coerceAtLeast(0f)
                val pr = RectF(px, py, px + popupW, py + popupH)
                popupPaint.color = accentColor
                canvas.drawRoundRect(pr, radius, radius, popupPaint)
                textPaint.textSize = sp(22f)
                textPaint.color = contrastText(accentColor)
                val baseline = pr.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(pk.key.label, pr.centerX(), baseline, textPaint)
                textPaint.color = textColor
            }
        }
    }

    private fun drawToolbar(canvas: Canvas, left: Float, width: Float, accentColor: Int, textColor: Int) {
        toolbarRects.clear()
        val h = toolbarHeightPx()
        val showSuggestions = settings.showSuggestions && suggestions.isNotEmpty()
        if (showSuggestions) {
            val slots = suggestions.take(3)
            val w = (width - dp(42f)) / slots.size.coerceAtLeast(1)
            slots.forEachIndexed { idx, word ->
                val r = RectF(left + idx * w, 0f, left + (idx + 1) * w, h)
                toolbarRects += ToolbarRect("sug:$word", word, r)
                toolbarTextPaint.color = if (idx == 0) accentColor else textColor
                val by = r.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
                canvas.drawText(word, r.centerX(), by, toolbarTextPaint)
            }
            val backRect = RectF(left + width - dp(40f), 0f, left + width, h)
            toolbarRects += ToolbarRect("layer:ALPHA", "⌨", backRect)
            toolbarTextPaint.color = textColor
            val by = backRect.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
            canvas.drawText("⌨", backRect.centerX(), by, toolbarTextPaint)
            return
        }

        val items = listOf(
            "layer:EMOJI" to "☺",
            "layer:CLIPBOARD" to "📋",
            "layer:NUMPAD" to "123",
            "onehand" to "◫",
            "settings" to "⚙",
        )
        val slotW = width / items.size
        items.forEachIndexed { idx, (id, label) ->
            val r = RectF(left + idx * slotW, 0f, left + (idx + 1) * slotW, h)
            toolbarRects += ToolbarRect(id, label, r)
            val active = (id == "layer:${layer.name}") || (id == "onehand" && settings.oneHandedMode != OneHandedMode.OFF)
            toolbarTextPaint.color = if (active) accentColor else textColor
            val by = r.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
            canvas.drawText(label, r.centerX(), by, toolbarTextPaint)
        }
    }

    private fun drawKeyRows(
        canvas: Canvas,
        areaLeft: Float,
        contentTop: Float,
        areaWidth: Float,
        gap: Float,
        radius: Float,
        accentColor: Int,
        textColor: Int,
    ) {
        val rows = KeyboardLayoutEngine.buildRows(
            layer = layer,
            language = settings.language,
            shiftState = shiftState,
            showNumberRow = settings.showNumberRow,
            spaceLabel = spaceLabel,
        )
        val keyH = dp(settings.keyHeightDp.toFloat())
        var y = contentTop
        for (row in rows) {
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val availW = areaWidth - gap * (row.size + 1)
            var x = areaLeft + gap
            for (spec in row) {
                val kw = availW * (spec.weight / totalWeight)
                val rect = RectF(x, y, x + kw, y + keyH)
                keyRects += KeyRect(spec, rect)

                val isPressed = pressedKey?.key === spec
                val paint = when {
                    spec.isAccent -> accentPaint
                    spec.isSpecial -> specialPaint
                    else -> keyPaint
                }
                canvas.drawRoundRect(rect, radius, radius, paint)
                if (isPressed) {
                    popupPaint.color = 0x33FFFFFF
                    canvas.drawRoundRect(rect, radius, radius, popupPaint)
                }
                if (settings.showBorders && !spec.isAccent) {
                    canvas.drawRoundRect(rect, radius, radius, borderPaint)
                }

                textPaint.color = if (spec.isAccent) contrastText(accentColor) else textColor
                textPaint.textSize = when {
                    spec.action == KeyAction.SPACE -> sp(12f)
                    spec.label.length > 2 -> sp(12f)
                    else -> sp(19f)
                }
                val by = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(spec.label, rect.centerX(), by, textPaint)
                x += kw + gap
            }
            y += keyH + gap
        }
    }

    private fun drawEmojiPanel(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        radius: Float,
        gap: Float,
        accentColor: Int,
        textColor: Int,
    ) {
        val catH = dp(34f)
        val cats = KeyboardLayoutEngine.emojiCategories
        val catW = width / (cats.size + 1)
        cats.forEachIndexed { idx, (icon, _) ->
            val r = RectF(left + idx * catW + gap, top, left + (idx + 1) * catW - gap, top + catH)
            gridRects += "cat:$idx" to r
            canvas.drawRoundRect(r, radius, radius, if (idx == emojiCategoryIndex) accentPaint else specialPaint)
            textPaint.color = if (idx == emojiCategoryIndex) contrastText(accentColor) else textColor
            textPaint.textSize = sp(16f)
            val by = r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(icon, r.centerX(), by, textPaint)
        }
        val backR = RectF(left + cats.size * catW + gap, top, left + width - gap, top + catH)
        gridRects += "abc" to backR
        canvas.drawRoundRect(backR, radius, radius, specialPaint)
        textPaint.color = textColor
        textPaint.textSize = sp(13f)
        canvas.drawText("ABC", backR.centerX(), backR.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)

        val emojis = cats.getOrNull(emojiCategoryIndex)?.second.orEmpty()
        val cols = 7
        val rows = 4
        val gridTop = top + catH + gap
        val cellW = (width - gap * (cols + 1)) / cols
        val cellH = ((height - catH - gap * (rows + 2)) / rows).coerceAtLeast(dp(32f))
        emojis.take(cols * rows).forEachIndexed { idx, emoji ->
            val col = idx % cols
            val row = idx / cols
            val r = RectF(
                left + gap + col * (cellW + gap),
                gridTop + row * (cellH + gap),
                left + gap + col * (cellW + gap) + cellW,
                gridTop + row * (cellH + gap) + cellH,
            )
            gridRects += "emoji:$emoji" to r
            canvas.drawRoundRect(r, radius, radius, keyPaint)
            textPaint.textSize = sp(21f)
            canvas.drawText(emoji, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
        }
    }

    private fun drawClipboardPanel(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        radius: Float,
        gap: Float,
        textColor: Int,
    ) {
        val backR = RectF(left + gap, top, left + dp(72f), top + dp(34f))
        gridRects += "abc" to backR
        canvas.drawRoundRect(backR, radius, radius, specialPaint)
        textPaint.color = textColor
        textPaint.textSize = sp(13f)
        canvas.drawText("ABC", backR.centerX(), backR.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)

        val rowH = dp(40f)
        var y = top + dp(40f)
        if (clipboardItems.isEmpty()) {
            textPaint.textSize = sp(14f)
            canvas.drawText("—", left + width / 2f, top + height / 2f, textPaint)
            return
        }
        clipboardItems.take(4).forEach { clip ->
            val r = RectF(left + gap, y, left + width - gap, y + rowH)
            gridRects += "clip:$clip" to r
            canvas.drawRoundRect(r, radius, radius, keyPaint)
            if (settings.showBorders) canvas.drawRoundRect(r, radius, radius, borderPaint)
            val label = if (clip.length > 36) clip.take(36) + "..." else clip
            textPaint.textSize = sp(13f)
            canvas.drawText(label, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
            y += rowH + gap
        }
    }

    private fun buildAccentPopup(kr: KeyRect) {
        accentRects.clear()
        val chars = kr.key.popupChars
        val cellW = dp(38f)
        val cellH = dp(46f)
        val totalW = cellW * chars.size
        val startX = (kr.rect.centerX() - totalW / 2f).coerceIn(dp(4f), (width - totalW - dp(4f)).coerceAtLeast(dp(4f)))
        val topY = (kr.rect.top - cellH - dp(8f)).coerceAtLeast(0f)
        chars.forEachIndexed { idx, ch ->
            accentRects += ch to RectF(startX + idx * cellW, topY, startX + (idx + 1) * cellW, topY + cellH)
        }
    }

    private fun drawAccentPopup(canvas: Canvas, accentColor: Int, textColor: Int, radius: Float) {
        accentRects.forEach { (ch, r) ->
            val selected = ch == selectedAccentChar
            popupPaint.color = if (selected) accentColor else specialPaint.color
            canvas.drawRoundRect(r, radius, radius, popupPaint)
            canvas.drawRoundRect(r, radius, radius, borderPaint)
            textPaint.color = if (selected) contrastText(accentColor) else textColor
            textPaint.textSize = sp(19f)
            canvas.drawText(ch, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (previewOnly) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touchDownX = event.x
                touchDownY = event.y
                lastCursorX = event.x
                spaceSwiped = false
                backspaceSwiped = false
                backspaceRepeating = false
                activeAccentKey = null
                selectedAccentChar = null

                if (event.y <= toolbarHeightPx()) {
                    toolbarRects.firstOrNull { it.rect.contains(event.x, event.y) }?.let { tb ->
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
                    gridRects.firstOrNull { it.second.contains(event.x, event.y) }?.let { (id, _) ->
                        when {
                            id == "abc" -> listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                            id.startsWith("cat:") -> {
                                emojiCategoryIndex = id.removePrefix("cat:").toIntOrNull() ?: 0
                                invalidate()
                            }
                            id.startsWith("emoji:") -> listener?.onCharCommitted(id.removePrefix("emoji:"))
                            id.startsWith("clip:") -> {
                                listener?.onClipboardPicked(id.removePrefix("clip:"))
                                listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                            }
                        }
                    }
                    return true
                }

                pressedKey = keyRects.firstOrNull { it.rect.contains(event.x, event.y) }
                if (pressedKey != null) {
                    mainHandler.postDelayed(longPressRunnable, 360L)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val pk = pressedKey ?: return true
                if (activeAccentKey != null) {
                    val found = accentRects.minByOrNull { abs(it.second.centerX() - event.x) }
                    if (found != null && found.first != selectedAccentChar) {
                        selectedAccentChar = found.first
                        invalidate()
                    }
                    return true
                }
                if (pk.key.action == KeyAction.SPACE) {
                    val dx = event.x - lastCursorX
                    val step = dp(16f)
                    if (abs(dx) >= step) {
                        spaceSwiped = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        val delta = (dx / step).toInt()
                        if (delta != 0) {
                            listener?.onCursorMove(delta)
                            lastCursorX = event.x
                        }
                    }
                } else if (pk.key.action == KeyAction.BACKSPACE && !backspaceSwiped && !backspaceRepeating) {
                    if (touchDownX - event.x > dp(42f)) {
                        backspaceSwiped = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        listener?.onDeletePreviousWord()
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                val pk = pressedKey
                val accentChar = selectedAccentChar
                pressedKey = null
                activeAccentKey = null
                selectedAccentChar = null
                accentRects.clear()
                invalidate()

                if (event.actionMasked == MotionEvent.ACTION_UP && pk != null) {
                    if (accentChar != null) {
                        listener?.onCharCommitted(accentChar)
                    } else if (!spaceSwiped && !backspaceSwiped && !backspaceRepeating) {
                        listener?.onKeyPressed(pk.key)
                    }
                }
                backspaceRepeating = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun contrastText(bgColor: Int): Int {
        val r = (bgColor shr 16) and 0xFF
        val g = (bgColor shr 8) and 0xFF
        val b = bgColor and 0xFF
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        return if (lum > 155) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
    }
}
