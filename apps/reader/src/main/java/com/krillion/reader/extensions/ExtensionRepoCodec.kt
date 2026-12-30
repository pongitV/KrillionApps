package com.krillion.reader.extensions

import com.krillion.core.common.KrillionJson
import com.krillion.reader.model.ProtoWire
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.net.URI
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Decodificador puro JVM para repositórios de extensões (`index.pb` e `index.min.json`)
 * e catálogos OPDS Atom XML (Komga, Kavita, Calibre, Standard Ebooks).
 */
object ExtensionRepoCodec {

    fun parseRepoIndex(repoUrl: String, rawBytes: ByteArray): ExtensionRepo? {
        val decompressed = runCatching { ProtoWire.maybeGunzip(rawBytes) }.getOrDefault(rawBytes)
        val trimmed = decompressed.take(32).toByteArray().toString(Charsets.UTF_8).trimStart()
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseLegacyJsonIndex(repoUrl, decompressed.toString(Charsets.UTF_8))
        } else {
            parseProtobufIndex(repoUrl, decompressed)
        }
    }

    /**
     * Formato Keiyoushi/Mihon `index.pb`:
     * root: f1=name, f2=shortName, f3=signingKeyFingerprint, f4=(f1=website), f101=(repeated f1=Extension)
     * Extension: f1=name, f2=pkg, f3=(f1=apkUrl, f2=iconUrl), f4=libVersion, f5=versionCode,
     *            f6=versionName, f7=contentWarning, f8=(f1=id, f2=name, f3=lang, f4=baseUrl)
     */
    fun parseProtobufIndex(repoUrl: String, rawBytes: ByteArray): ExtensionRepo? {
        return runCatching {
            val data = ProtoWire.maybeGunzip(rawBytes)
            val top = ProtoWire.parseMessage(data)
            val name = top[1]?.firstOrNull()?.asString().orEmpty()
            val shortName = top[2]?.firstOrNull()?.asString().orEmpty()
            val fpField = top[3]?.firstOrNull()
            val fingerprint = if (fpField == null || fpField.bytes.isEmpty()) {
                ""
            } else if (fpField.bytes.size == 32) {
                fpField.bytes.joinToString("") { "%02x".format(it) }
            } else {
                val asText = fpField.asString().trim()
                if (asText.isNotEmpty() && asText.all { it in ' '..'~' }) {
                    asText
                } else {
                    fpField.bytes.joinToString("") { "%02x".format(it) }
                }
            }
            val linksMap = top[4]?.firstOrNull()?.bytes?.let { ProtoWire.parseMessage(it) }
            val website = linksMap?.get(1)?.firstOrNull()?.asString().orEmpty()

            val extContainer = top[101]?.firstOrNull()?.bytes?.let { ProtoWire.parseMessage(it) }
            val rawExts = extContainer?.get(1).orEmpty()
            val extensions = rawExts.mapNotNull { extField ->
                val m = ProtoWire.parseMessage(extField.bytes)
                val extName = m[1]?.firstOrNull()?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val pkg = m[2]?.firstOrNull()?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val linkMsg = m[3]?.firstOrNull()?.bytes?.let { ProtoWire.parseMessage(it) }
                val apkUrl = linkMsg?.get(1)?.firstOrNull()?.asString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val iconUrl = linkMsg[2]?.firstOrNull()?.asString().orEmpty()
                val libVer = m[4]?.firstOrNull()?.asString().orEmpty().ifBlank { "1.6" }
                val verCode = m[5]?.firstOrNull()?.varint ?: 0L
                val verName = m[6]?.firstOrNull()?.asString().orEmpty()
                val contentWarn = (m[7]?.firstOrNull()?.varint ?: 0L).toInt()
                val sources = m[8].orEmpty().mapNotNull { sf ->
                    val sm = ProtoWire.parseMessage(sf.bytes)
                    val sid = sm[1]?.firstOrNull()?.varint ?: return@mapNotNull null
                    val sname = sm[2]?.firstOrNull()?.asString().orEmpty().ifBlank { extName }
                    val slang = sm[3]?.firstOrNull()?.asString().orEmpty().ifBlank { "all" }
                    val sbase = sm[4]?.firstOrNull()?.asString().orEmpty()
                    RepoSourceInfo(id = sid, name = sname, lang = slang, baseUrl = sbase)
                }
                RepoExtensionInfo(
                    name = extName,
                    pkgName = pkg,
                    apkUrl = apkUrl,
                    iconUrl = iconUrl,
                    libVersion = libVer,
                    versionCode = verCode,
                    versionName = verName,
                    contentWarning = contentWarn,
                    repoFingerprint = fingerprint,
                    sources = sources,
                )
            }
            if (extensions.isEmpty() && name.isBlank()) return null
            ExtensionRepo(
                baseUrl = repoUrl.trim(),
                name = name.ifBlank { repoUrl.substringAfter("://").substringBefore('/') },
                shortName = shortName,
                website = website,
                signingKeyFingerprint = fingerprint,
                lastSyncedMillis = System.currentTimeMillis(),
                cachedExtensions = extensions,
            )
        }.getOrNull()
    }

    /**
     * Formato legado `index.min.json` / `index.json`.
     */
    fun parseLegacyJsonIndex(repoUrl: String, rawJson: String): ExtensionRepo? {
        val baseDir = repoUrl.substringBeforeLast('/', repoUrl)
        val parsedList = KrillionJson.parseObject("{\"items\":$rawJson}")?.get("items") as? List<*> ?: return null
        val extensions = parsedList.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val name = (m["name"] as? String)?.removePrefix("Tachiyomi: ")?.trim() ?: return@mapNotNull null
            val pkg = m["pkg"] as? String ?: return@mapNotNull null
            val apk = m["apk"] as? String ?: return@mapNotNull null
            val lang = (m["lang"] as? String).orEmpty().ifBlank { "all" }
            val code = (m["code"] as? Number)?.toLong() ?: 0L
            val version = (m["version"] as? String).orEmpty()
            val nsfw = if (((m["nsfw"] as? Number)?.toInt() ?: 0) > 0) 2 else 0
            val sources = (m["sources"] as? List<*>)?.mapNotNull { sItem ->
                val sm = sItem as? Map<*, *> ?: return@mapNotNull null
                val sid = (sm["id"] as? String)?.toLongOrNull()
                    ?: (sm["id"] as? Number)?.toLong()
                    ?: return@mapNotNull null
                RepoSourceInfo(
                    id = sid,
                    name = (sm["name"] as? String).orEmpty().ifBlank { name },
                    lang = (sm["lang"] as? String).orEmpty().ifBlank { lang },
                    baseUrl = (sm["baseUrl"] as? String).orEmpty(),
                )
            }.orEmpty()
            val apkUrl = if (apk.startsWith("http", ignoreCase = true)) apk else "$baseDir/apk/$apk"
            if (!apkUrl.startsWith("https://", ignoreCase = true)) return@mapNotNull null
            val iconUrl = "$baseDir/icon/$pkg.png"
            RepoExtensionInfo(
                name = name,
                pkgName = pkg,
                apkUrl = apkUrl,
                iconUrl = iconUrl,
                libVersion = version.split('.').take(2).joinToString(".").ifBlank { "1.4" },
                versionCode = code,
                versionName = version,
                contentWarning = nsfw,
                sources = sources,
            )
        }
        return ExtensionRepo(
            baseUrl = repoUrl.trim(),
            name = repoUrl.substringAfter("://").substringBefore('/'),
            lastSyncedMillis = System.currentTimeMillis(),
            cachedExtensions = extensions,
        )
    }

    /**
     * Parser OPDS Atom XML para livros/revistas/mangás de bibliotecas abertas ou auto-hospedadas.
     */
    fun parseOpdsFeed(baseUrl: String, xmlBytes: ByteArray): OpdsFeedPage? {
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            }
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            val feedTitle = firstText(doc.documentElement, "title").ifBlank { "OPDS" }
            var nextUrl: String? = null
            val rootKids = doc.documentElement.childNodes
            for (i in 0 until rootKids.length) {
                val el = rootKids.item(i) as? Element ?: continue
                if (localName(el) == "link" && el.getAttribute("rel").equals("next", ignoreCase = true)) {
                    nextUrl = resolveUrl(baseUrl, el.getAttribute("href"))
                }
            }
            val entryNodes = doc.getElementsByTagNameNS("*", "entry")
            val entries = mutableListOf<OpdsEntry>()
            for (i in 0 until entryNodes.length) {
                val el = entryNodes.item(i) as? Element ?: continue
                val title = firstText(el, "title").trim().ifBlank { continue }
                val id = firstText(el, "id").ifBlank { title }
                val summary = firstText(el, "summary").ifBlank { firstText(el, "content") }
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                val author = el.getElementsByTagNameNS("*", "author").let { aList ->
                    if (aList.length > 0) firstText(aList.item(0) as Element, "name").trim() else ""
                }
                var coverUrl: String? = null
                var acqUrl: String? = null
                var acqMime = ""
                var navUrl: String? = null
                val links = el.getElementsByTagNameNS("*", "link")
                for (j in 0 until links.length) {
                    val lk = links.item(j) as? Element ?: continue
                    val rel = lk.getAttribute("rel").lowercase()
                    val type = lk.getAttribute("type").lowercase()
                    val href = resolveUrl(baseUrl, lk.getAttribute("href")) ?: continue
                    when {
                        rel.contains("opds-spec.org/image") || rel.contains("thumbnail") -> {
                            if (coverUrl == null || rel.contains("thumbnail")) coverUrl = href
                        }
                        rel.contains("acquisition") || type.contains("epub") || type.contains("pdf") || type.contains("cbz") -> {
                            if (acqUrl == null || type.contains("epub") || type.contains("cbz")) {
                                acqUrl = href
                                acqMime = type
                            }
                        }
                        type.contains("opds-catalog") || rel == "subsection" -> {
                            if (navUrl == null) navUrl = href
                        }
                    }
                }
                entries += OpdsEntry(
                    id = id,
                    title = title,
                    author = author,
                    summary = summary,
                    coverUrl = coverUrl,
                    acquisitionUrl = acqUrl,
                    acquisitionMime = acqMime,
                    navigationUrl = navUrl,
                )
            }
            OpdsFeedPage(title = feedTitle, entries = entries, nextPageUrl = nextUrl)
        }.getOrNull()
    }

    private fun resolveUrl(baseUrl: String, href: String): String? {
        val trimmed = href.trim()
        if (trimmed.isEmpty()) return null
        return runCatching { URI(baseUrl).resolve(trimmed).toString() }.getOrDefault(trimmed)
    }

    private fun localName(node: Node): String =
        node.localName ?: node.nodeName.substringAfter(':')

    private fun firstText(parent: Element, local: String): String {
        val nodes = parent.getElementsByTagNameNS("*", local)
        return if (nodes.length > 0) nodes.item(0).textContent.orEmpty() else ""
    }
}
