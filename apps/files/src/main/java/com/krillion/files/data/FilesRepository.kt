package com.krillion.files.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.files.lan.LocalSendEngine
import com.krillion.files.model.FileBookmark
import com.krillion.files.model.FileCryptoEngine
import com.krillion.files.model.FileEntry
import com.krillion.files.model.FilesDatabase
import com.krillion.files.model.FilesEngine
import com.krillion.files.model.FilesJsonCodec
import com.krillion.files.model.ZipEntryInfo
import com.krillion.files.model.SevenZip
import com.krillion.files.model.ZipInspector
import com.krillion.files.model.defaultFileFilters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class StorageOverview(
    val totalBytes: Long,
    val availableBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
}

/**
 * Repositório local e SAF do Krillion Files com suporte a navegação, ZIP, SHA-256 e favoritos.
 */
class FilesRepository(context: Context) {
    private val appContext = context.applicationContext
    // Abre diretamente na raiz do armazenamento interno do aparelho (/storage/emulated/0)
    val storageRootDir: File = Environment.getExternalStorageDirectory()
        .takeIf { it.exists() }
        ?: (appContext.getExternalFilesDir(null) ?: appContext.filesDir)
    val receivedDir: File = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        "KrillionFiles",
    ).apply { runCatching { mkdirs() } }
    private val bookmarksFile = File(appContext.filesDir, "krillion_files_db.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<FilesDatabase> = _database.asStateFlow()

    private val _externalRefreshTick = MutableStateFlow(0)
    val externalRefreshTick: StateFlow<Int> = _externalRefreshTick.asStateFlow()

    val localSendEngine: LocalSendEngine = LocalSendEngine(
        context = appContext,
        receivedDir = receivedDir,
        onFilesChanged = { _externalRefreshTick.value += 1 },
    )

    private fun loadInitialDatabase(): FilesDatabase {
        val raw = AtomicFileStore.readTextOrNull(bookmarksFile) ?: return FilesDatabase()
        return runCatching { FilesJsonCodec.decode(raw) }.getOrDefault(FilesDatabase())
    }

    private suspend fun mutateBookmarks(transform: (FilesDatabase) -> FilesDatabase) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(bookmarksFile, FilesJsonCodec.encode(updated))
                _database.value = updated
            }
        }
    }

    suspend fun getStorageOverview(): StorageOverview = withContext(Dispatchers.IO) {
        val stat = StatFs(Environment.getDataDirectory().path)
        StorageOverview(totalBytes = stat.totalBytes, availableBytes = stat.availableBytes)
    }

    suspend fun listLocalDirectory(dir: File): List<FileEntry> = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().map { file ->
            val mime = guessMime(file.name, file.isDirectory)
            FileEntry(
                id = file.absolutePath,
                name = file.name,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) 0L else file.length(),
                lastModifiedMillis = file.lastModified(),
                mimeType = mime,
                kind = FilesEngine.classifyKind(file.name, file.isDirectory),
                localPath = file.absolutePath,
            )
        }
    }

    suspend fun listSafDirectory(treeUri: Uri, parentDocId: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val out = mutableListOf<FileEntry>()
        runCatching {
            appContext.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val size = if (sizeIdx >= 0 && !isDir) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    out += FileEntry(
                        id = docId,
                        name = name,
                        isDirectory = isDir,
                        sizeBytes = size,
                        lastModifiedMillis = modified,
                        mimeType = mime.ifBlank { guessMime(name, isDir) },
                        kind = FilesEngine.classifyKind(name, isDir),
                        documentUriString = docUri.toString(),
                    )
                }
            }
        }
        out
    }

    suspend fun createLocalFolder(parent: File, name: String): Boolean = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty() || clean.contains('/')) return@withContext false
        File(parent, clean).mkdirs()
    }

    suspend fun createSafFolder(treeUri: Uri, parentDocId: String, name: String): Boolean = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext false
        runCatching {
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(
                appContext.contentResolver,
                parentDocUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                clean,
            ) != null
        }.getOrDefault(false)
    }

    suspend fun renameEntry(entry: FileEntry, newName: String): Boolean = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isEmpty()) return@withContext false
        if (entry.localPath != null) {
            val src = File(entry.localPath)
            val dst = File(src.parentFile ?: storageRootDir, clean)
            src.renameTo(dst)
        } else if (entry.documentUriString != null) {
            runCatching {
                DocumentsContract.renameDocument(
                    appContext.contentResolver,
                    Uri.parse(entry.documentUriString),
                    clean,
                ) != null
            }.getOrDefault(false)
        } else {
            false
        }
    }

    suspend fun deleteEntry(entry: FileEntry): Boolean = withContext(Dispatchers.IO) {
        if (entry.localPath != null) {
            File(entry.localPath).deleteRecursively()
        } else if (entry.documentUriString != null) {
            runCatching {
                DocumentsContract.deleteDocument(
                    appContext.contentResolver,
                    Uri.parse(entry.documentUriString),
                )
            }.getOrDefault(false)
        } else {
            false
        }
    }

    suspend fun deleteEntries(entries: List<FileEntry>): Int = withContext(Dispatchers.IO) {
        var count = 0
        for (entry in entries) {
            if (deleteEntry(entry)) count++
        }
        count
    }

    suspend fun copyOrMoveLocalEntries(
        entries: List<FileEntry>,
        destDir: File,
        isMove: Boolean,
    ): Int = withContext(Dispatchers.IO) {
        if (!destDir.exists()) destDir.mkdirs()
        val destCanonical = runCatching { destDir.canonicalPath }.getOrDefault(destDir.absolutePath)
        var count = 0
        for (entry in entries) {
            val src = entry.localPath?.let(::File) ?: continue
            if (!src.exists()) continue
            val srcCanonical = runCatching { src.canonicalPath }.getOrDefault(src.absolutePath)
            // Prevent moving/copying a directory into itself or its own descendant
            if (src.isDirectory && (destCanonical == srcCanonical || destCanonical.startsWith("$srcCanonical${File.separator}"))) {
                continue
            }
            if (isMove && src.parentFile?.canonicalPath == destCanonical) {
                continue
            }
            var target = File(destDir, src.name)
            if (target.exists()) {
                val baseName = if (src.isDirectory) src.name else src.nameWithoutExtension
                val ext = if (!src.isDirectory && src.extension.isNotBlank()) ".${src.extension}" else ""
                var suffix = 1
                while (target.exists()) {
                    target = File(destDir, "${baseName}_$suffix$ext")
                    suffix++
                }
            }
            val ok = runCatching {
                if (isMove) {
                    if (src.renameTo(target)) {
                        true
                    } else {
                        val copied = if (src.isDirectory) src.copyRecursively(target, overwrite = false) else { src.copyTo(target); true }
                        if (copied) src.deleteRecursively() else false
                    }
                } else {
                    if (src.isDirectory) src.copyRecursively(target, overwrite = false) else { src.copyTo(target); true }
                }
            }.getOrDefault(false)
            if (ok) count++
        }
        count
    }

    suspend fun readTextPreview(entry: FileEntry, maxBytes: Int = 131_072): String? = withContext(Dispatchers.IO) {
        runCatching {
            val input = openInputStream(entry) ?: return@runCatching null
            input.use { stream ->
                val bytes = stream.readNBytes(maxBytes)
                bytes.toString(Charsets.UTF_8)
            }
        }.getOrNull()
    }

    suspend fun readTextFull(entry: FileEntry, maxBytes: Int = 1_048_576): String? =
        readTextPreview(entry, maxBytes)

    suspend fun writeTextContent(entry: FileEntry, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = content.toByteArray(Charsets.UTF_8)
            when {
                entry.localPath != null -> {
                    File(entry.localPath).writeBytes(bytes)
                    true
                }
                entry.documentUriString != null -> {
                    appContext.contentResolver.openOutputStream(Uri.parse(entry.documentUriString), "wt")?.use { out ->
                        out.write(bytes)
                    } != null
                }
                else -> false
            }
        }.getOrDefault(false)
    }

    suspend fun createLocalTextFile(parent: File, fileName: String, content: String = ""): FileEntry? =
        withContext(Dispatchers.IO) {
            val clean = fileName.trim()
            if (clean.isEmpty() || clean.contains('/')) return@withContext null
            runCatching {
                val target = File(parent, clean)
                if (!target.exists()) target.writeText(content, Charsets.UTF_8)
                FileEntry(
                    id = target.absolutePath,
                    name = target.name,
                    isDirectory = false,
                    sizeBytes = target.length(),
                    lastModifiedMillis = target.lastModified(),
                    mimeType = guessMime(target.name, false),
                    kind = FilesEngine.classifyKind(target.name, false),
                    localPath = target.absolutePath,
                )
            }.getOrNull()
        }

    suspend fun createSafTextFile(
        treeUri: Uri,
        parentDocId: String,
        fileName: String,
        content: String = "",
    ): FileEntry? = withContext(Dispatchers.IO) {
        val clean = fileName.trim()
        if (clean.isEmpty() || clean.contains('/')) return@withContext null
        runCatching {
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val mime = guessMime(clean, false).takeIf { it.startsWith("text/") } ?: "text/plain"
            val createdUri = DocumentsContract.createDocument(
                appContext.contentResolver,
                parentDocUri,
                mime,
                clean,
            ) ?: return@runCatching null
            if (content.isNotEmpty()) {
                appContext.contentResolver.openOutputStream(createdUri, "wt")?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }
            val docId = DocumentsContract.getDocumentId(createdUri)
            FileEntry(
                id = docId,
                name = clean,
                isDirectory = false,
                sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
                lastModifiedMillis = System.currentTimeMillis(),
                mimeType = mime,
                kind = FilesEngine.classifyKind(clean, false),
                documentUriString = createdUri.toString(),
            )
        }.getOrNull()
    }

    suspend fun computeSha256(entry: FileEntry): String? = withContext(Dispatchers.IO) {
        runCatching {
            val input = openInputStream(entry) ?: return@runCatching null
            input.use { FilesEngine.sha256Hex(it) }
        }.getOrNull()
    }

    suspend fun computeUriSha256(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { FilesEngine.sha256Hex(it) }
        }.getOrNull()
    }

    private fun inspect(name: String, input: java.io.InputStream) =
        if (name.endsWith(".7z", true)) SevenZip.read(input, appContext.cacheDir) else ZipInspector.listEntries(input)

    private fun unpack(name: String, parent: File, input: java.io.InputStream): Pair<Int, File> {
        val base = name.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.').take(120).ifBlank { "archive" }
        parent.mkdirs()
        val dest = (0..999).map { if (it == 0) "${base}_extracted" else "${base}_extracted_$it" }
            .firstNotNullOf { File(parent, it).takeIf { dir -> dir.mkdir() } }
        val count = if (name.endsWith(".7z", true)) SevenZip.read(input, appContext.cacheDir, dest).count { !it.isDirectory }
            else ZipInspector.extractAll(input, dest)
        return count to dest
    }

    suspend fun inspectZip(entry: FileEntry): List<ZipEntryInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val input = openInputStream(entry) ?: return@runCatching emptyList()
            input.use { inspect(entry.name, it) }
        }.getOrDefault(emptyList())
    }

    suspend fun inspectZipUri(uri: Uri, name: String): List<ZipEntryInfo> = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { inspect(name, it) }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun extractZipToDirectory(entry: FileEntry, fallbackDir: File = receivedDir): Pair<Int, File>? = withContext(Dispatchers.IO) {
        runCatching {
            val parentDir = entry.localPath?.let { File(it).parentFile } ?: fallbackDir
            val input = openInputStream(entry) ?: return@runCatching null
            input.use { unpack(entry.name, parentDir, it) }
        }.getOrNull()
    }

    suspend fun extractZipUriToDirectory(uri: Uri, archiveName: String, destParent: File = receivedDir): Pair<Int, File>? = withContext(Dispatchers.IO) {
        runCatching {
            val input = appContext.contentResolver.openInputStream(uri) ?: return@runCatching null
            input.use { unpack(archiveName, destParent, it) }
        }.getOrNull()
    }

    suspend fun compressLocalEntries(entries: List<FileEntry>, destDir: File, archiveName: String): Int = withContext(Dispatchers.IO) {
        val sources = entries.mapNotNull { it.localPath?.let(::File) }.filter { it.exists() }
        if (sources.isEmpty()) return@withContext 0
        val safeName = if (archiveName.lowercase().endsWith(".zip")) archiveName else "$archiveName.zip"
        val target = File(destDir, safeName)
        runCatching {
            target.outputStream().use { out -> ZipInspector.createZip(sources, out) }
        }.getOrDefault(0)
    }

    suspend fun importUriIntoDirectory(uri: Uri, targetDir: File, displayName: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(targetDir, displayName)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    suspend fun addSafBookmark(treeUri: Uri, label: String): FileBookmark {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val bm = FileBookmark(
            label = label.ifBlank { treeUri.lastPathSegment ?: "SAF Folder" },
            isSafTree = true,
            target = treeUri.toString(),
        )
        mutateBookmarks { db ->
            if (db.bookmarks.any { it.target == bm.target }) db
            else db.copy(bookmarks = db.bookmarks + bm)
        }
        return bm
    }

    suspend fun addLocalBookmark(dir: File) {
        val bm = FileBookmark(
            label = dir.name.ifBlank { "Internal Storage" },
            isSafTree = false,
            target = dir.absolutePath,
        )
        mutateBookmarks { db ->
            if (db.bookmarks.any { it.target == bm.target }) db
            else db.copy(bookmarks = db.bookmarks + bm)
        }
    }

    suspend fun removeBookmark(id: String) {
        mutateBookmarks { db ->
            db.copy(bookmarks = db.bookmarks.filterNot { it.id == id })
        }
    }

    suspend fun createFilter(label: String, rule: String) {
        mutateBookmarks { db ->
            db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule))
        }
    }

    suspend fun updateFilter(id: String, newLabel: String, newRule: String) {
        mutateBookmarks { db ->
            db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, newLabel, newRule))
        }
    }

    suspend fun deleteFilter(id: String) {
        mutateBookmarks { db ->
            db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id))
        }
    }

    suspend fun moveFilter(id: String, delta: Int) {
        mutateBookmarks { db ->
            db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta))
        }
    }

    suspend fun resetDefaultFilters() {
        mutateBookmarks { db ->
            db.copy(filters = defaultFileFilters())
        }
    }

    suspend fun setShowHiddenFiles(show: Boolean) {
        mutateBookmarks { db ->
            db.copy(showHiddenFiles = show)
        }
    }

    suspend fun batchRegexRename(
        entries: List<FileEntry>,
        pattern: String,
        replacement: String,
    ): Int = batchRenamePairs(FilesEngine.previewBatchRegexRename(entries, pattern, replacement))

    suspend fun batchRenamePairs(pairs: List<Pair<FileEntry, String>>): Int = withContext(Dispatchers.IO) {
        if (pairs.isEmpty()) return@withContext 0
        var renamed = 0
        val localSourcePaths = pairs.mapNotNull { it.first.localPath?.let { p -> File(p).canonicalPath } }.toSet()
        val stagedMoves = mutableListOf<Pair<File, File>>()

        for ((entry, targetName) in pairs) {
            val clean = targetName.trim()
            if (clean.isEmpty() || clean.contains('/')) continue
            if (entry.localPath != null) {
                val src = File(entry.localPath)
                if (!src.exists()) continue
                val dest = File(src.parentFile ?: storageRootDir, clean)
                val destCanonical = runCatching { dest.canonicalPath }.getOrDefault(dest.absolutePath)
                if (dest.exists() && destCanonical !in localSourcePaths) continue
                val temp = File(src.parentFile ?: storageRootDir, ".krillion_tmp_${System.nanoTime()}_${renamed}")
                if (src.renameTo(temp)) {
                    stagedMoves += temp to dest
                    renamed++
                }
            } else if (entry.documentUriString != null) {
                val ok = runCatching {
                    DocumentsContract.renameDocument(
                        appContext.contentResolver,
                        Uri.parse(entry.documentUriString),
                        clean,
                    ) != null
                }.getOrDefault(false)
                if (ok) renamed++
            }
        }
        var finalized = renamed - stagedMoves.size
        for ((temp, dest) in stagedMoves) {
            if (temp.renameTo(dest)) {
                finalized++
            }
        }
        finalized
    }

    suspend fun encryptLocalFile(entry: FileEntry, password: String): File? = withContext(Dispatchers.IO) {
        val src = entry.localPath?.let(::File) ?: return@withContext null
        if (!src.exists() || !src.isFile || password.isEmpty()) return@withContext null
        runCatching { FileCryptoEngine.encryptFile(src, password) }.getOrNull()
    }

    suspend fun decryptLocalFile(entry: FileEntry, password: String): File? = withContext(Dispatchers.IO) {
        val src = entry.localPath?.let(::File) ?: return@withContext null
        if (!src.exists() || !src.isFile || password.isEmpty()) return@withContext null
        runCatching { FileCryptoEngine.decryptFile(src, password) }.getOrNull()
    }

    suspend fun computeFolderUsage(root: File = storageRootDir): List<Pair<String, Long>> = withContext(Dispatchers.IO) {
        root.listFiles().orEmpty().map { child ->
            val bytes = if (child.isDirectory) directorySizeBytes(child) else child.length()
            child.name to bytes
        }.sortedByDescending { it.second }
    }

    suspend fun findDuplicatesInDirectory(root: File = storageRootDir): List<List<String>> = withContext(Dispatchers.IO) {
        val allFiles = root.walkTopDown().filter { it.isFile && it.length() > 0L }.toList()
        val sizeCandidates = allFiles.groupBy { it.length() }.values.filter { it.size >= 2 }.flatten()
        val pathsAndHashes = sizeCandidates.mapNotNull { file ->
            runCatching {
                val hash = file.inputStream().use { FilesEngine.sha256Hex(it) }
                file.absolutePath to hash
            }.getOrNull()
        }
        FilesEngine.findDuplicateGroups(pathsAndHashes)
    }

    suspend fun deleteFilePath(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { File(path).delete() }.getOrDefault(false)
    }

    private fun directorySizeBytes(dir: File): Long {
        var total = 0L
        dir.walkTopDown().filter { it.isFile }.forEach { total += it.length() }
        return total
    }

    fun resolveContentUri(entry: FileEntry): Uri? = when {
        entry.documentUriString != null -> Uri.parse(entry.documentUriString)
        entry.localPath != null -> {
            val file = File(entry.localPath)
            val authority = "${appContext.packageName}.fileprovider"
            runCatching {
                FileProvider.getUriForFile(appContext, authority, file.canonicalFile)
            }.recoverCatching {
                FileProvider.getUriForFile(appContext, authority, file)
            }.getOrNull()
        }
        else -> null
    }

    private fun openInputStream(entry: FileEntry) = when {
        entry.localPath != null -> File(entry.localPath).inputStream()
        entry.documentUriString != null -> appContext.contentResolver.openInputStream(Uri.parse(entry.documentUriString))
        else -> null
    }

    private fun guessMime(name: String, isDir: Boolean): String {
        if (isDir) return DocumentsContract.Document.MIME_TYPE_DIR
        val ext = name.substringAfterLast('.', "").lowercase()
        val platformMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        return FilesEngine.resolveMimeType(name, isDir, platformMime)
    }
}
