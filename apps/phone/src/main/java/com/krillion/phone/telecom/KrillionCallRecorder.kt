package com.krillion.phone.telecom

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.FileProvider
import com.krillion.core.common.KrillionCallRecorderContract
import com.krillion.phone.R
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.model.CallChapterBookmark
import com.krillion.phone.model.CallRecordingFormat
import com.krillion.phone.model.CallRecordingMeta
import com.krillion.phone.model.PhoneJsonCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CallRecordingLiveState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val activeFormat: CallRecordingFormat = CallRecordingFormat.M4A,
    val elapsedMs: Long = 0L,
    val peakDb: Float = -60f,
    val waveformBars: List<Float> = emptyList(),
    val chapters: List<CallChapterBookmark> = emptyList(),
    val lastSavedSummary: String? = null,
    val lastError: String? = null,
)

/**
 * Gravador de chamadas integrado ao Krillion Recorder.
 * Salva automaticamente em M4A (ou no formato escolhido) ao parar ou desligar a chamada, sem nunca perder o áudio.
 */
object KrillionCallRecorder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _liveState = MutableStateFlow(CallRecordingLiveState())
    val liveState: StateFlow<CallRecordingLiveState> = _liveState.asStateFlow()

    @Volatile private var isCapturing = false
    @Volatile private var isPaused = false

    private var audioRecord: AudioRecord? = null
    private var mediaRecorder: MediaRecorder? = null
    private var captureJob: Job? = null
    private var tickerJob: Job? = null

    private var activeFile: File? = null
    private var targetFormat: CallRecordingFormat = CallRecordingFormat.M4A
    private var capturedAsWav = false
    private var activeSampleRate = 44100
    private var activeGain = 1.4f
    private var activeCallerName = ""
    private var activeCallerNumber = ""
    private var accumulatedMs = 0L
    private var segmentStartedAtMs = 0L
    private var totalPcmBytes = 0L

    fun startRecording(
        context: Context,
        callerName: String,
        callerNumber: String,
    ): Boolean {
        if (isCapturing) return true
        val appContext = context.applicationContext
        val repo = PhoneRepository.getInstance(appContext)
        repo.reloadFromDisk()
        val db = repo.database.value

        val requested = db.callRecordFormat
        targetFormat = if (requested == CallRecordingFormat.OGG && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            CallRecordingFormat.M4A
        } else {
            requested
        }
        activeSampleRate = db.callRecordSampleRateHz
        activeGain = db.callRecordGainMultiplier
        activeCallerName = callerName.trim()
        activeCallerNumber = callerNumber.trim()
        accumulatedMs = 0L
        totalPcmBytes = 0L
        isPaused = false
        isCapturing = true
        segmentStartedAtMs = System.currentTimeMillis()

        // M4A e WAV são capturados como PCM 16-bit para waveform em tempo real, ganho e marcadores;
        // M4A é convertido offline ao salvar automaticamente (com fallback seguro para WAV).
        capturedAsWav = targetFormat == CallRecordingFormat.WAV || targetFormat == CallRecordingFormat.M4A
        val outFile = repo.newCallRecordingFile(if (capturedAsWav) CallRecordingFormat.WAV else targetFormat)
        activeFile = outFile

        _liveState.value = CallRecordingLiveState(
            isRecording = true,
            isPaused = false,
            activeFormat = targetFormat,
            elapsedMs = 0L,
            peakDb = -60f,
            waveformBars = emptyList(),
            chapters = emptyList(),
            lastSavedSummary = null,
            lastError = null,
        )

        val ok = if (capturedAsWav) {
            startPcmCapture(outFile)
        } else {
            startMediaRecorderCapture(appContext, outFile, targetFormat)
        }

        if (!ok) {
            isCapturing = false
            runCatching { outFile.delete() }
            activeFile = null
            _liveState.value = CallRecordingLiveState(
                lastError = appContext.getString(R.string.call_rec_error),
            )
            return false
        }

        startTicker()
        return true
    }

    @SuppressLint("MissingPermission")
    private fun startPcmCapture(outFile: File): Boolean {
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        val minBuf = AudioRecord.getMinBufferSize(
            activeSampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return false
        val bufSize = (minBuf * 2).coerceAtLeast(4096)

        var recorder: AudioRecord? = null
        for (src in sources) {
            val candidate = runCatching {
                AudioRecord(
                    src,
                    activeSampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize,
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                val started = runCatching { candidate.startRecording() }.isSuccess
                if (started) {
                    recorder = candidate
                    break
                }
            }
            runCatching { candidate?.release() }
        }
        val activeRec = recorder ?: return false
        audioRecord = activeRec

        captureJob = scope.launch {
            val shortBuf = ShortArray(bufSize / 2)
            val byteBuf = ByteBuffer.allocate(shortBuf.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            FileOutputStream(outFile).use { fos ->
                fos.write(PhoneAudioEncoder.buildHeader(0L, activeSampleRate, channels = 1))
                while (isActive && isCapturing) {
                    if (isPaused) {
                        delay(40L)
                        continue
                    }
                    val readCount = activeRec.read(shortBuf, 0, shortBuf.size)
                    if (readCount > 0) {
                        PhoneAudioEncoder.applyGainSoftClip(shortBuf, readCount, activeGain)
                        val rms = PhoneAudioEncoder.computeRmsNormalized(shortBuf, readCount)
                        val peakDb = PhoneAudioEncoder.computePeakDb(shortBuf, readCount)
                        byteBuf.clear()
                        for (i in 0 until readCount) {
                            byteBuf.putShort(shortBuf[i])
                        }
                        fos.write(byteBuf.array(), 0, readCount * 2)
                        totalPcmBytes += readCount * 2L
                        val bar = (rms * 2.8f).coerceIn(0.04f, 1f)
                        _liveState.update { state ->
                            state.copy(peakDb = peakDb, waveformBars = (state.waveformBars + bar).takeLast(64))
                        }
                    } else {
                        delay(10L)
                    }
                }
                fos.flush()
            }
            PhoneAudioEncoder.patchHeaderInFile(outFile, activeSampleRate, channels = 1)
        }
        return true
    }

    private fun startMediaRecorderCapture(
        context: Context,
        outFile: File,
        format: CallRecordingFormat,
    ): Boolean {
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (src in sources) {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            val ok = runCatching {
                mr.setAudioSource(src)
                if (format == CallRecordingFormat.OGG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    mr.setOutputFormat(MediaRecorder.OutputFormat.OGG)
                    mr.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS)
                    mr.setAudioSamplingRate(48000)
                    mr.setAudioEncodingBitRate(96000)
                } else {
                    mr.setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
                    mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    mr.setAudioSamplingRate(activeSampleRate)
                    mr.setAudioEncodingBitRate(if (activeSampleRate >= 44100) 128000 else 64000)
                }
                mr.setOutputFile(outFile.absolutePath)
                mr.prepare()
                mr.start()
            }.isSuccess
            if (ok) {
                mediaRecorder = mr
                captureJob = scope.launch {
                    while (isActive && isCapturing) {
                        if (!isPaused) {
                            val amp = runCatching { mr.maxAmplitude }.getOrDefault(0)
                            val norm = (amp / 32767f).coerceIn(0.02f, 1f)
                            val peakDb = if (amp <= 0) -60f else (20.0 * kotlin.math.log10(norm.toDouble())).toFloat().coerceIn(-60f, 0f)
                            _liveState.update { state ->
                                state.copy(
                                    peakDb = peakDb,
                                    waveformBars = (state.waveformBars + norm).takeLast(64),
                                )
                            }
                        }
                        delay(80L)
                    }
                }
                return true
            } else {
                runCatching { mr.release() }
            }
        }
        return false
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && isCapturing) {
                _liveState.update { it.copy(elapsedMs = currentElapsedMs()) }
                delay(100L)
            }
        }
    }

    private fun currentElapsedMs(): Long =
        if (isPaused) accumulatedMs else accumulatedMs + (System.currentTimeMillis() - segmentStartedAtMs).coerceAtLeast(0L)

    fun togglePause() {
        if (!isCapturing) return
        if (!isPaused) {
            accumulatedMs = currentElapsedMs()
            isPaused = true
            if (!capturedAsWav) runCatching { mediaRecorder?.pause() }
            _liveState.update { it.copy(isPaused = true, elapsedMs = accumulatedMs) }
        } else {
            segmentStartedAtMs = System.currentTimeMillis()
            isPaused = false
            if (!capturedAsWav) runCatching { mediaRecorder?.resume() }
            _liveState.update { it.copy(isPaused = false) }
        }
    }

    fun addBookmark(context: Context) {
        if (!isCapturing) return
        val pos = currentElapsedMs()
        _liveState.update { state ->
            val idx = state.chapters.size + 1
            val bm = CallChapterBookmark(
                label = context.getString(R.string.call_rec_marker_fmt, idx),
                positionMs = pos,
            )
            state.copy(chapters = state.chapters + bm)
        }
    }

    fun stopAndAutoSave(context: Context) {
        if (!isCapturing) return
        val appContext = context.applicationContext
        val repo = PhoneRepository.getInstance(appContext)
        val finalElapsed = currentElapsedMs()
        val chapters = _liveState.value.chapters
        val waveform = _liveState.value.waveformBars.takeLast(64)
        val outFile = activeFile
        val desiredFmt = targetFormat
        val wasWav = capturedAsWav
        val sampleRate = activeSampleRate
        val callerName = activeCallerName
        val callerNumber = activeCallerNumber

        isCapturing = false
        isPaused = false
        tickerJob?.cancel()
        tickerJob = null

        val ar = audioRecord
        audioRecord = null
        val mr = mediaRecorder
        mediaRecorder = null
        val capJob = captureJob
        captureJob = null

        scope.launch {
            runCatching {
                ar?.stop()
                ar?.release()
            }
            runCatching {
                mr?.stop()
                mr?.release()
            }
            runCatching { capJob?.join() }

            var savedSummary: String? = null
            if (outFile != null && outFile.exists() && outFile.length() > PhoneAudioEncoder.HEADER_SIZE_BYTES) {
                var finalFile = outFile
                var finalFormat = if (wasWav) CallRecordingFormat.WAV else desiredFmt

                if (wasWav && desiredFmt == CallRecordingFormat.M4A) {
                    val m4aFile = repo.newCallRecordingFile(CallRecordingFormat.M4A)
                    if (PhoneAudioEncoder.wavToM4a(outFile, m4aFile)) {
                        runCatching { outFile.delete() }
                        finalFile = m4aFile
                        finalFormat = CallRecordingFormat.M4A
                    }
                }

                val stamp = SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date())
                val callerLabel = callerName.ifBlank { callerNumber }.ifBlank { appContext.getString(R.string.call_unknown_caller) }
                val title = appContext.getString(R.string.call_rec_default_title_fmt, callerLabel, stamp)
                val durationMs = if (wasWav) {
                    PhoneAudioEncoder.estimateDurationMs(totalPcmBytes, sampleRate, channels = 1)
                        .takeIf { it > 0L } ?: finalElapsed
                } else {
                    finalElapsed
                }
                val meta = CallRecordingMeta(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    fileName = finalFile.name,
                    format = finalFormat,
                    sampleRateHz = sampleRate,
                    channels = 1,
                    durationMs = durationMs,
                    sizeBytes = finalFile.length(),
                    createdAtMillis = System.currentTimeMillis(),
                    callerName = callerName,
                    callerNumber = callerNumber,
                    chapters = chapters,
                    waveformPreview = waveform,
                )
                repo.addCallRecording(meta)
                notifyRecorderApp(appContext, finalFile, meta)
                savedSummary = appContext.getString(R.string.call_rec_saved_fmt, finalFormat.label)
            } else if (outFile != null) {
                runCatching { outFile.delete() }
            }

            activeFile = null
            _liveState.value = CallRecordingLiveState(lastSavedSummary = savedSummary)
        }
    }

    private fun notifyRecorderApp(context: Context, audioFile: File, meta: CallRecordingMeta) {
        runCatching {
            val sigMatch = context.packageManager.checkSignatures(
                KrillionCallRecorderContract.RECORDER_PACKAGE,
                context.packageName,
            )
            if (sigMatch != android.content.pm.PackageManager.SIGNATURE_MATCH) {
                return@runCatching
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", audioFile)
            context.grantUriPermission(
                KrillionCallRecorderContract.RECORDER_PACKAGE,
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            val intent = Intent(KrillionCallRecorderContract.ACTION_IMPORT_CALL_RECORDING).apply {
                setPackage(KrillionCallRecorderContract.RECORDER_PACKAGE)
                putExtra(KrillionCallRecorderContract.COL_ID, meta.id)
                putExtra(KrillionCallRecorderContract.COL_TITLE, meta.title)
                putExtra(KrillionCallRecorderContract.COL_FILE_NAME, meta.fileName)
                putExtra(KrillionCallRecorderContract.COL_FORMAT, meta.format.name)
                putExtra(KrillionCallRecorderContract.COL_SAMPLE_RATE, meta.sampleRateHz)
                putExtra(KrillionCallRecorderContract.COL_CHANNELS, meta.channels)
                putExtra(KrillionCallRecorderContract.COL_DURATION_MS, meta.durationMs)
                putExtra(KrillionCallRecorderContract.COL_SIZE_BYTES, meta.sizeBytes)
                putExtra(KrillionCallRecorderContract.COL_CREATED_AT, meta.createdAtMillis)
                putExtra(KrillionCallRecorderContract.COL_CALLER_NAME, meta.callerName)
                putExtra(KrillionCallRecorderContract.COL_CALLER_NUMBER, meta.callerNumber)
                putExtra(KrillionCallRecorderContract.COL_CHAPTERS_JSON, PhoneJsonCodec.encodeChaptersJson(meta.chapters))
                putExtra(KrillionCallRecorderContract.COL_WAVEFORM_CSV, meta.waveformPreview.joinToString(","))
                putExtra(KrillionCallRecorderContract.EXTRA_AUDIO_URI, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.sendBroadcast(intent)
        }
    }
}
