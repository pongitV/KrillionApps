package com.krillion.music.model

import java.text.Normalizer

data class SpotifyImportResult(
    val matchedUris: List<String>,
    val matchedCount: Int,
    val totalRows: Int,
)

/**
 * Codec puro para exportação/importação de playlists `.m3u8` e importação de CSV exportado do Spotify
 * cruzando automaticamente com faixas locais da biblioteca.
 */
object PlaylistCodec {
    fun exportM3u8(playlistName: String, tracks: List<AudioTrackItem>): String {
        val sb = StringBuilder()
        sb.append("#EXTM3U\n")
        sb.append("#PLAYLIST:").append(playlistName.replace("\n", " ").trim()).append('\n')
        for (t in tracks) {
            val secs = (t.durationMs / 1000L).coerceAtLeast(0L)
            sb.append("#EXTINF:").append(secs).append(',').append(t.artist).append(" - ").append(t.title).append('\n')
            sb.append(t.uriString).append('\n')
        }
        return sb.toString()
    }

    fun parseM3u8(raw: String, libraryTracks: List<AudioTrackItem>): List<String> {
        if (raw.isBlank() || libraryTracks.isEmpty()) return emptyList()
        val byUri = libraryTracks.associateBy { it.uriString }
        val byNormalizedTitleArtist = libraryTracks.associateBy {
            "${normalize(it.artist)}|${normalize(it.title)}"
        }
        val byNormalizedTitle = libraryTracks.associateBy { normalize(it.title) }

        val resolved = linkedSetOf<String>()
        var lastExtTitle: String? = null
        raw.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                lastExtTitle = line.substringAfter(',', "").trim().takeIf { it.isNotEmpty() }
                return@forEach
            }
            if (line.startsWith('#')) return@forEach

            byUri[line]?.let {
                resolved += it.uriString
                lastExtTitle = null
                return@forEach
            }

            val ext = lastExtTitle
            if (ext != null) {
                val artistPart = ext.substringBefore(" - ", "").trim()
                val titlePart = if (ext.contains(" - ")) ext.substringAfter(" - ").trim() else ext
                val match = byNormalizedTitleArtist["${normalize(artistPart)}|${normalize(titlePart)}"]
                    ?: byNormalizedTitle[normalize(titlePart)]
                if (match != null) resolved += match.uriString
                lastExtTitle = null
            }
        }
        return resolved.toList()
    }

    fun importSpotifyCsv(csv: String, libraryTracks: List<AudioTrackItem>): SpotifyImportResult {
        val rows = parseCsvRows(csv)
        if (rows.isEmpty()) return SpotifyImportResult(emptyList(), 0, 0)

        val header = rows.first().map { normalize(it) }
        val titleIdx = header.indexOfFirst { it == "track name" || it == "title" || it == "name" || it == "track" }
        val artistIdx = header.indexOfFirst { it.startsWith("artist") }
        val hasHeader = titleIdx >= 0

        val dataRows = if (hasHeader) rows.drop(1) else rows
        val effTitleIdx = if (titleIdx >= 0) titleIdx else 0
        val effArtistIdx = if (artistIdx >= 0) artistIdx else 1

        val normalizedTracks = libraryTracks.map {
            Triple(it, normalize(it.title), normalize(it.artist))
        }

        val matched = linkedSetOf<String>()
        var validRowCount = 0
        for (cols in dataRows) {
            val rawTitle = cols.getOrNull(effTitleIdx).orEmpty().trim()
            if (rawTitle.isEmpty()) continue
            validRowCount++
            val normTitle = normalize(rawTitle)
            val normArtists = cols.getOrNull(effArtistIdx).orEmpty()
                .split(';', ',')
                .map { normalize(it) }
                .filter { it.isNotEmpty() }

            val hit = normalizedTracks.firstOrNull { (_, tTitle, tArtist) ->
                val titleOk = tTitle == normTitle || (normTitle.length >= 4 && tTitle.contains(normTitle))
                val artistOk = normArtists.isEmpty() || normArtists.any { a -> tArtist.contains(a) || a.contains(tArtist) }
                titleOk && artistOk
            } ?: normalizedTracks.firstOrNull { (_, tTitle, _) ->
                tTitle == normTitle
            }

            if (hit != null) {
                matched += hit.first.uriString
            }
        }
        return SpotifyImportResult(
            matchedUris = matched.toList(),
            matchedCount = matched.size,
            totalRows = validRowCount,
        )
    }

    internal fun parseCsvRows(csv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < csv.length) {
            val c = csv[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < csv.length && csv[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    currentRow += field.toString()
                    field.setLength(0)
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && i + 1 < csv.length && csv[i + 1] == '\n') i++
                    currentRow += field.toString()
                    field.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) {
                        rows += currentRow.toList()
                    }
                    currentRow.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString()
            if (currentRow.any { it.isNotBlank() }) {
                rows += currentRow.toList()
            }
        }
        return rows
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase().trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
