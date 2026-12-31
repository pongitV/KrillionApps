package com.krillion.reader.model

import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Parser puro JVM para EPUB (container.xml, OPF spine, metadados, XHTML para parágrafos),
 * além de texto/Markdown e busca local sem dependências externas.
 */
object EpubParser {
    private val binaryExtensions = setOf("png", "jpg", "jpeg", "gif", "webp", "woff", "woff2", "ttf", "css")
    fun parseEpubFile(file: File, fallbackTitle: String): ParsedBook {
        return file.inputStream().buffered().use { parseStream(it, fallbackTitle) }
    }

    fun parseEpubBytes(bytes: ByteArray, fallbackTitle: String): ParsedBook =
        parseStream(ByteArrayInputStream(bytes), fallbackTitle)

    private fun parseStream(source: java.io.InputStream, fallbackTitle: String): ParsedBook {
        val entries = LinkedHashMap<String, ByteArray>()
        val maxEntryBytes = 8L * 1024L * 1024L
        val maxTotalBytes = 48L * 1024L * 1024L
        var totalBytes = 0L
        ZipInputStream(source).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val norm = normalizeZipPath(entry.name)
                    if (norm.isNotEmpty() && !norm.contains("..")) {
                        val keep = norm.substringAfterLast('.').lowercase() !in binaryExtensions
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(16 * 1024)
                        var entryBytes = 0L
                        while (true) {
                            val read = zis.read(buf)
                            if (read <= 0) break
                            entryBytes += read
                            totalBytes += read
                            if (entryBytes > maxEntryBytes || totalBytes > maxTotalBytes) {
                                return ParsedBook(fallbackTitle, "", emptyList())
                            }
                            if (keep) out.write(buf, 0, read)
                        }
                        // O leitor de texto não exibe imagens, fontes ou folhas de estilo.
                        if (keep) {
                            entries[norm] = out.toByteArray()
                        }
                    }
                }
                entry = zis.nextEntry
            }
        }

        val containerXml = entries["META-INF/container.xml"]?.toString(Charsets.UTF_8).orEmpty()
        val opfPath = extractAttribute(containerXml, "full-path")
            ?.let(::normalizeZipPath)
            ?: entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            ?: return ParsedBook(fallbackTitle, "", emptyList())

        val opfDir = opfPath.substringBeforeLast('/', "")
        val opfXml = entries[opfPath]?.toString(Charsets.UTF_8).orEmpty()
        val title = extractTagText(opfXml, "title")?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val author = extractTagText(opfXml, "creator").orEmpty()

        val manifest = LinkedHashMap<String, String>()
        val itemRegex = Regex("<item\\b([^>]*)/?>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        for (match in itemRegex.findAll(opfXml)) {
            val attrs = match.groupValues[1]
            val id = extractAttrFromFragment(attrs, "id") ?: continue
            val href = extractAttrFromFragment(attrs, "href") ?: continue
            manifest[id] = resolveRelative(opfDir, href)
        }

        val spinePaths = mutableListOf<String>()
        val itemRefRegex = Regex("<itemref\\b([^>]*)/?>", setOf(RegexOption.IGNORE_CASE))
        for (match in itemRefRegex.findAll(opfXml)) {
            val idRef = extractAttrFromFragment(match.groupValues[1], "idref") ?: continue
            manifest[idRef]?.let { spinePaths += it }
        }

        val chapters = mutableListOf<ParsedChapter>()
        val candidatePaths = if (spinePaths.isNotEmpty()) {
            spinePaths
        } else {
            entries.keys.filter { it.endsWith(".xhtml", true) || it.endsWith(".html", true) }.sorted()
        }

        candidatePaths.forEach { path ->
            val raw = entries[path]?.toString(Charsets.UTF_8) ?: return@forEach
            val paragraphs = htmlToParagraphs(raw)
            if (paragraphs.isEmpty()) return@forEach
            val heading = extractTagText(raw, "title")?.takeIf { it.isNotBlank() }
                ?: extractTagText(raw, "h1")?.takeIf { it.isNotBlank() }
                ?: extractTagText(raw, "h2")?.takeIf { it.isNotBlank() }
                ?: "Chapter ${chapters.size + 1}"
            chapters += ParsedChapter(
                index = chapters.size,
                title = decodeEntities(heading).trim(),
                paragraphs = paragraphs,
            )
        }

        return ParsedBook(
            title = decodeEntities(title).trim(),
            author = decodeEntities(author).trim(),
            chapters = chapters,
        )
    }

    fun parsePlainText(raw: String, title: String, isMarkdown: Boolean): ParsedBook {
        val lines = raw.replace("\r\n", "\n").split('\n')
        if (!isMarkdown) {
            val paragraphs = raw.replace("\r\n", "\n")
                .split(Regex("\n\\s*\n+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val chunked = if (paragraphs.size <= 40) {
                listOf(ParsedChapter(0, title, paragraphs.ifEmpty { listOf("") }))
            } else {
                paragraphs.chunked(40).mapIndexed { idx, chunk ->
                    ParsedChapter(idx, "Part ${idx + 1}", chunk)
                }
            }
            return ParsedBook(title, "", chunked)
        }

        val chapters = mutableListOf<ParsedChapter>()
        var currentTitle = title
        val buffer = mutableListOf<String>()
        fun flush() {
            if (buffer.isNotEmpty()) {
                chapters += ParsedChapter(chapters.size, currentTitle, buffer.toList())
                buffer.clear()
            }
        }
        val paragraphBuilder = StringBuilder()
        fun flushParagraph() {
            val p = paragraphBuilder.toString().trim()
            if (p.isNotEmpty()) buffer += p
            paragraphBuilder.clear()
        }
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("# ")) {
                flushParagraph()
                flush()
                currentTitle = trimmed.removePrefix("# ").trim().ifEmpty { title }
            } else if (trimmed.isEmpty()) {
                flushParagraph()
            } else {
                if (paragraphBuilder.isNotEmpty()) paragraphBuilder.append(' ')
                paragraphBuilder.append(trimmed.removePrefix("## ").removePrefix("### "))
            }
        }
        flushParagraph()
        flush()
        return ParsedBook(
            title = title,
            author = "",
            chapters = chapters.ifEmpty { listOf(ParsedChapter(0, title, listOf(""))) },
        )
    }

    fun search(book: ParsedBook, query: String, maxHits: Int = 40): List<ReaderSearchHit> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val hits = mutableListOf<ReaderSearchHit>()
        for (chapter in book.chapters) {
            for (paragraph in chapter.paragraphs) {
                val lower = paragraph.lowercase(Locale.US)
                val pos = lower.indexOf(q)
                if (pos >= 0) {
                    val start = (pos - 36).coerceAtLeast(0)
                    val end = (pos + q.length + 54).coerceAtMost(paragraph.length)
                    val snippet = paragraph.substring(start, end).trim()
                    hits += ReaderSearchHit(chapter.index, chapter.title, snippet)
                    if (hits.size >= maxHits) return hits
                }
            }
        }
        return hits
    }

    internal fun htmlToParagraphs(html: String): List<String> {
        val body = Regex("<body\\b[^>]*>(.*?)</body>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1) ?: html
        val cleaned = body
            .replace(Regex("<(script|style)\\b[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("</?(p|div|h[1-6]|li|br|blockquote)\\b[^>]*>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]+>"), "")
        return decodeEntities(cleaned)
            .split(Regex("\n{2,}"))
            .map { line -> line.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun extractTagText(xml: String, localTag: String): String? {
        val regex = Regex("<(?:[a-zA-Z0-9_-]+:)?$localTag\\b[^>]*>(.*?)</(?:[a-zA-Z0-9_-]+:)?$localTag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return regex.find(xml)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")
    }

    private fun extractAttribute(xml: String, attrName: String): String? =
        Regex("\\b$attrName\\s*=\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(xml)?.groupValues?.get(1)

    private fun extractAttrFromFragment(attrs: String, attrName: String): String? =
        Regex("\\b$attrName\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .find(attrs)?.groupValues?.get(1)

    private fun normalizeZipPath(path: String): String =
        path.replace('\\', '/').trimStart('/').substringBefore('#')

    private fun resolveRelative(baseDir: String, href: String): String {
        val cleanHref = href.substringBefore('#').replace('\\', '/')
        if (baseDir.isEmpty()) return cleanHref.trimStart('/')
        val combined = "$baseDir/$cleanHref".split('/')
        val stack = ArrayDeque<String>()
        for (part in combined) {
            when (part) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeLast()
                else -> stack.addLast(part)
            }
        }
        return stack.joinToString("/")
    }

    private fun decodeEntities(input: String): String = input
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace(Regex("&#(\\d+);")) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
        }
}
