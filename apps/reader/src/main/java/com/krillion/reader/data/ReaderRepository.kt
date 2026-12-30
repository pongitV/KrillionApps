package com.krillion.reader.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.krillion.core.common.AtomicFileStore
import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.extensions.ExtensionRepoCodec
import com.krillion.reader.extensions.OpdsFeedConfig
import com.krillion.reader.extensions.RepoExtensionInfo
import com.krillion.reader.extensions.TachiyomiExtensionLoader
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.EpubParser
import com.krillion.reader.model.KomikkuImportSummary
import com.krillion.reader.model.LibraryItemType
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.model.ReaderBookmark
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderHistoryEntry
import com.krillion.reader.model.ReaderJsonCodec
import com.krillion.reader.model.ReaderSettings
import com.krillion.reader.model.ReaderShelf
import com.krillion.reader.model.ReaderWork
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.util.UUID

class ReaderRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "reader_db.json")
    val booksDir: File = File(appContext.filesDir, "books").apply { mkdirs() }
    val extensionLoader = TachiyomiExtensionLoader(appContext)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<ReaderDatabase> = _database.asStateFlow()

    init {
        ioScope.launch { extensionLoader.reloadExtensions() }
    }

    private fun loadDatabase(): ReaderDatabase {
        if (!dbFile.exists()) return ReaderDatabase()
        return runCatching {
            ReaderJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: ReaderDatabase()
        }.getOrDefault(ReaderDatabase())
    }

    private fun save(next: ReaderDatabase) {
        _database.value = next
        ioScope.launch {
            runCatching {
                AtomicFileStore.writeTextAtomic(dbFile, ReaderJsonCodec.encode(next))
            }
        }
    }

    fun fileFor(work: ReaderWork): File = File(booksDir, work.localFileName)

    suspend fun importFromUri(
        uri: Uri,
        fallbackMime: String? = null,
        targetShelfId: String? = null,
    ): ReaderWork? = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val displayName = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "document.txt"

        val mime = fallbackMime ?: runCatching { resolver.getType(uri) }.getOrNull()
        val format = DocumentFormat.fromFileNameOrMime(displayName, mime)
        val ext = displayName.substringAfterLast('.', format.extensions.first()).lowercase()
        val localName = "book_${UUID.randomUUID()}.$ext"
        val target = File(booksDir, localName)

        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            } ?: error("Cannot open URI")
        }.isSuccess
        if (!copied || !target.exists() || target.length() == 0L) {
            runCatching { target.delete() }
            return@withContext null
        }

        val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
        var author = ""
        var title = cleanTitle
        var totalUnits = 1
        runCatching {
            when (format) {
                DocumentFormat.EPUB -> {
                    val parsed = EpubParser.parseEpubFile(target, cleanTitle)
                    title = parsed.title.ifBlank { cleanTitle }
                    author = parsed.author
                    totalUnits = parsed.chapters.size.coerceAtLeast(1)
                }
                DocumentFormat.PDF -> {
                    totalUnits = PdfAndCbzLoader.countPdfPages(target).coerceAtLeast(1)
                }
                DocumentFormat.CBZ -> {
                    totalUnits = PdfAndCbzLoader.listCbzImageNames(target).size.coerceAtLeast(1)
                }
                DocumentFormat.TXT, DocumentFormat.MARKDOWN -> {
                    val parsed = EpubParser.parsePlainText(
                        target.readText(Charsets.UTF_8),
                        cleanTitle,
                        isMarkdown = format == DocumentFormat.MARKDOWN,
                    )
                    totalUnits = parsed.chapters.size.coerceAtLeast(1)
                }
            }
        }

        val workId = UUID.randomUUID().toString()
        val coverFile = CoverImageLoader.generateLocalCover(appContext, target, format, workId)
        val type = when (format) {
            DocumentFormat.CBZ -> LibraryItemType.LOCAL_COMIC
            DocumentFormat.PDF -> LibraryItemType.LOCAL_PDF
            else -> LibraryItemType.LOCAL_BOOK
        }
        val work = ReaderWork(
            id = workId,
            type = type,
            title = title,
            author = author,
            format = format,
            localFileName = localName,
            localCoverFile = coverFile,
            sizeBytes = target.length(),
            totalUnits = totalUnits,
            currentUnit = 0,
            inLibrary = true,
            shelfIds = listOfNotNull(targetShelfId),
            lastOpenedMillis = System.currentTimeMillis(),
        )
        val current = _database.value
        save(current.copy(works = listOf(work) + current.works))
        work
    }

    suspend fun importOpdsFile(
        title: String,
        author: String,
        coverUrl: String?,
        downloadUrl: String,
        mime: String,
        targetShelfId: String? = null,
    ): ReaderWork? = withContext(Dispatchers.IO) {
        runCatching {
            val client = Injekt.get<NetworkHelper>().client
            val ext = when {
                mime.contains("epub") || downloadUrl.endsWith(".epub", true) -> "epub"
                mime.contains("cbz") || downloadUrl.endsWith(".cbz", true) -> "cbz"
                else -> "pdf"
            }
            val localName = "opds_${UUID.randomUUID()}.$ext"
            val target = File(booksDir, localName)
            client.newCall(Request.Builder().url(downloadUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                target.outputStream().use { out -> resp.body.byteStream().copyTo(out) }
            }
            val fmt = DocumentFormat.fromFileNameOrMime(localName, mime)
            val workId = UUID.randomUUID().toString()
            val coverFile = CoverImageLoader.generateLocalCover(appContext, target, fmt, workId)
            val work = ReaderWork(
                id = workId,
                type = LibraryItemType.OPDS_BOOK,
                title = title,
                author = author,
                coverUrl = coverUrl,
                localCoverFile = coverFile,
                format = fmt,
                localFileName = localName,
                sizeBytes = target.length(),
                shelfIds = listOfNotNull(targetShelfId),
                inLibrary = true,
            )
            val current = _database.value
            save(current.copy(works = listOf(work) + current.works))
            work
        }.getOrNull()
    }

    // ---- Shelves CRUD ----
    fun createShelf(name: String): ReaderShelf {
        val clean = name.trim().ifBlank { "Shelf" }
        val current = _database.value
        val shelf = ReaderShelf(name = clean, order = current.shelves.size)
        save(current.copy(shelves = current.shelves + shelf))
        return shelf
    }

    fun renameShelf(shelfId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val current = _database.value
        save(current.copy(shelves = current.shelves.map { if (it.id == shelfId) it.copy(name = clean) else it }))
    }

    fun deleteShelf(shelfId: String) {
        val current = _database.value
        save(
            current.copy(
                shelves = current.shelves.filterNot { it.id == shelfId },
                works = current.works.map { w -> w.copy(shelfIds = w.shelfIds.filterNot { it == shelfId }) },
            ),
        )
    }

    fun updateWorkShelves(workId: String, shelfIds: List<String>) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { if (it.id == workId) it.copy(shelfIds = shelfIds.distinct()) else it },
            ),
        )
    }

    fun toggleWorkInShelf(workId: String, shelfId: String) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id != workId) w
                    else {
                        val next = if (shelfId in w.shelfIds) w.shelfIds - shelfId else w.shelfIds + shelfId
                        w.copy(shelfIds = next)
                    }
                },
            ),
        )
    }

    // ---- Works & Reading state ----
    fun upsertWork(work: ReaderWork) {
        val current = _database.value
        val exists = current.works.any { it.id == work.id || (work.sourceId != 0L && it.sourceId == work.sourceId && it.remoteUrl == work.remoteUrl) }
        val next = if (exists) {
            current.works.map { existing ->
                if (existing.id == work.id || (work.sourceId != 0L && existing.sourceId == work.sourceId && existing.remoteUrl == work.remoteUrl)) {
                    work.copy(id = existing.id)
                } else existing
            }
        } else {
            listOf(work) + current.works
        }
        save(current.copy(works = next))
    }

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        val current = _database.value
        save(current.copy(settings = transform(current.settings)))
    }

    fun updateProgress(workId: String, currentUnit: Int, totalUnits: Int? = null) {
        val now = System.currentTimeMillis()
        val current = _database.value
        val target = current.works.firstOrNull { it.id == workId } ?: return
        val nextHistory = listOf(
            ReaderHistoryEntry(
                workId = workId,
                chapterUrl = "unit:$currentUnit",
                chapterName = "#${currentUnit + 1}",
                lastReadMillis = now,
            ),
        ) + current.history.filterNot { it.workId == workId }
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id == workId) {
                        val safeTotal = (totalUnits ?: w.totalUnits).coerceAtLeast(1)
                        w.copy(
                            totalUnits = safeTotal,
                            currentUnit = currentUnit.coerceIn(0, safeTotal - 1),
                            lastOpenedMillis = now,
                        )
                    } else w
                },
                history = nextHistory.take(500),
            ),
        )
        if (target.title.isNotEmpty()) {
            // noop - widget refresh is called by UI
        }
    }

    fun updateChapterProgress(
        workId: String,
        chapterUrl: String,
        lastPageRead: Int,
        totalPages: Int,
        markRead: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val current = _database.value
        var chapterLabel = chapterUrl.substringAfterLast('/')
        val nextWorks = current.works.map { w ->
            if (w.id != workId) return@map w
            val nextChapters = w.chapters.map { ch ->
                if (ch.url == chapterUrl) {
                    chapterLabel = ch.name.ifBlank { chapterLabel }
                    ch.copy(
                        lastPageRead = lastPageRead.coerceAtLeast(0),
                        totalPages = totalPages.coerceAtLeast(ch.totalPages),
                        read = ch.read || markRead,
                    )
                } else ch
            }
            w.copy(chapters = nextChapters, lastOpenedMillis = now)
        }
        val nextHistory = listOf(
            ReaderHistoryEntry(
                workId = workId,
                chapterUrl = chapterUrl,
                chapterName = chapterLabel,
                lastReadMillis = now,
            ),
        ) + current.history.filterNot { it.workId == workId && it.chapterUrl == chapterUrl }
        save(current.copy(works = nextWorks, history = nextHistory.take(500)))
    }

    fun setChapterRead(workId: String, chapterUrl: String, read: Boolean) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id != workId) w
                    else w.copy(chapters = w.chapters.map { if (it.url == chapterUrl) it.copy(read = read) else it })
                },
            ),
        )
    }

    fun toggleChapterBookmark(workId: String, chapterUrl: String) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id != workId) w
                    else w.copy(chapters = w.chapters.map { if (it.url == chapterUrl) it.copy(bookmarked = !it.bookmarked) else it })
                },
            ),
        )
    }

    fun markChapterDownloaded(workId: String, chapterUrl: String, downloaded: Boolean) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id != workId) w
                    else w.copy(chapters = w.chapters.map { if (it.url == chapterUrl) it.copy(downloaded = downloaded) else it })
                },
            ),
        )
    }

    fun setWorkReadingMode(workId: String, mode: MangaReadingMode) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { if (it.id == workId) it.copy(preferredReadingMode = mode) else it },
            ),
        )
    }

    fun toggleFavorite(workId: String) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { if (it.id == workId) it.copy(isFavorite = !it.isFavorite) else it },
            ),
        )
    }

    fun addBookmark(workId: String, positionIndex: Int, label: String) {
        val current = _database.value
        save(
            current.copy(
                works = current.works.map { w ->
                    if (w.id == workId) {
                        val bm = ReaderBookmark(positionIndex = positionIndex, label = label)
                        w.copy(bookmarks = (w.bookmarks + bm).sortedBy { it.positionIndex })
                    } else w
                },
            ),
        )
    }

    fun removeWork(workId: String) {
        val current = _database.value
        current.works.firstOrNull { it.id == workId }?.let { w ->
            if (w.localFileName.isNotBlank()) runCatching { fileFor(w).delete() }
        }
        save(
            current.copy(
                works = current.works.filterNot { it.id == workId },
                history = current.history.filterNot { it.workId == workId },
            ),
        )
    }

    // ---- Repos & OPDS ----
    suspend fun addAndSyncExtensionRepo(rawUrl: String): Result<ExtensionRepo> = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim().trimEnd('/')
        val candidates = if (clean.endsWith(".pb", true) || clean.endsWith(".json", true)) {
            listOf(clean)
        } else {
            listOf("$clean/index.pb", "$clean/index.min.json", clean)
        }
        runCatching {
            val client = Injekt.get<NetworkHelper>().client
            var parsed: ExtensionRepo? = null
            var lastError: Throwable? = null
            for (candidate in candidates) {
                val res = runCatching {
                    val resp = client.newCall(Request.Builder().url(candidate).build()).execute()
                    val bytes = resp.use {
                        if (!it.isSuccessful) error("HTTP ${it.code}")
                        it.body.bytes()
                    }
                    ExtensionRepoCodec.parseRepoIndex(candidate, bytes) ?: error("Invalid repo index")
                }
                res.onSuccess { parsed = it }
                res.onFailure { lastError = it }
                if (parsed != null) break
            }
            val finalRepo = parsed ?: throw (lastError ?: IllegalStateException("Invalid repo index"))
            val current = _database.value
            val updated = current.extensionRepos.filterNot {
                it.baseUrl.trimEnd('/') == clean || it.baseUrl == finalRepo.baseUrl
            } + finalRepo
            save(current.copy(extensionRepos = updated))
            finalRepo
        }
    }

    suspend fun resolveMissingExtensions(
        missingSourceIds: Set<Long> = emptySet(),
        missingSourceNames: List<String> = emptyList(),
        syncAllRepos: Boolean = true,
    ): List<RepoExtensionInfo> = withContext(Dispatchers.IO) {
        val initialDb = _database.value
        val reposToSync = if (syncAllRepos) {
            initialDb.extensionRepos
        } else {
            initialDb.extensionRepos.filter { it.cachedExtensions.isEmpty() }
        }
        reposToSync.forEach { repo ->
            runCatching { addAndSyncExtensionRepo(repo.baseUrl) }
        }

        val freshDb = _database.value
        val installedSources = extensionLoader.allSources()
        val installedSourceIds = installedSources.map { it.id }.toSet()
        val installedPkgs = extensionLoader.installed.value.map { it.pkgName }.toSet()

        val targetIds = if (missingSourceIds.isNotEmpty()) {
            missingSourceIds.filterNot { it in installedSourceIds }.toSet()
        } else {
            (freshDb.works.asSequence()
                .filter { it.type == LibraryItemType.EXTENSION_MANGA && it.sourceId != 0L }
                .map { it.sourceId } + freshDb.knownSources.keys.asSequence())
                .filterNot { it in installedSourceIds }
                .toSet()
        }
        val targetNamesLower = if (missingSourceNames.isNotEmpty()) {
            missingSourceNames.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        } else {
            targetIds.mapNotNull { freshDb.knownSources[it]?.trim()?.lowercase() }
                .filter { it.isNotEmpty() }
                .toSet()
        }

        if (targetIds.isEmpty() && targetNamesLower.isEmpty()) return@withContext emptyList()

        val allIndexed = freshDb.extensionRepos.flatMap { it.cachedExtensions }
        val byPkg = LinkedHashMap<String, RepoExtensionInfo>()
        allIndexed.forEach { ext ->
            if (ext.pkgName in installedPkgs) return@forEach
            val matchById = ext.sources.any { it.id in targetIds }
            val matchByName = !matchById && targetNamesLower.isNotEmpty() && (
                ext.sources.any { it.name.trim().lowercase() in targetNamesLower } ||
                    ext.name.trim().lowercase() in targetNamesLower
                )
            if (matchById || matchByName) {
                val existing = byPkg[ext.pkgName]
                if (existing == null || ext.versionCode > existing.versionCode) {
                    byPkg[ext.pkgName] = ext
                }
            }
        }
        byPkg.values.sortedBy { it.name.lowercase() }
    }

    fun removeExtensionRepo(baseUrl: String) {
        val current = _database.value
        save(current.copy(extensionRepos = current.extensionRepos.filterNot { it.baseUrl == baseUrl }))
    }

    fun addOpdsFeed(name: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val current = _database.value
        val feed = OpdsFeedConfig(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { cleanUrl.substringAfter("://").substringBefore('/') },
            url = cleanUrl,
        )
        save(current.copy(opdsFeeds = current.opdsFeeds.filterNot { it.url == cleanUrl } + feed))
    }

    fun removeOpdsFeed(id: String) {
        val current = _database.value
        save(current.copy(opdsFeeds = current.opdsFeeds.filterNot { it.id == id }))
    }

    // ---- Komikku `.tachibk` Backup Import / Export ----
    suspend fun importKomikkuBackup(rawBytes: ByteArray): KomikkuImportSummary = withContext(Dispatchers.IO) {
        val decoded = KomikkuBackupCodec.decode(rawBytes)
        val current = _database.value

        // 1) Merge repos
        val repoMap = LinkedHashMap<String, ExtensionRepo>()
        current.extensionRepos.forEach { repoMap[it.baseUrl] = it }
        var reposAdded = 0
        decoded.extensionRepos.forEach { br ->
            if (!repoMap.containsKey(br.baseUrl)) {
                repoMap[br.baseUrl] = KomikkuBackupCodec.toExtensionRepo(br)
                reposAdded++
            }
        }

        // 2) Merge known sources
        val sourceMap = LinkedHashMap<Long, String>()
        sourceMap.putAll(current.knownSources)
        decoded.sources.forEach { src ->
            if (src.name.isNotBlank()) sourceMap[src.sourceId] = src.name
        }

        // 3) Merge categories -> Named Shelves
        val shelves = current.shelves.toMutableList()
        val orderToShelfId = mutableMapOf<Long, String>()
        var shelvesAdded = 0
        decoded.categories.forEach { cat ->
            val existing = shelves.firstOrNull {
                it.name.equals(cat.name, ignoreCase = true) || (it.komikkuOrder != null && it.komikkuOrder == cat.order)
            }
            if (existing != null) {
                orderToShelfId[cat.order] = existing.id
            } else {
                val created = ReaderShelf(
                    name = cat.name,
                    order = shelves.size,
                    komikkuOrder = cat.order,
                )
                shelves += created
                orderToShelfId[cat.order] = created.id
                shelvesAdded++
            }
        }

        // 4) Merge manga + chapters + history
        val works = current.works.toMutableList()
        val history = current.history.toMutableList()
        var worksAdded = 0
        var worksUpdated = 0
        var historyAdded = 0

        decoded.mangas.forEach { bm ->
            val sName = sourceMap[bm.sourceId].orEmpty()
            val mappedShelves = bm.categories.mapNotNull { orderToShelfId[it] }.distinct()
            val chapters = bm.chapters.map { ch ->
                ReaderChapter(
                    url = ch.url,
                    name = ch.name,
                    scanlator = ch.scanlator,
                    chapterNumber = ch.chapterNumber,
                    dateUpload = ch.dateUpload,
                    read = ch.read,
                    bookmarked = ch.bookmark,
                    lastPageRead = ch.lastPageRead,
                    sourceOrder = ch.sourceOrder,
                )
            }
            val latestHist = bm.history.maxOfOrNull { it.lastRead } ?: bm.dateAdded
            val existingIdx = works.indexOfFirst { it.sourceId == bm.sourceId && it.remoteUrl == bm.url }
            val workId = if (existingIdx >= 0) {
                val ex = works[existingIdx]
                val mergedChapters = mergeChapters(ex.chapters, chapters)
                works[existingIdx] = ex.copy(
                    title = bm.title.ifBlank { ex.title },
                    author = bm.author.ifBlank { ex.author },
                    artist = bm.artist.ifBlank { ex.artist },
                    description = bm.description.ifBlank { ex.description },
                    genres = bm.genres.ifEmpty { ex.genres },
                    status = if (bm.status != 0) bm.status else ex.status,
                    coverUrl = bm.thumbnailUrl.ifBlank { ex.coverUrl },
                    sourceName = sName.ifBlank { ex.sourceName },
                    shelfIds = (ex.shelfIds + mappedShelves).distinct(),
                    isFavorite = ex.isFavorite || bm.favorite,
                    inLibrary = true,
                    lastOpenedMillis = maxOf(ex.lastOpenedMillis, latestHist),
                    chapters = mergedChapters,
                    notes = bm.notes.ifBlank { ex.notes },
                )
                worksUpdated++
                ex.id
            } else {
                val created = ReaderWork(
                    type = LibraryItemType.EXTENSION_MANGA,
                    title = bm.title,
                    author = bm.author,
                    artist = bm.artist,
                    description = bm.description,
                    genres = bm.genres,
                    status = bm.status,
                    coverUrl = bm.thumbnailUrl.ifBlank { null },
                    sourceId = bm.sourceId,
                    sourceName = sName,
                    remoteUrl = bm.url,
                    isFavorite = bm.favorite,
                    inLibrary = true,
                    shelfIds = mappedShelves,
                    dateAddedMillis = if (bm.dateAdded > 0L) bm.dateAdded else System.currentTimeMillis(),
                    lastOpenedMillis = latestHist,
                    chapters = chapters,
                    notes = bm.notes,
                )
                works += created
                worksAdded++
                created.id
            }

            bm.history.forEach { h ->
                if (h.lastRead > 0L && history.none { it.workId == workId && it.chapterUrl == h.url }) {
                    val chName = bm.chapters.firstOrNull { it.url == h.url }?.name ?: h.url.substringAfterLast('/')
                    history += ReaderHistoryEntry(
                        workId = workId,
                        chapterUrl = h.url,
                        chapterName = chName,
                        lastReadMillis = h.lastRead,
                        readDurationMillis = h.readDuration,
                    )
                    historyAdded++
                }
            }
        }

        val installedSourceIds = extensionLoader.allSources().map { it.id }.toSet()
        val missingSourceIds = (
            decoded.sources.asSequence().map { it.sourceId } +
                decoded.mangas.asSequence().map { it.sourceId }
            )
            .filter { it != 0L && it !in installedSourceIds }
            .toSet()
        val missingSources = decoded.sources
            .filter { it.sourceId !in installedSourceIds && it.name.isNotBlank() }
            .map { it.name }
            .distinct()

        val nextDb = current.copy(
            works = works,
            shelves = shelves,
            history = history.sortedByDescending { it.lastReadMillis }.take(500),
            extensionRepos = repoMap.values.toList(),
            knownSources = sourceMap,
        )
        save(nextDb)
        KomikkuImportSummary(
            worksAdded = worksAdded,
            worksUpdated = worksUpdated,
            shelvesAdded = shelvesAdded,
            reposAdded = reposAdded,
            historyAdded = historyAdded,
            missingSourceNames = missingSources,
            missingSourceIds = missingSourceIds,
            repoUrls = repoMap.keys.toList(),
        )
    }

    fun exportKomikkuBackup(): ByteArray {
        val db = _database.value
        val shelfOrderById = db.shelves.mapIndexed { idx, s -> s.id to (s.komikkuOrder ?: idx.toLong()) }.toMap()
        val categories = db.shelves.mapIndexed { idx, s ->
            KomikkuBackupCategory(
                name = s.name,
                order = s.komikkuOrder ?: idx.toLong(),
                id = (idx + 1).toLong(),
            )
        }
        val mangas = db.works
            .filter { it.type == LibraryItemType.EXTENSION_MANGA && it.remoteUrl.isNotBlank() }
            .map { w ->
                val wHist = db.history.filter { it.workId == w.id }.map { h ->
                    KomikkuBackupHistory(url = h.chapterUrl, lastRead = h.lastReadMillis, readDuration = h.readDurationMillis)
                }
                KomikkuBackupManga(
                    sourceId = w.sourceId,
                    url = w.remoteUrl,
                    title = w.title,
                    artist = w.artist,
                    author = w.author,
                    description = w.description,
                    genres = w.genres,
                    status = w.status,
                    thumbnailUrl = w.coverUrl.orEmpty(),
                    dateAdded = w.dateAddedMillis,
                    chapters = w.chapters.map { ch ->
                        KomikkuBackupChapter(
                            url = ch.url,
                            name = ch.name,
                            scanlator = ch.scanlator,
                            read = ch.read,
                            bookmark = ch.bookmarked,
                            lastPageRead = ch.lastPageRead,
                            dateUpload = ch.dateUpload,
                            chapterNumber = ch.chapterNumber,
                            sourceOrder = ch.sourceOrder,
                        )
                    },
                    categories = w.shelfIds.mapNotNull { shelfOrderById[it] },
                    favorite = w.inLibrary,
                    history = wHist,
                    notes = w.notes,
                )
            }
        val sources = db.knownSources.entries.map { (id, name) -> KomikkuBackupSource(name = name, sourceId = id) }
        val repos = db.extensionRepos.map { r ->
            KomikkuBackupRepo(
                baseUrl = r.baseUrl,
                name = r.name,
                shortName = r.shortName,
                website = r.website,
                signingKeyFingerprint = r.signingKeyFingerprint,
            )
        }
        return KomikkuBackupCodec.encode(
            KomikkuBackupData(
                mangas = mangas,
                categories = categories,
                sources = sources,
                extensionRepos = repos,
            ),
        )
    }

    private fun mergeChapters(existing: List<ReaderChapter>, incoming: List<ReaderChapter>): List<ReaderChapter> {
        val map = LinkedHashMap<String, ReaderChapter>()
        existing.forEach { map[it.url] = it }
        incoming.forEach { inc ->
            val ex = map[inc.url]
            map[inc.url] = if (ex == null) inc else inc.copy(
                read = ex.read || inc.read,
                bookmarked = ex.bookmarked || inc.bookmarked,
                lastPageRead = maxOf(ex.lastPageRead, inc.lastPageRead),
                downloaded = ex.downloaded || inc.downloaded,
            )
        }
        return map.values.toList()
    }

    fun exportLibraryJson(): String = ReaderJsonCodec.encode(_database.value)

    fun importLibraryJson(raw: String): Boolean {
        val decoded = ReaderJsonCodec.decode(raw) ?: return false
        save(decoded)
        return true
    }

    companion object {
        @Volatile
        private var instance: ReaderRepository? = null

        fun getInstance(context: Context): ReaderRepository =
            instance ?: synchronized(this) {
                instance ?: ReaderRepository(context).also { instance = it }
            }
    }
}
