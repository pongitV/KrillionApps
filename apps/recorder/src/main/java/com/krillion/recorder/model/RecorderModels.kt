package com.krillion.recorder.model

import java.util.UUID

enum class RecordingFormat(val extension: String, val mimeType: String, val label: String) {
    WAV("wav", "audio/wav", "WAV"),
    M4A("m4a", "audio/mp4", "M4A"),
    OGG("ogg", "audio/ogg", "OGG"),
    AAC("aac", "audio/aac", "AAC");

    companion object {
        fun availableFormats(sdkInt: Int): List<RecordingFormat> =
            if (sdkInt >= 29) entries else entries.filterNot { it == OGG }
    }
}

enum class CapturePhase {
    IDLE,
    RECORDING,
    PAUSED,
}

data class ChapterBookmark(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val positionMs: Long,
)

data class RecordingEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val fileName: String,
    val format: RecordingFormat,
    val sampleRateHz: Int,
    val channels: Int = 1,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val trashedAtMillis: Long? = null,
    val chapters: List<ChapterBookmark> = emptyList(),
    val waveformPreview: List<Float> = emptyList(),
    val isCallRecording: Boolean = false,
)

data class RecorderSettings(
    val format: RecordingFormat = RecordingFormat.WAV,
    val sampleRateHz: Int = 44100,
    val gainMultiplier: Float = 1.0f,
    val playbackSpeed: Float = 1.0f,
)

data class RecorderDatabase(
    val entries: List<RecordingEntry> = emptyList(),
    val settings: RecorderSettings = RecorderSettings(),
    val dismissedCallRecordingIds: List<String> = emptyList(),
)

data class LiveRecordingState(
    val phase: CapturePhase = CapturePhase.IDLE,
    val activeFileName: String? = null,
    val activeFormat: RecordingFormat = RecordingFormat.WAV,
    val activeSampleRateHz: Int = 44100,
    val elapsedMs: Long = 0L,
    val peakDb: Float = -60f,
    val waveformBars: List<Float> = emptyList(),
    val liveChapters: List<ChapterBookmark> = emptyList(),
    val lastError: String? = null,
)
