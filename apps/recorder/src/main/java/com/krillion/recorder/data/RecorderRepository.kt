package com.krillion.recorder.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.recorder.model.ChapterBookmark
import com.krillion.recorder.model.RecorderDatabase
import com.krillion.recorder.model.RecorderJsonCodec
import com.krillion.recorder.model.RecorderSettings
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.model.WavAudioEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecorderRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "recorder_db.json")
    val recordingsDir: File = File(appContext.filesDir, "recordings").apply { mkdirs() }

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<RecorderDatabase> = _database.asStateFlow()

    init {
        purgeExpiredTrash()
    }

    private fun loadDatabase(): RecorderDatabase {
        if (!dbFile.exists()) return RecorderDatabase()
        return runCatching {
            RecorderJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: RecorderDatabase()
        }.getOrDefault(RecorderDatabase())
    }

    private fun save(next: RecorderDatabase) {
        _database.value = next
        runCatching {
            AtomicFileStore.writeTextAtomic(dbFile, RecorderJsonCodec.encode(next))
        }
    }

    fun fileFor(entry: RecordingEntry): File = File(recordingsDir, entry.fileName)

    fun newOutputFile(format: RecordingFormat): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(recordingsDir, "rec_${stamp}_${System.currentTimeMillis() % 1000}.${format.extension}")
    }

    fun updateSettings(transform: (RecorderSettings) -> RecorderSettings) {
        val current = _database.value
        save(current.copy(settings = transform(current.settings)))
    }

    fun addEntry(entry: RecordingEntry) {
        val current = _database.value
        save(current.copy(entries = listOf(entry) + current.entries))
    }

    fun renameEntry(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val current = _database.value
        save(current.copy(entries = current.entries.map { if (it.id == id) it.copy(title = clean) else it }))
    }

    fun addChapter(id: String, bookmark: ChapterBookmark) {
        val current = _database.value
        save(
            current.copy(
                entries = current.entries.map { entry ->
                    if (entry.id == id) {
                        entry.copy(chapters = (entry.chapters + bookmark).sortedBy { it.positionMs })
                    } else {
                        entry
                    }
                },
            ),
        )
    }

    fun moveToTrash(id: String) {
        val current = _database.value
        val now = System.currentTimeMillis()
        save(current.copy(entries = current.entries.map { if (it.id == id) it.copy(trashedAtMillis = now) else it }))
    }

    fun restoreFromTrash(id: String) {
        val current = _database.value
        save(current.copy(entries = current.entries.map { if (it.id == id) it.copy(trashedAtMillis = null) else it }))
    }

    fun deleteForever(id: String) {
        val current = _database.value
        val target = current.entries.firstOrNull { it.id == id }
        if (target != null) {
            runCatching { fileFor(target).delete() }
        }
        save(current.copy(entries = current.entries.filterNot { it.id == id }))
    }

    fun emptyTrash() {
        val current = _database.value
        current.entries.filter { it.trashedAtMillis != null }.forEach {
            runCatching { fileFor(it).delete() }
        }
        save(current.copy(entries = current.entries.filter { it.trashedAtMillis == null }))
    }

    fun purgeExpiredTrash(nowMillis: Long = System.currentTimeMillis()) {
        val current = _database.value
        val (kept, expired) = WavAudioEngine.partitionExpiredTrash(current.entries, nowMillis)
        if (expired.isEmpty()) return
        expired.forEach { runCatching { fileFor(it).delete() } }
        save(current.copy(entries = kept))
    }

    fun trimEntry(entry: RecordingEntry, startMs: Long, endMs: Long, copyTitle: String): RecordingEntry? {
        if (entry.format != RecordingFormat.WAV) return null
        val src = fileFor(entry)
        val outFile = newOutputFile(RecordingFormat.WAV)
        val duration = WavAudioEngine.trimWavFile(src, outFile, startMs, endMs) ?: return null
        val newEntry = RecordingEntry(
            title = copyTitle,
            fileName = outFile.name,
            format = RecordingFormat.WAV,
            sampleRateHz = entry.sampleRateHz,
            channels = entry.channels,
            durationMs = duration,
            sizeBytes = outFile.length(),
            waveformPreview = entry.waveformPreview,
        )
        addEntry(newEntry)
        return newEntry
    }

    fun exportMetadataJson(): String = RecorderJsonCodec.encode(_database.value)

    fun importMetadataJson(raw: String): Boolean {
        val decoded = RecorderJsonCodec.decode(raw) ?: return false
        save(decoded)
        return true
    }

    companion object {
        @Volatile
        private var instance: RecorderRepository? = null

        fun getInstance(context: Context): RecorderRepository =
            instance ?: synchronized(this) {
                instance ?: RecorderRepository(context).also { instance = it }
            }
    }
}
