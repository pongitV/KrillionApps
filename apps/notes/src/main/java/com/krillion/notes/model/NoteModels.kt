package com.krillion.notes.model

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

data class NotesDatabase(
    val folders: List<NoteFolder> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val filters: List<String> = emptyList(),
)

object NotePinHasher {
    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt::$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(pin, salt) == storedHash
    }
}

object NoteFilterEngine {
    fun filterAndSort(
        notes: List<NoteItem>,
        query: String = "",
        folderId: String? = null,
        tag: String? = null,
        pinnedOnly: Boolean = false,
        showTrash: Boolean = false,
        sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC,
        folders: List<NoteFolder> = emptyList(),
    ): List<NoteItem> {
        val normalizedQuery = query.trim().lowercase()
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
            if (normalizedQuery.isNotEmpty()) {
                val matchesTitle = note.title.lowercase().contains(normalizedQuery)
                val matchesTag = note.tags.any { it.lowercase().contains(normalizedQuery) }
                // Locked note content stays hidden from search results for privacy
                val matchesBody = !note.isLocked && (
                    note.content.lowercase().contains(normalizedQuery) ||
                        note.checklist.any { it.text.lowercase().contains(normalizedQuery) }
                    )
                if (!matchesTitle && !matchesTag && !matchesBody) return@filter false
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
