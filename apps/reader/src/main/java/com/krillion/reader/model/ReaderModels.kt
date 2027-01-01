package com.krillion.reader.model

import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.extensions.OpdsFeedConfig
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

enum class LibraryItemType {
    EXTENSION_MANGA,
    OPDS_BOOK,
    LOCAL_BOOK,
    LOCAL_COMIC,
    LOCAL_PDF,
}

enum class LibraryDisplayMode {
    COMPACT_GRID,
    COMFORTABLE_GRID,
    COVER_ONLY_GRID,
    LIST,
}

enum class LibrarySortOrder {
    LAST_READ,
    TITLE_ASC,
    UNREAD_DESC,
    DATE_ADDED,
    TOTAL_CHAPTERS,
}

enum class MangaReadingMode {
    RTL,
    LTR,
    WEBTOON,
    SINGLE_VERTICAL,
    GAPPED,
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

data class ReaderShelf(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val order: Int = 0,
    val komikkuOrder: Long? = null,
    val komikkuId: Long? = null,
    val komikkuFlags: Long = 64L,
    val displayModeOverride: LibraryDisplayMode? = null,
)

data class ReaderChapter(
    val url: String,
    val name: String,
    val scanlator: String = "",
    val chapterNumber: Float = -1f,
    val dateFetch: Long = 0L,
    val dateUpload: Long = 0L,
    val read: Boolean = false,
    val bookmarked: Boolean = false,
    val lastPageRead: Int = 0,
    val totalPages: Int = 0,
    val downloaded: Boolean = false,
    val sourceOrder: Int = 0,
    val lastModifiedAt: Long = 0L,
)

data class ReaderHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val workId: String,
    val chapterUrl: String,
    val chapterName: String,
    val lastReadMillis: Long,
    val readDurationMillis: Long = 0L,
)

data class ReaderWork(
    val id: String = UUID.randomUUID().toString(),
    val type: LibraryItemType = LibraryItemType.LOCAL_BOOK,
    val title: String,
    val author: String = "",
    val artist: String = "",
    val description: String = "",
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val coverUrl: String? = null,
    val localCoverFile: String? = null,
    val sourceId: Long = 0L,
    val sourceName: String = "",
    val remoteUrl: String = "",
    val format: DocumentFormat? = null,
    val localFileName: String = "",
    val sizeBytes: Long = 0L,
    val totalUnits: Int = 1,
    val currentUnit: Int = 0,
    val isFavorite: Boolean = false,
    val inLibrary: Boolean = true,
    val shelfIds: List<String> = emptyList(),
    val preferredReadingMode: MangaReadingMode? = null,
    val dateAddedMillis: Long = System.currentTimeMillis(),
    val lastOpenedMillis: Long = System.currentTimeMillis(),
    val chapters: List<ReaderChapter> = emptyList(),
    val bookmarks: List<ReaderBookmark> = emptyList(),
    val notes: String = "",
    val viewerFlags: Int = 0,
    val chapterFlags: Int = 0,
    val lastModifiedAtSec: Long = 0L,
    val favoriteModifiedAtSec: Long = 0L,
    val version: Long = 0L,
    val initialized: Boolean = false,
) {
    val unreadCount: Int
        get() = if (chapters.isNotEmpty()) chapters.count { !it.read } else 0

    val isVisualSeries: Boolean
        get() = type == LibraryItemType.EXTENSION_MANGA || type == LibraryItemType.LOCAL_COMIC

    val badgeLabel: String
        get() = when {
            format != null -> format.label
            sourceName.isNotBlank() -> sourceName.take(10).uppercase()
            type == LibraryItemType.OPDS_BOOK -> "OPDS"
            else -> "MANGA"
        }
}

data class ReaderSettings(
    val themeMode: ReaderThemeMode = ReaderThemeMode.AMOLED,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.SERIF,
    val fontSizeSp: Int = 18,
    val lineHeightMultiplier: Float = 1.55f,
    val marginDp: Int = 20,
    val displayMode: LibraryDisplayMode = LibraryDisplayMode.COMFORTABLE_GRID,
    val gridColumns: Int = 3,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.LAST_READ,
    val defaultMangaReadingMode: MangaReadingMode = MangaReadingMode.RTL,
    val volumeKeyNavigation: Boolean = true,
    val showNsfwExtensions: Boolean = false,
)

data class ReaderDatabase(
    val works: List<ReaderWork> = emptyList(),
    val shelves: List<ReaderShelf> = emptyList(),
    val history: List<ReaderHistoryEntry> = emptyList(),
    val extensionRepos: List<ExtensionRepo> = emptyList(),
    val knownSources: Map<Long, String> = emptyMap(),
    val opdsFeeds: List<OpdsFeedConfig> = emptyList(),
    val settings: ReaderSettings = ReaderSettings(),
)

data class KomikkuImportSummary(
    val worksAdded: Int,
    val worksUpdated: Int,
    val shelvesAdded: Int,
    val reposAdded: Int,
    val historyAdded: Int,
    val missingSourceNames: List<String>,
    val missingSourceIds: Set<Long> = emptySet(),
    val repoUrls: List<String> = emptyList(),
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

internal fun ReaderChapter.savedPageNumber(started: Boolean): Int? {
    if (!started && lastPageRead == 0) return null
    val lastIndex = if (totalPages > 0) totalPages - 1 else Int.MAX_VALUE - 1
    return lastPageRead.coerceIn(0, lastIndex) + 1
}

internal fun ReaderChapter.progressLabel(started: Boolean): String {
    val total = totalPages.takeIf { it > 0 }?.toString()?.padStart(2, '0') ?: "—"
    val current = if (read) total else (savedPageNumber(started) ?: 0).toString().padStart(2, '0')
    return "$current/$total"
}

internal fun List<ReaderChapter>.resumeChapter(lastUrl: String?): ReaderChapter? {
    val recent = firstOrNull { it.url == lastUrl }
    return recent?.takeIf { !it.read }
        ?: filterNot { it.read }.minByOrNull { it.chapterNumber.takeIf { n -> n >= 0f } ?: -it.sourceOrder.toFloat() }
        ?: recent ?: firstOrNull()
}
