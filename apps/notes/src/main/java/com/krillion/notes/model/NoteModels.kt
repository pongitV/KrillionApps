package com.krillion.notes.model

import com.krillion.core.common.KrillionPinCrypto
import java.security.MessageDigest
import java.util.UUID

enum class PageTemplate {
    BLANK,
    RULED,
    GRID,
    DOTTED,
    CORNELL,
}

enum class NoteTint(
    val lightHex: Long,
    val darkHex: Long,
) {
    DEFAULT(lightHex = 0xFFFFFFFFL, darkHex = 0xFF000000L),
    PAPER(lightHex = 0xFFFFF8EBL, darkHex = 0xFF15120CL),
    MINT(lightHex = 0xFFEEF9F2L, darkHex = 0xFF0B1510L),
    SKY(lightHex = 0xFFEEF5FDL, darkHex = 0xFF0B121BL),
    LAVENDER(lightHex = 0xFFF4EFFBL, darkHex = 0xFF140E1CL),
    CORAL(lightHex = 0xFFFFEFEBL, darkHex = 0xFF1B0E0BL),
}

enum class NoteSortOrder {
    UPDATED_DESC,
    CREATED_DESC,
    TITLE_ASC,
}

enum class DrawingTool {
    PEN,
    HIGHLIGHTER,
    MARKER,
    ERASER,
}

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val checked: Boolean = false,
)

/**
 * Normalized stroke coordinates in `[0f..1f]` relative to the drawing canvas dimensions
 * so sketches scale seamlessly across phone screens, preview cards, and A4 PDF exports.
 */
data class StrokePoint(
    val x: Float,
    val y: Float,
)

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: DrawingTool = DrawingTool.PEN,
    val colorArgb: Long,
    val widthRatio: Float,
    val points: List<StrokePoint>,
)

data class NoteFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorArgb: Long = 0xFFFF6D1AL,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val folderId: String? = null,
    val tags: List<String> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val strokes: List<DrawingStroke> = emptyList(),
    val imagePaths: List<String> = emptyList(),
    val pageTemplate: PageTemplate = PageTemplate.BLANK,
    val tint: NoteTint = NoteTint.DEFAULT,
    val isPinned: Boolean = false,
    val isTrashed: Boolean = false,
    val lockPinHash: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isLocked: Boolean
        get() = !lockPinHash.isNullOrBlank()

    val isEffectivelyEmpty: Boolean
        get() = title.isBlank() &&
            content.isBlank() &&
            checklist.isEmpty() &&
            strokes.isEmpty() &&
            imagePaths.isEmpty()
}

data class NoteTemplateItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val body: String,
)

fun defaultNoteTemplates(): List<NoteTemplateItem> = listOf(
    NoteTemplateItem(
        id = "meeting",
        name = "Meeting Notes",
        body = "## Agenda\n- \n\n## Notes\n\n## Action Items\n- [ ] ",
    ),
    NoteTemplateItem(
        id = "journal",
        name = "Daily Journal",
        body = "## Highlights\n- \n\n## Priorities\n- \n\n## Gratitude\n- ",
    ),
    NoteTemplateItem(
        id = "project",
        name = "Project Brief",
        body = "## Goal\n\n## Scope\n- \n\n## Milestones\n- ",
    ),
)

data class NotesDatabase(
    val folders: List<NoteFolder> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val filters: List<String> = emptyList(),
    val templates: List<NoteTemplateItem> = defaultNoteTemplates(),
)

data class NoteStats(
    val words: Int,
    val chars: Int,
    val readingMinutes: Int,
)

/**
 * Motor puro para links estilo Wiki (`[[Nota]]`), backlinks, índice (TOC) e estatísticas de leitura.
 */
object NoteLinkEngine {
    private val wikiLinkRegex = Regex("\\[\\[([^\\]\\n]+)]]")
    private val headingRegex = Regex("^(#{1,3})\\s+(.+)$")

    fun extractWikiLinks(content: String): List<String> =
        wikiLinkRegex.findAll(content)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toList()

    fun findBacklinks(
        targetTitle: String,
        allNotes: List<NoteItem>,
        excludeNoteId: String? = null,
    ): List<NoteItem> {
        val clean = targetTitle.trim()
        if (clean.isEmpty()) return emptyList()
        return allNotes.filter { candidate ->
            !candidate.isTrashed &&
                candidate.id != excludeNoteId &&
                extractWikiLinks(candidate.content).any { it.equals(clean, ignoreCase = true) }
        }
    }

    fun extractHeadings(content: String): List<Pair<Int, String>> =
        content.lineSequence().mapNotNull { line ->
            val match = headingRegex.find(line.trim()) ?: return@mapNotNull null
            match.groupValues[1].length to match.groupValues[2].trim()
        }.toList()

    fun computeStats(content: String, checklistCount: Int = 0): NoteStats {
        val trimmed = content.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).count { it.isNotEmpty() }
        val chars = content.length
        val readingMin = if (words == 0 && checklistCount == 0) 0 else maxOf(1, (words + 199) / 200)
        return NoteStats(words = words, chars = chars, readingMinutes = readingMin)
    }
}

object NotePinHasher {
    private fun legacySha256(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt::$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String =
        KrillionPinCrypto.hashPin(pin, salt)

    fun verifyPin(pin: String, salt: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return KrillionPinCrypto.verifyPin(pin, salt, storedHash, ::legacySha256)
    }

    fun needsRehash(storedHash: String?): Boolean =
        KrillionPinCrypto.needsRehash(storedHash)
}

object NoteFilterEngine {
    // Interpreta busca literal ou regex (toggle ou sintaxe /padrao/)
    fun resolveSearchRegex(query: String, useRegex: Boolean): Pair<Boolean, Regex?> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false to null
        val slashSyntax = trimmed.length >= 2 && trimmed.startsWith("/") && trimmed.endsWith("/")
        val isRegexMode = useRegex || slashSyntax
        if (!isRegexMode) return false to null
        val rawPattern = if (slashSyntax) trimmed.substring(1, trimmed.length - 1) else trimmed
        if (rawPattern.isEmpty()) return true to null
        val compiled = runCatching { Regex(rawPattern, RegexOption.IGNORE_CASE) }.getOrNull()
        return true to compiled
    }

    fun isValidRegex(query: String, useRegex: Boolean): Boolean {
        val (isRegexMode, compiled) = resolveSearchRegex(query, useRegex)
        return !isRegexMode || query.trim().isEmpty() || compiled != null
    }

    fun countMatches(note: NoteItem, query: String, useRegex: Boolean): Int {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return 0
        val haystacks = buildList {
            add(note.title)
            addAll(note.tags)
            if (!note.isLocked) {
                add(note.content)
                addAll(note.checklist.map { it.text })
            }
        }
        val (isRegexMode, regex) = resolveSearchRegex(trimmed, useRegex)
        return if (isRegexMode) {
            if (regex == null) 0 else haystacks.sumOf { regex.findAll(it).count() }
        } else {
            val needle = trimmed.lowercase()
            haystacks.sumOf { text ->
                var count = 0
                var start = 0
                val lower = text.lowercase()
                while (true) {
                    val idx = lower.indexOf(needle, start)
                    if (idx < 0) break
                    count++
                    start = idx + needle.length
                }
                count
            }
        }
    }

    fun matchesQuery(note: NoteItem, query: String, useRegex: Boolean): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        return countMatches(note, trimmed, useRegex) > 0
    }

    fun filterAndSort(
        notes: List<NoteItem>,
        query: String = "",
        folderId: String? = null,
        tag: String? = null,
        pinnedOnly: Boolean = false,
        showTrash: Boolean = false,
        sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC,
        folders: List<NoteFolder> = emptyList(),
        useRegex: Boolean = false,
    ): List<NoteItem> {
        val normalizedQuery = query.trim()
        val folderTagsById = folders.associate { it.id to it.tags }
        val filtered = notes.filter { note ->
            if (note.isTrashed != showTrash) return@filter false
            if (!showTrash) {
                if (pinnedOnly && !note.isPinned) return@filter false
                if (folderId != null && note.folderId != folderId) return@filter false
                if (!tag.isNullOrBlank()) {
                    val directMatch = note.tags.any { it.equals(tag, ignoreCase = true) }
                    val folderMatch = note.folderId != null &&
                        folderTagsById[note.folderId].orEmpty().any { it.equals(tag, ignoreCase = true) }
                    if (!directMatch && !folderMatch) return@filter false
                }
            }
            if (normalizedQuery.isNotEmpty() && !matchesQuery(note, normalizedQuery, useRegex)) {
                return@filter false
            }
            true
        }

        val comparator = when (sortOrder) {
            NoteSortOrder.UPDATED_DESC -> compareByDescending<NoteItem> { it.isPinned }
                .thenByDescending { it.updatedAt }
            NoteSortOrder.CREATED_DESC -> compareByDescending<NoteItem> { it.isPinned }
                .thenByDescending { it.createdAt }
            NoteSortOrder.TITLE_ASC -> compareByDescending<NoteItem> { it.isPinned }
                .thenBy { it.title.lowercase().ifBlank { "\uffff" } }
                .thenByDescending { it.updatedAt }
        }
        return filtered.sortedWith(comparator)
    }

    fun filterFolders(
        folders: List<NoteFolder>,
        filterTag: String?,
    ): List<NoteFolder> {
        if (filterTag.isNullOrBlank()) return folders
        return folders.filter { folder ->
            folder.tags.any { it.equals(filterTag, ignoreCase = true) }
        }
    }

    fun collectAllTags(notes: List<NoteItem>): List<String> =
        notes.asSequence()
            .filter { !it.isTrashed }
            .flatMap { it.tags.asSequence() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()

    fun collectAllFilters(database: NotesDatabase): List<String> =
        sequence {
            yieldAll(database.filters)
            database.folders.forEach { yieldAll(it.tags) }
            database.notes.filterNot { it.isTrashed }.forEach { yieldAll(it.tags) }
        }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()
}

object NoteMarkdownExporter {
    fun toMarkdown(note: NoteItem): String = buildString {
        if (note.title.isNotBlank()) {
            appendLine("# ${note.title.trim()}")
            appendLine()
        }
        if (note.tags.isNotEmpty()) {
            appendLine(note.tags.joinToString(" ") { "#${it.trim()}" })
            appendLine()
        }
        if (note.content.isNotBlank()) {
            appendLine(note.content.trimEnd())
            appendLine()
        }
        if (note.checklist.isNotEmpty()) {
            note.checklist.forEach { item ->
                val mark = if (item.checked) "x" else " "
                appendLine("- [$mark] ${item.text}")
            }
            appendLine()
        }
    }.trimEnd()

    fun toPlainText(note: NoteItem): String = buildString {
        if (note.title.isNotBlank()) {
            appendLine(note.title.trim())
            appendLine()
        }
        if (note.content.isNotBlank()) {
            appendLine(note.content.trimEnd())
            appendLine()
        }
        if (note.checklist.isNotEmpty()) {
            note.checklist.forEach { item ->
                val mark = if (item.checked) "[x]" else "[ ]"
                appendLine("$mark ${item.text}")
            }
        }
    }.trimEnd()
}
