package com.krillion.cleaner.model

import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFormatters
import java.util.Locale

enum class CleanerTab {
    OVERVIEW,
    MEDIA_SWIPE,
    DUPLICATES,
    STORAGE,
}

enum class DuplicatesFilterMode {
    PENDING,
    ALL,
    REVIEWED,
}

data class DuplicatesProgressState(
    val selectedPaths: Set<String> = emptySet(),
    val reviewedGroupHashes: Set<String> = emptySet(),
    val filterMode: DuplicatesFilterMode = DuplicatesFilterMode.PENDING,
    val firstVisibleIndex: Int = 0,
)

enum class JunkKind {
    CORPSE,
    EMPTY_FOLDER,
    TEMP_FILE,
    OLD_APK,
    THUMBNAIL,
    APP_CACHE,
}

data class JunkCandidate(
    val path: String,
    val name: String,
    val detail: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val kind: JunkKind,
    val isDirectory: Boolean = false,
)

data class DuplicateFileEntry(
    val path: String,
    val name: String,
    val parentFolder: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeCategory: String,
)

data class DuplicateGroup(
    val hashHex: String,
    val sizeBytes: Long,
    val files: List<DuplicateFileEntry>,
) {
    val reclaimableBytes: Long
        get() = sizeBytes * (files.size - 1).coerceAtLeast(0)
}

data class StorageCategorySummary(
    val label: String,
    val totalBytes: Long,
    val fileCount: Int,
)

data class LargeFileItem(
    val path: String,
    val name: String,
    val folder: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: String,
)

data class StorageTreeNode(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean,
    val category: String,
    val fileCount: Int = 1,
    val children: List<StorageTreeNode> = emptyList(),
)

data class CleanerScanResult(
    val corpses: List<JunkCandidate> = emptyList(),
    val systemJunk: List<JunkCandidate> = emptyList(),
    val appCaches: List<JunkCandidate> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val categories: List<StorageCategorySummary> = emptyList(),
    val largestFiles: List<LargeFileItem> = emptyList(),
    val storageTreeRoot: StorageTreeNode? = null,
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val scannedAtMs: Long = 0L,
) {
    val allJunk: List<JunkCandidate>
        get() = corpses + systemJunk + appCaches

    val totalJunkBytes: Long
        get() = allJunk.sumOf { it.sizeBytes }

    val totalDuplicateBytes: Long
        get() = duplicateGroups.sumOf { it.reclaimableBytes }
}

fun defaultCleanerFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "corpse", label = "Corpses", rule = "type:corpse"),
    KrillionFilterItem(id = "temp", label = "Temp & Logs", rule = "type:temp"),
    KrillionFilterItem(id = "empty", label = "Empty Folders", rule = "type:empty"),
    KrillionFilterItem(id = "apk", label = "Old APKs", rule = "type:apk"),
    KrillionFilterItem(id = "cache", label = "App Cache", rule = "type:cache"),
)

/**
 * Motor puro de regras, filtragem e formatação para o Krillion Cleaner (estilo SD Maid SE).
 */
object CleanerRulesEngine {
    val TEMP_EXTENSIONS = setOf("tmp", "temp", "log", "bak", "old", "chk", "part", "dmp", "crash")
    val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "dng")
    val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v")
    val AUDIO_EXTENSIONS = setOf("mp3", "flac", "wav", "ogg", "opus", "m4a", "aac", "dsf", "dff")
    val DOC_EXTENSIONS = setOf("pdf", "txt", "md", "doc", "docx", "xls", "xlsx", "ppt", "csv", "epub")

    fun matchesFilter(item: JunkCandidate, filter: KrillionFilterItem): Boolean {
        val rule = filter.rule.trim().lowercase(Locale.US)
        if (rule.isEmpty()) return item.name.contains(filter.label, ignoreCase = true)
        return rule.split(',').map { it.trim() }.filter { it.isNotEmpty() }.any { token ->
            when {
                token == "type:corpse" -> item.kind == JunkKind.CORPSE
                token == "type:empty" -> item.kind == JunkKind.EMPTY_FOLDER
                token == "type:temp" -> item.kind == JunkKind.TEMP_FILE || item.kind == JunkKind.THUMBNAIL
                token == "type:apk" -> item.kind == JunkKind.OLD_APK
                token == "type:cache" -> item.kind == JunkKind.APP_CACHE
                else -> item.name.lowercase(Locale.US).contains(token) ||
                    item.path.lowercase(Locale.US).contains(token)
            }
        }
    }

    fun classifyCategory(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            in IMAGE_EXTENSIONS -> "Images"
            in VIDEO_EXTENSIONS -> "Videos"
            in AUDIO_EXTENSIONS -> "Audio"
            in DOC_EXTENSIONS -> "Documents"
            "apk", "xapk", "apks" -> "APKs"
            "zip", "rar", "7z", "tar", "gz" -> "Archives"
            else -> "Other"
        }
    }

    fun isLooksLikePackageName(name: String): Boolean {
        if (!name.contains('.')) return false
        return Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$").matches(name)
    }

    fun formatBytes(bytes: Long): String = KrillionFormatters.formatBytes(bytes)

    fun selectDuplicatesKeepingNewest(groups: List<DuplicateGroup>): Set<String> = buildSet {
        groups.forEach { group ->
            val sorted = group.files.sortedByDescending { it.lastModifiedMs }
            sorted.drop(1).forEach { add(it.path) }
        }
    }

    fun selectDuplicatesKeepingOldest(groups: List<DuplicateGroup>): Set<String> = buildSet {
        groups.forEach { group ->
            val sorted = group.files.sortedBy { it.lastModifiedMs }
            sorted.drop(1).forEach { add(it.path) }
        }
    }

    private fun isPathRemoved(path: String, removedPaths: Set<String>): Boolean {
        var end = path.length
        while (end > 0) {
            if (path.substring(0, end) in removedPaths) return true
            end = path.lastIndexOf('/', end - 1)
        }
        return false
    }

    private fun pruneStorageTree(node: StorageTreeNode?, removedPaths: Set<String>): StorageTreeNode? {
        if (node == null || isPathRemoved(node.path, removedPaths)) return null
        if (!node.isDirectory) return node
        if (node.children.isEmpty()) return node
        val prunedChildren = node.children.mapNotNull { pruneStorageTree(it, removedPaths) }
        if (prunedChildren.isEmpty()) return null
        return node.copy(
            sizeBytes = prunedChildren.sumOf { it.sizeBytes },
            fileCount = prunedChildren.sumOf { it.fileCount },
            children = prunedChildren,
        )
    }

    fun pruneScanResult(
        result: CleanerScanResult,
        removedPaths: Set<String>,
        freedBytes: Long = 0L,
    ): CleanerScanResult {
        if (removedPaths.isEmpty()) return result
        val removed = removedPaths.mapTo(HashSet()) { it.trimEnd('/') }
        val prunedDupGroups = result.duplicateGroups.mapNotNull { grp ->
            val remaining = grp.files.filterNot { isPathRemoved(it.path, removed) }
            if (remaining.size >= 2) grp.copy(files = remaining) else null
        }
        return result.copy(
            corpses = result.corpses.filterNot { isPathRemoved(it.path, removed) },
            systemJunk = result.systemJunk.filterNot { isPathRemoved(it.path, removed) },
            appCaches = result.appCaches.filterNot { isPathRemoved(it.path, removed) },
            duplicateGroups = prunedDupGroups,
            largestFiles = result.largestFiles.filterNot { isPathRemoved(it.path, removed) },
            storageTreeRoot = pruneStorageTree(result.storageTreeRoot, removed),
            usedBytes = (result.usedBytes - freedBytes.coerceAtLeast(0L)).coerceAtLeast(0L),
        )
    }

    fun pruneMissingPaths(
        result: CleanerScanResult,
        exists: (String) -> Boolean,
    ): CleanerScanResult {
        val prunedDupGroups = result.duplicateGroups.mapNotNull { grp ->
            val remaining = grp.files.filter { exists(it.path) }
            if (remaining.size >= 2) grp.copy(files = remaining) else null
        }
        return result.copy(
            corpses = result.corpses.filter { exists(it.path) },
            systemJunk = result.systemJunk.filter { exists(it.path) },
            appCaches = result.appCaches.filter { exists(it.path) },
            duplicateGroups = prunedDupGroups,
            largestFiles = result.largestFiles.filter { exists(it.path) },
        )
    }
}
