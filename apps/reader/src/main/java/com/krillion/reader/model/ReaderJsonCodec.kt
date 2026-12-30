package com.krillion.reader.model

import com.krillion.core.common.KrillionJson
import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.extensions.OpdsFeedConfig
import com.krillion.reader.extensions.RepoExtensionInfo
import com.krillion.reader.extensions.RepoSourceInfo

object ReaderJsonCodec {
    private const val MAX_HISTORY_ENTRIES = 10_000

    fun encode(db: ReaderDatabase): String {
        val uniqueShelves = db.shelves.distinctBy { it.id }
        val uniqueWorks = db.works.distinctBy { it.id }
        val uniqueHistory = db.history.distinctBy { it.id }.take(MAX_HISTORY_ENTRIES)

        val sb = StringBuilder(4096)
        sb.append("{\"app\":\"krillion-reader\",\"schema\":3,\"settings\":{")
        sb.append("\"themeMode\":"); KrillionJson.appendQuoted(sb, db.settings.themeMode.name)
        sb.append(",\"fontFamily\":"); KrillionJson.appendQuoted(sb, db.settings.fontFamily.name)
        sb.append(",\"fontSizeSp\":").append(db.settings.fontSizeSp)
        sb.append(",\"lineHeightMultiplier\":").append(db.settings.lineHeightMultiplier)
        sb.append(",\"marginDp\":").append(db.settings.marginDp)
        sb.append(",\"displayMode\":"); KrillionJson.appendQuoted(sb, db.settings.displayMode.name)
        sb.append(",\"gridColumns\":").append(db.settings.gridColumns)
        sb.append(",\"sortOrder\":"); KrillionJson.appendQuoted(sb, db.settings.sortOrder.name)
        sb.append(",\"defaultMangaReadingMode\":"); KrillionJson.appendQuoted(sb, db.settings.defaultMangaReadingMode.name)
        sb.append(",\"volumeKeyNavigation\":").append(db.settings.volumeKeyNavigation)
        sb.append(",\"showNsfwExtensions\":").append(db.settings.showNsfwExtensions)
        sb.append("},\"shelves\":[")
        uniqueShelves.forEachIndexed { idx, s ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, s.id)
            sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, s.name)
            sb.append(",\"order\":").append(s.order)
            if (s.komikkuOrder != null) sb.append(",\"komikkuOrder\":").append(s.komikkuOrder)
            if (s.komikkuId != null) sb.append(",\"komikkuId\":").append(s.komikkuId)
            if (s.komikkuFlags != 64L) sb.append(",\"komikkuFlags\":").append(s.komikkuFlags)
            if (s.displayModeOverride != null) {
                sb.append(",\"displayModeOverride\":"); KrillionJson.appendQuoted(sb, s.displayModeOverride.name)
            }
            sb.append('}')
        }
        sb.append("],\"knownSources\":{")
        db.knownSources.entries.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(',')
            KrillionJson.appendQuoted(sb, k.toString())
            sb.append(':')
            KrillionJson.appendQuoted(sb, v)
        }
        sb.append("},\"extensionRepos\":[")
        db.extensionRepos.forEachIndexed { idx, r ->
            if (idx > 0) sb.append(',')
            sb.append("{\"baseUrl\":"); KrillionJson.appendQuoted(sb, r.baseUrl)
            sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, r.name)
            sb.append(",\"shortName\":"); KrillionJson.appendQuoted(sb, r.shortName)
            sb.append(",\"website\":"); KrillionJson.appendQuoted(sb, r.website)
            sb.append(",\"fingerprint\":"); KrillionJson.appendQuoted(sb, r.signingKeyFingerprint)
            sb.append(",\"lastSynced\":").append(r.lastSyncedMillis)
            sb.append(",\"extensions\":[")
            r.cachedExtensions.forEachIndexed { eIdx, e ->
                if (eIdx > 0) sb.append(',')
                sb.append("{\"name\":"); KrillionJson.appendQuoted(sb, e.name)
                sb.append(",\"pkg\":"); KrillionJson.appendQuoted(sb, e.pkgName)
                sb.append(",\"apkUrl\":"); KrillionJson.appendQuoted(sb, e.apkUrl)
                sb.append(",\"iconUrl\":"); KrillionJson.appendQuoted(sb, e.iconUrl)
                sb.append(",\"lib\":"); KrillionJson.appendQuoted(sb, e.libVersion)
                sb.append(",\"code\":").append(e.versionCode)
                sb.append(",\"ver\":"); KrillionJson.appendQuoted(sb, e.versionName)
                sb.append(",\"cw\":").append(e.contentWarning)
                sb.append(",\"fp\":"); KrillionJson.appendQuoted(sb, e.repoFingerprint)
                sb.append(",\"sources\":[")
                e.sources.forEachIndexed { sIdx, src ->
                    if (sIdx > 0) sb.append(',')
                    sb.append("{\"id\":").append(src.id)
                    sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, src.name)
                    sb.append(",\"lang\":"); KrillionJson.appendQuoted(sb, src.lang)
                    sb.append(",\"url\":"); KrillionJson.appendQuoted(sb, src.baseUrl)
                    sb.append('}')
                }
                sb.append("]}")
            }
            sb.append("]}")
        }
        sb.append("],\"opdsFeeds\":[")
        db.opdsFeeds.forEachIndexed { idx, f ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, f.id)
            sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, f.name)
            sb.append(",\"url\":"); KrillionJson.appendQuoted(sb, f.url)
            sb.append('}')
        }
        sb.append("],\"history\":[")
        uniqueHistory.forEachIndexed { idx, h ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, h.id)
            sb.append(",\"workId\":"); KrillionJson.appendQuoted(sb, h.workId)
            sb.append(",\"url\":"); KrillionJson.appendQuoted(sb, h.chapterUrl)
            sb.append(",\"name\":"); KrillionJson.appendQuoted(sb, h.chapterName)
            sb.append(",\"lastRead\":").append(h.lastReadMillis)
            sb.append(",\"dur\":").append(h.readDurationMillis)
            sb.append('}')
        }
        sb.append("],\"works\":[")
        uniqueWorks.forEachIndexed { idx, w ->
            if (idx > 0) sb.append(',')
            sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, w.id)
            sb.append(",\"type\":"); KrillionJson.appendQuoted(sb, w.type.name)
            sb.append(",\"title\":"); KrillionJson.appendQuoted(sb, w.title)
            sb.append(",\"author\":"); KrillionJson.appendQuoted(sb, w.author)
            sb.append(",\"artist\":"); KrillionJson.appendQuoted(sb, w.artist)
            sb.append(",\"description\":"); KrillionJson.appendQuoted(sb, w.description)
            sb.append(",\"genres\":[")
            w.genres.forEachIndexed { gIdx, g ->
                if (gIdx > 0) sb.append(',')
                KrillionJson.appendQuoted(sb, g)
            }
            sb.append("],\"status\":").append(w.status)
            if (w.coverUrl != null) { sb.append(",\"coverUrl\":"); KrillionJson.appendQuoted(sb, w.coverUrl) }
            if (w.localCoverFile != null) { sb.append(",\"localCoverFile\":"); KrillionJson.appendQuoted(sb, w.localCoverFile) }
            sb.append(",\"sourceId\":").append(w.sourceId)
            sb.append(",\"sourceName\":"); KrillionJson.appendQuoted(sb, w.sourceName)
            sb.append(",\"remoteUrl\":"); KrillionJson.appendQuoted(sb, w.remoteUrl)
            if (w.format != null) { sb.append(",\"format\":"); KrillionJson.appendQuoted(sb, w.format.name) }
            sb.append(",\"localFileName\":"); KrillionJson.appendQuoted(sb, w.localFileName)
            sb.append(",\"sizeBytes\":").append(w.sizeBytes)
            sb.append(",\"totalUnits\":").append(w.totalUnits)
            sb.append(",\"currentUnit\":").append(w.currentUnit)
            sb.append(",\"isFavorite\":").append(w.isFavorite)
            sb.append(",\"inLibrary\":").append(w.inLibrary)
            sb.append(",\"shelfIds\":[")
            w.shelfIds.forEachIndexed { sIdx, sid ->
                if (sIdx > 0) sb.append(',')
                KrillionJson.appendQuoted(sb, sid)
            }
            sb.append("]")
            if (w.preferredReadingMode != null) {
                sb.append(",\"readingMode\":"); KrillionJson.appendQuoted(sb, w.preferredReadingMode.name)
            }
            sb.append(",\"dateAdded\":").append(w.dateAddedMillis)
            sb.append(",\"lastOpened\":").append(w.lastOpenedMillis)
            sb.append(",\"notes\":"); KrillionJson.appendQuoted(sb, w.notes)
            if (w.viewerFlags != 0) sb.append(",\"viewerFlags\":").append(w.viewerFlags)
            if (w.chapterFlags != 0) sb.append(",\"chapterFlags\":").append(w.chapterFlags)
            if (w.lastModifiedAtSec != 0L) sb.append(",\"lastModifiedAtSec\":").append(w.lastModifiedAtSec)
            if (w.favoriteModifiedAtSec != 0L) sb.append(",\"favoriteModifiedAtSec\":").append(w.favoriteModifiedAtSec)
            if (w.version != 0L) sb.append(",\"version\":").append(w.version)
            if (w.initialized) sb.append(",\"initialized\":true")
            sb.append(",\"chapters\":[")
            w.chapters.forEachIndexed { cIdx, ch ->
                if (cIdx > 0) sb.append(',')
                sb.append("{\"u\":"); KrillionJson.appendQuoted(sb, ch.url)
                sb.append(",\"n\":"); KrillionJson.appendQuoted(sb, ch.name)
                if (ch.scanlator.isNotEmpty()) { sb.append(",\"s\":"); KrillionJson.appendQuoted(sb, ch.scanlator) }
                sb.append(",\"cn\":").append(if (ch.chapterNumber.isFinite()) ch.chapterNumber else -1f)
                if (ch.dateFetch != 0L) sb.append(",\"df\":").append(ch.dateFetch)
                if (ch.dateUpload != 0L) sb.append(",\"du\":").append(ch.dateUpload)
                if (ch.read) sb.append(",\"r\":true")
                if (ch.bookmarked) sb.append(",\"b\":true")
                if (ch.lastPageRead != 0) sb.append(",\"lp\":").append(ch.lastPageRead)
                if (ch.totalPages != 0) sb.append(",\"tp\":").append(ch.totalPages)
                if (ch.downloaded) sb.append(",\"dl\":true")
                if (ch.sourceOrder != 0) sb.append(",\"so\":").append(ch.sourceOrder)
                if (ch.lastModifiedAt != 0L) sb.append(",\"lm\":").append(ch.lastModifiedAt)
                sb.append('}')
            }
            sb.append("],\"bookmarks\":[")
            w.bookmarks.forEachIndexed { bIdx, bm ->
                if (bIdx > 0) sb.append(',')
                sb.append("{\"id\":"); KrillionJson.appendQuoted(sb, bm.id)
                sb.append(",\"positionIndex\":").append(bm.positionIndex)
                sb.append(",\"label\":"); KrillionJson.appendQuoted(sb, bm.label)
                sb.append(",\"createdAtMillis\":").append(bm.createdAtMillis)
                sb.append('}')
            }
            sb.append("]}")
        }
        sb.append("]}")
        return sb.toString()
    }

    fun decode(rawJson: String): ReaderDatabase? {
        val cleaned = rawJson.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return null
        val root = runCatching { KrillionJson.parseObject(cleaned) }.getOrNull() ?: return null
        val appTag = root["app"] as? String
        if (appTag != null && appTag != "krillion-reader") return null
        val hasReaderMarker = root.containsKey("schema") ||
            root.containsKey("works") ||
            root.containsKey("books") ||
            root.containsKey("shelves") ||
            root.containsKey("extensionRepos")
        if (!hasReaderMarker) return null
        val sm = root["settings"] as? Map<*, *>
        val settings = ReaderSettings(
            themeMode = ReaderThemeMode.entries.firstOrNull { it.name == sm?.get("themeMode") as? String }
                ?: ReaderThemeMode.AMOLED,
            fontFamily = ReaderFontFamily.entries.firstOrNull { it.name == sm?.get("fontFamily") as? String }
                ?: ReaderFontFamily.SERIF,
            fontSizeSp = ((sm?.get("fontSizeSp") as? Number)?.toInt() ?: 18).coerceIn(12, 32),
            lineHeightMultiplier = ((sm?.get("lineHeightMultiplier") as? Number)?.toFloat() ?: 1.55f).coerceIn(1.1f, 2.2f),
            marginDp = ((sm?.get("marginDp") as? Number)?.toInt() ?: 20).coerceIn(8, 48),
            displayMode = LibraryDisplayMode.entries.firstOrNull { it.name == sm?.get("displayMode") as? String }
                ?: LibraryDisplayMode.COMFORTABLE_GRID,
            gridColumns = ((sm?.get("gridColumns") as? Number)?.toInt() ?: 3).coerceIn(2, 5),
            sortOrder = LibrarySortOrder.entries.firstOrNull { it.name == sm?.get("sortOrder") as? String }
                ?: LibrarySortOrder.LAST_READ,
            defaultMangaReadingMode = MangaReadingMode.entries.firstOrNull {
                it.name == sm?.get("defaultMangaReadingMode") as? String
            } ?: MangaReadingMode.RTL,
            volumeKeyNavigation = sm?.get("volumeKeyNavigation") as? Boolean ?: true,
            showNsfwExtensions = sm?.get("showNsfwExtensions") as? Boolean ?: false,
        )

        val shelves = (root["shelves"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ReaderShelf(
                id = id,
                name = name,
                order = (m["order"] as? Number)?.toInt() ?: 0,
                komikkuOrder = (m["komikkuOrder"] as? Number)?.toLong(),
                komikkuId = (m["komikkuId"] as? Number)?.toLong(),
                komikkuFlags = (m["komikkuFlags"] as? Number)?.toLong() ?: 64L,
                displayModeOverride = LibraryDisplayMode.entries.firstOrNull {
                    it.name == m["displayModeOverride"] as? String
                },
            )
        }.orEmpty().distinctBy { it.id }

        val knownSources = LinkedHashMap<Long, String>()
        (root["knownSources"] as? Map<*, *>)?.forEach { (k, v) ->
            val sid = k?.toString()?.toLongOrNull() ?: return@forEach
            val sname = v as? String ?: return@forEach
            knownSources[sid] = sname
        }

        val repos = (root["extensionRepos"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val baseUrl = m["baseUrl"] as? String ?: return@mapNotNull null
            val cached = (m["extensions"] as? List<*>)?.mapNotNull { eItem ->
                val em = eItem as? Map<*, *> ?: return@mapNotNull null
                val sources = (em["sources"] as? List<*>)?.mapNotNull { sItem ->
                    val stm = sItem as? Map<*, *> ?: return@mapNotNull null
                    val sid = (stm["id"] as? Number)?.toLong() ?: return@mapNotNull null
                    RepoSourceInfo(
                        id = sid,
                        name = (stm["name"] as? String).orEmpty(),
                        lang = (stm["lang"] as? String).orEmpty(),
                        baseUrl = (stm["url"] as? String).orEmpty(),
                    )
                }.orEmpty()
                RepoExtensionInfo(
                    name = (em["name"] as? String).orEmpty(),
                    pkgName = (em["pkg"] as? String).orEmpty(),
                    apkUrl = (em["apkUrl"] as? String).orEmpty(),
                    iconUrl = (em["iconUrl"] as? String).orEmpty(),
                    libVersion = (em["lib"] as? String).orEmpty().ifBlank { "1.6" },
                    versionCode = (em["code"] as? Number)?.toLong() ?: 0L,
                    versionName = (em["ver"] as? String).orEmpty(),
                    contentWarning = (em["cw"] as? Number)?.toInt() ?: 0,
                    repoFingerprint = (em["fp"] as? String).orEmpty(),
                    sources = sources,
                )
            }.orEmpty()
            ExtensionRepo(
                baseUrl = baseUrl,
                name = (m["name"] as? String).orEmpty().ifBlank { baseUrl },
                shortName = (m["shortName"] as? String).orEmpty(),
                website = (m["website"] as? String).orEmpty(),
                signingKeyFingerprint = (m["fingerprint"] as? String).orEmpty(),
                lastSyncedMillis = (m["lastSynced"] as? Number)?.toLong() ?: 0L,
                cachedExtensions = cached,
            )
        }.orEmpty()

        val opdsFeeds = (root["opdsFeeds"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            OpdsFeedConfig(
                id = m["id"] as? String ?: return@mapNotNull null,
                name = (m["name"] as? String).orEmpty(),
                url = m["url"] as? String ?: return@mapNotNull null,
            )
        }.orEmpty()

        val history = (root["history"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            ReaderHistoryEntry(
                id = m["id"] as? String ?: return@mapNotNull null,
                workId = m["workId"] as? String ?: return@mapNotNull null,
                chapterUrl = (m["url"] as? String).orEmpty(),
                chapterName = (m["name"] as? String).orEmpty(),
                lastReadMillis = (m["lastRead"] as? Number)?.toLong() ?: 0L,
                readDurationMillis = (m["dur"] as? Number)?.toLong() ?: 0L,
            )
        }.orEmpty().distinctBy { it.id }

        val works = (root["works"] as? List<*>)?.mapNotNull { decodeWork(it) }.orEmpty().distinctBy { it.id }
        // Migração retrocompatível do schema v1 (`books`)
        val legacyBooks = if (works.isEmpty()) {
            (root["books"] as? List<*>)?.mapNotNull { decodeLegacyBook(it) }.orEmpty().distinctBy { it.id }
        } else {
            emptyList()
        }

        return ReaderDatabase(
            works = works.ifEmpty { legacyBooks },
            shelves = shelves,
            history = history,
            extensionRepos = repos,
            knownSources = knownSources,
            opdsFeeds = opdsFeeds,
            settings = settings,
        )
    }

    private fun decodeWork(item: Any?): ReaderWork? {
        val m = item as? Map<*, *> ?: return null
        val id = m["id"] as? String ?: return null
        val localFile = (m["localFileName"] as? String).orEmpty()
        if (localFile.contains('/') || localFile.contains('\\') || localFile.contains("..")) return null
        val type = LibraryItemType.entries.firstOrNull { it.name == m["type"] as? String }
            ?: LibraryItemType.LOCAL_BOOK
        val format = (m["format"] as? String)?.let { fn -> DocumentFormat.entries.firstOrNull { it.name == fn } }
        val chapters = (m["chapters"] as? List<*>)?.mapNotNull { cItem ->
            val cm = cItem as? Map<*, *> ?: return@mapNotNull null
            ReaderChapter(
                url = cm["u"] as? String ?: return@mapNotNull null,
                name = (cm["n"] as? String).orEmpty(),
                scanlator = (cm["s"] as? String).orEmpty(),
                chapterNumber = (cm["cn"] as? Number)?.toFloat() ?: -1f,
                dateFetch = (cm["df"] as? Number)?.toLong() ?: 0L,
                dateUpload = (cm["du"] as? Number)?.toLong() ?: 0L,
                read = cm["r"] as? Boolean ?: false,
                bookmarked = cm["b"] as? Boolean ?: false,
                lastPageRead = (cm["lp"] as? Number)?.toInt() ?: 0,
                totalPages = (cm["tp"] as? Number)?.toInt() ?: 0,
                downloaded = cm["dl"] as? Boolean ?: false,
                sourceOrder = (cm["so"] as? Number)?.toInt() ?: 0,
                lastModifiedAt = (cm["lm"] as? Number)?.toLong() ?: 0L,
            )
        }.orEmpty()
        val bookmarks = (m["bookmarks"] as? List<*>)?.mapNotNull { bItem ->
            val bm = bItem as? Map<*, *> ?: return@mapNotNull null
            ReaderBookmark(
                id = bm["id"] as? String ?: return@mapNotNull null,
                positionIndex = ((bm["positionIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                label = (bm["label"] as? String).orEmpty(),
                createdAtMillis = (bm["createdAtMillis"] as? Number)?.toLong() ?: 0L,
            )
        }.orEmpty()

        return ReaderWork(
            id = id,
            type = type,
            title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: "Untitled",
            author = (m["author"] as? String).orEmpty(),
            artist = (m["artist"] as? String).orEmpty(),
            description = (m["description"] as? String).orEmpty(),
            genres = (m["genres"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            status = (m["status"] as? Number)?.toInt() ?: 0,
            coverUrl = m["coverUrl"] as? String,
            localCoverFile = m["localCoverFile"] as? String,
            sourceId = (m["sourceId"] as? Number)?.toLong() ?: 0L,
            sourceName = (m["sourceName"] as? String).orEmpty(),
            remoteUrl = (m["remoteUrl"] as? String).orEmpty(),
            format = format,
            localFileName = localFile,
            sizeBytes = ((m["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            totalUnits = ((m["totalUnits"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            currentUnit = ((m["currentUnit"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            isFavorite = m["isFavorite"] as? Boolean ?: false,
            inLibrary = m["inLibrary"] as? Boolean ?: true,
            shelfIds = (m["shelfIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            preferredReadingMode = MangaReadingMode.entries.firstOrNull { it.name == m["readingMode"] as? String },
            dateAddedMillis = (m["dateAdded"] as? Number)?.toLong() ?: 0L,
            lastOpenedMillis = (m["lastOpened"] as? Number)?.toLong() ?: 0L,
            chapters = chapters,
            bookmarks = bookmarks,
            notes = (m["notes"] as? String).orEmpty(),
            viewerFlags = (m["viewerFlags"] as? Number)?.toInt() ?: 0,
            chapterFlags = (m["chapterFlags"] as? Number)?.toInt() ?: 0,
            lastModifiedAtSec = (m["lastModifiedAtSec"] as? Number)?.toLong() ?: 0L,
            favoriteModifiedAtSec = (m["favoriteModifiedAtSec"] as? Number)?.toLong() ?: 0L,
            version = (m["version"] as? Number)?.toLong() ?: 0L,
            initialized = m["initialized"] as? Boolean ?: false,
        )
    }

    private fun decodeLegacyBook(item: Any?): ReaderWork? {
        val m = item as? Map<*, *> ?: return null
        val id = m["id"] as? String ?: return null
        val localFileName = m["localFileName"] as? String ?: return null
        if (localFileName.contains('/') || localFileName.contains('\\') || localFileName.contains("..")) return null
        val fmt = DocumentFormat.entries.firstOrNull { it.name == m["format"] as? String } ?: DocumentFormat.TXT
        val type = when (fmt) {
            DocumentFormat.CBZ -> LibraryItemType.LOCAL_COMIC
            DocumentFormat.PDF -> LibraryItemType.LOCAL_PDF
            else -> LibraryItemType.LOCAL_BOOK
        }
        return ReaderWork(
            id = id,
            type = type,
            title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: localFileName,
            author = (m["author"] as? String).orEmpty(),
            format = fmt,
            localFileName = localFileName,
            sizeBytes = ((m["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            totalUnits = ((m["totalUnits"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            currentUnit = ((m["currentUnit"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            isFavorite = m["isFavorite"] as? Boolean ?: false,
            lastOpenedMillis = (m["lastOpenedMillis"] as? Number)?.toLong() ?: 0L,
        )
    }
}
