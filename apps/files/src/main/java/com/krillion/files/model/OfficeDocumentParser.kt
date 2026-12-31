package com.krillion.files.model

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Representa um documento de escritório parseado localmente sem dependências externas.
 */
sealed interface ParsedOfficeDocument {
    data class SpreadsheetDoc(
        val sheets: List<SpreadsheetSheet>,
        val truncated: Boolean = false,
    ) : ParsedOfficeDocument

    data class RichTextDoc(
        val blocks: List<DocBlock>,
    ) : ParsedOfficeDocument

    data class PresentationDoc(
        val slides: List<SlideItem>,
    ) : ParsedOfficeDocument
}

data class SpreadsheetSheet(
    val name: String,
    val rows: List<List<String>>,
    val maxCols: Int,
)

sealed interface DocBlock {
    data class Heading(val level: Int, val text: String) : DocBlock
    data class Paragraph(val text: String) : DocBlock
    data class BulletItem(val text: String) : DocBlock
    data class Table(val rows: List<List<String>>) : DocBlock
}

data class SlideItem(
    val number: Int,
    val title: String,
    val bullets: List<String>,
)

/**
 * Parser puro JVM para planilhas (XLSX, ODS, CSV, TSV), documentos (DOCX, ODT, RTF)
 * e apresentações (PPTX, ODP). Protegido contra XXE e limites de memória.
 */
object OfficeDocumentParser {
    private const val MAX_ROWS = 2000
    private const val MAX_COLS = 100
    private const val MAX_ZIP_ENTRY_BYTES = 16 * 1024 * 1024

    fun parse(fileName: String, bytes: ByteArray): ParsedOfficeDocument? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return runCatching {
            when (ext) {
                "csv" -> parseDelimited(bytes.toString(Charsets.UTF_8), forcedDelimiter = null)
                "tsv" -> parseDelimited(bytes.toString(Charsets.UTF_8), forcedDelimiter = '\t')
                "xlsx" -> parseXlsx(bytes)
                "ods" -> parseOds(bytes)
                "docx" -> parseDocx(bytes)
                "odt" -> parseOdt(bytes)
                "rtf" -> parseRtf(bytes)
                "pptx" -> parsePptx(bytes)
                "odp" -> parseOdp(bytes)
                else -> null
            }
        }.getOrNull()
    }

    fun parseStream(fileName: String, input: InputStream): ParsedOfficeDocument? {
        val bytes = runCatching { com.krillion.core.common.KrillionDocumentIO.readLimited(input, 32 * 1024 * 1024) }.getOrNull() ?: return null
        return parse(fileName, bytes)
    }

    /**
     * Converte índice de coluna base-0 em rótulo estilo Excel (0 -> A, 25 -> Z, 26 -> AA).
     */
    fun columnLabel(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    internal fun cellRefToColIndex(ref: String): Int {
        var col = 0
        var seen = false
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                seen = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                seen = true
            } else {
                break
            }
        }
        return if (seen) (col - 1).coerceAtLeast(0) else -1
    }

    internal fun parseDelimited(rawText: String, forcedDelimiter: Char?): ParsedOfficeDocument.SpreadsheetDoc {
        val text = rawText.removePrefix("\uFEFF")
        val delimiter = forcedDelimiter ?: detectDelimiter(text)
        val rows = mutableListOf<List<String>>()
        var maxCols = 0
        var truncated = false

        var i = 0
        val len = text.length
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false

        fun finishRow() {
            if (currentRow.size == 1 && currentRow[0].isEmpty() && rows.isNotEmpty() && i >= len) {
                currentRow.clear()
                return
            }
            if (rows.size >= MAX_ROWS) {
                truncated = true
                currentRow.clear()
                return
            }
            if (currentRow.size > maxCols) maxCols = currentRow.size
            rows += currentRow.toList()
            currentRow = mutableListOf()
        }

        while (i < len && !truncated) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> if (field.isEmpty()) inQuotes = true else field.append(c)
                    delimiter -> {
                        if (currentRow.size < MAX_COLS) {
                            currentRow += field.toString()
                        } else {
                            truncated = true
                        }
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (currentRow.size < MAX_COLS) currentRow += field.toString()
                        field.setLength(0)
                        finishRow()
                        if (i + 1 < len && text[i + 1] == '\n') i++
                    }
                    '\n' -> {
                        if (currentRow.size < MAX_COLS) currentRow += field.toString()
                        field.setLength(0)
                        finishRow()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (!truncated && (field.isNotEmpty() || currentRow.isNotEmpty())) {
            if (currentRow.size < MAX_COLS) currentRow += field.toString()
            finishRow()
        }
        if (rows.isEmpty()) rows += listOf("")
        return ParsedOfficeDocument.SpreadsheetDoc(
            sheets = listOf(SpreadsheetSheet("Sheet 1", rows, maxCols.coerceAtLeast(1))),
            truncated = truncated,
        )
    }

    private fun detectDelimiter(text: String): Char {
        val sampleLines = text.lineSequence().take(5).toList()
        val counts = mapOf(
            ',' to sampleLines.sumOf { line -> line.count { it == ',' } },
            ';' to sampleLines.sumOf { line -> line.count { it == ';' } },
            '\t' to sampleLines.sumOf { line -> line.count { it == '\t' } },
        )
        return counts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: ','
    }

    private fun parseXlsx(bytes: ByteArray): ParsedOfficeDocument.SpreadsheetDoc {
        val entries = unzipEntries(bytes)
        val sharedStrings = mutableListOf<String>()
        entries["xl/sharedStrings.xml"]?.let { ssBytes ->
            val doc = parseXml(ssBytes)
            val sis = doc.getElementsByTagNameNS("*", "si")
            for (idx in 0 until sis.length) {
                val si = sis.item(idx) as? Element ?: continue
                sharedStrings += collectTextByLocalName(si, "t")
            }
        }

        val relsMap = mutableMapOf<String, String>()
        entries["xl/_rels/workbook.xml.rels"]?.let { relBytes ->
            val doc = parseXml(relBytes)
            val rels = doc.getElementsByTagNameNS("*", "Relationship")
            for (idx in 0 until rels.length) {
                val el = rels.item(idx) as? Element ?: continue
                val id = el.getAttribute("Id")
                val target = el.getAttribute("Target").replace('\\', '/')
                if (id.isNotBlank() && target.isNotBlank()) {
                    val normalized = when {
                        target.startsWith("/") -> target.trimStart('/')
                        target.startsWith("xl/") -> target
                        else -> "xl/$target"
                    }
                    relsMap[id] = normalized
                }
            }
        }

        val sheetSpecs = mutableListOf<Pair<String, String>>()
        entries["xl/workbook.xml"]?.let { wbBytes ->
            val doc = parseXml(wbBytes)
            val nodes = doc.getElementsByTagNameNS("*", "sheet")
            for (idx in 0 until nodes.length) {
                val el = nodes.item(idx) as? Element ?: continue
                val name = el.getAttribute("name").ifBlank { "Sheet ${idx + 1}" }
                val rId = el.getAttribute("r:id").ifBlank {
                    el.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                }
                val path = relsMap[rId] ?: "xl/worksheets/sheet${idx + 1}.xml"
                if (entries.containsKey(path)) sheetSpecs += name to path
            }
        }
        if (sheetSpecs.isEmpty()) {
            entries.keys
                .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sorted()
                .forEachIndexed { idx, path -> sheetSpecs += "Sheet ${idx + 1}" to path }
        }

        var truncated = false
        val sheets = sheetSpecs.map { (sheetName, path) ->
            val doc = parseXml(entries[path]!!)
            val rowNodes = doc.getElementsByTagNameNS("*", "row")
            val rows = mutableListOf<List<String>>()
            var maxCols = 1
            for (rIdx in 0 until rowNodes.length) {
                if (rows.size >= MAX_ROWS) {
                    truncated = true
                    break
                }
                val rowEl = rowNodes.item(rIdx) as? Element ?: continue
                val cellNodes = rowEl.getElementsByTagNameNS("*", "c")
                val rowCells = mutableMapOf<Int, String>()
                var fallbackCol = 0
                var rowMaxCol = -1
                for (cIdx in 0 until cellNodes.length) {
                    val cellEl = cellNodes.item(cIdx) as? Element ?: continue
                    val ref = cellEl.getAttribute("r")
                    val colIdx = cellRefToColIndex(ref).takeIf { it >= 0 } ?: fallbackCol
                    fallbackCol = colIdx + 1
                    if (colIdx >= MAX_COLS) {
                        truncated = true
                        continue
                    }
                    val type = cellEl.getAttribute("t")
                    val value = when (type) {
                        "s" -> {
                            val idx = firstChildText(cellEl, "v")?.trim()?.toIntOrNull()
                            if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                        }
                        "inlineStr" -> collectTextByLocalName(cellEl, "t")
                        "b" -> if (firstChildText(cellEl, "v")?.trim() == "1") "TRUE" else "FALSE"
                        else -> firstChildText(cellEl, "v").orEmpty()
                    }
                    rowCells[colIdx] = value
                    if (colIdx > rowMaxCol) rowMaxCol = colIdx
                }
                val width = (rowMaxCol + 1).coerceAtLeast(0)
                if (width > maxCols) maxCols = width
                val dense = MutableList(width) { col -> rowCells[col].orEmpty() }
                rows += dense
            }
            SpreadsheetSheet(sheetName, rows.ifEmpty { listOf(emptyList()) }, maxCols.coerceAtLeast(1))
        }

        return ParsedOfficeDocument.SpreadsheetDoc(
            sheets = sheets.ifEmpty { listOf(SpreadsheetSheet("Sheet 1", listOf(listOf("")), 1)) },
            truncated = truncated,
        )
    }

    private fun parseOds(bytes: ByteArray): ParsedOfficeDocument.SpreadsheetDoc {
        val entries = unzipEntries(bytes)
        val contentXml = entries["content.xml"] ?: return ParsedOfficeDocument.SpreadsheetDoc(emptyList())
        val doc = parseXml(contentXml)
        val tableNodes = doc.getElementsByTagNameNS("*", "table")
        var truncated = false
        val sheets = mutableListOf<SpreadsheetSheet>()

        for (tIdx in 0 until tableNodes.length) {
            val tableEl = tableNodes.item(tIdx) as? Element ?: continue
            val name = tableEl.getAttribute("table:name").ifBlank { "Sheet ${tIdx + 1}" }
            val rows = mutableListOf<List<String>>()
            var maxCols = 1
            val children = tableEl.childNodes
            for (cIdx in 0 until children.length) {
                val rowEl = children.item(cIdx) as? Element ?: continue
                if (localName(rowEl) != "table-row") continue
                val rowRepeat = (rowEl.getAttribute("table:number-rows-repeated").toIntOrNull() ?: 1).coerceIn(1, 50)
                val rowValues = mutableListOf<String>()
                val cellNodes = rowEl.childNodes
                for (cellIdx in 0 until cellNodes.length) {
                    val cellEl = cellNodes.item(cellIdx) as? Element ?: continue
                    val ln = localName(cellEl)
                    if (ln != "table-cell" && ln != "covered-table-cell") continue
                    val colRepeat = (cellEl.getAttribute("table:number-columns-repeated").toIntOrNull() ?: 1)
                        .coerceIn(1, MAX_COLS)
                    val text = collectTextByLocalName(cellEl, "p")
                    if (colRepeat > 20 && text.isEmpty() && cellIdx == cellNodes.length - 1) continue
                    repeat(colRepeat) {
                        if (rowValues.size < MAX_COLS) {
                            rowValues += text
                        } else {
                            truncated = true
                        }
                    }
                }
                while (rowValues.isNotEmpty() && rowValues.last().isEmpty()) {
                    rowValues.removeAt(rowValues.lastIndex)
                }
                if (rowRepeat > 20 && rowValues.isEmpty()) continue
                repeat(rowRepeat) {
                    if (rows.size >= MAX_ROWS) {
                        truncated = true
                        return@repeat
                    }
                    if (rowValues.size > maxCols) maxCols = rowValues.size
                    rows += rowValues.toList()
                }
            }
            while (rows.isNotEmpty() && rows.last().isEmpty()) rows.removeAt(rows.lastIndex)
            sheets += SpreadsheetSheet(name, rows.ifEmpty { listOf(emptyList()) }, maxCols.coerceAtLeast(1))
        }

        return ParsedOfficeDocument.SpreadsheetDoc(
            sheets = sheets.ifEmpty { listOf(SpreadsheetSheet("Sheet 1", listOf(listOf("")), 1)) },
            truncated = truncated,
        )
    }

    private fun parseDocx(bytes: ByteArray): ParsedOfficeDocument.RichTextDoc {
        val entries = unzipEntries(bytes)
        val xml = entries["word/document.xml"] ?: return ParsedOfficeDocument.RichTextDoc(emptyList())
        val doc = parseXml(xml)
        val body = doc.getElementsByTagNameNS("*", "body").item(0) as? Element
            ?: return ParsedOfficeDocument.RichTextDoc(emptyList())
        val blocks = mutableListOf<DocBlock>()
        val children = body.childNodes
        for (i in 0 until children.length) {
            val el = children.item(i) as? Element ?: continue
            when (localName(el)) {
                "p" -> parseDocxParagraph(el)?.let { blocks += it }
                "tbl" -> {
                    val rows = parseDocxTable(el)
                    if (rows.isNotEmpty()) blocks += DocBlock.Table(rows)
                }
            }
        }
        return ParsedOfficeDocument.RichTextDoc(blocks)
    }

    private fun parseDocxParagraph(pEl: Element): DocBlock? {
        val text = buildDocxRunText(pEl).trim()
        if (text.isEmpty()) return null
        val pPr = firstDirectChild(pEl, "pPr")
        val styleVal = pPr?.let { firstDirectChild(it, "pStyle")?.getAttribute("w:val") }.orEmpty()
        val isHeading = styleVal.startsWith("Heading", ignoreCase = true) ||
            styleVal.startsWith("Title", ignoreCase = true)
        if (isHeading) {
            val level = styleVal.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 6) ?: 1
            return DocBlock.Heading(level, text)
        }
        val isList = pPr?.let { firstDirectChild(it, "numPr") != null } == true
        return if (isList) DocBlock.BulletItem(text) else DocBlock.Paragraph(text)
    }

    private fun buildDocxRunText(node: Node): String {
        val sb = StringBuilder()
        fun walk(n: Node) {
            if (n.nodeType == Node.ELEMENT_NODE) {
                val el = n as Element
                when (localName(el)) {
                    "t" -> sb.append(el.textContent.orEmpty())
                    "tab" -> sb.append('\t')
                    "br", "cr" -> sb.append('\n')
                    else -> {
                        val kids = el.childNodes
                        for (j in 0 until kids.length) walk(kids.item(j))
                    }
                }
            }
        }
        walk(node)
        return sb.toString()
    }

    private fun parseDocxTable(tblEl: Element): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val kids = tblEl.childNodes
        for (i in 0 until kids.length) {
            val tr = kids.item(i) as? Element ?: continue
            if (localName(tr) != "tr") continue
            val cells = mutableListOf<String>()
            val trKids = tr.childNodes
            for (j in 0 until trKids.length) {
                val tc = trKids.item(j) as? Element ?: continue
                if (localName(tc) != "tc") continue
                val cellLines = mutableListOf<String>()
                val tcKids = tc.childNodes
                for (k in 0 until tcKids.length) {
                    val p = tcKids.item(k) as? Element ?: continue
                    if (localName(p) == "p") {
                        val t = buildDocxRunText(p).trim()
                        if (t.isNotEmpty()) cellLines += t
                    }
                }
                cells += cellLines.joinToString("\n")
            }
            if (cells.isNotEmpty()) rows += cells
        }
        return rows
    }

    private fun parseOdt(bytes: ByteArray): ParsedOfficeDocument.RichTextDoc {
        val entries = unzipEntries(bytes)
        val xml = entries["content.xml"] ?: return ParsedOfficeDocument.RichTextDoc(emptyList())
        val doc = parseXml(xml)
        val textBody = doc.getElementsByTagNameNS("*", "text").item(0) as? Element
            ?: return ParsedOfficeDocument.RichTextDoc(emptyList())
        val blocks = mutableListOf<DocBlock>()
        fun walkBody(container: Element) {
            val kids = container.childNodes
            for (i in 0 until kids.length) {
                val el = kids.item(i) as? Element ?: continue
                when (localName(el)) {
                    "h" -> {
                        val t = el.textContent.orEmpty().trim()
                        val lvl = (el.getAttribute("text:outline-level").toIntOrNull() ?: 1).coerceIn(1, 6)
                        if (t.isNotEmpty()) blocks += DocBlock.Heading(lvl, t)
                    }
                    "p" -> {
                        val t = el.textContent.orEmpty().trim()
                        if (t.isNotEmpty()) blocks += DocBlock.Paragraph(t)
                    }
                    "list" -> {
                        val items = el.getElementsByTagNameNS("*", "list-item")
                        for (j in 0 until items.length) {
                            val t = items.item(j).textContent.orEmpty().trim()
                            if (t.isNotEmpty()) blocks += DocBlock.BulletItem(t)
                        }
                    }
                    "table" -> {
                        val rows = mutableListOf<List<String>>()
                        val rowNodes = el.childNodes
                        for (r in 0 until rowNodes.length) {
                            val rowEl = rowNodes.item(r) as? Element ?: continue
                            if (localName(rowEl) != "table-row") continue
                            val cells = mutableListOf<String>()
                            val cNodes = rowEl.childNodes
                            for (c in 0 until cNodes.length) {
                                val cellEl = cNodes.item(c) as? Element ?: continue
                                if (localName(cellEl) == "table-cell") {
                                    cells += collectTextByLocalName(cellEl, "p").trim()
                                }
                            }
                            if (cells.isNotEmpty()) rows += cells
                        }
                        if (rows.isNotEmpty()) blocks += DocBlock.Table(rows)
                    }
                    else -> walkBody(el)
                }
            }
        }
        walkBody(textBody)
        return ParsedOfficeDocument.RichTextDoc(blocks)
    }

    private fun parseRtf(bytes: ByteArray): ParsedOfficeDocument.RichTextDoc {
        val raw = bytes.toString(Charsets.ISO_8859_1)
        val cp1252 = runCatching { Charset.forName("windows-1252") }.getOrDefault(Charsets.ISO_8859_1)
        val skipGroups = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "object", "header", "footer")
        val out = StringBuilder()
        var depth = 0
        var skipDepth = -1
        var i = 0
        val n = raw.length
        while (i < n) {
            val ch = raw[i]
            when (ch) {
                '{' -> {
                    depth++
                    if (skipDepth < 0) {
                        var j = i + 1
                        while (j < n && raw[j] == ' ') j++
                        if (j < n && raw[j] == '\\') {
                            val wordStart = if (j + 1 < n && raw[j + 1] == '*') j + 2 else j + 1
                            var k = wordStart
                            if (wordStart < n && raw[wordStart] == '\\') {
                                k = wordStart + 1
                            }
                            var w = k
                            while (w < n && raw[w].isLetter()) w++
                            val word = raw.substring(k, w)
                            if (word in skipGroups || (j + 1 < n && raw[j + 1] == '*')) {
                                skipDepth = depth
                            }
                        }
                    }
                    i++
                }
                '}' -> {
                    if (skipDepth == depth) skipDepth = -1
                    depth = (depth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    i++
                    if (i >= n) break
                    val next = raw[i]
                    if (skipDepth >= 0) {
                        if (next == '\'' && i + 2 < n) i += 3 else i++
                        continue
                    }
                    when (next) {
                        '\\', '{', '}' -> {
                            out.append(next)
                            i++
                        }
                        '\'' -> {
                            if (i + 2 < n) {
                                val hex = raw.substring(i + 1, i + 3).toIntOrNull(16)
                                if (hex != null) out.append(String(byteArrayOf(hex.toByte()), cp1252))
                                i += 3
                            } else {
                                i++
                            }
                        }
                        '~' -> {
                            out.append(' ')
                            i++
                        }
                        else -> {
                            val start = i
                            while (i < n && raw[i].isLetter()) i++
                            val word = raw.substring(start, i)
                            val numStart = i
                            if (i < n && (raw[i] == '-' || raw[i].isDigit())) {
                                i++
                                while (i < n && raw[i].isDigit()) i++
                            }
                            val param = raw.substring(numStart, i).toIntOrNull()
                            if (i < n && raw[i] == ' ') i++
                            when (word) {
                                "par", "line" -> out.append('\n')
                                "tab" -> out.append('\t')
                                "u" -> if (param != null) {
                                    val code = if (param < 0) param + 65536 else param
                                    out.append(code.toChar())
                                    if (i < n && raw[i] == '?') i++
                                }
                            }
                        }
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (skipDepth < 0) out.append(ch)
                    i++
                }
            }
        }
        val blocks = out.toString()
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { DocBlock.Paragraph(it) }
        return ParsedOfficeDocument.RichTextDoc(blocks)
    }

    private fun parsePptx(bytes: ByteArray): ParsedOfficeDocument.PresentationDoc {
        val entries = unzipEntries(bytes)
        val slideRegex = Regex("""^ppt/slides/slide(\d+)\.xml$""", RegexOption.IGNORE_CASE)
        val slidePaths = entries.keys
            .mapNotNull { path -> slideRegex.matchEntire(path)?.let { it.groupValues[1].toInt() to path } }
            .sortedBy { it.first }
        val slides = slidePaths.map { (num, path) ->
            val doc = parseXml(entries[path]!!)
            val pNodes = doc.getElementsByTagNameNS("*", "p")
            val lines = mutableListOf<String>()
            for (i in 0 until pNodes.length) {
                val pEl = pNodes.item(i) as? Element ?: continue
                val txt = collectTextByLocalName(pEl, "t").trim()
                if (txt.isNotEmpty()) lines += txt
            }
            SlideItem(
                number = num,
                title = lines.firstOrNull().orEmpty(),
                bullets = if (lines.size > 1) lines.drop(1) else emptyList(),
            )
        }
        return ParsedOfficeDocument.PresentationDoc(slides)
    }

    private fun parseOdp(bytes: ByteArray): ParsedOfficeDocument.PresentationDoc {
        val entries = unzipEntries(bytes)
        val xml = entries["content.xml"] ?: return ParsedOfficeDocument.PresentationDoc(emptyList())
        val doc = parseXml(xml)
        val pages = doc.getElementsByTagNameNS("*", "page")
        val slides = mutableListOf<SlideItem>()
        for (i in 0 until pages.length) {
            val pageEl = pages.item(i) as? Element ?: continue
            val pNodes = pageEl.getElementsByTagNameNS("*", "p")
            val lines = mutableListOf<String>()
            for (j in 0 until pNodes.length) {
                val txt = pNodes.item(j).textContent.orEmpty().trim()
                if (txt.isNotEmpty()) lines += txt
            }
            slides += SlideItem(
                number = i + 1,
                title = lines.firstOrNull().orEmpty(),
                bullets = if (lines.size > 1) lines.drop(1) else emptyList(),
            )
        }
        return ParsedOfficeDocument.PresentationDoc(slides)
    }

    private fun unzipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.replace('\\', '/').trimStart('/')
                    if (name.isNotEmpty() && !name.contains("..")) {
                        val buffer = ByteArray(8192)
                        val acc = java.io.ByteArrayOutputStream()
                        var total = 0
                        var read = zis.read(buffer)
                        while (read > 0 && total < MAX_ZIP_ENTRY_BYTES) {
                            acc.write(buffer, 0, read)
                            total += read
                            read = zis.read(buffer)
                        }
                        if (total < MAX_ZIP_ENTRY_BYTES) {
                            out[name] = acc.toByteArray()
                        }
                    }
                }
                entry = zis.nextEntry
            }
        }
        return out
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { isExpandEntityReferences = false }
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun localName(node: Node): String =
        node.localName ?: node.nodeName.substringAfter(':')

    private fun firstDirectChild(parent: Element, name: String): Element? {
        val kids = parent.childNodes
        for (i in 0 until kids.length) {
            val el = kids.item(i) as? Element ?: continue
            if (localName(el) == name) return el
        }
        return null
    }

    private fun firstChildText(parent: Element, name: String): String? {
        val nodes = parent.getElementsByTagNameNS("*", name)
        return if (nodes.length > 0) nodes.item(0).textContent else null
    }

    private fun collectTextByLocalName(parent: Element, name: String): String {
        val nodes = parent.getElementsByTagNameNS("*", name)
        val sb = StringBuilder()
        for (i in 0 until nodes.length) {
            if (name == "p" && sb.isNotEmpty()) sb.append('\n')
            sb.append(nodes.item(i).textContent.orEmpty())
        }
        return sb.toString()
    }
}
