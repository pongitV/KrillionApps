package com.krillion.reader.model

import java.util.UUID

enum class DocumentFormat(val label: String, val extensions: Set<String>) {
    PDF("PDF", setOf("pdf")),
    EPUB("EPUB", setOf("epub")),
    TXT("TXT", setOf("txt")),
    MARKDOWN("MD", setOf("md", "markdown")),
    CBZ("CBZ", setOf("cbz")),
    ;

    companion object {
        fun fromFileNameOrMime(fileName: String, mimeType: String?): DocumentFormat {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            entries.firstOrNull { ext in it.extensions }?.let { return it }
            return when (mimeType?.lowercase()) {
                "application/pdf" -> PDF
                "application/epub+zip" -> EPUB
                "text/markdown" -> MARKDOWN
                "application/vnd.comicbook+zip", "application/x-cbz" -> CBZ
                else -> TXT
            }
        }
    }
}

enum class ReaderThemeMode(val bgHex: Long, val fgHex: Long, val mutedHex: Long) {
    AMOLED(0xFF000000, 0xFFEAEAEA, 0xFF9A9A9A),
    DARK(0xFF141619, 0xFFE6E6E6, 0xFF9CA3AF),
    SEPIA(0xFFF4ECD8, 0xFF3E3123, 0xFF7B6752),
    PAPER(0xFFFAF9F6, 0xFF1E1E1E, 0xFF666666),
}

enum class ReaderFontFamily {
    SERIF,
    SANS,
    MONO,
}

data class ReaderBookmark(
    val id: String = UUID.randomUUID().toString(),
    val positionIndex: Int,
    val label: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class ReaderBook(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String = "",
    val format: DocumentFormat,
    val localFileName: String,
    val sizeBytes: Long = 0L,
    val totalUnits: Int = 1,
    val currentUnit: Int = 0,
    val isFavorite: Boolean = false,
    val lastOpenedMillis: Long = System.currentTimeMillis(),
    val bookmarks: List<ReaderBookmark> = emptyList(),
)

data class ReaderSettings(
    val themeMode: ReaderThemeMode = ReaderThemeMode.AMOLED,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.SERIF,
    val fontSizeSp: Int = 18,
    val lineHeightMultiplier: Float = 1.55f,
    val marginDp: Int = 20,
)

data class ReaderDatabase(
    val books: List<ReaderBook> = emptyList(),
    val settings: ReaderSettings = ReaderSettings(),
)

data class ParsedChapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>,
)

data class ParsedBook(
    val title: String,
    val author: String,
    val chapters: List<ParsedChapter>,
)

data class ReaderSearchHit(
    val chapterIndex: Int,
    val chapterTitle: String,
    val snippet: String,
)
