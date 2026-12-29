package com.krillion.reader.model

import com.krillion.core.common.KrillionJson

object ReaderJsonCodec {
    fun encode(db: ReaderDatabase): String {
        val sb = StringBuilder(1024)
        sb.append("{\"settings\":{")
        sb.append("\"themeMode\":"); KrillionJson.appendQuoted(sb, db.settings.themeMode.name)
        sb.append(",\"fontFamily\":"); KrillionJson.appendQuoted(sb, db.settings.fontFamily.name)
        sb.append(",\"fontSizeSp\":").append(db.settings.fontSizeSp)
        sb.append(",\"lineHeightMultiplier\":").append(db.settings.lineHeightMultiplier)
        sb.append(",\"marginDp\":").append(db.settings.marginDp)
        sb.append("},\"books\":[")
        db.books.forEachIndexed { idx, book ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"id\":"); KrillionJson.appendQuoted(sb, book.id)
            sb.append(",\"title\":"); KrillionJson.appendQuoted(sb, book.title)
            sb.append(",\"author\":"); KrillionJson.appendQuoted(sb, book.author)
            sb.append(",\"format\":"); KrillionJson.appendQuoted(sb, book.format.name)
            sb.append(",\"localFileName\":"); KrillionJson.appendQuoted(sb, book.localFileName)
            sb.append(",\"sizeBytes\":").append(book.sizeBytes)
            sb.append(",\"totalUnits\":").append(book.totalUnits)
            sb.append(",\"currentUnit\":").append(book.currentUnit)
            sb.append(",\"isFavorite\":").append(book.isFavorite)
            sb.append(",\"lastOpenedMillis\":").append(book.lastOpenedMillis)
            sb.append(",\"bookmarks\":[")
            book.bookmarks.forEachIndexed { bIdx, bm ->
                if (bIdx > 0) sb.append(',')
                sb.append('{')
                sb.append("\"id\":"); KrillionJson.appendQuoted(sb, bm.id)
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
        val root = KrillionJson.parseObject(rawJson) ?: return null
        val sm = root["settings"] as? Map<*, *>
        val theme = ReaderThemeMode.entries.firstOrNull { it.name == sm?.get("themeMode") as? String }
            ?: ReaderThemeMode.AMOLED
        val font = ReaderFontFamily.entries.firstOrNull { it.name == sm?.get("fontFamily") as? String }
            ?: ReaderFontFamily.SERIF
        val fontSize = ((sm?.get("fontSizeSp") as? Number)?.toInt() ?: 18).coerceIn(12, 32)
        val lineHeight = ((sm?.get("lineHeightMultiplier") as? Number)?.toFloat() ?: 1.55f).coerceIn(1.1f, 2.2f)
        val margin = ((sm?.get("marginDp") as? Number)?.toInt() ?: 20).coerceIn(8, 48)

        val books = (root["books"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val localFileName = m["localFileName"] as? String ?: return@mapNotNull null
            if (localFileName.contains('/') || localFileName.contains('\\') || localFileName.contains("..")) {
                return@mapNotNull null
            }
            val fmt = DocumentFormat.entries.firstOrNull { it.name == m["format"] as? String } ?: DocumentFormat.TXT
            val bookmarks = (m["bookmarks"] as? List<*>)?.mapNotNull { bItem ->
                val bm = bItem as? Map<*, *> ?: return@mapNotNull null
                val bid = bm["id"] as? String ?: return@mapNotNull null
                ReaderBookmark(
                    id = bid,
                    positionIndex = ((bm["positionIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                    label = (bm["label"] as? String).orEmpty(),
                    createdAtMillis = (bm["createdAtMillis"] as? Number)?.toLong() ?: 0L,
                )
            } ?: emptyList()
            ReaderBook(
                id = id,
                title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: localFileName,
                author = (m["author"] as? String).orEmpty(),
                format = fmt,
                localFileName = localFileName,
                sizeBytes = ((m["sizeBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                totalUnits = ((m["totalUnits"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                currentUnit = ((m["currentUnit"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                isFavorite = m["isFavorite"] as? Boolean ?: false,
                lastOpenedMillis = (m["lastOpenedMillis"] as? Number)?.toLong() ?: 0L,
                bookmarks = bookmarks,
            )
        } ?: emptyList()

        return ReaderDatabase(
            books = books,
            settings = ReaderSettings(
                themeMode = theme,
                fontFamily = font,
                fontSizeSp = fontSize,
                lineHeightMultiplier = lineHeight,
                marginDp = margin,
            ),
        )
    }
}
