package com.krillion.cleaner.model

import com.krillion.core.common.KrillionJson
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class MediaSwipeFilterMode {
    ALL,
    PENDING,
    COMPLETED,
}

data class MediaSwipeProgressState(
    val reviewedUris: Set<String> = emptySet(),
    val pendingTrashUris: Set<String> = emptySet(),
    val skippedUris: Set<String> = emptySet(),
    val filterMode: MediaSwipeFilterMode = MediaSwipeFilterMode.ALL,
    val openedMonthKey: String? = null,
    val onlyRemaining: Boolean = true,
)

object MediaSwipeProgressCodec {
    fun encode(state: MediaSwipeProgressState): String {
        val sb = StringBuilder()
        sb.append("{\n  \"reviewedUris\": ")
        KrillionJson.appendStringList(sb, state.reviewedUris.sorted())
        sb.append(",\n  \"pendingTrashUris\": ")
        KrillionJson.appendStringList(sb, state.pendingTrashUris.sorted())
        sb.append(",\n  \"skippedUris\": ")
        KrillionJson.appendStringList(sb, state.skippedUris.sorted())
        sb.append(",\n  \"filterMode\": ")
        KrillionJson.appendQuoted(sb, state.filterMode.name)
        sb.append(",\n  \"openedMonthKey\": ")
        KrillionJson.appendNullableString(sb, state.openedMonthKey)
        sb.append(",\n  \"onlyRemaining\": ").append(state.onlyRemaining)
        sb.append("\n}")
        return sb.toString()
    }

    fun decode(raw: String): MediaSwipeProgressState {
        if (raw.isBlank()) return MediaSwipeProgressState()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return MediaSwipeProgressState()
            val reviewed = (root["reviewedUris"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val trashed = (root["pendingTrashUris"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val skipped = (root["skippedUris"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
            val filter = (root["filterMode"] as? String)
                ?.let { name -> runCatching { MediaSwipeFilterMode.valueOf(name) }.getOrNull() }
                ?: MediaSwipeFilterMode.ALL
            val openedMonthKey = (root["openedMonthKey"] as? String)?.takeIf { it.isNotBlank() }
            val onlyRemaining = (root["onlyRemaining"] as? Boolean) ?: true
            MediaSwipeProgressState(
                reviewedUris = reviewed,
                pendingTrashUris = trashed,
                skippedUris = skipped,
                filterMode = filter,
                openedMonthKey = openedMonthKey,
                onlyRemaining = onlyRemaining,
            )
        }.getOrDefault(MediaSwipeProgressState())
    }
}

data class SwipeMediaItem(
    val id: Long,
    val uriString: String,
    val filePath: String,
    val displayName: String,
    val sizeBytes: Long,
    val dateTakenMs: Long,
    val isVideo: Boolean,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val yearMonth: YearMonth,
)

data class SwipeMonthGroup(
    val yearMonth: YearMonth,
    val items: List<SwipeMediaItem>,
    val reviewedCount: Int,
    val pendingTrashCount: Int,
) {
    val totalCount: Int get() = items.size
    val remainingCount: Int get() = (items.size - reviewedCount - pendingTrashCount).coerceAtLeast(0)
    val verifiedOrQueuedCount: Int get() = (reviewedCount + pendingTrashCount).coerceAtMost(items.size)
    val totalSizeBytes: Long get() = items.sumOf { it.sizeBytes }
    val progressFraction: Float
        get() = if (items.isEmpty()) 1f else (verifiedOrQueuedCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
    val isCompleted: Boolean get() = items.isNotEmpty() && remainingCount == 0
    val photoCount: Int get() = items.count { !it.isVideo }
    val videoCount: Int get() = items.count { it.isVideo }
}

data class MediaSwipeOverviewStats(
    val totalItems: Int,
    val reviewedItems: Int,
    val queuedTrashItems: Int,
    val remainingItems: Int,
    val queuedTrashBytes: Long,
) {
    val progressFraction: Float
        get() = if (totalItems <= 0) 0f else ((reviewedItems + queuedTrashItems).toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
}

object MediaSwipeProgressEngine {
    fun yearMonthFromTimestamp(timestampMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): YearMonth {
        val safeMs = if (timestampMs > 0L) timestampMs else System.currentTimeMillis()
        return Instant.ofEpochMilli(safeMs).atZone(zoneId).let { YearMonth.of(it.year, it.monthValue) }
    }

    fun groupByMonth(
        items: List<SwipeMediaItem>,
        reviewedUris: Set<String>,
        pendingTrashUris: Set<String>,
    ): List<SwipeMonthGroup> {
        return items
            .sortedByDescending { it.dateTakenMs }
            .groupBy { it.yearMonth }
            .entries
            .sortedByDescending { it.key }
            .map { (ym, monthItems) ->
                val trashed = monthItems.count { it.uriString in pendingTrashUris }
                val reviewed = monthItems.count { it.uriString in reviewedUris && it.uriString !in pendingTrashUris }
                SwipeMonthGroup(
                    yearMonth = ym,
                    items = monthItems,
                    reviewedCount = reviewed,
                    pendingTrashCount = trashed,
                )
            }
    }

    fun computeOverview(
        items: List<SwipeMediaItem>,
        reviewedUris: Set<String>,
        pendingTrashUris: Set<String>,
    ): MediaSwipeOverviewStats {
        val trashItems = items.filter { it.uriString in pendingTrashUris }
        val reviewedCount = items.count { it.uriString in reviewedUris && it.uriString !in pendingTrashUris }
        val queuedCount = trashItems.size
        val remaining = (items.size - reviewedCount - queuedCount).coerceAtLeast(0)
        return MediaSwipeOverviewStats(
            totalItems = items.size,
            reviewedItems = reviewedCount,
            queuedTrashItems = queuedCount,
            remainingItems = remaining,
            queuedTrashBytes = trashItems.sumOf { it.sizeBytes },
        )
    }

    fun nextSessionItems(
        monthItems: List<SwipeMediaItem>,
        reviewedUris: Set<String>,
        pendingTrashUris: Set<String>,
        onlyRemaining: Boolean,
    ): List<SwipeMediaItem> {
        val sorted = monthItems.sortedByDescending { it.dateTakenMs }
        return if (onlyRemaining) {
            sorted.filter { it.uriString !in reviewedUris && it.uriString !in pendingTrashUris }
        } else {
            sorted.filter { it.uriString !in pendingTrashUris }
        }
    }
}
