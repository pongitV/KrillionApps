package com.krillion.reader

import com.krillion.reader.extensions.ExtensionRepoCodec
import com.krillion.reader.model.ProtoWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExtensionRepoCodecTest {

    @Test
    fun parseLegacyJsonRepo() {
        val json = """
            [
              {
                "name": "Tachiyomi: ExampleSource",
                "pkg": "eu.kanade.tachiyomi.extension.en.example",
                "apk": "example.apk",
                "lang": "en",
                "code": 14,
                "version": "1.4.14",
                "nsfw": 0,
                "sources": [{"id": "123456789", "name": "ExampleSource", "lang": "en", "baseUrl": "https://example.com"}]
              }
            ]
        """.trimIndent()
        val repo = ExtensionRepoCodec.parseRepoIndex("https://example.org/repo/index.min.json", json.toByteArray())
        assertNotNull(repo)
        assertEquals(1, repo!!.cachedExtensions.size)
        assertEquals("ExampleSource", repo.cachedExtensions[0].name)
        assertEquals("https://example.org/repo/apk/example.apk", repo.cachedExtensions[0].apkUrl)
        assertEquals(123456789L, repo.cachedExtensions[0].sources[0].id)
    }

    @Test
    fun parseSyntheticIndexPb() {
        val w = ProtoWire.Writer().apply {
            writeStringField(1, "Keiyoushi")
            writeStringField(2, "KEI")
            writeMessageField(101) {
                writeMessageField(1) {
                    writeStringField(1, "MangaDex")
                    writeStringField(2, "eu.kanade.tachiyomi.extension.all.mangadex")
                    writeMessageField(3) {
                        writeStringField(1, "https://example.com/mangadex.apk")
                    }
                    writeStringField(4, "1.6")
                    writeVarintField(5, 106009L)
                    writeStringField(6, "1.6.9")
                    writeMessageField(8) {
                        writeVarintField(1, 2499283573021220255L)
                        writeStringField(2, "MangaDex")
                        writeStringField(3, "all")
                        writeStringField(4, "https://mangadex.org")
                    }
                }
            }
        }
        val gz = ProtoWire.gzip(w.toByteArray())
        val repo = ExtensionRepoCodec.parseRepoIndex("https://example.com/index.pb", gz)
        assertNotNull(repo)
        assertEquals("Keiyoushi", repo!!.name)
        assertEquals("KEI", repo.shortName)
        assertEquals(1, repo.cachedExtensions.size)
        assertEquals("MangaDex", repo.cachedExtensions[0].name)
        assertEquals(2499283573021220255L, repo.cachedExtensions[0].sources[0].id)
    }

    @Test
    fun parseOpdsFeed() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Standard Ebooks</title>
              <entry>
                <id>urn:book:1</id>
                <title>Dom Casmurro</title>
                <author><name>Machado de Assis</name></author>
                <summary>Classic Brazilian novel</summary>
                <link rel="http://opds-spec.org/image/thumbnail" href="/covers/dom.jpg" type="image/jpeg"/>
                <link rel="http://opds-spec.org/acquisition" href="/books/dom.epub" type="application/epub+zip"/>
              </entry>
            </feed>
        """.trimIndent()
        val page = ExtensionRepoCodec.parseOpdsFeed("https://books.example/opds", xml.toByteArray(Charsets.UTF_8))
        assertNotNull(page)
        assertEquals("Standard Ebooks", page!!.title)
        assertEquals(1, page.entries.size)
        assertEquals("Dom Casmurro", page.entries[0].title)
        assertEquals("https://books.example/covers/dom.jpg", page.entries[0].coverUrl)
        assertEquals("https://books.example/books/dom.epub", page.entries[0].acquisitionUrl)
    }
}
