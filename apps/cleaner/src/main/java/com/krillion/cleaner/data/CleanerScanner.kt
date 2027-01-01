package com.krillion.cleaner.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.krillion.cleaner.model.CleanerRulesEngine
import com.krillion.cleaner.model.CleanerScanResult
import com.krillion.cleaner.model.DuplicateFileEntry
import com.krillion.cleaner.model.DuplicateGroup
import com.krillion.cleaner.model.JunkCandidate
import com.krillion.cleaner.model.JunkKind
import com.krillion.cleaner.model.LargeFileItem
import com.krillion.cleaner.model.StorageCategorySummary
import com.krillion.cleaner.model.StorageTreeNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Scanner real inspirado no SD Maid SE:
 * - CorpseFinder (resíduos de apps desinstalados)
 * - SystemCleaner (arquivos temporários, logs, pastas vazias, miniaturas, APKs antigos)
 * - AppCleaner (caches acessíveis)
 * - Deduplicator (hash em 2 estágios: tamanho -> partial + SHA-256)
 * - StorageAnalyzer (maiores arquivos e breakdown por categoria)
 */
object CleanerScanner {
    private const val MAX_DEPTH = 6
    private const val MAX_FILES_WALKED = 12_000
    private val PROTECTED_ROOTS = setOf("Android", "DCIM", "Pictures", "Music", "Movies", "Documents", "Download", "Downloads", "Notifications", "Ringtones", "Alarms", "Podcasts")

    fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }

    suspend fun runFullScan(
        context: Context,
        minLargeFileMb: Int = 5,
        minAgeDays: Int = 0,
    ): CleanerScanResult = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()
        val nowMs = System.currentTimeMillis()
        val minAgeMs = minAgeDays.coerceAtLeast(0).toLong() * 86_400_000L
        val minLargeBytes = minLargeFileMb.coerceAtLeast(1).toLong() * 1024L * 1024L

        val installedPackages = runCatching {
            context.packageManager.getInstalledPackages(0).mapTo(HashSet()) { it.packageName }
        }.getOrDefault(emptySet())

        val corpses = mutableListOf<JunkCandidate>()
        val systemJunk = mutableListOf<JunkCandidate>()
        val appCaches = mutableListOf<JunkCandidate>()
        val duplicateCandidates = mutableListOf<DuplicateFileEntry>()
        val categoryTotals = LinkedHashMap<String, Pair<Long, Int>>()
        val largeFiles = mutableListOf<LargeFileItem>()

        // 1. CorpseFinder em Android/data, Android/obb e raiz
        listOf(File(root, "Android/data"), File(root, "Android/obb")).forEach { dir ->
            val children = runCatching { dir.listFiles() }.getOrNull() ?: return@forEach
            for (child in children) {
                if (!child.isDirectory) continue
                val pkg = child.name
                if (CleanerRulesEngine.isLooksLikePackageName(pkg) && pkg !in installedPackages) {
                    val sz = computeDirSize(child, maxFiles = 300)
                    corpses += JunkCandidate(
                        path = child.absolutePath,
                        name = pkg,
                        detail = "Uninstalled app leftover • ${dir.name}",
                        sizeBytes = sz,
                        lastModifiedMs = child.lastModified(),
                        kind = JunkKind.CORPSE,
                        isDirectory = true,
                    )
                } else if (pkg in installedPackages) {
                    val cacheDir = File(child, "cache")
                    if (cacheDir.isDirectory) {
                        val sz = computeDirSize(cacheDir, maxFiles = 200)
                        if (sz > 4096L) {
                            appCaches += JunkCandidate(
                                path = cacheDir.absolutePath,
                                name = "$pkg cache",
                                detail = "${dir.name}/$pkg/cache",
                                sizeBytes = sz,
                                lastModifiedMs = cacheDir.lastModified(),
                                kind = JunkKind.APP_CACHE,
                                isDirectory = true,
                            )
                        }
                    }
                }
            }
        }

        // 2. Caminhada controlada pelo armazenamento para SystemCleaner, Deduplicator, StorageAnalyzer e árvore WizTree
        var walkedCount = 0
        fun walk(dir: File, depth: Int): StorageTreeNode {
            if (depth > MAX_DEPTH || walkedCount >= MAX_FILES_WALKED) {
                return StorageTreeNode(dir.absolutePath, dir.name.ifBlank { "Storage" }, 0L, true, "Folder", 0, emptyList())
            }
            val entries = runCatching { dir.listFiles() }.getOrNull()
                ?: return StorageTreeNode(dir.absolutePath, dir.name.ifBlank { "Storage" }, 0L, true, "Folder", 0, emptyList())
            if (entries.isEmpty() && depth >= 1 && dir.name !in PROTECTED_ROOTS) {
                systemJunk += JunkCandidate(
                    path = dir.absolutePath,
                    name = dir.name,
                    detail = "Empty folder • ${dir.parentFile?.name.orEmpty()}",
                    sizeBytes = 0L,
                    lastModifiedMs = dir.lastModified(),
                    kind = JunkKind.EMPTY_FOLDER,
                    isDirectory = true,
                )
                return StorageTreeNode(dir.absolutePath, dir.name.ifBlank { "Storage" }, 0L, true, "Folder", 0, emptyList())
            }
            val childNodes = mutableListOf<StorageTreeNode>()
            var totalDirSize = 0L
            var totalDirFiles = 0
            for (entry in entries) {
                if (walkedCount >= MAX_FILES_WALKED) break
                val name = entry.name
                if (entry.isDirectory) {
                    if (depth == 0 && name == "Android") {
                        val sz = computeDirSize(entry, maxFiles = 400)
                        if (sz > 0L) {
                            totalDirSize += sz
                            totalDirFiles += 1
                            childNodes += StorageTreeNode(entry.absolutePath, name, sz, true, "Android", 1, emptyList())
                        }
                        continue
                    }
                    if (name.equals(".thumbnails", ignoreCase = true) || name.equals("cache", ignoreCase = true)) {
                        val sz = computeDirSize(entry, maxFiles = 400)
                        if (sz > 0L) {
                            systemJunk += JunkCandidate(
                                path = entry.absolutePath,
                                name = name,
                                detail = entry.parentFile?.absolutePath?.removePrefix(root.absolutePath).orEmpty(),
                                sizeBytes = sz,
                                lastModifiedMs = entry.lastModified(),
                                kind = if (name.equals(".thumbnails", ignoreCase = true)) JunkKind.THUMBNAIL else JunkKind.APP_CACHE,
                                isDirectory = true,
                            )
                            totalDirSize += sz
                            totalDirFiles += 1
                            childNodes += StorageTreeNode(entry.absolutePath, name, sz, true, "Cache", 1, emptyList())
                        }
                        continue
                    }
                    val sub = walk(entry, depth + 1)
                    if (sub.sizeBytes > 0L) {
                        totalDirSize += sub.sizeBytes
                        totalDirFiles += sub.fileCount
                        childNodes += sub
                    }
                } else {
                    walkedCount++
                    val len = entry.length()
                    val mod = entry.lastModified()
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val cat = CleanerRulesEngine.classifyCategory(name)
                    val prev = categoryTotals[cat] ?: (0L to 0)
                    categoryTotals[cat] = (prev.first + len) to (prev.second + 1)
                    totalDirSize += len
                    totalDirFiles += 1
                    childNodes += StorageTreeNode(entry.absolutePath, name, len, false, cat, 1, emptyList())

                    if (len >= minLargeBytes && (nowMs - mod) >= minAgeMs) {
                        largeFiles += LargeFileItem(
                            path = entry.absolutePath,
                            name = name,
                            folder = entry.parentFile?.name.orEmpty(),
                            sizeBytes = len,
                            lastModifiedMs = mod,
                            category = cat,
                        )
                    }

                    if (ext in CleanerRulesEngine.TEMP_EXTENSIONS && (nowMs - mod) >= minAgeMs) {
                        systemJunk += JunkCandidate(
                            path = entry.absolutePath,
                            name = name,
                            detail = ".$ext • ${entry.parentFile?.name.orEmpty()}",
                            sizeBytes = len,
                            lastModifiedMs = mod,
                            kind = JunkKind.TEMP_FILE,
                        )
                    } else if (ext == "apk" && entry.absolutePath.contains("/Download", ignoreCase = true) && (nowMs - mod) >= minAgeMs) {
                        systemJunk += JunkCandidate(
                            path = entry.absolutePath,
                            name = name,
                            detail = "APK installer • Download",
                            sizeBytes = len,
                            lastModifiedMs = mod,
                            kind = JunkKind.OLD_APK,
                        )
                    }

                    if (len >= 16_384L && len <= 500L * 1024L * 1024L) {
                        duplicateCandidates += DuplicateFileEntry(
                            path = entry.absolutePath,
                            name = name,
                            parentFolder = entry.parentFile?.name.orEmpty(),
                            sizeBytes = len,
                            lastModifiedMs = mod,
                            mimeCategory = cat,
                        )
                    }
                }
            }
            return StorageTreeNode(
                path = dir.absolutePath,
                name = if (depth == 0) "Internal Storage" else dir.name.ifBlank { "Folder" },
                sizeBytes = totalDirSize,
                isDirectory = true,
                category = "Folder",
                fileCount = totalDirFiles,
                children = childNodes.sortedByDescending { it.sizeBytes }.take(80),
            )
        }
        val storageTreeRoot = walk(root, 0)

        // 3. Deduplicator em 2 estágios: tamanho -> partial hash -> SHA-256 completo
        val duplicateGroups = findDuplicates(duplicateCandidates)

        // 4. Estatísticas do volume
        val stat = runCatching { StatFs(root.absolutePath) }.getOrNull()
        val totalBytes = stat?.totalBytes ?: 0L
        val availBytes = stat?.availableBytes ?: 0L
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)

        CleanerScanResult(
            corpses = corpses.sortedByDescending { it.sizeBytes },
            systemJunk = systemJunk.sortedByDescending { it.sizeBytes },
            appCaches = appCaches.sortedByDescending { it.sizeBytes },
            duplicateGroups = duplicateGroups.sortedByDescending { it.reclaimableBytes },
            categories = categoryTotals.entries
                .map { StorageCategorySummary(it.key, it.value.first, it.value.second) }
                .sortedByDescending { it.totalBytes },
            largestFiles = largeFiles.sortedByDescending { it.sizeBytes }.take(200),
            storageTreeRoot = storageTreeRoot,
            usedBytes = usedBytes,
            totalBytes = totalBytes,
            scannedAtMs = nowMs,
        )
    }

    private fun findDuplicates(candidates: List<DuplicateFileEntry>): List<DuplicateGroup> {
        val bySize = candidates.groupBy { it.sizeBytes }.values.filter { it.size >= 2 }
        val byPartial = LinkedHashMap<String, MutableList<DuplicateFileEntry>>()
        for (group in bySize) {
            for (entry in group) {
                val quick = computePartialHash(File(entry.path)) ?: continue
                byPartial.getOrPut("${entry.sizeBytes}:$quick") { mutableListOf() }.add(entry)
            }
        }
        val byFullHash = LinkedHashMap<String, MutableList<DuplicateFileEntry>>()
        for (group in byPartial.values.filter { it.size >= 2 }) {
            for (entry in group) {
                val full = computeSha256(File(entry.path)) ?: continue
                byFullHash.getOrPut(full) { mutableListOf() }.add(entry)
            }
        }
        return byFullHash.entries
            .filter { it.value.size >= 2 }
            .map { (hash, files) ->
                DuplicateGroup(
                    hashHex = hash,
                    sizeBytes = files.first().sizeBytes,
                    files = files.sortedByDescending { it.lastModifiedMs },
                )
            }
    }

    private fun computePartialHash(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(8 * 1024)
            val read = input.read(buf)
            if (read > 0) digest.update(buf, 0, read)
        }
        digest.digest().take(8).joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun computeSha256(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun computeDirSize(dir: File, maxFiles: Int): Long {
        var total = 0L
        var count = 0
        fun recurse(node: File) {
            if (count >= maxFiles) return
            val children = runCatching { node.listFiles() }.getOrNull() ?: return
            for (child in children) {
                if (count >= maxFiles) break
                if (child.isDirectory) recurse(child)
                else {
                    total += child.length()
                    count++
                }
            }
        }
        recurse(dir)
        return total
    }

    data class Deletion(
        val deleted: Set<String>,
        val missing: Set<String>,
        val freedBytes: Long,
    )

    suspend fun deletePaths(paths: Set<String>, filesOnly: Boolean = false): Deletion = withContext(Dispatchers.IO) {
        val deleted = mutableSetOf<String>()
        val missing = mutableSetOf<String>()
        var freedBytes = 0L
        for (path in paths) {
            val file = File(path)
            try {
                if (!file.exists()) {
                    if (file.parentFile?.canRead() == true) missing.add(path)
                    continue
                }
                val directory = file.isDirectory
                if (filesOnly && !file.isFile) continue
                val bytes = if (directory) computeDirSize(file, maxFiles = 2000) else file.length()
                val success = if (directory) file.deleteRecursively() else file.delete()
                if (success) {
                    deleted.add(path)
                    freedBytes += bytes
                }
            } catch (_: SecurityException) {
                // Keep inaccessible items visible and continue with the rest of the selection.
            }
        }
        Deletion(deleted, missing, freedBytes)
    }
}
