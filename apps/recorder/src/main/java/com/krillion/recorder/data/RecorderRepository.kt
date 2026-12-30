package com.krillion.recorder.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionCallRecorderContract
import com.krillion.recorder.model.ChapterBookmark
import com.krillion.recorder.model.RecorderDatabase
import com.krillion.recorder.model.RecorderJsonCodec
import com.krillion.recorder.model.RecorderSettings
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.model.WavAudioEngine
import com.krillion.recorder.widget.RecorderWidgetProvider
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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

    fun hasEntry(id: String): Boolean = _database.value.entries.any { it.id == id }

    fun isCallRecordingDismissed(id: String): Boolean = id in _database.value.dismissedCallRecordingIds

    fun addEntry(entry: RecordingEntry) {
        val current = _database.value
        save(current.copy(entries = listOf(entry) + current.entries))
    }

    fun addOrSkipEntry(entry: RecordingEntry): Boolean {
        val current = _database.value
        if (current.entries.any { it.id == entry.id }) return false
        save(current.copy(entries = (listOf(entry) + current.entries).sortedByDescending { it.createdAtMillis }))
        return true
    }

    suspend fun syncCallRecordingsFromPhone(): Int = withContext(Dispatchers.IO) {
        var imported = 0
        runCatching {
            val resolver = appContext.contentResolver
            resolver.query(
                KrillionCallRecorderContract.CONTENT_URI,
                null,
                null,
                null,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_ID)
                val titleCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_TITLE)
                val fileCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_FILE_NAME)
                val fmtCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_FORMAT)
                val rateCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_SAMPLE_RATE)
                val chCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_CHANNELS)
                val durCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_DURATION_MS)
                val createdCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_CREATED_AT)
                val chapCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_CHAPTERS_JSON)
                val waveCol = cursor.getColumnIndex(KrillionCallRecorderContract.COL_WAVEFORM_CSV)

                while (cursor.moveToNext()) {
                    val id = if (idCol >= 0) cursor.getString(idCol).orEmpty() else ""
                    if (id.isBlank() || hasEntry(id) || isCallRecordingDismissed(id)) continue
                    val title = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().ifBlank { "Call recording" } else "Call recording"
                    val rawFile = if (fileCol >= 0) cursor.getString(fileCol).orEmpty() else ""
                    val safeName = rawFile.substringAfterLast('/').substringAfterLast('\\').ifBlank { "call_$id.m4a" }
                    val fmtName = if (fmtCol >= 0) cursor.getString(fmtCol).orEmpty() else "M4A"
                    val format = RecordingFormat.entries.firstOrNull { it.name.equals(fmtName, ignoreCase = true) } ?: RecordingFormat.M4A
                    val sampleRate = if (rateCol >= 0) cursor.getInt(rateCol).coerceAtLeast(8000) else 44100
                    val channels = if (chCol >= 0) cursor.getInt(chCol).coerceIn(1, 2) else 1
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val createdAt = if (createdCol >= 0) cursor.getLong(createdCol) else System.currentTimeMillis()
                    val chaptersJson = if (chapCol >= 0) cursor.getString(chapCol).orEmpty() else ""
                    val waveformCsv = if (waveCol >= 0) cursor.getString(waveCol).orEmpty() else ""

                    val itemUri = Uri.withAppendedPath(KrillionCallRecorderContract.CONTENT_URI, id)
                    val dest = File(recordingsDir, safeName)
                    val copied = runCatching {
                        resolver.openInputStream(itemUri)?.use { input ->
                            dest.outputStream().use { out -> input.copyTo(out) }
                        } != null
                    }.getOrDefault(false)

                    if (copied && dest.exists() && dest.length() > 0L) {
                        val added = addOrSkipEntry(
                            RecordingEntry(
                                id = id,
                                title = title,
                                fileName = dest.name,
                                format = format,
                                sampleRateHz = sampleRate,
                                channels = channels,
                                durationMs = durationMs,
                                sizeBytes = dest.length(),
                                createdAtMillis = createdAt,
                                chapters = CallRecordingImportReceiver.parseChaptersJson(chaptersJson),
                                waveformPreview = CallRecordingImportReceiver.parseWaveformCsv(waveformCsv),
                                isCallRecording = true,
                            ),
                        )
                        if (added) imported++
                    }
                }
            }
            if (imported > 0) {
                RecorderWidgetProvider.requestUpdate(appContext)
            }
        }
        imported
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
        val nextDismissed = if (target?.isCallRecording == true) {
            (current.dismissedCallRecordingIds + id).distinct()
        } else {
            current.dismissedCallRecordingIds
        }
        save(
            current.copy(
                entries = current.entries.filterNot { it.id == id },
                dismissedCallRecordingIds = nextDismissed,
            ),
        )
    }

    fun emptyTrash() {
        val current = _database.value
        val trashed = current.entries.filter { it.trashedAtMillis != null }
        trashed.forEach { runCatching { fileFor(it).delete() } }
        val newlyDismissed = trashed.filter { it.isCallRecording }.map { it.id }
        save(
            current.copy(
                entries = current.entries.filter { it.trashedAtMillis == null },
                dismissedCallRecordingIds = (current.dismissedCallRecordingIds + newlyDismissed).distinct(),
            ),
        )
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
