package com.krillion.reader.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.krillion.core.common.AtomicFileStore
import com.krillion.reader.model.DocumentFormat
import com.krillion.reader.model.EpubParser
import com.krillion.reader.model.ReaderBook
import com.krillion.reader.model.ReaderBookmark
import com.krillion.reader.model.ReaderDatabase
import com.krillion.reader.model.ReaderJsonCodec
import com.krillion.reader.model.ReaderSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

class ReaderRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "reader_db.json")
    val booksDir: File = File(appContext.filesDir, "books").apply { mkdirs() }

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<ReaderDatabase> = _database.asStateFlow()

    private fun loadDatabase(): ReaderDatabase {
        if (!dbFile.exists()) return ReaderDatabase()
        return runCatching {
            ReaderJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: ReaderDatabase()
        }.getOrDefault(ReaderDatabase())
    }

    private fun save(next: ReaderDatabase) {
        _database.value = next
        runCatching {
            AtomicFileStore.writeTextAtomic(dbFile, ReaderJsonCodec.encode(next))
        }
    }

    fun fileFor(book: ReaderBook): File = File(booksDir, book.localFileName)

    fun importFromUri(uri: Uri, fallbackMime: String? = null): ReaderBook? {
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
            return null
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

        val book = ReaderBook(
            title = title,
            author = author,
            format = format,
            localFileName = localName,
            sizeBytes = target.length(),
            totalUnits = totalUnits,
            currentUnit = 0,
            lastOpenedMillis = System.currentTimeMillis(),
        )
        val current = _database.value
        save(current.copy(books = listOf(book) + current.books))
        return book
    }

    fun updateSettings(transform: (ReaderSettings) -> ReaderSettings) {
        val current = _database.value
        save(current.copy(settings = transform(current.settings)))
    }

    fun updateProgress(bookId: String, currentUnit: Int, totalUnits: Int? = null) {
        val current = _database.value
        save(
            current.copy(
                books = current.books.map { book ->
                    if (book.id == bookId) {
                        val safeTotal = (totalUnits ?: book.totalUnits).coerceAtLeast(1)
                        book.copy(
                            totalUnits = safeTotal,
                            currentUnit = currentUnit.coerceIn(0, safeTotal - 1),
                            lastOpenedMillis = System.currentTimeMillis(),
                        )
                    } else {
                        book
                    }
                },
            ),
        )
    }

    fun toggleFavorite(bookId: String) {
        val current = _database.value
        save(
            current.copy(
                books = current.books.map { if (it.id == bookId) it.copy(isFavorite = !it.isFavorite) else it },
            ),
        )
    }

    fun addBookmark(bookId: String, positionIndex: Int, label: String) {
        val current = _database.value
        save(
            current.copy(
                books = current.books.map { book ->
                    if (book.id == bookId) {
                        val bm = ReaderBookmark(positionIndex = positionIndex, label = label)
                        book.copy(bookmarks = (book.bookmarks + bm).sortedBy { it.positionIndex })
                    } else {
                        book
                    }
                },
            ),
        )
    }

    fun removeBook(bookId: String) {
        val current = _database.value
        current.books.firstOrNull { it.id == bookId }?.let { runCatching { fileFor(it).delete() } }
        save(current.copy(books = current.books.filterNot { it.id == bookId }))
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
