package com.krillion.notes.data

import android.graphics.BitmapFactory
import com.krillion.core.common.KrillionImageCache
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteMarkdownExporter
import com.krillion.notes.model.PageTemplate
import java.io.OutputStream
import kotlin.math.min

/**
 * Renders a [NoteItem] onto clean A4 pages (background template, title, text, checklists,
 * vector sketches, and embedded photos) using Android's built-in [PdfDocument].
 */
object NotePdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    fun exportToStream(note: NoteItem, outputStream: OutputStream) {
        val pdf = PdfDocument()
        try {
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas
            drawPageBackground(canvas, note)

            var y = MARGIN + 8f

            // Title
            if (note.title.isNotBlank()) {
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#16110F")
                    textSize = 20f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val titleLayout = StaticLayout.Builder
                    .obtain(note.title.trim(), 0, note.title.trim().length, titlePaint, CONTENT_WIDTH.toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
                canvas.save()
                canvas.translate(MARGIN, y)
                titleLayout.draw(canvas)
                canvas.restore()
                y += titleLayout.height + 10f
            }

            // Tags
            if (note.tags.isNotEmpty()) {
                val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E65C0F")
                    textSize = 11f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(note.tags.joinToString("   ") { "#$it" }, MARGIN, y + 10f, tagPaint)
                y += 22f
            }

            // Body text paginated across A4 pages
            val bodyText = note.content.trimEnd()

            if (bodyText.isNotBlank()) {
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#242424")
                    textSize = 12f
                }
                val fullLayout = StaticLayout.Builder
                    .obtain(bodyText, 0, bodyText.length, bodyPaint, CONTENT_WIDTH.toInt())
                    .setLineSpacing(4f, 1.15f)
                    .build()

                var lineIndex = 0
                while (lineIndex < fullLayout.lineCount) {
                    val lineHeight = fullLayout.getLineBottom(lineIndex) - fullLayout.getLineTop(lineIndex)
                    if (y + lineHeight > PAGE_HEIGHT - MARGIN) {
                        pdf.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = pdf.startPage(pageInfo)
                        canvas = page.canvas
                        drawPageBackground(canvas, note)
                        y = MARGIN
                    }
                    val start = fullLayout.getLineStart(lineIndex)
                    val end = fullLayout.getLineEnd(lineIndex)
                    canvas.drawText(bodyText, start, end, MARGIN, y - fullLayout.getLineAscent(lineIndex), bodyPaint)
                    y += lineHeight
                    lineIndex++
                }
                y += 10f
            }

            // Checklist rendered with crisp native vector checkboxes
            if (note.checklist.isNotEmpty()) {
                val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#242424")
                    textSize = 12f
                }
                val checkedTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 12f
                    isStrikeThruText = true
                }
                val boxSize = 10f
                val boxGap = 8f
                val textWidth = (CONTENT_WIDTH - boxSize - boxGap).toInt().coerceAtLeast(100)
                note.checklist.forEach { item ->
                    val paintForText = if (item.checked) checkedTextPaint else itemPaint
                    val itemText = item.text.ifBlank { " " }
                    val itemLayout = StaticLayout.Builder
                        .obtain(itemText, 0, itemText.length, paintForText, textWidth)
                        .setLineSpacing(3f, 1.12f)
                        .build()
                    val rowHeight = maxOf(itemLayout.height.toFloat(), boxSize + 4f)
                    if (y + rowHeight > PAGE_HEIGHT - MARGIN) {
                        pdf.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = pdf.startPage(pageInfo)
                        canvas = page.canvas
                        drawPageBackground(canvas, note)
                        y = MARGIN
                    }
                    val boxTop = y + 2f
                    val boxRect = RectF(MARGIN, boxTop, MARGIN + boxSize, boxTop + boxSize)
                    if (item.checked) {
                        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#E65C0F")
                            style = Paint.Style.FILL
                        }
                        canvas.drawRoundRect(boxRect, 2.2f, 2.2f, fillPaint)
                        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.WHITE
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                        }
                        val checkPath = Path().apply {
                            moveTo(boxRect.left + 2.2f, boxRect.top + 5.2f)
                            lineTo(boxRect.left + 4.3f, boxRect.top + 7.4f)
                            lineTo(boxRect.left + 7.8f, boxRect.top + 2.8f)
                        }
                        canvas.drawPath(checkPath, checkPaint)
                    } else {
                        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#64748B")
                            style = Paint.Style.STROKE
                            strokeWidth = 1.1f
                        }
                        canvas.drawRoundRect(boxRect, 2.2f, 2.2f, strokePaint)
                    }
                    canvas.save()
                    canvas.translate(MARGIN + boxSize + boxGap, y)
                    itemLayout.draw(canvas)
                    canvas.restore()
                    y += rowHeight + 4f
                }
                y += 10f
            }

            // Vector sketch section
            if (note.strokes.isNotEmpty()) {
                val boxHeight = 250f
                if (y + boxHeight > PAGE_HEIGHT - MARGIN) {
                    pdf.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = pdf.startPage(pageInfo)
                    canvas = page.canvas
                    drawPageBackground(canvas, note)
                    y = MARGIN
                }
                drawVectorSketch(canvas, note, RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + boxHeight))
                y += boxHeight + 16f
            }

            // Embedded photos
            for (path in note.imagePaths) {
                val bitmap = KrillionImageCache.decodeSampledFile(path, reqWidth = 1200, reqHeight = 1200) ?: continue
                val scale = min(CONTENT_WIDTH / bitmap.width.toFloat(), 260f / bitmap.height.toFloat())
                val drawW = bitmap.width * scale
                val drawH = bitmap.height * scale
                if (y + drawH > PAGE_HEIGHT - MARGIN) {
                    pdf.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = pdf.startPage(pageInfo)
                    canvas = page.canvas
                    drawPageBackground(canvas, note)
                    y = MARGIN
                }
                canvas.drawBitmap(bitmap, null, RectF(MARGIN, y, MARGIN + drawW, y + drawH), null)
                bitmap.recycle()
                y += drawH + 14f
            }

            pdf.finishPage(page)
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    private fun drawPageBackground(canvas: Canvas, note: NoteItem) {
        val bgPaint = Paint().apply { color = note.tint.lightHex.toInt() }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(36, 120, 120, 120)
            strokeWidth = 0.8f
        }
        val step = 24f
        when (note.pageTemplate) {
            PageTemplate.BLANK -> Unit
            PageTemplate.RULED -> {
                var yy = MARGIN
                while (yy < PAGE_HEIGHT - MARGIN) {
                    canvas.drawLine(MARGIN, yy, PAGE_WIDTH - MARGIN, yy, linePaint)
                    yy += step
                }
            }
            PageTemplate.GRID -> {
                var xx = MARGIN
                while (xx <= PAGE_WIDTH - MARGIN) {
                    canvas.drawLine(xx, MARGIN, xx, PAGE_HEIGHT - MARGIN, linePaint)
                    xx += step
                }
                var yy = MARGIN
                while (yy <= PAGE_HEIGHT - MARGIN) {
                    canvas.drawLine(MARGIN, yy, PAGE_WIDTH - MARGIN, yy, linePaint)
                    yy += step
                }
            }
            PageTemplate.DOTTED -> {
                var xx = MARGIN
                while (xx <= PAGE_WIDTH - MARGIN) {
                    var yy = MARGIN
                    while (yy <= PAGE_HEIGHT - MARGIN) {
                        canvas.drawCircle(xx, yy, 1.1f, linePaint)
                        yy += step
                    }
                    xx += step
                }
            }
            PageTemplate.CORNELL -> {
                val cuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(85, 230, 92, 15)
                    strokeWidth = 1.2f
                }
                val headerY = MARGIN + 48f
                val summaryY = PAGE_HEIGHT - MARGIN - 90f
                val cueX = MARGIN + CONTENT_WIDTH * 0.30f
                canvas.drawLine(MARGIN, headerY, PAGE_WIDTH - MARGIN, headerY, cuePaint)
                canvas.drawLine(cueX, headerY, cueX, summaryY, cuePaint)
                canvas.drawLine(MARGIN, summaryY, PAGE_WIDTH - MARGIN, summaryY, cuePaint)
                var yy = headerY + step
                while (yy < summaryY) {
                    canvas.drawLine(MARGIN, yy, PAGE_WIDTH - MARGIN, yy, linePaint)
                    yy += step
                }
            }
        }
    }

    private fun drawVectorSketch(canvas: Canvas, note: NoteItem, bounds: RectF) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(40, 120, 120, 120)
            strokeWidth = 1f
        }
        canvas.drawRoundRect(bounds, 8f, 8f, borderPaint)

        for (stroke in note.strokes) {
            if (stroke.tool == DrawingTool.ERASER || stroke.points.isEmpty()) continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = stroke.colorArgb.toInt()
                strokeWidth = (stroke.widthRatio * bounds.width()).coerceAtLeast(1.5f)
                if (stroke.tool == DrawingTool.HIGHLIGHTER) {
                    alpha = 100
                    strokeWidth *= 2.4f
                } else if (stroke.tool == DrawingTool.MARKER) {
                    strokeWidth *= 1.5f
                }
            }
            val path = Path()
            val first = stroke.points.first()
            path.moveTo(bounds.left + first.x * bounds.width(), bounds.top + first.y * bounds.height())
            for (i in 1 until stroke.points.size) {
                val p = stroke.points[i]
                path.lineTo(bounds.left + p.x * bounds.width(), bounds.top + p.y * bounds.height())
            }
            if (stroke.points.size == 1) {
                canvas.drawPoint(
                    bounds.left + first.x * bounds.width(),
                    bounds.top + first.y * bounds.height(),
                    paint,
                )
            } else {
                canvas.drawPath(path, paint)
            }
        }
    }

    fun exportMarkdownFallback(note: NoteItem): String = NoteMarkdownExporter.toMarkdown(note)
}
