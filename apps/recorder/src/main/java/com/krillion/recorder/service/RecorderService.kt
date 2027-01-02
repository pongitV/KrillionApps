package com.krillion.recorder.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.krillion.core.common.KrillionFormatters
import com.krillion.recorder.MainActivity
import com.krillion.recorder.R
import com.krillion.recorder.data.RecorderRepository
import com.krillion.recorder.model.AudioTranscoder
import com.krillion.recorder.model.CapturePhase
import com.krillion.recorder.model.ChapterBookmark
import com.krillion.recorder.model.LiveRecordingState
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.model.WavAudioEngine
import com.krillion.recorder.widget.RecorderWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

class RecorderService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: RecorderRepository

    private var activeFile: File? = null
    private var activeFormat: RecordingFormat = RecordingFormat.WAV
    private var activeSampleRate: Int = 44100
    private var activeGain: Float = 1.0f

    private var audioRecord: AudioRecord? = null
    private var suppressor: android.media.audiofx.NoiseSuppressor? = null
    private fun releaseSuppressor() {
        runCatching { suppressor?.release() }
        suppressor = null
    }
    private var mediaRecorder: MediaRecorder? = null
    private var captureJob: Job? = null
    private var tickerJob: Job? = null

    @Volatile
    private var isPausedFlag: Boolean = false

    @Volatile
    private var isCapturingFlag: Boolean = false
    private var accumulatedMs: Long = 0L
    private var segmentStartedAtMs: Long = 0L
    private var totalPcmBytes: Long = 0L

    override fun onCreate() {
        super.onCreate()
        repository = RecorderRepository.getInstance(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCapture()
            ACTION_PAUSE -> pauseCapture()
            ACTION_RESUME -> resumeCapture()
            ACTION_BOOKMARK -> addBookmark()
            ACTION_STOP -> {
                val customTitle = intent.getStringExtra(EXTRA_CUSTOM_TITLE)
                val targetFormatName = intent.getStringExtra(EXTRA_TARGET_FORMAT)
                val targetFormat = RecordingFormat.entries.firstOrNull { it.name == targetFormatName }
                stopCapture(saveEntry = true, customTitle = customTitle, targetFormat = targetFormat)
            }
            ACTION_DISCARD -> stopCapture(saveEntry = false)
        }
        return START_NOT_STICKY
    }

    private fun startCapture() {
        if (isCapturingFlag) return
        val settings = repository.database.value.settings
        val requestedFormat = settings.format
        activeFormat = if (requestedFormat == RecordingFormat.OGG && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            RecordingFormat.M4A
        } else {
            requestedFormat
        }
        activeSampleRate = settings.sampleRateHz
        activeGain = settings.gainMultiplier
        activeFile = repository.newOutputFile(activeFormat)
        isPausedFlag = false
        isCapturingFlag = true
        accumulatedMs = 0L
        totalPcmBytes = 0L
        segmentStartedAtMs = System.currentTimeMillis()

        _liveState.value = LiveRecordingState(
            phase = CapturePhase.RECORDING,
            activeFileName = activeFile?.name,
            activeFormat = activeFormat,
            activeSampleRateHz = activeSampleRate,
            elapsedMs = 0L,
            peakDb = -60f,
            waveformBars = emptyList(),
            liveChapters = emptyList(),
            lastError = null,
        )

        startForeground(NOTIFICATION_ID, buildNotification(paused = false, elapsedMs = 0L))

        val ok = if (activeFormat == RecordingFormat.WAV) {
            startWavCapture(activeFile!!)
        } else {
            startMediaRecorderCapture(activeFile!!, activeFormat)
        }

        if (!ok) {
            isCapturingFlag = false
            runCatching { activeFile?.delete() }
            activeFile = null
            _liveState.update {
                it.copy(phase = CapturePhase.IDLE, lastError = getString(R.string.msg_service_error))
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        startTicker()
    }

    @SuppressLint("MissingPermission")
    private fun startWavCapture(outFile: File): Boolean {
        return runCatching {
            val minBuf = AudioRecord.getMinBufferSize(
                activeSampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) error("Invalid buffer size")
            val bufSize = (minBuf * 2).coerceAtLeast(4096)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                activeSampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufSize,
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                error("AudioRecord not initialized")
            }
            audioRecord = recorder
            if (getSharedPreferences("audio", 0).getBoolean("suppress", false)) {
                suppressor = runCatching {
                    android.media.audiofx.NoiseSuppressor.create(recorder.audioSessionId)?.also { it.enabled = true }
                }.getOrNull()
            }
            recorder.startRecording()

            captureJob = serviceScope.launch {
                val shortBuf = ShortArray(bufSize / 2)
                val byteBuf = ByteBuffer.allocate(shortBuf.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                FileOutputStream(outFile).use { fos ->
                    fos.write(WavAudioEngine.buildHeader(0L, activeSampleRate, channels = 1))
                    while (isActive && isCapturingFlag) {
                        if (isPausedFlag) {
                            delay(40L)
                            continue
                        }
                        val readCount = recorder.read(shortBuf, 0, shortBuf.size)
                        if (readCount > 0) {
                            WavAudioEngine.applyGainSoftClip(shortBuf, readCount, activeGain)
                            val rms = WavAudioEngine.computeRmsNormalized(shortBuf, readCount)
                            val peakDb = WavAudioEngine.computePeakDb(shortBuf, readCount)
                            byteBuf.clear()
                            for (i in 0 until readCount) {
                                byteBuf.putShort(shortBuf[i])
                            }
                            fos.write(byteBuf.array(), 0, readCount * 2)
                            totalPcmBytes += readCount * 2L
                            val bar = (rms * 2.8f).coerceIn(0.04f, 1f)
                            _liveState.update { state ->
                                val nextBars = (state.waveformBars + bar).takeLast(MAX_LIVE_BARS)
                                state.copy(peakDb = peakDb, waveformBars = nextBars)
                            }
                        } else {
                            delay(10L)
                        }
                    }
                    fos.flush()
                }
                WavAudioEngine.patchHeaderInFile(outFile, activeSampleRate, channels = 1)
            }
            true
        }.getOrElse { false }
    }

    private fun startMediaRecorderCapture(outFile: File, format: RecordingFormat): Boolean {
        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            when (format) {
                RecordingFormat.OGG -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        mr.setOutputFormat(MediaRecorder.OutputFormat.OGG)
                        mr.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS)
                        mr.setAudioSamplingRate(48000)
                        mr.setAudioEncodingBitRate(96000)
                    } else {
                        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                        mr.setAudioSamplingRate(activeSampleRate)
                        mr.setAudioEncodingBitRate(if (activeSampleRate >= 44100) 128000 else 64000)
                    }
                }
                RecordingFormat.AAC -> {
                    mr.setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
                    mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    mr.setAudioSamplingRate(activeSampleRate)
                    mr.setAudioEncodingBitRate(if (activeSampleRate >= 44100) 128000 else 64000)
                }
                else -> {
                    mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    mr.setAudioSamplingRate(activeSampleRate)
                    mr.setAudioEncodingBitRate(if (activeSampleRate >= 44100) 128000 else 64000)
                }
            }
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            mediaRecorder = mr

            captureJob = serviceScope.launch {
                while (isActive && isCapturingFlag) {
                    if (!isPausedFlag) {
                        val amp = runCatching { mr.maxAmplitude }.getOrDefault(0)
                        val norm = (amp / 32767f).coerceIn(0.02f, 1f)
                        val peakDb = if (amp <= 0) -60f else (20.0 * kotlin.math.log10(norm.toDouble())).toFloat().coerceIn(-60f, 0f)
                        _liveState.update { state ->
                            state.copy(
                                peakDb = peakDb,
                                waveformBars = (state.waveformBars + norm).takeLast(MAX_LIVE_BARS),
                            )
                        }
                    }
                    delay(80L)
                }
            }
            true
        }.getOrElse {
            runCatching { mediaRecorder?.release() }
            mediaRecorder = null
            false
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            var lastNotifMs = 0L
            while (isActive && isCapturingFlag) {
                val elapsed = currentElapsedMs()
                _liveState.update { it.copy(elapsedMs = elapsed) }
                if (elapsed - lastNotifMs >= 1000L) {
                    lastNotifMs = elapsed
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(isPausedFlag, elapsed))
                }
                delay(100L)
            }
        }
    }

    private fun currentElapsedMs(): Long =
        if (isPausedFlag) accumulatedMs else accumulatedMs + (System.currentTimeMillis() - segmentStartedAtMs).coerceAtLeast(0L)

    private fun pauseCapture() {
        if (!isCapturingFlag || isPausedFlag) return
        accumulatedMs = currentElapsedMs()
        isPausedFlag = true
        if (activeFormat != RecordingFormat.WAV) {
            runCatching { mediaRecorder?.pause() }
        }
        _liveState.update { it.copy(phase = CapturePhase.PAUSED, elapsedMs = accumulatedMs) }
        getSystemService(NotificationManager::class.java)?.notify(
            NOTIFICATION_ID,
            buildNotification(paused = true, elapsedMs = accumulatedMs),
        )
    }

    private fun resumeCapture() {
        if (!isCapturingFlag || !isPausedFlag) return
        segmentStartedAtMs = System.currentTimeMillis()
        isPausedFlag = false
        if (activeFormat != RecordingFormat.WAV) {
            runCatching { mediaRecorder?.resume() }
        }
        _liveState.update { it.copy(phase = CapturePhase.RECORDING) }
        getSystemService(NotificationManager::class.java)?.notify(
            NOTIFICATION_ID,
            buildNotification(paused = false, elapsedMs = accumulatedMs),
        )
    }

    private fun addBookmark() {
        if (!isCapturingFlag) return
        val pos = currentElapsedMs()
        _liveState.update { state ->
            val idx = state.liveChapters.size + 1
            val bm = ChapterBookmark(
                label = getString(R.string.label_bookmark_default, idx),
                positionMs = pos,
            )
            state.copy(liveChapters = state.liveChapters + bm)
        }
    }

    private fun stopCapture(
        saveEntry: Boolean,
        customTitle: String? = null,
        targetFormat: RecordingFormat? = null,
    ) {
        if (!isCapturingFlag) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val finalElapsed = currentElapsedMs()
        val chapters = _liveState.value.liveChapters
        val preview = _liveState.value.waveformBars.takeLast(64)
        val outFile = activeFile
        val format = activeFormat
        val sampleRate = activeSampleRate

        isCapturingFlag = false
        isPausedFlag = false
        tickerJob?.cancel()
        tickerJob = null

        val ar = audioRecord
        audioRecord = null
        val mr = mediaRecorder
        mediaRecorder = null
        val capJob = captureJob
        captureJob = null

        serviceScope.launch {
            runCatching {
                ar?.stop()
                releaseSuppressor()
                ar?.release()
            }
            runCatching {
                mr?.stop()
                mr?.release()
            }
            runCatching { capJob?.join() }

            if (outFile != null && saveEntry && outFile.exists() && outFile.length() > WavAudioEngine.HEADER_SIZE_BYTES) {
                var savedFile = outFile
                var savedFormat = format
                if (format == RecordingFormat.WAV && targetFormat == RecordingFormat.M4A) {
                    val m4aFile = repository.newOutputFile(RecordingFormat.M4A)
                    if (AudioTranscoder.wavToM4a(outFile, m4aFile)) {
                        runCatching { outFile.delete() }
                        savedFile = m4aFile
                        savedFormat = RecordingFormat.M4A
                    }
                }
                val stamp = SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date())
                val resolvedTitle = customTitle?.trim()?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.label_default_recording_name, stamp)
                val durationMs = if (format == RecordingFormat.WAV) {
                    WavAudioEngine.estimateDurationMs(totalPcmBytes, sampleRate, channels = 1)
                        .takeIf { it > 0L } ?: finalElapsed
                } else {
                    finalElapsed
                }
                repository.addEntry(
                    RecordingEntry(
                        title = resolvedTitle,
                        fileName = savedFile.name,
                        format = savedFormat,
                        sampleRateHz = sampleRate,
                        channels = 1,
                        durationMs = durationMs,
                        sizeBytes = savedFile.length(),
                        chapters = chapters,
                        waveformPreview = preview,
                    ),
                )
                RecorderWidgetProvider.requestUpdate(applicationContext)
            } else if (outFile != null) {
                runCatching { outFile.delete() }
            }

            activeFile = null
            _liveState.value = LiveRecordingState()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(paused: Boolean, elapsedMs: Long): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val pauseResumePi = PendingIntent.getService(
            this,
            11,
            Intent(this, RecorderService::class.java).apply {
                action = if (paused) ACTION_RESUME else ACTION_PAUSE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this,
            12,
            Intent(this, RecorderService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = getString(if (paused) R.string.notif_paused_title else R.string.notif_recording_title)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(KrillionFormatters.formatDurationMs(elapsedMs))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(
                0,
                getString(if (paused) R.string.btn_resume else R.string.btn_pause),
                pauseResumePi,
            )
            .addAction(0, getString(R.string.btn_stop), stopPi)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (isCapturingFlag) {
            isCapturingFlag = false
            releaseSuppressor()
            runCatching { audioRecord?.stop(); audioRecord?.release() }
            runCatching { mediaRecorder?.stop(); mediaRecorder?.release() }
            activeFile?.let { file ->
                if (activeFormat == RecordingFormat.WAV) {
                    runCatching { WavAudioEngine.patchHeaderInFile(file, activeSampleRate) }
                }
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.krillion.recorder.action.START"
        const val ACTION_PAUSE = "com.krillion.recorder.action.PAUSE"
        const val ACTION_RESUME = "com.krillion.recorder.action.RESUME"
        const val ACTION_BOOKMARK = "com.krillion.recorder.action.BOOKMARK"
        const val ACTION_STOP = "com.krillion.recorder.action.STOP"
        const val ACTION_DISCARD = "com.krillion.recorder.action.DISCARD"

        const val EXTRA_CUSTOM_TITLE = "com.krillion.recorder.extra.CUSTOM_TITLE"
        const val EXTRA_TARGET_FORMAT = "com.krillion.recorder.extra.TARGET_FORMAT"

        private const val CHANNEL_ID = "krillion_recorder_session"
        private const val NOTIFICATION_ID = 4101
        private const val MAX_LIVE_BARS = 80

        private val _liveState = MutableStateFlow(LiveRecordingState())
        val liveState: StateFlow<LiveRecordingState> = _liveState.asStateFlow()

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, RecorderService::class.java).apply { this.action = action }
            if (action == ACTION_START) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendStopAndSave(
            context: Context,
            customTitle: String? = null,
            targetFormat: RecordingFormat? = null,
        ) {
            val intent = Intent(context, RecorderService::class.java).apply {
                action = ACTION_STOP
                if (!customTitle.isNullOrBlank()) putExtra(EXTRA_CUSTOM_TITLE, customTitle.trim())
                if (targetFormat != null) putExtra(EXTRA_TARGET_FORMAT, targetFormat.name)
            }
            context.startService(intent)
        }
    }
}
