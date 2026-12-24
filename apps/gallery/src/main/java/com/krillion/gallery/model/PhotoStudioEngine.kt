package com.krillion.gallery.model

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Motor de máscara de recorte de fundo (BFS iterativo puro) e composição multicamada do Photo Studio.
 */
object PhotoStudioEngine {
    /**
     * Calcula o retângulo normalizado centralizado para a proporção escolhida.
     */
    fun applyCropAspectToRect(
        aspect: CropAspect,
        imageWidth: Int,
        imageHeight: Int,
    ): NormalizedCropRect {
        val safeW = imageWidth.coerceAtLeast(1)
        val safeH = imageHeight.coerceAtLeast(1)
        val pxRect = ImageEditorEngine.computeCropRect(safeW, safeH, aspect)
        val left = pxRect[0].toFloat() / safeW.toFloat()
        val top = pxRect[1].toFloat() / safeH.toFloat()
        val right = (pxRect[0] + pxRect[2]).toFloat() / safeW.toFloat()
        val bottom = (pxRect[1] + pxRect[3]).toFloat() / safeH.toFloat()
        return NormalizedCropRect(left, top, right, bottom).clamped()
    }

    /**
     * Varinha mágica baseada em BFS iterativo (4-conectado) sobre array ARGB puro.
     * Define `alphaMask[idx] = 0` para pixels contíguos dentro de [tolerance].
     */
    fun applyMagicEraseToMask(
        argbPixels: IntArray,
        alphaMask: ByteArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        tolerance: Int,
    ) {
        if (width <= 0 || height <= 0) return
        val total = width * height
        if (argbPixels.size < total || alphaMask.size < total) return
        val sx = startX.coerceIn(0, width - 1)
        val sy = startY.coerceIn(0, height - 1)
        val seedIdx = sy * width + sx
        val seed = argbPixels[seedIdx]
        val r0 = (seed ushr 16) and 0xFF
        val g0 = (seed ushr 8) and 0xFF
        val b0 = seed and 0xFF
        val maxDist = tolerance.coerceIn(1, 255) * 3

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        visited[seedIdx] = true
        queue[tail++] = seedIdx

        while (head < tail) {
            val idx = queue[head++]
            alphaMask[idx] = 0
            val x = idx % width
            val y = idx / width

            if (x > 0) {
                val n = idx - 1
                if (!visited[n] && colorDist(argbPixels[n], r0, g0, b0) <= maxDist) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (x + 1 < width) {
                val n = idx + 1
                if (!visited[n] && colorDist(argbPixels[n], r0, g0, b0) <= maxDist) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (y > 0) {
                val n = idx - width
                if (!visited[n] && colorDist(argbPixels[n], r0, g0, b0) <= maxDist) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
            if (y + 1 < height) {
                val n = idx + width
                if (!visited[n] && colorDist(argbPixels[n], r0, g0, b0) <= maxDist) {
                    visited[n] = true
                    queue[tail++] = n
                }
            }
        }
    }

    private fun colorDist(pixel: Int, r0: Int, g0: Int, b0: Int): Int {
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        return abs(r - r0) + abs(g - g0) + abs(b - b0)
    }

    /**
     * Aplica um traço circular de borracha (`isRestore = false`) ou restauração (`isRestore = true`) na máscara.
     */
    fun applyBrushToMask(
        alphaMask: ByteArray,
        width: Int,
        height: Int,
        points: List<Pair<Float, Float>>,
        radiusPx: Int,
        isRestore: Boolean,
    ) {
        if (width <= 0 || height <= 0 || points.isEmpty()) return
        val r = radiusPx.coerceIn(1, max(width, height))
        val rSq = r * r
        val value: Byte = if (isRestore) (-1).toByte() else 0

        fun stamp(cx: Int, cy: Int) {
            val minY = (cy - r).coerceAtLeast(0)
            val maxY = (cy + r).coerceAtMost(height - 1)
            val minX = (cx - r).coerceAtLeast(0)
            val maxX = (cx + r).coerceAtMost(width - 1)
            for (y in minY..maxY) {
                val dy = y - cy
                val rowOffset = y * width
                for (x in minX..maxX) {
                    val dx = x - cx
                    if (dx * dx + dy * dy <= rSq) {
                        alphaMask[rowOffset + x] = value
                    }
                }
            }
        }

        if (points.size == 1) {
            val p = points.first()
            stamp((p.first * width).roundToInt(), (p.second * height).roundToInt())
            return
        }

        val step = (r * 0.45f).coerceAtLeast(1f)
        for (i in 0 until points.lastIndex) {
            val x0 = points[i].first * width
            val y0 = points[i].second * height
            val x1 = points[i + 1].first * width
            val y1 = points[i + 1].second * height
            val dist = hypot(x1 - x0, y1 - y0)
            val steps = (dist / step).roundToInt().coerceAtLeast(1)
            for (s in 0..steps) {
                val t = s.toFloat() / steps.toFloat()
                stamp((x0 + (x1 - x0) * t).roundToInt(), (y0 + (y1 - y0) * t).roundToInt())
            }
        }
    }

    /**
     * Inverte a máscara de transparência (`0 <-> 255`).
     */
    fun invertAlphaMask(alphaMask: ByteArray) {
        for (i in alphaMask.indices) {
            alphaMask[i] = if (alphaMask[i].toInt() == 0) (-1).toByte() else 0
        }
    }

    /**
     * Renderiza o resultado final composto com recorte, cor, remoção de fundo, desenhos, camadas de imagem e texto.
     * Nunca recicla [source], [overlayBitmaps] ou [backgroundBitmap] pertencentes ao chamador.
     */
    fun renderStudioBitmap(
        source: Bitmap,
        state: PhotoStudioState,
        overlayBitmaps: Map<String, Bitmap> = emptyMap(),
        backgroundBitmap: Bitmap? = null,
    ): Bitmap {
        // Etapa A: recorte interativo
        val cropped = if (state.cropRect.isFullFrame) {
            source
        } else {
            val r = state.cropRect.toPixelRect(source.width, source.height)
            Bitmap.createBitmap(source, r[0], r[1], r[2], r[3])
        }

        // Etapa B: filtros, cor, exposição, rotação e espelhamento
        val adjustedParams = state.editParams.copy(
            cropAspect = CropAspect.FREE,
            brightness = (state.editParams.brightness + state.exposure * 60f).coerceIn(-100f, 100f),
        )
        val colorEdited = ImageEditorEngine.applyEdits(cropped, adjustedParams)
        if (cropped !== source) cropped.recycle()

        val straightened = if (abs(state.straightenDeg) > 0.1f) {
            val matrix = Matrix().apply { postRotate(state.straightenDeg) }
            val rotated = Bitmap.createBitmap(colorEdited, 0, 0, colorEdited.width, colorEdited.height, matrix, true)
            if (rotated !== colorEdited) colorEdited.recycle()
            rotated
        } else {
            colorEdited
        }

        // Etapa C: remoção de fundo (máscara alpha)
        val baseLayer = if (state.eraseOps.isNotEmpty()) {
            val w = straightened.width
            val h = straightened.height
            val pixels = IntArray(w * h)
            straightened.getPixels(pixels, 0, w, 0, 0, w, h)
            val mask = ByteArray(w * h) { (-1).toByte() }
            val baseDiag = max(w, h).toFloat().coerceAtLeast(1f)
            for (op in state.eraseOps) {
                when (op) {
                    is EraseOp.MagicTap -> {
                        applyMagicEraseToMask(
                            argbPixels = pixels,
                            alphaMask = mask,
                            width = w,
                            height = h,
                            startX = (op.normX * w).roundToInt(),
                            startY = (op.normY * h).roundToInt(),
                            tolerance = op.tolerance,
                        )
                    }
                    is EraseOp.AutoCorners -> {
                        val corners = listOf(0 to 0, (w - 1) to 0, 0 to (h - 1), (w - 1) to (h - 1))
                        corners.forEach { (cx, cy) ->
                            applyMagicEraseToMask(pixels, mask, w, h, cx, cy, op.tolerance)
                        }
                    }
                    is EraseOp.BrushStroke -> {
                        val radiusPx = (op.radiusNorm * baseDiag).roundToInt().coerceAtLeast(2)
                        applyBrushToMask(mask, w, h, op.points, radiusPx, op.isRestore)
                    }
                    EraseOp.InvertMask -> invertAlphaMask(mask)
                }
            }
            for (i in pixels.indices) {
                if (mask[i].toInt() == 0) {
                    pixels[i] = pixels[i] and 0x00FFFFFF
                } else {
                    pixels[i] = pixels[i] or (0xFF shl 24)
                }
            }
            val masked = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            masked.setPixels(pixels, 0, w, 0, 0, w, h)
            straightened.recycle()
            masked
        } else {
            straightened
        }

        // Etapa D: composição final (fundo substituto, base, desenhos, imagens sobrepostas e textos)
        val outW = baseLayer.width
        val outH = baseLayer.height
        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        if (state.eraseOps.isNotEmpty()) {
            when (state.bgFillMode) {
                BackgroundFillMode.TRANSPARENT -> Unit
                BackgroundFillMode.SOLID_COLOR -> {
                    canvas.drawColor(state.bgSolidColorArgb.toInt())
                }
                BackgroundFillMode.IMAGE -> {
                    if (backgroundBitmap != null && !backgroundBitmap.isRecycled) {
                        drawCenterCrop(canvas, backgroundBitmap, outW, outH)
                    }
                }
            }
        } else if (abs(state.straightenDeg) > 0.1f) {
            canvas.drawColor(0xFF000000.toInt())
        }

        canvas.drawBitmap(baseLayer, 0f, 0f, null)

        // Desenhos livres e pincel mosaico/censura
        val diag = max(outW, outH).toFloat().coerceAtLeast(1f)
        for (stroke in state.drawStrokes) {
            if (stroke.points.isEmpty()) continue
            val strokePx = (stroke.widthNorm * diag).coerceAtLeast(2f)
            if (stroke.isMosaic) {
                drawMosaicStroke(canvas, baseLayer, stroke, strokePx)
            } else {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorArgb.toInt()
                    alpha = (stroke.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(p.first * outW, p.second * outH, strokePx / 2f, paint)
                } else {
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(first.first * outW, first.second * outH)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        path.lineTo(pt.first * outW, pt.second * outH)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        baseLayer.recycle()

        // Camadas de imagem sobre imagem
        for (layer in state.imageLayers) {
            val bmp = overlayBitmaps[layer.id] ?: overlayBitmaps[layer.uriString] ?: continue
            if (bmp.isRecycled) continue
            drawImageLayer(canvas, bmp, layer, outW, outH)
        }

        // Camadas de texto
        for (layer in state.textLayers) {
            if (layer.text.isBlank()) continue
            drawTextLayer(canvas, layer, outW, outH)
        }

        return output
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dstW: Int, dstH: Int) {
        val srcRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
        val dstRatio = dstW.toFloat() / dstH.coerceAtLeast(1).toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bmp.height * dstRatio).roundToInt().coerceIn(1, bmp.width)
            val left = (bmp.width - cropW) / 2
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / dstRatio).roundToInt().coerceIn(1, bmp.height)
            val top = (bmp.height - cropH) / 2
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, Rect(0, 0, dstW, dstH), Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawMosaicStroke(canvas: Canvas, base: Bitmap, stroke: DrawStroke, brushPx: Float) {
        val block = (brushPx * 0.45f).roundToInt().coerceIn(8, 64)
        val radius = (brushPx * 0.5f).coerceAtLeast(block.toFloat())
        val paint = Paint()
        val visitedBlocks = HashSet<Long>()
        val w = base.width
        val h = base.height

        for ((nx, ny) in stroke.points) {
            val cx = (nx * w).roundToInt()
            val cy = (ny * h).roundToInt()
            val minBx = ((cx - radius).toInt() / block).coerceAtLeast(0)
            val maxBx = ((cx + radius).toInt() / block).coerceAtMost((w - 1) / block)
            val minBy = ((cy - radius).toInt() / block).coerceAtLeast(0)
            val maxBy = ((cy + radius).toInt() / block).coerceAtMost((h - 1) / block)
            for (by in minBy..maxBy) {
                for (bx in minBx..maxBx) {
                    val key = (by.toLong() shl 32) or (bx.toLong() and 0xFFFFFFFFL)
                    if (!visitedBlocks.add(key)) continue
                    val px = (bx * block + block / 2).coerceIn(0, w - 1)
                    val py = (by * block + block / 2).coerceIn(0, h - 1)
                    paint.color = base.getPixel(px, py)
                    paint.alpha = (stroke.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
                    canvas.drawRect(
                        (bx * block).toFloat(),
                        (by * block).toFloat(),
                        ((bx + 1) * block).coerceAtMost(w).toFloat(),
                        ((by + 1) * block).coerceAtMost(h).toFloat(),
                        paint,
                    )
                }
            }
        }
    }

    private fun drawImageLayer(
        canvas: Canvas,
        bmp: Bitmap,
        layer: PhotoImageLayer,
        canvasW: Int,
        canvasH: Int,
    ) {
        val targetW = (canvasW * layer.scale.coerceIn(0.08f, 2.5f)).coerceAtLeast(16f)
        val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat()
        val targetH = (targetW * aspect).coerceAtLeast(16f)
        val cx = layer.posX.coerceIn(0f, 1f) * canvasW
        val cy = layer.posY.coerceIn(0f, 1f) * canvasH
        val dst = RectF(-targetW / 2f, -targetH / 2f, targetW / 2f, targetH / 2f)

        val saveCount = canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)

        when (layer.shape) {
            OverlayShape.RECTANGLE -> Unit
            OverlayShape.ROUNDED -> {
                val r = minOf(targetW, targetH) * 0.14f
                canvas.clipPath(Path().apply { addRoundRect(dst, r, r, Path.Direction.CW) })
            }
            OverlayShape.CIRCLE -> {
                val rad = minOf(targetW, targetH) / 2f
                canvas.clipPath(Path().apply { addCircle(0f, 0f, rad, Path.Direction.CW) })
            }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
            xfermode = when (layer.blendMode) {
                OverlayBlendMode.NORMAL -> null
                OverlayBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                OverlayBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                OverlayBlendMode.OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
            }
        }
        canvas.drawBitmap(bmp, null, dst, paint)
        canvas.restoreToCount(saveCount)
    }

    private fun drawTextLayer(
        canvas: Canvas,
        layer: PhotoTextLayer,
        canvasW: Int,
        canvasH: Int,
    ) {
        val scaleFactor = (minOf(canvasW, canvasH) / 720f).coerceAtLeast(0.7f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = layer.colorArgb.toInt()
            alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
            textSize = (layer.fontSizeSp * 1.9f * scaleFactor).coerceIn(18f, 220f)
            textAlign = Paint.Align.CENTER
            typeface = if (layer.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val lines = layer.text.split('\n')
        val lineHeight = textPaint.fontSpacing
        val totalHeight = lineHeight * lines.size
        val maxLineW = lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
        val cx = layer.posX.coerceIn(0f, 1f) * canvasW
        val cy = layer.posY.coerceIn(0f, 1f) * canvasH

        val saveCount = canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)
        val topY = -totalHeight / 2f

        if (layer.hasBackground) {
            val padX = 20f * scaleFactor
            val padY = 10f * scaleFactor
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF000000.toInt()
                alpha = (layer.opacity.coerceIn(0f, 1f) * 185f).roundToInt()
            }
            val bgRect = RectF(
                -(maxLineW / 2f) - padX,
                topY - padY,
                (maxLineW / 2f) + padX,
                topY + totalHeight + padY,
            )
            val corner = 14f * scaleFactor
            canvas.drawRoundRect(bgRect, corner, corner, bgPaint)
        }

        var baseline = topY - textPaint.fontMetrics.ascent
        for (line in lines) {
            canvas.drawText(line, 0f, baseline, textPaint)
            baseline += lineHeight
        }
        canvas.restoreToCount(saveCount)
    }
}
