package com.krillion.files.model

import androidx.compose.runtime.Immutable
import com.krillion.core.common.KrillionFilterItem
import java.util.UUID

enum class FileKind {
    DIRECTORY,
    TEXT,
    IMAGE,
    AUDIO,
    VIDEO,
    ARCHIVE,
    PDF,
    SPREADSHEET,
    DOCUMENT,
    PRESENTATION,
    APK,
    OTHER,
}

enum class FileSortOrder {
    NAME_ASC,
    SIZE_DESC,
    MODIFIED_DESC,
    TYPE_ASC,
}

/**
 * Item exibido na listagem de diretório (local em `File` ou pasta vinculada via SAF).
 */
@Immutable
data class FileEntry(
    val id: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String,
    val kind: FileKind,
    val localPath: String? = null,
    val documentUriString: String? = null,
)

/**
 * Metadados de entrada contida dentro de um arquivo `.zip`.
 */
@Immutable
data class ZipEntryInfo(
    val name: String,
    val isDirectory: Boolean,
    val compressedSizeBytes: Long,
    val uncompressedSizeBytes: Long,
)

/**
 * Pasta favorita ou pasta externa autorizada via SAF persistida localmente.
 */
@Immutable
data class FileBookmark(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val isSafTree: Boolean,
    val target: String, // caminho local absoluto ou Uri string do SAF
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Filtros editáveis padrão do explorador de arquivos.
 */
fun defaultFileFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "images", label = "Images", rule = "kind:IMAGE"),
    KrillionFilterItem(id = "documents", label = "Docs", rule = "kind:TEXT,PDF,DOCUMENT,SPREADSHEET,PRESENTATION"),
    KrillionFilterItem(id = "archives", label = "ZIP", rule = "kind:ARCHIVE"),
    KrillionFilterItem(id = "apks", label = "APK", rule = "kind:APK"),
    KrillionFilterItem(id = "media", label = "Media", rule = "kind:AUDIO,VIDEO"),
)

data class FilesDatabase(
    val schemaVersion: Int = 2,
    val bookmarks: List<FileBookmark> = emptyList(),
    val filters: List<KrillionFilterItem> = defaultFileFilters(),
    val showHiddenFiles: Boolean = false,
)
