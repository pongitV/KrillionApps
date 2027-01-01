package com.krillion.reader

import com.krillion.reader.extensions.*
import eu.kanade.tachiyomi.source.online.HttpSource
import org.junit.Assert.*
import org.junit.Test

class SourceResolutionTest {
    private fun source(key: Long, locale: String) = object : HttpSource() {
        override val id = key
        override val name = "Library"
        override val lang = locale
        override val baseUrl = "https://example.org"
        override val supportsLatest = true
    }

    @Test fun resolvesByPackageAndLanguageWithoutGuessingAmbiguousNames() {
        val en = source(21L, "en")
        val pt = source(22L, "pt-BR")
        val installed = InstalledExtension("pkg", "Library", "1", 1, "1.6", false, true, "", listOf(en, pt))
        val ext = RepoExtensionInfo("Library", "pkg", "", sources = listOf(RepoSourceInfo(10, "Library", "en")))
        val repo = ExtensionRepo("", "", cachedExtensions = listOf(ext))
        val result = resolveSources(listOf(installed), listOf(repo), mapOf(
            10L to "Library", 11L to "Library", 12L to "Library (PT-BR)", 21L to "Library (PT-BR)",
        ))
        assertSame(en, result[10L])
        assertNull(result[11L])
        assertSame(pt, result[12L])
        assertSame(en, result[21L])
        assertSame(pt, result[22L])
    }
}
