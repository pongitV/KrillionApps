package com.krillion.files.model

import com.krillion.core.common.KrillionFormatters

import com.krillion.core.common.KrillionFilterItem
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale

/**
 * Motor puro de classificação, ordenação, filtragem customizável, renomeação em lote,
 * detecção de duplicados e cálculo SHA-256 de arquivos.
 */
object FilesEngine {
    private val textExtensions = setOf(
        "txt", "md", "markdown", "json", "xml", "kt", "kts", "java", "py", "js", "mjs", "ts",
        "c", "cpp", "h", "rs", "go", "sql",
        "html", "htm", "css", "log", "yaml", "yml", "properties", "toml", "ini", "cfg", "conf", "sh",
    )
    private val spreadsheetExtensions = setOf("xlsx", "ods", "csv", "tsv")
    private val documentExtensions = setOf("docx", "odt", "rtf")
    private val presentationExtensions = setOf("pptx", "odp")
    private val imageExtensions = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "heic", "heif", "avif", "dng", "tif", "tiff",
    )
    private val audioExtensions = setOf("mp3", "flac", "ogg", "opus", "wav", "m4a", "aac")
    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "flv", "wmv",
    )
    private val archiveExtensions = setOf(
        "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "jar", "iso",
    )

    private val extensionMimeMap = mapOf(
        // Images
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "bmp" to "image/bmp",
        "heic" to "image/heic",
        "heif" to "image/heif",
        "avif" to "image/avif",
        "svg" to "image/svg+xml",
        "dng" to "image/x-adobe-dng",
        "tif" to "image/tiff",
        "tiff" to "image/tiff",
        "ico" to "image/x-icon",
        "psd" to "image/vnd.adobe.photoshop",
        // Video
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "avi" to "video/x-msvideo",
        "mov" to "video/quicktime",
        "3gp" to "video/3gpp",
        "ts" to "video/mp2t",
        "flv" to "video/x-flv",
        "wmv" to "video/x-ms-wmv",
        // Audio
        "mp3" to "audio/mpeg",
        "flac" to "audio/flac",
        "ogg" to "audio/ogg",
        "opus" to "audio/opus",
        "wav" to "audio/wav",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "mid" to "audio/midi",
        "midi" to "audio/midi",
        "amr" to "audio/amr",
        "wma" to "audio/x-ms-wma",
        "m3u" to "audio/x-mpegurl",
        "m3u8" to "application/vnd.apple.mpegurl",
        // Android packages
        "apk" to "application/vnd.android.package-archive",
        // Office & ebooks
        "pdf" to "application/pdf",
        "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "odt" to "application/vnd.oasis.opendocument.text",
        "ods" to "application/vnd.oasis.opendocument.spreadsheet",
        "odp" to "application/vnd.oasis.opendocument.presentation",
        "rtf" to "application/rtf",
        "epub" to "application/epub+zip",
        "djvu" to "image/vnd.djvu",
        "cbz" to "application/vnd.comicbook+zip",
        "cbr" to "application/vnd.comicbook-rar",
        // Archives
        "zip" to "application/zip",
        "rar" to "application/vnd.rar",
        "7z" to "application/x-7z-compressed",
        "tar" to "application/x-tar",
        "gz" to "application/gzip",
        "tgz" to "application/gzip",
        "bz2" to "application/x-bzip2",
        "xz" to "application/x-xz",
        "jar" to "application/java-archive",
        "iso" to "application/x-iso9660-image",
        // Text, code, data
        "txt" to "text/plain",
        "log" to "text/plain",
        "md" to "text/markdown",
        "markdown" to "text/markdown",
        "html" to "text/html",
        "htm" to "text/html",
        "css" to "text/css",
        "csv" to "text/csv",
        "tsv" to "text/tab-separated-values",
        "json" to "application/json",
        "xml" to "text/xml",
        "yaml" to "text/plain",
        "yml" to "text/plain",
        "js" to "text/javascript",
        "mjs" to "text/javascript",
        "kt" to "text/plain",
        "kts" to "text/plain",
        "java" to "text/x-java-source",
        "py" to "text/x-python",
        "c" to "text/x-c",
        "cpp" to "text/x-c++src",
        "h" to "text/x-chdr",
        "rs" to "text/plain",
        "go" to "text/plain",
        "sh" to "text/x-shellscript",
        "sql" to "application/sql",
        "ini" to "text/plain",
        "cfg" to "text/plain",
        "conf" to "text/plain",
        "toml" to "text/plain",
        "properties" to "text/plain",
        // Other common types
        "vcf" to "text/vcard",
        "ics" to "text/calendar",
        "torrent" to "application/x-bittorrent",
        "gpx" to "application/gpx+xml",
        "kml" to "application/vnd.google-earth.kml+xml",
        "ttf" to "font/ttf",
        "otf" to "font/otf",
        "woff" to "font/woff",
        "woff2" to "font/woff2",
    )

    fun resolveMimeType(
        name: String,
        isDirectory: Boolean,
        platformMime: String? = null,
    ): String {
        if (isDirectory) return "vnd.android.document/directory"
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext == "apk") return "application/vnd.android.package-archive"
        if (!platformMime.isNullOrBlank() && platformMime != "application/octet-stream") {
            return platformMime
        }
        extensionMimeMap[ext]?.let { return it }
        return when (classifyKind(name, false)) {
            FileKind.IMAGE -> "image/*"
            FileKind.VIDEO -> "video/*"
            FileKind.AUDIO -> "audio/*"
            FileKind.TEXT -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    fun classifyKind(name: String, isDirectory: Boolean): FileKind {
        if (isDirectory) return FileKind.DIRECTORY
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "apk", "apks", "apkm", "xapk" -> FileKind.APK
            "pdf" -> FileKind.PDF
            in spreadsheetExtensions -> FileKind.SPREADSHEET
            in documentExtensions -> FileKind.DOCUMENT
            in presentationExtensions -> FileKind.PRESENTATION
            in textExtensions -> FileKind.TEXT
            in imageExtensions -> FileKind.IMAGE
            in audioExtensions -> FileKind.AUDIO
            in videoExtensions -> FileKind.VIDEO
            in archiveExtensions -> FileKind.ARCHIVE
            else -> FileKind.OTHER
        }
    }

    fun isTextPreviewable(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in textExtensions
    }

    fun isOfficeOrPdfViewable(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext == "pdf" ||
            ext in spreadsheetExtensions ||
            ext in documentExtensions ||
            ext in presentationExtensions
    }

    fun isSpreadsheetFile(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in spreadsheetExtensions

    fun isRichDocumentFile(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in documentExtensions

    fun isPresentationFile(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in presentationExtensions

    fun isPdfFile(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() == "pdf"

    fun isZipArchive(name: String): Boolean = name.substringAfterLast('.', "").lowercase() in setOf("zip", "7z")

    fun isEncryptedKrillionFile(name: String): Boolean = name.lowercase().endsWith(".kenc")

    /**
     * Avalia regras editáveis de filtro:
     * - `kind:IMAGE,VIDEO` (por categoria [FileKind])
     * - `.pdf,.md` (extensões separadas por vírgula)
     * - texto simples / múltiplos termos separados por vírgula
     */
    fun matchesCustomFilter(entry: FileEntry, filter: KrillionFilterItem?): Boolean {
        if (filter == null) return true
        val rawRule = filter.rule.trim()
        val effective = rawRule.ifEmpty { filter.label.trim() }
        if (effective.isEmpty()) return true

        val lowerName = entry.name.lowercase()
        val ext = lowerName.substringAfterLast('.', "")
        val tokens = effective.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        return tokens.any { token ->
            when {
                token.startsWith("kind:", ignoreCase = true) -> {
                    val kinds = token.substringAfter(':').split('|', '+', ' ')
                        .map { it.trim().uppercase() }
                        .filter { it.isNotEmpty() }
                    entry.kind.name in kinds
                }
                token.startsWith(".") -> {
                    !entry.isDirectory && ext == token.removePrefix(".").lowercase()
                }
                else -> {
                    lowerName.contains(token.lowercase())
                }
            }
        }
    }

    fun sortAndFilter(
        entries: List<FileEntry>,
        query: String,
        sortOrder: FileSortOrder,
        customFilter: KrillionFilterItem? = null,
        showHidden: Boolean = true,
        ascending: Boolean = true,
    ): List<FileEntry> {
        val q = query.trim().lowercase()
        val filtered = entries.filter { entry ->
            val matchesHidden = showHidden || !entry.name.startsWith(".")
            val matchesQuery = q.isEmpty() || entry.name.lowercase().contains(q)
            val matchesFilter = matchesCustomFilter(entry, customFilter)
            matchesHidden && matchesQuery && matchesFilter
        }
        val baseComparator: Comparator<FileEntry> = when (sortOrder) {
            FileSortOrder.NAME_ASC -> compareBy { it.name.lowercase() }
            FileSortOrder.SIZE_DESC -> compareByDescending<FileEntry> { it.sizeBytes }
                .thenBy { it.name.lowercase() }
            FileSortOrder.MODIFIED_DESC -> compareByDescending<FileEntry> { it.lastModifiedMillis }
                .thenBy { it.name.lowercase() }
            FileSortOrder.TYPE_ASC -> compareBy<FileEntry> { it.kind.name }
                .thenBy { it.name.substringAfterLast('.', "").lowercase() }
                .thenBy { it.name.lowercase() }
        }
        val itemComparator = if (ascending) baseComparator else baseComparator.reversed()
        // Keep directories always grouped above files
        return filtered.sortedWith(compareBy<FileEntry> { !it.isDirectory }.then(itemComparator))
    }

    /**
     * Generates sequential 1..N rename pairs while preserving file extensions.
     * Example: baseName="photo", startIndex=1 -> photo_1.jpg, photo_2.jpg, ...
     */
    fun previewBatchSequentialRename(
        entries: List<FileEntry>,
        baseName: String,
        startIndex: Int = 1,
    ): List<Pair<FileEntry, String>> {
        val cleanBase = baseName.trim()
        if (cleanBase.isEmpty() || cleanBase.contains('/')) return emptyList()
        val start = startIndex.coerceAtLeast(0)
        return entries.mapIndexedNotNull { idx, entry ->
            val ext = if (!entry.isDirectory) {
                val dotIdx = entry.name.lastIndexOf('.')
                if (dotIdx > 0) entry.name.substring(dotIdx) else ""
            } else {
                ""
            }
            val proposed = "${cleanBase}_${start + idx}$ext"
            if (proposed != entry.name) entry to proposed else null
        }
    }

    /**
     * Calcula pré-visualização segura de renomeação em lote por expressão regular (Regex).
     */
    fun previewBatchRegexRename(
        entries: List<FileEntry>,
        pattern: String,
        replacement: String,
    ): List<Pair<FileEntry, String>> {
        if (pattern.isBlank()) return emptyList()
        val regex = runCatching { Regex(pattern) }.getOrNull() ?: return emptyList()
        return entries.mapNotNull { entry ->
            val proposed = runCatching { regex.replace(entry.name, replacement).trim() }.getOrNull()
                ?.takeIf { it.isNotEmpty() && !it.contains('/') && it != entry.name }
            if (proposed != null) entry to proposed else null
        }
    }

    /**
     * Agrupa caminhos cuja assinatura SHA-256 é idêntica (mínimo de 2 arquivos por grupo).
     */
    fun findDuplicateGroups(pathsAndHashes: List<Pair<String, String>>): List<List<String>> {
        if (pathsAndHashes.size < 2) return emptyList()
        return pathsAndHashes
            .filter { it.second.isNotBlank() }
            .groupBy({ it.second }, { it.first })
            .values
            .filter { it.size >= 2 }
            .map { it.sorted() }
    }

    fun formatSize(bytes: Long): String = KrillionFormatters.formatBytes(bytes)

    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(16 * 1024)
        var read = input.read(buffer)
        while (read > 0) {
            digest.update(buffer, 0, read)
            read = input.read(buffer)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
