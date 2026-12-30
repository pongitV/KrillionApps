package com.krillion.reader.extensions

import eu.kanade.tachiyomi.source.Source

/**
 * Repositório externo de extensões (formato Komikku/Mihon `index.pb` ou legado `index.min.json`).
 */
data class ExtensionRepo(
    val baseUrl: String,
    val name: String,
    val shortName: String = "",
    val website: String = "",
    val signingKeyFingerprint: String = "",
    val lastSyncedMillis: Long = 0L,
    val cachedExtensions: List<RepoExtensionInfo> = emptyList(),
)

data class RepoSourceInfo(
    val id: Long,
    val name: String,
    val lang: String,
    val baseUrl: String = "",
)

data class RepoExtensionInfo(
    val name: String,
    val pkgName: String,
    val apkUrl: String,
    val iconUrl: String = "",
    val libVersion: String = "1.6",
    val versionCode: Long = 0L,
    val versionName: String = "",
    val contentWarning: Int = 0, // 0=Safe, 1=Mixed, 2=NSFW
    val repoFingerprint: String = "",
    val sources: List<RepoSourceInfo> = emptyList(),
) {
    val isNsfw: Boolean get() = contentWarning >= 2
    val primaryLang: String get() = sources.firstOrNull()?.lang ?: "all"
}

/**
 * Catálogo OPDS (Komga, Kavita, Calibre-Web, Standard Ebooks, Project Gutenberg).
 */
data class OpdsFeedConfig(
    val id: String,
    val name: String,
    val url: String,
)

data class OpdsEntry(
    val id: String,
    val title: String,
    val author: String = "",
    val summary: String = "",
    val coverUrl: String? = null,
    val acquisitionUrl: String? = null,
    val acquisitionMime: String = "",
    val navigationUrl: String? = null,
)

data class OpdsFeedPage(
    val title: String,
    val entries: List<OpdsEntry>,
    val nextPageUrl: String? = null,
)

data class InstalledExtension(
    val pkgName: String,
    val name: String,
    val versionName: String,
    val versionCode: Long,
    val libVersion: String,
    val isNsfw: Boolean,
    val isPrivate: Boolean,
    val signatureSha256: String,
    val sources: List<Source>,
)

data class LoadedSourceEntry(
    val id: Long,
    val name: String,
    val lang: String,
    val pkgName: String,
    val source: Source? = null,
    val opdsFeed: OpdsFeedConfig? = null,
)
