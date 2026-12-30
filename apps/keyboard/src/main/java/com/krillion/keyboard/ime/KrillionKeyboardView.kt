package com.krillion.keyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import kotlin.math.cos
import kotlin.math.sin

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
 * View Android customizada de baixa latência para o Krillion Keyboard com:
 * - Ícones vetoriais próprios desenhados em Canvas (sem emojis na interface)
 * - Digitação multi-touch rápida com dois polegares sem perder teclas
 * - Animações fluidas de compressão, onda de destaque e popup a 60/120fps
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

    private data class KeyRect(val key: KeySpec, val rect: RectF)
    private data class ToolbarRect(val id: String, val label: String, val rect: RectF)
    private data class ReleaseAnim(val rect: RectF, val startMs: Long, val popupLabel: String?, val isChar: Boolean)

    private val keyRects = mutableListOf<KeyRect>()
    private val toolbarRects = mutableListOf<ToolbarRect>()
    private val gridRects = mutableListOf<Pair<String, RectF>>()
    private val releaseAnims = mutableListOf<ReleaseAnim>()

    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var pressedKey: KeyRect? = null
    private var pressStartMs: Long = 0L
    private var activeAccentKey: KeyRect? = null
    private var accentRects = mutableListOf<Pair<String, RectF>>()
    private var selectedAccentChar: String? = null

    private var touchDownX = 0f
    private var lastCursorX = 0f
    private var spaceSwiped = false
    private var backspaceSwiped = false
    private var backspaceRepeating = false
    private var backspaceRepeatCount = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable {
        val pk = pressedKey ?: return@Runnable
        if (pk.key.action == KeyAction.BACKSPACE) {
            backspaceRepeating = true
            backspaceRepeatCount = 0
            mainHandler.post(backspaceRepeatRunnable)
        } else if (pk.key.popupChars.isNotEmpty()) {
            activeAccentKey = pk
            selectedAccentChar = pk.key.popupChars.first()
            buildAccentPopup(pk)
            postInvalidateOnAnimation()
        }
    }
    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating) return
            backspaceRepeatCount++
            listener?.onKeyPressed(KeySpec("DEL", action = KeyAction.BACKSPACE))
            val delay = if (backspaceRepeatCount > 8) 32L else 60L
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
        val needsRelayout = this.layer != layer ||
            this.settings.showNumberRow != settings.showNumberRow ||
            this.settings.keyHeightDp != settings.keyHeightDp ||
            this.settings.keyGapDp != settings.keyGapDp ||
            this.settings.bottomPaddingDp != settings.bottomPaddingDp

        this.settings = settings
        this.layer = layer
        this.shiftState = shiftState
        this.suggestions = suggestions
        this.clipboardItems = clipboardItems
        this.spaceLabel = spaceLabel

        if (needsRelayout) {
            requestLayout()
        }
        postInvalidateOnAnimation()
    }

    private fun dp(v: Float): Float = v * density
    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun toolbarHeightPx(): Float = dp(40f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rowsCount = when (layer) {
            KeyboardLayer.ALPHA -> if (settings.showNumberRow) 5 else 4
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
            else -> {
                if (drawKeyRows(canvas, areaLeft, contentTop, areaWidth, gap, radius, accentColor, textColor, now)) {
                    needsNextFrame = true
                }
            }
        }

        // Animações suaves de soltura (glow fade + popup fade)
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
                drawKeyPopup(canvas, anim.rect, anim.popupLabel, accentColor, radius, scale = 1f - 0.08f * pt, alpha = (1f - pt))
            }
        }

        if (!previewOnly && settings.showKeyPopup) {
            val pk = pressedKey
            val ak = activeAccentKey
            if (ak != null && accentRects.isNotEmpty()) {
                drawAccentPopup(canvas, accentColor, textColor, radius)
            } else if (pk != null && pk.key.action == KeyAction.CHAR) {
                val elapsed = (now - pressStartMs).coerceAtLeast(0L)
                val popT = (elapsed.toFloat() / 65f).coerceIn(0f, 1f)
                if (popT < 1f) needsNextFrame = true
                val scale = 0.85f + 0.15f * popT
                drawKeyPopup(canvas, pk.rect, pk.key.label, accentColor, radius, scale = scale, alpha = 1f)
            }
        }

        if (needsNextFrame) {
            postInvalidateOnAnimation()
        }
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
        val pr = RectF(px, py, px + popupW, py + popupH)
        val aInt = (alpha * 255).toInt().coerceIn(0, 255)

        canvas.save()
        canvas.scale(scale, scale, pr.centerX(), pr.bottom)
        popupPaint.color = (accentColor and 0x00FFFFFF) or (aInt shl 24)
        canvas.drawRoundRect(pr, radius, radius, popupPaint)
        textPaint.textSize = sp(22f)
        val fg = contrastText(accentColor)
        textPaint.color = (fg and 0x00FFFFFF) or (aInt shl 24)
        val baseline = pr.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, pr.centerX(), baseline, textPaint)
        canvas.restore()
    }

    private fun drawToolbar(canvas: Canvas, left: Float, width: Float, accentColor: Int, textColor: Int) {
        toolbarRects.clear()
        val h = toolbarHeightPx()
        val showSuggestions = settings.showSuggestions && suggestions.isNotEmpty()
        if (showSuggestions) {
            val slots = suggestions.take(3)
            val w = (width - dp(44f)) / slots.size.coerceAtLeast(1)
            slots.forEachIndexed { idx, word ->
                val r = RectF(left + idx * w, 0f, left + (idx + 1) * w, h)
                toolbarRects += ToolbarRect("sug:$word", word, r)
                toolbarTextPaint.color = if (idx == 0) accentColor else textColor
                val by = r.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
                canvas.drawText(word, r.centerX(), by, toolbarTextPaint)
            }
            val backRect = RectF(left + width - dp(42f), 0f, left + width, h)
            toolbarRects += ToolbarRect("layer:ALPHA", "", backRect)
            drawVectorIcon(canvas, IconKind.KEYBOARD, backRect.centerX(), backRect.centerY(), dp(10f), textColor)
            return
        }

        val items = listOf(
            "layer:EMOJI" to IconKind.SMILE,
            "layer:CLIPBOARD" to IconKind.CLIPBOARD,
            "layer:NUMPAD" to null,
            "onehand" to IconKind.ONEHAND,
            "settings" to IconKind.SETTINGS,
        )
        val slotW = width / items.size
        items.forEachIndexed { idx, (id, iconKind) ->
            val r = RectF(left + idx * slotW, 0f, left + (idx + 1) * slotW, h)
            toolbarRects += ToolbarRect(id, "", r)
            val active = (id == "layer:${layer.name}") || (id == "onehand" && settings.oneHandedMode != OneHandedMode.OFF)
            val tint = if (active) accentColor else textColor
            if (iconKind != null) {
                drawVectorIcon(canvas, iconKind, r.centerX(), r.centerY(), dp(9.5f), tint)
            } else {
                toolbarTextPaint.color = tint
                toolbarTextPaint.isFakeBoldText = true
                val by = r.centerY() - (toolbarTextPaint.descent() + toolbarTextPaint.ascent()) / 2f
                canvas.drawText("123", r.centerX(), by, toolbarTextPaint)
                toolbarTextPaint.isFakeBoldText = false
            }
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
        now: Long,
    ): Boolean {
        val rows = KeyboardLayoutEngine.buildRows(
            layer = layer,
            language = settings.language,
            shiftState = shiftState,
            showNumberRow = settings.showNumberRow,
            spaceLabel = spaceLabel,
        )
        val keyH = dp(settings.keyHeightDp.toFloat())
        var animating = false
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
                var scale = 1f
                if (isPressed) {
                    val elapsed = (now - pressStartMs).coerceAtLeast(0L)
                    val pt = (elapsed.toFloat() / 55f).coerceIn(0f, 1f)
                    if (pt < 1f) animating = true
                    scale = 1f - 0.08f * pt
                }

                canvas.save()
                if (scale < 0.999f) {
                    canvas.scale(scale, scale, rect.centerX(), rect.centerY())
                }

                val paint = when {
                    spec.isAccent -> accentPaint
                    spec.isSpecial -> specialPaint
                    else -> keyPaint
                }
                canvas.drawRoundRect(rect, radius, radius, paint)
                if (isPressed) {
                    popupPaint.color = 0x2EFFFFFF
                    canvas.drawRoundRect(rect, radius, radius, popupPaint)
                }
                if (settings.showBorders && !spec.isAccent) {
                    canvas.drawRoundRect(rect, radius, radius, borderPaint)
                }

                val fg = if (spec.isAccent) contrastText(accentColor) else textColor
                when (spec.action) {
                    KeyAction.SHIFT -> drawShiftIcon(canvas, rect.centerX(), rect.centerY(), dp(9.5f), fg, shiftState)
                    KeyAction.BACKSPACE -> drawVectorIcon(canvas, IconKind.BACKSPACE, rect.centerX(), rect.centerY(), dp(10f), fg)
                    KeyAction.ENTER -> drawVectorIcon(canvas, IconKind.ENTER, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                    KeyAction.EMOJI -> drawVectorIcon(canvas, IconKind.SMILE, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                    KeyAction.SWITCH_LANG -> drawVectorIcon(canvas, IconKind.GLOBE, rect.centerX(), rect.centerY(), dp(9.5f), fg)
                    else -> {
                        textPaint.color = fg
                        textPaint.textSize = when {
                            spec.action == KeyAction.SPACE -> sp(12f)
                            spec.label.length > 2 -> sp(12f)
                            else -> sp(19f)
                        }
                        val by = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                        canvas.drawText(spec.label, rect.centerX(), by, textPaint)
                    }
                }
                canvas.restore()
                x += kw + gap
            }
            y += keyH + gap
        }
        return animating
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
        val catIcons = listOf(IconKind.SMILE, IconKind.SPARK, IconKind.SYMBOL)
        val catW = width / (cats.size + 1)
        cats.forEachIndexed { idx, _ ->
            val r = RectF(left + idx * catW + gap, top, left + (idx + 1) * catW - gap, top + catH)
            gridRects += "cat:$idx" to r
            canvas.drawRoundRect(r, radius, radius, if (idx == emojiCategoryIndex) accentPaint else specialPaint)
            val tint = if (idx == emojiCategoryIndex) contrastText(accentColor) else textColor
            drawVectorIcon(canvas, catIcons.getOrElse(idx) { IconKind.SMILE }, r.centerX(), r.centerY(), dp(8.5f), tint)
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

        if (clipboardItems.isEmpty()) {
            drawVectorIcon(canvas, IconKind.CLIPBOARD, left + width / 2f, top + height / 2f, dp(16f), textColor)
            return
        }
        val rowH = dp(40f)
        var y = top + dp(40f)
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

    private enum class IconKind { SMILE, CLIPBOARD, ONEHAND, SETTINGS, KEYBOARD, BACKSPACE, ENTER, GLOBE, SPARK, SYMBOL }

    private fun drawVectorIcon(canvas: Canvas, kind: IconKind, cx: Float, cy: Float, r: Float, color: Int) {
        iconStrokePaint.color = color
        iconStrokePaint.strokeWidth = dp(1.8f)
        iconFillPaint.color = color
        when (kind) {
            IconKind.SMILE -> {
                canvas.drawCircle(cx, cy, r * 0.92f, iconStrokePaint)
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.2f, dp(1.25f), iconFillPaint)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.2f, dp(1.25f), iconFillPaint)
                val arc = RectF(cx - r * 0.45f, cy - r * 0.15f, cx + r * 0.45f, cy + r * 0.52f)
                canvas.drawArc(arc, 20f, 140f, false, iconStrokePaint)
            }
            IconKind.CLIPBOARD -> {
                val body = RectF(cx - r * 0.68f, cy - r * 0.68f, cx + r * 0.68f, cy + r * 0.88f)
                canvas.drawRoundRect(body, dp(2f), dp(2f), iconStrokePaint)
                val clip = RectF(cx - r * 0.34f, cy - r * 0.95f, cx + r * 0.34f, cy - r * 0.5f)
                canvas.drawRoundRect(clip, dp(1.5f), dp(1.5f), iconStrokePaint)
                canvas.drawLine(cx - r * 0.35f, cy - r * 0.05f, cx + r * 0.35f, cy - r * 0.05f, iconStrokePaint)
                canvas.drawLine(cx - r * 0.35f, cy + r * 0.35f, cx + r * 0.2f, cy + r * 0.35f, iconStrokePaint)
            }
            IconKind.ONEHAND -> {
                val outer = RectF(cx - r * 0.95f, cy - r * 0.68f, cx + r * 0.95f, cy + r * 0.68f)
                canvas.drawRoundRect(outer, dp(2f), dp(2f), iconStrokePaint)
                canvas.drawLine(cx + r * 0.25f, cy - r * 0.68f, cx + r * 0.25f, cy + r * 0.68f, iconStrokePaint)
            }
            IconKind.SETTINGS -> {
                canvas.drawCircle(cx, cy, r * 0.55f, iconStrokePaint)
                canvas.drawCircle(cx, cy, r * 0.22f, iconFillPaint)
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = cx + (cos(ang) * r * 0.6f).toFloat()
                    val y1 = cy + (sin(ang) * r * 0.6f).toFloat()
                    val x2 = cx + (cos(ang) * r * 0.92f).toFloat()
                    val y2 = cy + (sin(ang) * r * 0.92f).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, iconStrokePaint)
                }
            }
            IconKind.KEYBOARD -> {
                val outer = RectF(cx - r * 0.95f, cy - r * 0.62f, cx + r * 0.95f, cy + r * 0.62f)
                canvas.drawRoundRect(outer, dp(2f), dp(2f), iconStrokePaint)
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
            IconKind.GLOBE -> {
                canvas.drawCircle(cx, cy, r * 0.86f, iconStrokePaint)
                val oval = RectF(cx - r * 0.42f, cy - r * 0.86f, cx + r * 0.42f, cy + r * 0.86f)
                canvas.drawOval(oval, iconStrokePaint)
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

    private fun commitActivePointerKey() {
        mainHandler.removeCallbacks(longPressRunnable)
        mainHandler.removeCallbacks(backspaceRepeatRunnable)
        val pk = pressedKey ?: return
        val accentChar = selectedAccentChar
        releaseAnims += ReleaseAnim(RectF(pk.rect), SystemClock.uptimeMillis(), accentChar ?: pk.key.label, pk.key.action == KeyAction.CHAR)
        pressedKey = null
        activeAccentKey = null
        selectedAccentChar = null
        accentRects.clear()
        if (accentChar != null) {
            listener?.onCharCommitted(accentChar)
        } else if (!spaceSwiped && !backspaceSwiped && !backspaceRepeating) {
            listener?.onKeyPressed(pk.key)
        }
        backspaceRepeating = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (previewOnly) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                return handlePointerPress(event.x, event.y)
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                val pIdx = event.actionIndex
                // Multi-touch rápido para digitação com dois polegares: confirma a tecla anterior imediatamente!
                if (pressedKey != null && activeAccentKey == null && !spaceSwiped && !backspaceSwiped) {
                    commitActivePointerKey()
                }
                activePointerId = event.getPointerId(pIdx)
                return handlePointerPress(event.getX(pIdx), event.getY(pIdx))
            }

            MotionEvent.ACTION_MOVE -> {
                val pIdx = event.findPointerIndex(activePointerId)
                if (pIdx < 0) return true
                val ex = event.getX(pIdx)
                val pk = pressedKey ?: return true
                if (activeAccentKey != null) {
                    val found = accentRects.minByOrNull { abs(it.second.centerX() - ex) }
                    if (found != null && found.first != selectedAccentChar) {
                        selectedAccentChar = found.first
                        postInvalidateOnAnimation()
                    }
                    return true
                }
                if (pk.key.action == KeyAction.SPACE) {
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
                } else if (pk.key.action == KeyAction.BACKSPACE && !backspaceSwiped && !backspaceRepeating) {
                    if (touchDownX - ex > dp(42f)) {
                        backspaceSwiped = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        listener?.onDeletePreviousWord()
                    }
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pIdx = event.actionIndex
                if (event.getPointerId(pIdx) == activePointerId) {
                    commitActivePointerKey()
                    activePointerId = MotionEvent.INVALID_POINTER_ID
                    postInvalidateOnAnimation()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (pressedKey != null) commitActivePointerKey()
                activePointerId = MotionEvent.INVALID_POINTER_ID
                postInvalidateOnAnimation()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(longPressRunnable)
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                pressedKey = null
                activeAccentKey = null
                selectedAccentChar = null
                accentRects.clear()
                backspaceRepeating = false
                activePointerId = MotionEvent.INVALID_POINTER_ID
                postInvalidateOnAnimation()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handlePointerPress(ex: Float, ey: Float): Boolean {
        touchDownX = ex
        lastCursorX = ex
        spaceSwiped = false
        backspaceSwiped = false
        backspaceRepeating = false
        activeAccentKey = null
        selectedAccentChar = null

        if (ey <= toolbarHeightPx()) {
            toolbarRects.firstOrNull { it.rect.contains(ex, ey) }?.let { tb ->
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
                when {
                    id == "abc" -> listener?.onToolbarLayer(KeyboardLayer.ALPHA)
                    id.startsWith("cat:") -> {
                        emojiCategoryIndex = id.removePrefix("cat:").toIntOrNull() ?: 0
                        postInvalidateOnAnimation()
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

        pressedKey = keyRects.firstOrNull { it.rect.contains(ex, ey) }
        if (pressedKey != null) {
            pressStartMs = SystemClock.uptimeMillis()
            mainHandler.postDelayed(longPressRunnable, 360L)
            postInvalidateOnAnimation()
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
        const val RELEASE_ANIM_MS = 140L
        const val POPUP_FADE_MS = 85L
    }
}
