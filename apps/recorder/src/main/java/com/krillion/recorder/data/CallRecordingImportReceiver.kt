package com.krillion.recorder.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.krillion.core.common.KrillionCallRecorderContract
import com.krillion.core.common.KrillionJson
import com.krillion.recorder.model.ChapterBookmark
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.widget.RecorderWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * Receiver offline que importa automaticamente gravações de ligação enviadas pelo Krillion Phone.
 */
class CallRecordingImportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != KrillionCallRecorderContract.ACTION_IMPORT_CALL_RECORDING) return
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val id = intent.getStringExtra(KrillionCallRecorderContract.COL_ID)?.takeIf { it.isNotBlank() } ?: return@launch
                val title = intent.getStringExtra(KrillionCallRecorderContract.COL_TITLE).orEmpty().ifBlank { "Call recording" }
                val rawFileName = intent.getStringExtra(KrillionCallRecorderContract.COL_FILE_NAME).orEmpty()
                val safeFileName = rawFileName.substringAfterLast('/').substringAfterLast('\\').ifBlank { "call_$id.m4a" }
                val formatName = intent.getStringExtra(KrillionCallRecorderContract.COL_FORMAT).orEmpty()
                val format = RecordingFormat.entries.firstOrNull { it.name.equals(formatName, ignoreCase = true) } ?: RecordingFormat.M4A
                val sampleRate = intent.getIntExtra(KrillionCallRecorderContract.COL_SAMPLE_RATE, 44100).coerceAtLeast(8000)
                val channels = intent.getIntExtra(KrillionCallRecorderContract.COL_CHANNELS, 1).coerceIn(1, 2)
                val durationMs = intent.getLongExtra(KrillionCallRecorderContract.COL_DURATION_MS, 0L).coerceAtLeast(0L)
                val createdAt = intent.getLongExtra(KrillionCallRecorderContract.COL_CREATED_AT, System.currentTimeMillis())
                val chaptersJson = intent.getStringExtra(KrillionCallRecorderContract.COL_CHAPTERS_JSON).orEmpty()
                val waveformCsv = intent.getStringExtra(KrillionCallRecorderContract.COL_WAVEFORM_CSV).orEmpty()

                val audioUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(KrillionCallRecorderContract.EXTRA_AUDIO_URI, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(KrillionCallRecorderContract.EXTRA_AUDIO_URI)
                }
                if (audioUri != null && (audioUri.scheme != "content" || audioUri.authority != "com.krillion.phone.fileprovider")) {
                    return@launch
                }

                val sigMatch = appContext.packageManager.checkSignatures(
                    KrillionCallRecorderContract.PHONE_PACKAGE,
                    appContext.packageName,
                )
                if (sigMatch != android.content.pm.PackageManager.SIGNATURE_MATCH) {
                    return@launch
                }

                val repo = RecorderRepository.getInstance(appContext)
                if (repo.hasEntry(id) || repo.isCallRecordingDismissed(id)) return@launch

                val baseFile = File(repo.recordingsDir, safeFileName)
                val targetFile = if (baseFile.exists()) {
                    File(repo.recordingsDir, "${baseFile.nameWithoutExtension}_${id.take(6)}.${baseFile.extension.ifBlank { "m4a" }}")
                } else {
                    baseFile
                }
                val copied = if (audioUri != null) {
                    runCatching {
                        appContext.contentResolver.openInputStream(audioUri)?.use { input ->
                            targetFile.outputStream().use { output -> input.copyTo(output) }
                        } != null
                    }.getOrDefault(false)
                } else {
                    false
                }

                if (!copied || !targetFile.exists() || targetFile.length() == 0L) {
                    repo.syncCallRecordingsFromPhone()
                    return@launch
                }

                val chapters = parseChaptersJson(chaptersJson)
                val waveform = parseWaveformCsv(waveformCsv)

                val added = repo.addOrSkipEntry(
                    RecordingEntry(
                        id = id,
                        title = title,
                        fileName = targetFile.name,
                        format = format,
                        sampleRateHz = sampleRate,
                        channels = channels,
                        durationMs = durationMs,
                        sizeBytes = targetFile.length(),
                        createdAtMillis = createdAt,
                        chapters = chapters,
                        waveformPreview = waveform,
                        isCallRecording = true,
                    ),
                )
                if (added) {
                    RecorderWidgetProvider.requestUpdate(appContext)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        internal fun parseChaptersJson(raw: String): List<ChapterBookmark> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val wrapped = KrillionJson.parseObject("{\"items\":$raw}") ?: return emptyList()
                (wrapped["items"] as? List<*>)?.mapNotNull { item ->
                    val m = item as? Map<*, *> ?: return@mapNotNull null
                    val id = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val label = (m["label"] as? String).orEmpty().ifBlank { "Marker" }
                    val pos = (m["positionMs"] as? Number)?.toLong() ?: 0L
                    ChapterBookmark(id = id, label = label, positionMs = pos.coerceAtLeast(0L))
                }.orEmpty()
            }.getOrDefault(emptyList())
        }

        internal fun parseWaveformCsv(raw: String): List<Float> {
            if (raw.isBlank()) return emptyList()
            return raw.split(',')
                .mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0f, 1f) }
                .takeLast(64)
        }
    }
}
