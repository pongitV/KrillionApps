package com.krillion.reader.data

import com.krillion.reader.extensions.ExtensionRepo
import com.krillion.reader.model.ProtoWire

/**
 * Modelos crus de um backup `.tachibk` (Komikku / Mihon / Tachiyomi).
 */
data class KomikkuBackupChapter(
    val url: String,
    val name: String,
    val scanlator: String = "",
    val read: Boolean = false,
    val bookmark: Boolean = false,
    val lastPageRead: Int = 0,
    val dateFetch: Long = 0L,
    val dateUpload: Long = 0L,
    val chapterNumber: Float = -1f,
    val sourceOrder: Int = 0,
    val lastModifiedAt: Long = 0L,
)

data class KomikkuBackupHistory(
    val url: String,
    val lastRead: Long = 0L,
    val readDuration: Long = 0L,
)

data class KomikkuBackupManga(
    val sourceId: Long,
    val url: String,
    val title: String,
    val artist: String = "",
    val author: String = "",
    val description: String = "",
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val thumbnailUrl: String = "",
    val dateAdded: Long = 0L,
    val viewerFlags: Int = 0,
    val chapters: List<KomikkuBackupChapter> = emptyList(),
    val categories: List<Long> = emptyList(),
    val favorite: Boolean = true,
    val chapterFlags: Int = 0,
    val history: List<KomikkuBackupHistory> = emptyList(),
    val lastModifiedAt: Long = 0L,
    val favoriteModifiedAt: Long = 0L,
    val version: Long = 0L,
    val notes: String = "",
    val initialized: Boolean = false,
)

data class KomikkuBackupCategory(
    val name: String,
    val order: Long = 0L,
    val id: Long = 0L,
    val flags: Long = 64L,
)

data class KomikkuBackupSource(
    val name: String,
    val sourceId: Long,
)

data class KomikkuBackupRepo(
    val baseUrl: String,
    val name: String,
    val shortName: String = "",
    val website: String = "",
    val signingKeyFingerprint: String = "",
)

data class KomikkuBackupData(
    val mangas: List<KomikkuBackupManga> = emptyList(),
    val categories: List<KomikkuBackupCategory> = emptyList(),
    val sources: List<KomikkuBackupSource> = emptyList(),
    val extensionRepos: List<KomikkuBackupRepo> = emptyList(),
)

/**
 * Codec puro JVM para importar e exportar arquivos `.tachibk` (Protobuf + GZIP)
 * compatíveis com Komikku, Mihon e Tachiyomi.
 */
object KomikkuBackupCodec {

    fun decode(rawBytes: ByteArray): KomikkuBackupData {
        require(rawBytes.isNotEmpty()) { "Empty backup file" }
        val data = ProtoWire.maybeGunzip(rawBytes)
        require(data.isNotEmpty()) { "Empty backup payload" }
        val firstNonWs = data.firstOrNull { !it.toInt().toChar().isWhitespace() }?.toInt()?.toChar()
        if (firstNonWs == '{' || firstNonWs == '[') {
            throw IllegalArgumentException("Expected .tachibk backup, got JSON")
        }
        val top = ProtoWire.parseMessage(data)

        val categories = top[2].orEmpty().mapNotNull { cf ->
            val m = ProtoWire.parseMessage(cf.bytes)
            val name = m[1]?.firstOrNull()?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val flagsField = m[100]?.firstOrNull()
            KomikkuBackupCategory(
                name = name,
                order = m[2]?.firstOrNull()?.varint ?: 0L,
                id = m[3]?.firstOrNull()?.varint ?: 0L,
                flags = flagsField?.varint ?: 64L,
            )
        }

        val sources = top[101].orEmpty().mapNotNull { sf ->
            val m = ProtoWire.parseMessage(sf.bytes)
            val sid = m[2]?.firstOrNull()?.varint ?: return@mapNotNull null
            val name = m[1]?.firstOrNull()?.asString().orEmpty()
            KomikkuBackupSource(name = name, sourceId = sid)
        }

        val repos = top[106].orEmpty().mapNotNull { rf ->
            val m = ProtoWire.parseMessage(rf.bytes)
            val baseUrl = m[1]?.firstOrNull()?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            KomikkuBackupRepo(
                baseUrl = baseUrl,
                name = m[2]?.firstOrNull()?.asString().orEmpty(),
                shortName = m[3]?.firstOrNull()?.asString().orEmpty(),
                website = m[4]?.firstOrNull()?.asString().orEmpty(),
                signingKeyFingerprint = m[5]?.firstOrNull()?.asString().orEmpty(),
            )
        }

        val mangas = top[1].orEmpty().mapNotNull { mf ->
            val m = ProtoWire.parseMessage(mf.bytes)
            val sourceId = m[1]?.firstOrNull()?.varint ?: 0L
            val url = m[2]?.firstOrNull()?.asString() ?: return@mapNotNull null
            val title = m[3]?.firstOrNull()?.asString().orEmpty().ifBlank { url.substringAfterLast('/') }
            val chapters = m[16].orEmpty().mapNotNull { chf ->
                val cm = ProtoWire.parseMessage(chf.bytes)
                val curl = cm[1]?.firstOrNull()?.asString() ?: return@mapNotNull null
                KomikkuBackupChapter(
                    url = curl,
                    name = cm[2]?.firstOrNull()?.asString().orEmpty(),
                    scanlator = cm[3]?.firstOrNull()?.asString().orEmpty(),
                    read = (cm[4]?.firstOrNull()?.varint ?: 0L) != 0L,
                    bookmark = (cm[5]?.firstOrNull()?.varint ?: 0L) != 0L,
                    lastPageRead = (cm[6]?.firstOrNull()?.varint ?: 0L).toInt().coerceAtLeast(0),
                    dateFetch = cm[7]?.firstOrNull()?.varint ?: 0L,
                    dateUpload = cm[8]?.firstOrNull()?.varint ?: 0L,
                    chapterNumber = cm[9]?.firstOrNull()?.asFloat() ?: -1f,
                    sourceOrder = (cm[10]?.firstOrNull()?.varint ?: 0L).toInt(),
                    lastModifiedAt = cm[11]?.firstOrNull()?.varint ?: 0L,
                )
            }
            val history = m[104].orEmpty().mapNotNull { hf ->
                val hm = ProtoWire.parseMessage(hf.bytes)
                val hurl = hm[1]?.firstOrNull()?.asString() ?: return@mapNotNull null
                KomikkuBackupHistory(
                    url = hurl,
                    lastRead = hm[2]?.firstOrNull()?.varint ?: 0L,
                    readDuration = hm[3]?.firstOrNull()?.varint ?: 0L,
                )
            }
            val catOrders = ProtoWire.readRepeatedVarints(m[17])
            val favField = m[100]?.firstOrNull()
            // Em backups Komikku/Mihon `favorite` tem default `true`: ausente = true, presente 0 = false
            val favorite = favField == null || favField.varint != 0L
            val initField = m[111]?.firstOrNull()
            val initialized = initField != null && initField.varint != 0L

            KomikkuBackupManga(
                sourceId = sourceId,
                url = url,
                title = title,
                artist = m[4]?.firstOrNull()?.asString().orEmpty(),
                author = m[5]?.firstOrNull()?.asString().orEmpty(),
                description = m[6]?.firstOrNull()?.asString().orEmpty(),
                genres = m[7].orEmpty().map { it.asString() }.filter { it.isNotBlank() },
                status = (m[8]?.firstOrNull()?.varint ?: 0L).toInt(),
                thumbnailUrl = m[9]?.firstOrNull()?.asString().orEmpty(),
                dateAdded = m[13]?.firstOrNull()?.varint ?: 0L,
                viewerFlags = (m[103]?.firstOrNull()?.varint ?: m[14]?.firstOrNull()?.varint ?: 0L).toInt(),
                chapters = chapters,
                categories = catOrders,
                favorite = favorite,
                chapterFlags = (m[101]?.firstOrNull()?.varint ?: 0L).toInt(),
                history = history,
                lastModifiedAt = m[106]?.firstOrNull()?.varint ?: 0L,
                favoriteModifiedAt = m[107]?.firstOrNull()?.varint ?: 0L,
                version = m[109]?.firstOrNull()?.varint ?: 0L,
                notes = m[110]?.firstOrNull()?.asString().orEmpty(),
                initialized = initialized,
            )
        }

        return KomikkuBackupData(
            mangas = mangas,
            categories = categories.sortedBy { it.order },
            sources = sources,
            extensionRepos = repos,
        )
    }

    fun encode(data: KomikkuBackupData): ByteArray {
        val writer = ProtoWire.Writer()
        data.mangas.forEach { manga ->
            writer.writeMessageField(1) {
                writeVarintField(1, manga.sourceId)
                writeRequiredStringField(2, manga.url)
                writeStringField(3, manga.title)
                writeStringField(4, manga.artist)
                writeStringField(5, manga.author)
                writeStringField(6, manga.description)
                manga.genres.forEach { if (it.isNotBlank()) writeStringField(7, it) }
                writeVarintIfNonZero(8, manga.status.toLong())
                writeStringField(9, manga.thumbnailUrl)
                writeVarintIfNonZero(13, manga.dateAdded)
                writeVarintIfNonZero(14, manga.viewerFlags.toLong())
                manga.chapters.forEach { ch ->
                    writeMessageField(16) {
                        writeRequiredStringField(1, ch.url)
                        writeRequiredStringField(2, ch.name.ifBlank { ch.url.substringAfterLast('/') })
                        writeStringField(3, ch.scanlator)
                        writeBoolIfTrue(4, ch.read)
                        writeBoolIfTrue(5, ch.bookmark)
                        writeVarintIfNonZero(6, ch.lastPageRead.toLong())
                        writeVarintIfNonZero(7, ch.dateFetch)
                        writeVarintIfNonZero(8, ch.dateUpload)
                        if (ch.chapterNumber.isFinite()) writeFloatField(9, ch.chapterNumber)
                        writeVarintIfNonZero(10, ch.sourceOrder.toLong())
                        writeVarintIfNonZero(11, ch.lastModifiedAt)
                    }
                }
                manga.categories.distinct().forEach { catOrder ->
                    writeVarintField(17, catOrder)
                }
                // Contrato exato Komikku/Mihon: favorite default = true (omitir quando true, escrever 0 quando false)
                if (!manga.favorite) writeVarintField(100, 0L)
                writeVarintIfNonZero(101, manga.chapterFlags.toLong())
                writeVarintIfNonZero(103, manga.viewerFlags.toLong())
                manga.history.forEach { h ->
                    if (h.url.isNotBlank()) {
                        writeMessageField(104) {
                            writeRequiredStringField(1, h.url)
                            writeVarintField(2, h.lastRead)
                            writeVarintIfNonZero(3, h.readDuration)
                        }
                    }
                }
                writeVarintIfNonZero(106, manga.lastModifiedAt)
                writeVarintIfNonZero(107, manga.favoriteModifiedAt)
                writeVarintIfNonZero(109, manga.version)
                writeStringField(110, manga.notes)
                if (manga.initialized) writeVarintField(111, 1L)
            }
        }
        data.categories.forEach { cat ->
            writer.writeMessageField(2) {
                writeRequiredStringField(1, cat.name)
                writeVarintIfNonZero(2, cat.order)
                writeVarintIfNonZero(3, cat.id)
                writeVarintField(100, if (cat.flags != 0L) cat.flags else 64L)
            }
        }
        data.sources.forEach { src ->
            writer.writeMessageField(101) {
                writeRequiredStringField(1, src.name)
                writeVarintField(2, src.sourceId)
            }
        }
        data.extensionRepos.forEach { repo ->
            if (repo.baseUrl.isNotBlank() && repo.signingKeyFingerprint.isNotBlank()) {
                writer.writeMessageField(106) {
                    writeRequiredStringField(1, repo.baseUrl)
                    writeRequiredStringField(2, repo.name.ifBlank { repo.baseUrl.substringAfter("://").substringBefore('/') })
                    writeStringField(3, repo.shortName)
                    writeRequiredStringField(4, repo.website.ifBlank { repo.baseUrl })
                    writeRequiredStringField(5, repo.signingKeyFingerprint)
                }
            }
        }
        return ProtoWire.gzip(writer.toByteArray())
    }

    fun toExtensionRepo(repo: KomikkuBackupRepo): ExtensionRepo = ExtensionRepo(
        baseUrl = repo.baseUrl,
        name = repo.name.ifBlank { repo.baseUrl.substringAfter("://").substringBefore('/') },
        shortName = repo.shortName,
        website = repo.website,
        signingKeyFingerprint = repo.signingKeyFingerprint,
    )
}
