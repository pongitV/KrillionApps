package com.krillion.music.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import com.krillion.music.dsp.DspConfig
import com.krillion.music.dsp.HiResDspProcessor
import com.krillion.music.dsp.ReplayGainParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Metadados em tempo real do caminho de sinal de áudio ativo no player.
 */
data class AudioPipelineInfo(
    val engineLabel: String,
    val mimeType: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val bitDepth: Int,
    val bitPerfectActive: Boolean,
    val replayGainDb: Float? = null,
)

/**
 * Motor Hi-Res em Kotlin puro usando MediaExtractor + MediaCodec + AudioTrack.
 * Suporta DSP em ponto flutuante (Float32), Gapless playback entre faixas de mesmo formato
 * e passthrough bit-perfect real para DAC USB no Android 14+ (API 34+).
 */
class HiResPcmEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playbackJob: Job? = null

    private val running = AtomicBoolean(false)
    private val paused = AtomicBoolean(false)
    private val pendingSeekMs = AtomicLong(-1L)

    @Volatile
    private var dspConfig: DspConfig = DspConfig()

    @Volatile
    private var detectedReplayGainDb: Float? = null

    @Volatile
    private var dspProcessor: HiResDspProcessor? = null

    @Volatile
    private var currentTrack: AudioTrack? = null

    @Volatile
    private var currentPosMs: Long = 0L

    @Volatile
    private var totalDurationMs: Long = 0L

    @Volatile
    private var bitPerfectUsbDevice: AudioDeviceInfo? = null

    @Volatile
    private var bitPerfectAttrs: AudioAttributes? = null

    @Volatile
    private var audioManagerRef: AudioManager? = null

    fun isRunning(): Boolean = running.get()

    fun isPlaying(): Boolean = running.get() && !paused.get()

    fun currentPositionMs(): Long = currentPosMs

    fun durationMs(): Long = totalDurationMs

    fun updateDspConfig(config: DspConfig) {
        val merged = config.copy(replayGainDb = detectedReplayGainDb ?: config.replayGainDb)
        dspConfig = merged
        dspProcessor?.updateConfig(merged)
    }

    fun start(
        context: Context,
        uriString: String,
        startPositionMs: Long,
        bitPerfectRequested: Boolean,
        initialDspConfig: DspConfig,
        nextUriProvider: () -> String? = { null },
        onGaplessAdvance: (String) -> Unit = {},
        onPipelineInfo: (AudioPipelineInfo) -> Unit,
        onCompletion: () -> Unit,
        onError: () -> Unit,
    ) {
        stop()
        dspConfig = initialDspConfig
        running.set(true)
        paused.set(false)
        pendingSeekMs.set(-1L)
        currentPosMs = startPositionMs.coerceAtLeast(0L)
        totalDurationMs = 0L

        val appContext = context.applicationContext

        playbackJob = scope.launch {
            var extractor: MediaExtractor? = null
            var codec: MediaCodec? = null
            var audioTrack: AudioTrack? = null
            var activeSr = 0
            var activeCh = 0
            var activeOutputEnc = 0
            var bitPerfectActive = false
            var reachedCompletion = false
            var hadError = false

            fun setupOutputChain(mime: String, inputFormat: MediaFormat, sr: Int, ch: Int, enc: Int): Boolean {
                val safeCh = ch.coerceIn(1, 2)
                val chMask = if (safeCh == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                val manager = appContext.getSystemService(AudioManager::class.java)
                audioManagerRef = manager
                val negotiatedEncoding = if (bitPerfectRequested && manager != null) {
                    tryEnableUsbBitPerfect(manager, audioAttrs, sr, chMask, enc)
                } else {
                    null
                }
                val truePassthrough = negotiatedEncoding != null && negotiatedEncoding == enc
                val desiredOutEnc = if (truePassthrough) negotiatedEncoding else AudioFormat.ENCODING_PCM_FLOAT
                val sourceBits = detectSourceBitDepth(inputFormat, mime, enc)

                // Reutiliza o AudioTrack ativo em transição gapless se o formato for idêntico.
                val canReuse = audioTrack != null &&
                    activeSr == sr &&
                    activeCh == safeCh &&
                    activeOutputEnc == desiredOutEnc &&
                    bitPerfectActive == truePassthrough

                bitPerfectActive = truePassthrough
                if (canReuse) {
                    dspProcessor?.updateConfig(
                        dspConfig.copy(
                            replayGainDb = detectedReplayGainDb ?: 0f,
                            bypassForBitPerfect = bitPerfectActive,
                        ),
                    )
                    onPipelineInfo(
                        AudioPipelineInfo(
                            engineLabel = if (bitPerfectActive) "USB Bit-Perfect" else "Hi-Res Float32",
                            mimeType = mime,
                            sampleRateHz = sr,
                            channelCount = safeCh,
                            bitDepth = sourceBits,
                            bitPerfectActive = bitPerfectActive,
                            replayGainDb = detectedReplayGainDb,
                        ),
                    )
                    return true
                }

                audioTrack?.let {
                    runCatching { it.stop() }
                    runCatching { it.release() }
                }
                clearBitPerfectMixer()

                val bytesPerSample = when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && desiredOutEnc == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
                    desiredOutEnc == AudioFormat.ENCODING_PCM_16BIT -> 2
                    else -> 4
                }
                val format = AudioFormat.Builder()
                    .setEncoding(desiredOutEnc)
                    .setSampleRate(sr)
                    .setChannelMask(chMask)
                    .build()

                val minBuf = AudioTrack.getMinBufferSize(sr, chMask, desiredOutEnc).coerceAtLeast(4096)
                val targetBuf = maxOf(minBuf, sr * safeCh * bytesPerSample / 10)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(targetBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = track
                currentTrack = track
                activeSr = sr
                activeCh = safeCh
                activeOutputEnc = desiredOutEnc
                if (!paused.get()) {
                    track.play()
                }

                val processor = HiResDspProcessor(sr, safeCh)
                processor.updateConfig(
                    dspConfig.copy(
                        replayGainDb = detectedReplayGainDb ?: 0f,
                        bypassForBitPerfect = bitPerfectActive,
                    ),
                )
                dspProcessor = processor

                onPipelineInfo(
                    AudioPipelineInfo(
                        engineLabel = if (bitPerfectActive) "USB Bit-Perfect" else "Hi-Res Float32",
                        mimeType = mime,
                        sampleRateHz = sr,
                        channelCount = safeCh,
                        bitDepth = sourceBits,
                        bitPerfectActive = bitPerfectActive,
                        replayGainDb = detectedReplayGainDb,
                    ),
                )
                return false
            }

            try {
                var activeUriString = uriString
                var activeStartMs = startPositionMs
                var floatScratch = FloatArray(4096)
                val bufferInfo = MediaCodec.BufferInfo()

                while (isActive && running.get()) {
                    val uri = Uri.parse(activeUriString)
                    val rgInfo = ReplayGainParser.readFromUri(appContext, uri)
                    detectedReplayGainDb = rgInfo?.trackGainDb
                    dspConfig = dspConfig.copy(replayGainDb = rgInfo?.trackGainDb ?: 0f)

                    val ext = MediaExtractor()
                    extractor = ext
                    ext.setDataSource(appContext, uri, null)

                    val trackIndex = findAudioTrackIndex(ext)
                    if (trackIndex < 0) {
                        hadError = true
                        break
                    }
                    ext.selectTrack(trackIndex)

                    val inputFormat = ext.getTrackFormat(trackIndex)
                    val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: run {
                        hadError = true
                        break
                    }
                    val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                        inputFormat.getLong(MediaFormat.KEY_DURATION)
                    } else {
                        0L
                    }
                    totalDurationMs = (durationUs / 1000L).coerceAtLeast(0L)

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        !inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                    ) {
                        inputFormat.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_FLOAT)
                    }

                    val dec = MediaCodec.createDecoderByType(mime)
                    codec = dec
                    dec.configure(inputFormat, null, null, 0)
                    dec.start()

                    if (activeStartMs > 0L && activeStartMs < totalDurationMs) {
                        ext.seekTo(activeStartMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    }

                    var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    } else {
                        44_100
                    }
                    var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else {
                        2
                    }
                    var pcmEncoding = if (inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else {
                        AudioFormat.ENCODING_PCM_16BIT
                    }

                    setupOutputChain(mime, inputFormat, sampleRate, channelCount, pcmEncoding)

                    var inputDone = false
                    var outputDone = false

                    while (isActive && running.get() && !outputDone) {
                        val requestedSeek = pendingSeekMs.getAndSet(-1L)
                        if (requestedSeek >= 0L) {
                            ext.seekTo(requestedSeek * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                            dec.flush()
                            dspProcessor?.resetState()
                            audioTrack?.let {
                                runCatching { it.pause() }
                                runCatching { it.flush() }
                                if (!paused.get()) runCatching { it.play() }
                            }
                            inputDone = false
                            outputDone = false
                            currentPosMs = requestedSeek
                        }

                        if (paused.get()) {
                            delay(25L)
                            continue
                        }

                        if (!inputDone) {
                            val inIdx = dec.dequeueInputBuffer(10_000L)
                            if (inIdx >= 0) {
                                val inBuf = dec.getInputBuffer(inIdx)
                                val sampleSize = if (inBuf != null) ext.readSampleData(inBuf, 0) else -1
                                if (sampleSize < 0) {
                                    dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    val pts = ext.sampleTime.coerceAtLeast(0L)
                                    dec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                    ext.advance()
                                }
                            }
                        }

                        val outIdx = dec.dequeueOutputBuffer(bufferInfo, 10_000L)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                val outFmt = dec.outputFormat
                                sampleRate = if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                } else {
                                    sampleRate
                                }
                                channelCount = if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                    outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                } else {
                                    channelCount
                                }
                                pcmEncoding = if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                    outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                } else {
                                    AudioFormat.ENCODING_PCM_16BIT
                                }
                                setupOutputChain(mime, inputFormat, sampleRate, channelCount, pcmEncoding)
                            }

                            outIdx >= 0 -> {
                                val outBuf = dec.getOutputBuffer(outIdx)
                                if (outBuf != null && bufferInfo.size > 0) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    outBuf.order(ByteOrder.LITTLE_ENDIAN)

                                    if (bitPerfectActive) {
                                        audioTrack?.write(outBuf, bufferInfo.size, AudioTrack.WRITE_BLOCKING)
                                    } else {
                                        val decodedCount = estimateSampleCount(bufferInfo.size, pcmEncoding)
                                        if (floatScratch.size < decodedCount) {
                                            floatScratch = FloatArray(decodedCount)
                                        }
                                        val written = decodePcmToFloat(outBuf, pcmEncoding, floatScratch)
                                        if (written > 0) {
                                            dspProcessor?.processInterleaved(floatScratch, written)
                                            audioTrack?.write(floatScratch, 0, written, AudioTrack.WRITE_BLOCKING)
                                        }
                                    }
                                    currentPosMs = (bufferInfo.presentationTimeUs / 1000L).coerceAtLeast(0L)
                                }
                                dec.releaseOutputBuffer(outIdx, false)
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    outputDone = true
                                }
                            }
                        }
                    }

                    runCatching {
                        dec.stop()
                        dec.release()
                    }
                    codec = null
                    runCatching { ext.release() }
                    extractor = null

                    if (!isActive || !running.get()) break

                    val nextUri = nextUriProvider()
                    if (nextUri != null) {
                        activeUriString = nextUri
                        activeStartMs = 0L
                        currentPosMs = 0L
                        onGaplessAdvance(nextUri)
                    } else {
                        reachedCompletion = true
                        break
                    }
                }
            } catch (_: Throwable) {
                if (running.get()) {
                    hadError = true
                }
            } finally {
                clearBitPerfectMixer()
                currentTrack = null
                dspProcessor = null
                runCatching {
                    audioTrack?.stop()
                    audioTrack?.release()
                }
                runCatching {
                    codec?.stop()
                    codec?.release()
                }
                runCatching {
                    extractor?.release()
                }
                val wasStillRunning = running.getAndSet(false)
                if (wasStillRunning) {
                    if (hadError) {
                        onError()
                    } else if (reachedCompletion) {
                        currentPosMs = 0L
                        onCompletion()
                    }
                }
            }
        }
    }

    fun togglePlayPause(): Boolean {
        if (!running.get()) return false
        val nextPaused = !paused.get()
        paused.set(nextPaused)
        currentTrack?.let { track ->
            runCatching {
                if (nextPaused) track.pause() else track.play()
            }
        }
        return !nextPaused
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        pendingSeekMs.set(clamped)
        currentPosMs = clamped
    }

    fun stop() {
        running.set(false)
        paused.set(false)
        playbackJob?.cancel()
        playbackJob = null
        clearBitPerfectMixer()
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun tryEnableUsbBitPerfect(
        audioManager: AudioManager,
        audioAttrs: AudioAttributes,
        sampleRate: Int,
        channelMask: Int,
        preferredEncoding: Int,
    ): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        return runCatching {
            val usbDevice = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            } ?: return@runCatching null

            val supported = audioManager.getSupportedMixerAttributes(usbDevice)
            val bitPerfect = supported.firstOrNull { attrs ->
                attrs.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                    attrs.format.sampleRate == sampleRate &&
                    attrs.format.channelMask == channelMask &&
                    attrs.format.encoding == preferredEncoding
            } ?: supported.firstOrNull { attrs ->
                attrs.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                    attrs.format.sampleRate == sampleRate
            } ?: return@runCatching null

            val applied = audioManager.setPreferredMixerAttributes(audioAttrs, usbDevice, bitPerfect)
            if (applied) {
                bitPerfectUsbDevice = usbDevice
                bitPerfectAttrs = audioAttrs
                bitPerfect.format.encoding
            } else {
                null
            }
        }.getOrNull()
    }

    private fun clearBitPerfectMixer() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val device = bitPerfectUsbDevice ?: return
        val attrs = bitPerfectAttrs ?: return
        val manager = audioManagerRef ?: return
        runCatching {
            manager.clearPreferredMixerAttributes(attrs, device)
        }
        bitPerfectUsbDevice = null
        bitPerfectAttrs = null
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun detectSourceBitDepth(format: MediaFormat, mime: String, pcmEncoding: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && format.containsKey("bits-per-sample")) {
            val raw = runCatching { format.getInteger("bits-per-sample") }.getOrDefault(0)
            if (raw in 8..32) return raw
        }
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> 32
            pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> if (mime.contains("flac") || mime.contains("wav")) 24 else 32
            else -> 16
        }
    }

    private fun estimateSampleCount(byteSize: Int, pcmEncoding: Int): Int = when {
        pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> byteSize / 4
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> byteSize / 4
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> byteSize / 3
        else -> byteSize / 2
    }.coerceAtLeast(0)

    private fun decodePcmToFloat(buffer: ByteBuffer, pcmEncoding: Int, target: FloatArray): Int {
        val remaining = buffer.remaining()
        return when {
            pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> {
                val count = minOf(remaining / 4, target.size)
                val fb = buffer.asFloatBuffer()
                fb.get(target, 0, count)
                count
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                val count = minOf(remaining / 3, target.size)
                for (i in 0 until count) {
                    val b0 = buffer.get().toInt() and 0xFF
                    val b1 = buffer.get().toInt() and 0xFF
                    val b2 = buffer.get().toInt()
                    val sample24 = (b2 shl 16) or (b1 shl 8) or b0
                    target[i] = sample24 / PCM_24_DIVISOR
                }
                count
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> {
                val count = minOf(remaining / 4, target.size)
                for (i in 0 until count) {
                    target[i] = buffer.int / PCM_32_DIVISOR
                }
                count
            }

            else -> {
                val count = minOf(remaining / 2, target.size)
                for (i in 0 until count) {
                    target[i] = buffer.short / PCM_16_DIVISOR
                }
                count
            }
        }
    }

    private companion object {
        const val PCM_16_DIVISOR = 32768f
        const val PCM_24_DIVISOR = 8388608f
        const val PCM_32_DIVISOR = 2147483648f
    }
}
