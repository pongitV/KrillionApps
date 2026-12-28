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
        "txt", "md", "markdown", "json", "xml", "kt", "kts", "java", "py", "js", "ts",
        "html", "css", "csv", "log", "yaml", "yml", "properties", "toml", "ini", "sh",
    )
    private val imageExtensions = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "heic", "heif", "avif", "dng", "tif", "tiff",
    )
    private val audioExtensions = setOf("mp3", "flac", "ogg", "opus", "wav", "m4a", "aac")
    private val videoExtensions = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "ts", "flv", "wmv",
    )
    private val archiveExtensions = setOf("zip", "jar", "apk")

    private val extensionMimeMap = mapOf(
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
        "mp3" to "audio/mpeg",
        "flac" to "audio/flac",
        "ogg" to "audio/ogg",
        "opus" to "audio/opus",
        "wav" to "audio/wav",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "pdf" to "application/pdf",
        "apk" to "application/vnd.android.package-archive",
        "zip" to "application/zip",
    )

    fun resolveMimeType(
        name: String,
        isDirectory: Boolean,
        platformMime: String? = null,
    ): String {
        if (isDirectory) return "vnd.android.document/directory"
        if (!platformMime.isNullOrBlank() && platformMime != "application/octet-stream") {
            return platformMime
        }
        val ext = name.substringAfterLast('.', "").lowercase()
        extensionMimeMap[ext]?.let { return it }
        return when (classifyKind(name, false)) {
            FileKind.IMAGE -> "image/*"
            FileKind.VIDEO -> "video/*"
            FileKind.AUDIO -> "audio/*"
            else -> "application/octet-stream"
        }
    }

    fun classifyKind(name: String, isDirectory: Boolean): FileKind {
        if (isDirectory) return FileKind.DIRECTORY
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "apk" -> FileKind.APK
            "pdf" -> FileKind.PDF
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

    fun isZipArchive(name: String): Boolean = name.lowercase().endsWith(".zip")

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
