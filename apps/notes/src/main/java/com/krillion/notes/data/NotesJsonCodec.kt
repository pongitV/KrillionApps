package com.krillion.notes.data

import com.krillion.core.common.KrillionJson
import com.krillion.notes.model.ChecklistItem
import com.krillion.notes.model.DrawingStroke
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NoteTint
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import com.krillion.notes.model.StrokePoint
import com.krillion.notes.model.defaultNoteTemplates

/**
 * Pure-Kotlin JSON codec for [NotesDatabase] with zero Android dependencies so persistence
 * round-trips can be verified cleanly on the JVM.
 */
object NotesJsonCodec {
    fun encode(db: NotesDatabase): String = buildString {
        append('{')
        append("\"folders\":[")
        db.folders.forEachIndexed { idx, folder ->
            if (idx > 0) append(',')
            encodeFolder(this, folder)
        }
        append("],\"notes\":[")
        db.notes.forEachIndexed { idx, note ->
            if (idx > 0) append(',')
            encodeNote(this, note)
        }
        append("],\"filters\":")
        KrillionJson.appendStringList(this, db.filters)
        append(",\"templates\":[")
        db.templates.forEachIndexed { idx, tpl ->
            if (idx > 0) append(',')
            append("{\"id\":"); appendQuoted(this, tpl.id)
            append(",\"name\":"); appendQuoted(this, tpl.name)
            append(",\"body\":"); appendQuoted(this, tpl.body)
            append('}')
        }
        append(']')
        append('}')
    }

    fun decode(json: String): NotesDatabase {
        val parsed = KrillionJson.parseObject(json) ?: return NotesDatabase()
        val foldersRaw = parsed["folders"] as? List<*> ?: emptyList<Any?>()
        val notesRaw = parsed["notes"] as? List<*> ?: emptyList<Any?>()
        val filtersRaw = parsed["filters"] as? List<*> ?: emptyList<Any?>()

        val folders = foldersRaw.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            val name = obj["name"] as? String ?: return@mapNotNull null
            val tags = (obj["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            NoteFolder(
                id = id,
                name = name,
                colorArgb = (obj["colorArgb"] as? Number)?.toLong() ?: 0xFFFF6D1AL,
                tags = tags,
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: 0L,
            )
        }

        val notes = notesRaw.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            decodeNote(obj)
        }

        val filters = filtersRaw.mapNotNull { it as? String }

        val templates = if (parsed.containsKey("templates")) {
            (parsed["templates"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: return@mapNotNull null
                val name = (obj["name"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                NoteTemplateItem(
                    id = id,
                    name = name,
                    body = obj["body"] as? String ?: "",
                )
            } ?: emptyList()
        } else {
            defaultNoteTemplates()
        }

        return NotesDatabase(folders = folders, notes = notes, filters = filters, templates = templates)
    }

    private fun encodeFolder(sb: StringBuilder, folder: NoteFolder) {
        sb.append('{')
        sb.append("\"id\":"); appendQuoted(sb, folder.id)
        sb.append(",\"name\":"); appendQuoted(sb, folder.name)
        sb.append(",\"colorArgb\":").append(folder.colorArgb)
        sb.append(",\"tags\":[")
        folder.tags.forEachIndexed { idx, tag ->
            if (idx > 0) sb.append(',')
            appendQuoted(sb, tag)
        }
        sb.append("],\"createdAt\":").append(folder.createdAt)
        sb.append('}')
    }

    private fun encodeNote(sb: StringBuilder, note: NoteItem) {
        sb.append('{')
        sb.append("\"id\":"); appendQuoted(sb, note.id)
        sb.append(",\"title\":"); appendQuoted(sb, note.title)
        sb.append(",\"content\":"); appendQuoted(sb, note.content)
        sb.append(",\"folderId\":")
        if (note.folderId == null) sb.append("null") else appendQuoted(sb, note.folderId)

        sb.append(",\"tags\":[")
        note.tags.forEachIndexed { idx, tag ->
            if (idx > 0) sb.append(',')
            appendQuoted(sb, tag)
        }

        sb.append("],\"checklist\":[")
        note.checklist.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); appendQuoted(sb, item.id)
            sb.append(",\"text\":"); appendQuoted(sb, item.text)
            sb.append(",\"checked\":").append(item.checked)
            sb.append('}')
        }

        sb.append("],\"strokes\":[")
        note.strokes.forEachIndexed { idx, stroke ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); appendQuoted(sb, stroke.id)
            sb.append(",\"tool\":"); appendQuoted(sb, stroke.tool.name)
            sb.append(",\"colorArgb\":").append(stroke.colorArgb)
            sb.append(",\"widthRatio\":").append(stroke.widthRatio)
            sb.append(",\"points\":[")
            stroke.points.forEachIndexed { pIdx, pt ->
                if (pIdx > 0) sb.append(',')
                sb.append("{\"x\":").append(pt.x).append(",\"y\":").append(pt.y).append('}')
            }
            sb.append("]}")
        }

        sb.append("],\"imagePaths\":[")
        note.imagePaths.forEachIndexed { idx, path ->
            if (idx > 0) sb.append(',')
            appendQuoted(sb, path)
        }

        sb.append("],\"pageTemplate\":"); appendQuoted(sb, note.pageTemplate.name)
        sb.append(",\"tint\":"); appendQuoted(sb, note.tint.name)
        sb.append(",\"isPinned\":").append(note.isPinned)
        sb.append(",\"isTrashed\":").append(note.isTrashed)
        sb.append(",\"lockPinHash\":")
        if (note.lockPinHash == null) sb.append("null") else appendQuoted(sb, note.lockPinHash)
        sb.append(",\"createdAt\":").append(note.createdAt)
        sb.append(",\"updatedAt\":").append(note.updatedAt)
        sb.append('}')
    }

    private fun decodeNote(obj: Map<*, *>): NoteItem? {
        val id = obj["id"] as? String ?: return null
        val tags = (obj["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val checklist = (obj["checklist"] as? List<*>)?.mapNotNull { raw ->
            val itemObj = raw as? Map<*, *> ?: return@mapNotNull null
            val itemId = itemObj["id"] as? String ?: return@mapNotNull null
            val text = itemObj["text"] as? String ?: ""
            val checked = itemObj["checked"] as? Boolean ?: false
            ChecklistItem(id = itemId, text = text, checked = checked)
        } ?: emptyList()

        val strokes = (obj["strokes"] as? List<*>)?.mapNotNull { raw ->
            val sObj = raw as? Map<*, *> ?: return@mapNotNull null
            val sId = sObj["id"] as? String ?: return@mapNotNull null
            val toolName = sObj["tool"] as? String
            val tool = DrawingTool.entries.find { it.name == toolName } ?: DrawingTool.PEN
            val colorArgb = (sObj["colorArgb"] as? Number)?.toLong() ?: 0xFFFF7A22L
            val widthRatio = (sObj["widthRatio"] as? Number)?.toFloat() ?: 0.008f
            val points = (sObj["points"] as? List<*>)?.mapNotNull { pRaw ->
                val pObj = pRaw as? Map<*, *> ?: return@mapNotNull null
                val x = (pObj["x"] as? Number)?.toFloat() ?: return@mapNotNull null
                val y = (pObj["y"] as? Number)?.toFloat() ?: return@mapNotNull null
                StrokePoint(x = x, y = y)
            } ?: emptyList()
            DrawingStroke(
                id = sId,
                tool = tool,
                colorArgb = colorArgb,
                widthRatio = widthRatio,
                points = points,
            )
        } ?: emptyList()

        val imagePaths = (obj["imagePaths"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val templateName = obj["pageTemplate"] as? String
        val template = PageTemplate.entries.find { it.name == templateName } ?: PageTemplate.BLANK
        val tintName = obj["tint"] as? String
        val tint = NoteTint.entries.find { it.name == tintName } ?: NoteTint.DEFAULT

        return NoteItem(
            id = id,
            title = obj["title"] as? String ?: "",
            content = obj["content"] as? String ?: "",
            folderId = obj["folderId"] as? String,
            tags = tags,
            checklist = checklist,
            strokes = strokes,
            imagePaths = imagePaths,
            pageTemplate = template,
            tint = tint,
            isPinned = obj["isPinned"] as? Boolean ?: false,
            isTrashed = obj["isTrashed"] as? Boolean ?: false,
            lockPinHash = obj["lockPinHash"] as? String,
            createdAt = (obj["createdAt"] as? Number)?.toLong() ?: 0L,
            updatedAt = (obj["updatedAt"] as? Number)?.toLong() ?: 0L,
        )
    }

    private fun appendQuoted(sb: StringBuilder, text: String) {
        KrillionJson.appendQuoted(sb, text)
    }
}
