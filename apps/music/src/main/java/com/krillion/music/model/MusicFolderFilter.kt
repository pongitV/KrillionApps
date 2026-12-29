package com.krillion.music.model

import java.util.Locale

/**
 * Pure helper for filtering local music library tracks by user-selected folders.
 * Excludes voice messages / WhatsApp / call recordings / system tones by default.
 */
object MusicFolderFilter {
    private val DEFAULT_EXCLUDED_TOKENS = listOf(
        "whatsapp",
        "voice notes",
        "call recording",
        "call_recording",
        "recordings",
        "notifications",
        "alarms",
        "ringtones",
        "telegram audio",
    )

    fun isExcludedByDefault(path: String): Boolean {
        val lower = path.lowercase(Locale.US)
        return DEFAULT_EXCLUDED_TOKENS.any { token -> lower.contains(token) }
    }

    fun isMusicFolderPath(path: String): Boolean {
        val lower = path.lowercase(Locale.US)
        return (lower == "music" || lower.startsWith("music/") || lower.contains("/music")) &&
            !isExcludedByDefault(path)
    }

    fun discoveredFoldersWithCounts(tracks: List<AudioTrackItem>): List<Pair<String, Int>> {
        return tracks
            .filter { it.relativePath.isNotBlank() && it.folderName != "SAF" && it.folderName != "Opened" }
            .groupingBy { it.relativePath }
            .eachCount()
            .entries
            .sortedBy { it.key.lowercase(Locale.US) }
            .map { it.key to it.value }
    }

    fun effectiveIncludedFolders(discoveredPaths: List<String>, db: MusicDatabase): Set<String> {
        return if (db.folderFilterCustomized) {
            db.includedFolderPaths.toSet()
        } else {
            discoveredPaths.filterNot(::isExcludedByDefault).toSet()
        }
    }

    fun filterTracksByFolders(tracks: List<AudioTrackItem>, db: MusicDatabase): List<AudioTrackItem> {
        val discovered = tracks
            .map { it.relativePath }
            .filter { it.isNotBlank() }
            .distinct()
        val included = effectiveIncludedFolders(discovered, db)
        return tracks.filter { trk ->
            if (trk.folderName == "SAF" || trk.folderName == "Opened" || trk.relativePath.isBlank()) {
                true
            } else {
                trk.relativePath in included
            }
        }
    }
}
